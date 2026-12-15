package com.simplecraft.nuvia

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

    class Result(private val file: File, val skipped: Int, val copies: Int, val bytes: Long, val similar: Boolean = false) {
        private fun <T> read(block: (SQLiteDatabase) -> T): T =
            SQLiteDatabase.openDatabase(file.path, null, SQLiteDatabase.OPEN_READONLY).use(block)

        fun page(after: Long, signal: CancellationSignal? = null): Map<String, Any> = read { db ->
            val groups = linkedMapOf<StorageItem, MutableList<StorageItem>>()
            var next = after
            db.rawQuery("SELECT id, keeper, copy FROM matches WHERE id > ? ORDER BY id LIMIT 80",
                arrayOf(after.toString()), signal).use { cursor ->
                while (cursor.moveToNext()) {
                    signal?.throwIfCanceled()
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

        fun close() = RemovableCache.closeScanIndex(file)
    }

    // Only public provider thumbnails. Compare against group leaders, never chain weak matches.
    fun similar(resolver: ContentResolver, signal: CancellationSignal, progress: (Int) -> Unit): Result {
        val path = RemovableCache.createScanIndex(scratch)
        var complete = false
        var skipped = 0
        var matches = 0
        var bytes = 0L
        var visited = 0
        try {
            SQLiteDatabase.openOrCreateDatabase(path, null).use { db ->
                db.execSQL("CREATE TABLE matches(id INTEGER PRIMARY KEY, uri TEXT UNIQUE, keeper TEXT, copy TEXT)")
                db.execSQL("CREATE TABLE leaders(uri TEXT PRIMARY KEY,snapshot TEXT,a TEXT,b TEXT,c TEXT,d TEXT)")
                db.execSQL("CREATE TABLE photos(uri TEXT PRIMARY KEY, pixels INTEGER, bytes INTEGER, snapshot TEXT)")
                db.execSQL("CREATE INDEX ranking ON photos(pixels DESC,bytes DESC,uri)")
                val columns = listOf("a","b","c","d")
                columns.forEach { db.execSQL("CREATE INDEX band_$it ON leaders($it)") }
                val recent = android.util.LruCache<String, PhotoSignature>(128)
                fun signature(row: StorageItem): PhotoSignature = recent.get(row.identity.uri)
                    ?: PhotoSignature.read(resolver, row, signal).also { recent.put(row.identity.uri, it) }
                db.beginTransaction()
                try {
                    visitBySize(signal) { row ->
                        signal.throwIfCanceled()
                        if (row.identity.video) return@visitBySize true
                        val area = (row.width ?: 0).toLong() * (row.height ?: 0)
                        db.execSQL("INSERT OR IGNORE INTO photos VALUES(?,?,?,?)",
                            arrayOf(row.identity.uri, area, row.bytes, encode(row)))
                        true
                    }
                    db.rawQuery("SELECT snapshot FROM photos ORDER BY pixels DESC,bytes DESC,uri", null, signal).use { rows ->
                    while (rows.moveToNext()) {
                        signal.throwIfCanceled()
                        val row = decode(rows.getString(0))
                        progress(++visited)
                        try {
                            val sample = signature(row)
                            val views = sample.orientations()
                            val hashes = views.map { it.bands() }
                            val bands = hashes.first()
                            val candidates = linkedMapOf<String, Int>()
                            for ((i, column) in columns.withIndex()) {
                                for (band in hashes.map { it[i] }.distinct()) {
                                    db.rawQuery("SELECT snapshot FROM leaders WHERE $column=? LIMIT 8",
                                        arrayOf(band), signal).use { c ->
                                        while (c.moveToNext()) {
                                        val snapshot = c.getString(0)
                                        candidates[snapshot] = (candidates[snapshot] ?: 0) + 1
                                    }
                                    }
                                }
                            }
                            val best = candidates.entries.sortedByDescending { it.value }.asSequence()
                                .take(16).map { decode(it.key) }.firstOrNull {
                                signal.throwIfCanceled()
                                PhotoSignature.compatible(it, row) && signature(it).let { leader ->
                                    views.any { view -> view.resembles(leader) }
                                }
                            }
                            if (best == null) {
                                db.execSQL("INSERT OR IGNORE INTO leaders VALUES(?,?,?,?,?,?)",
                                    arrayOf(row.identity.uri, encode(row), *bands.toTypedArray()))
                            } else {
                                val values = ContentValues().apply {
                                    put("uri", row.identity.uri)
                                    put("keeper", encode(best))
                                    put("copy", encode(row))
                                }
                                if (db.insertWithOnConflict("matches", null, values, SQLiteDatabase.CONFLICT_IGNORE) != -1L) {
                                    matches++
                                    bytes += row.bytes
                                }
                            }
                        } catch (e: OperationCanceledException) { throw e }
                        catch (_: java.io.IOException) { skipped++ }
                        catch (_: SecurityException) { skipped++ }
                        catch (_: IllegalArgumentException) { skipped++ }
                        catch (_: UnsupportedOperationException) { skipped++ }
                    }
                    }
                    signal.throwIfCanceled()
                    db.setTransactionSuccessful()
                } finally { db.endTransaction() }
            }
            complete = true
            return Result(path, skipped, matches, bytes, similar = true)
        } finally { if (!complete) RemovableCache.closeScanIndex(path) }
    }

    /** Media stays in the provider. Both candidate and match metadata are indexed on disk. */
    fun run(signal: CancellationSignal, progress: (Int) -> Unit): Result {
        var visited = 0
        var skipped = 0
        var matches = 0
        var bytes = 0L
        val path = RemovableCache.createScanIndex(scratch)
        var complete = false
        try {
            SQLiteDatabase.openOrCreateDatabase(path, null).use { index ->
                index.execSQL("CREATE TABLE seen(prefix TEXT NOT NULL, digest TEXT, uri TEXT PRIMARY KEY, snapshot TEXT NOT NULL)")
                index.execSQL("CREATE INDEX by_prefix ON seen(prefix, digest)")
                index.execSQL("CREATE UNIQUE INDEX one_unhashed ON seen(prefix) WHERE digest IS NULL")
                index.execSQL("CREATE TABLE matches(id INTEGER PRIMARY KEY, uri TEXT UNIQUE, keeper TEXT, copy TEXT)")
                var previous: StorageItem? = null
                var bucketStarted = false
                fun register(item: StorageItem) {
                    try {
                        val prefix = ExactBytes.hash({ original(item, signal) }, 8192, signal::throwIfCanceled)
                        fun full(row: StorageItem) = ExactBytes.hash({ original(row, signal) }, Long.MAX_VALUE, signal::throwIfCanceled)
                        val hasPeer = index.rawQuery("SELECT 1 FROM seen WHERE prefix=? AND uri<>? LIMIT 1",
                            arrayOf(prefix, item.identity.uri)).use { it.moveToFirst() }
                        // For small files the prefix already covered every byte. Still verify byte-for-byte.
                        val digest = if (!hasPeer) null else if (item.bytes <= 8192) prefix else full(item)
                        val keeper = if (digest != null) {
                            // The first retained candidate can defer its full hash until a peer appears.
                            val first = index.rawQuery("SELECT snapshot FROM seen WHERE prefix=? AND digest IS NULL",
                                arrayOf(prefix)).use { if (it.moveToFirst()) decode(it.getString(0)) else null }
                            if (first != null) {
                                val promoted = if (first.bytes <= 8192) prefix else readCandidate { full(first) }
                                if (promoted == null) {
                                    index.delete("seen", "uri=?", arrayOf(first.identity.uri))
                                    skipped++
                                } else {
                                    index.execSQL("UPDATE seen SET digest=? WHERE uri=?",
                                        arrayOf(promoted, first.identity.uri))
                                }
                            }
                            index.rawQuery("SELECT snapshot FROM seen WHERE prefix=? AND digest=? AND uri<>?",
                                arrayOf(prefix, digest, item.identity.uri)).use { cursor ->
                                var match: StorageItem? = null
                                while (match == null && cursor.moveToNext()) {
                                    signal.throwIfCanceled()
                                    val candidate = decode(cursor.getString(0))
                                    if (readCandidate { same(candidate, item, signal) } == true) match = candidate
                                }
                                match
                            }
                        } else null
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
                    signal.throwIfCanceled()
                    index.setTransactionSuccessful()
                } finally { index.endTransaction() }
            }
            complete = true
            return Result(path, skipped, matches, bytes)
        } finally { if (!complete) RemovableCache.closeScanIndex(path) }
    }

    companion object {
        private inline fun <T> readCandidate(action: () -> T): T? = try {
            action()
        } catch (_: java.io.IOException) {
            null
        } catch (_: SecurityException) {
            null
        } catch (_: UnsupportedOperationException) {
            null
        }

        private fun encode(item: StorageItem) = org.json.JSONObject(item.wire()).toString()

        private fun decode(value: String): StorageItem {
            val json = org.json.JSONObject(value)
            return StorageItem.fromWire(json.keys().asSequence().associateWith { json.opt(it) })
        }
    }
}
