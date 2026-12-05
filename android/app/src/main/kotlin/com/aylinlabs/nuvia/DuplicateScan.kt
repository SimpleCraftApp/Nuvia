package com.aylinlabs.nuvia

import android.content.ContentResolver
import android.content.ContentValues
import android.database.sqlite.SQLiteDatabase
import android.os.CancellationSignal
import android.os.OperationCanceledException
import android.provider.MediaStore
import java.io.File
import java.io.InputStream
import java.security.MessageDigest

/** Fixed-size buffers, including when a provider returns short reads. */
internal object ExactBytes {
    private const val BUFFER = 64 * 1024

    fun hash(open: () -> InputStream, limit: Long, check: () -> Unit): String {
        val hash = MessageDigest.getInstance("SHA-256")
        val buffer = ByteArray(BUFFER)
        open().use { stream ->
            var remaining = limit
            while (remaining > 0) {
                check()
                val count = stream.read(buffer, 0, minOf(buffer.size.toLong(), remaining).toInt())
                if (count < 0) break
                if (count == 0) throw java.io.IOException("Original stream did not advance")
                hash.update(buffer, 0, count)
                remaining -= count
            }
        }
        return hash.digest().joinToString("") { "%02x".format(it) }
    }

    fun same(left: InputStream, right: InputStream, check: () -> Unit): Boolean {
        val a = ByteArray(BUFFER)
        val b = ByteArray(BUFFER)
        fun fill(stream: InputStream, bytes: ByteArray): Int {
            var pos = 0
            while (pos < bytes.size) {
                check()
                val n = stream.read(bytes, pos, bytes.size - pos)
                if (n < 0) break
                if (n == 0) throw java.io.IOException("Original stream did not advance")
                pos += n
            }
            return pos
        }
        while (true) {
            val n = fill(left, a)
            if (n != fill(right, b)) return false
            for (i in 0 until n) if (a[i] != b[i]) return false
            if (n < a.size) return true
        }
    }
}

internal class DuplicateScan(
    private val visitBySize: (CancellationSignal, (StorageItem) -> Boolean) -> Unit,
    private val scratch: File,
    private val original: (StorageItem, CancellationSignal) -> InputStream,
) {
    constructor(visitBySize: (CancellationSignal, (StorageItem) -> Boolean) -> Unit,
                resolver: ContentResolver, scratch: File) : this(visitBySize, scratch, { item, signal ->
        val descriptor = resolver.openAssetFileDescriptor(MediaStore.setRequireOriginal(item.uri), "r", signal)
            ?: throw java.io.FileNotFoundException()
        try { descriptor.createInputStream() } catch (e: Exception) { descriptor.close(); throw e }
    })

    fun same(a: StorageItem, b: StorageItem, signal: CancellationSignal) =
        original(a, signal).use { left ->
            original(b, signal).use { right -> ExactBytes.same(left, right, signal::throwIfCanceled) }
        }

    class Result(private val file: File, val skipped: Int, val copies: Int, val bytes: Long) {
        private fun <T> read(block: (SQLiteDatabase) -> T): T =
            SQLiteDatabase.openDatabase(file.path, null, SQLiteDatabase.OPEN_READONLY).use(block)

        fun page(after: Long): Map<String, Any> = read { db ->
            val groups = linkedMapOf<StorageItem, MutableList<StorageItem>>()
            var next = after
            db.rawQuery("SELECT id, keeper, copy FROM matches WHERE id > ? ORDER BY id LIMIT 80",
                arrayOf(after.toString())).use { cursor ->
                while (cursor.moveToNext()) {
                    next = cursor.getLong(0)
                    val keeper = decode(cursor.getString(1))
                    groups.getOrPut(keeper) { mutableListOf(keeper) }.add(decode(cursor.getString(2)))
                }
            }
            mapOf("groups" to groups.values.map { group -> group.map(StorageItem::wire) },
                "next" to next, "more" to (next < copies), "copies" to copies,
                "bytes" to bytes, "skipped" to skipped)
        }

        fun keeper(copy: StorageItem): StorageItem? = read { db ->
            db.rawQuery("SELECT keeper, copy FROM matches WHERE uri = ?", arrayOf(copy.identity.uri)).use {
                if (it.moveToFirst() && decode(it.getString(1)) == copy) decode(it.getString(0)) else null
            }
        }

        fun close() { SQLiteDatabase.deleteDatabase(file) }
    }

    /** Media stays in the provider. Both candidate and match metadata are indexed on disk. */
    fun run(signal: CancellationSignal, progress: (Int) -> Unit): Result {
        var visited = 0
        var skipped = 0
        var matches = 0
        var bytes = 0L
        check(scratch.isDirectory || scratch.mkdirs())
        val path = File.createTempFile("scan-", ".db", scratch)
        var complete = false
        try {
            SQLiteDatabase.openOrCreateDatabase(path, null).use { index ->
                index.execSQL("CREATE TABLE seen(prefix TEXT, digest TEXT, uri TEXT PRIMARY KEY, snapshot TEXT NOT NULL)")
                index.execSQL("CREATE INDEX by_prefix ON seen(prefix, digest)")
                index.execSQL("CREATE TABLE matches(id INTEGER PRIMARY KEY, uri TEXT UNIQUE, keeper TEXT, copy TEXT)")
                var previous: StorageItem? = null
                var bucketStarted = false
                fun register(item: StorageItem) {
                    try {
                        val prefix = ExactBytes.hash({ original(item, signal) }, 8192, signal::throwIfCanceled)
                        fun full(row: StorageItem) = ExactBytes.hash({ original(row, signal) }, Long.MAX_VALUE, signal::throwIfCanceled)
                        var digest: String? = null
                        var original: StorageItem? = null
                        index.rawQuery("SELECT snapshot,digest FROM seen WHERE prefix = ? AND uri != ?",
                            arrayOf(prefix, item.identity.uri)).use { c ->
                            while (original == null && c.moveToNext()) {
                                signal.throwIfCanceled()
                                val other = decode(c.getString(0))
                                if (digest == null) digest = full(item)
                                try {
                                    val known = if (!c.isNull(1)) c.getString(1) else {
                                        val computed = full(other)
                                        index.execSQL("UPDATE seen SET digest = ? WHERE uri = ?", arrayOf(computed, other.identity.uri))
                                        computed
                                    }
                                    if (known == digest && same(other, item, signal)) original = other
                                } catch (_: java.io.IOException) {
                                    // A stale candidate must not prevent checking other retained copies.
                                } catch (_: SecurityException) { }
                            }
                        }
                        val keeper = original
                        if (keeper == null) {
                            index.insertWithOnConflict("seen", null, ContentValues().apply {
                                put("prefix", prefix); put("digest", digest); put("uri", item.identity.uri)
                                put("snapshot", encode(item))
                            }, SQLiteDatabase.CONFLICT_IGNORE)
                        } else if (index.insertWithOnConflict("matches", null, ContentValues().apply {
                                put("uri", item.identity.uri); put("keeper", encode(keeper)); put("copy", encode(item))
                            }, SQLiteDatabase.CONFLICT_IGNORE) != -1L) {
                            matches++
                            bytes += item.bytes
                        }
                    } catch (e: OperationCanceledException) { throw e }
                    catch (_: java.io.IOException) { skipped++ }
                    catch (_: SecurityException) { skipped++ }
                    catch (_: UnsupportedOperationException) { skipped++ }
                }
                index.beginTransactionNonExclusive()
                try {
                    visitBySize(signal) { item ->
                        signal.throwIfCanceled()
                        val prev = previous
                        if (prev != null && prev.bytes == item.bytes) {
                            if (!bucketStarted) { register(prev); bucketStarted = true }
                            register(item)
                        } else {
                            if (bucketStarted) index.delete("seen", null, null)
                            bucketStarted = false
                        }
                        previous = item
                        progress(++visited)
                        true
                    }
                    index.setTransactionSuccessful()
                } finally { index.endTransaction() }
            }
            complete = true
            return Result(path, skipped, matches, bytes)
        } finally { if (!complete) SQLiteDatabase.deleteDatabase(path) }
    }

    companion object {
        private fun encode(item: StorageItem) = org.json.JSONObject(item.wire()).toString()

        private fun decode(value: String): StorageItem {
            val json = org.json.JSONObject(value)
            return StorageItem.fromWire(json.keys().asSequence().associateWith { json.opt(it) })
        }
    }
}
