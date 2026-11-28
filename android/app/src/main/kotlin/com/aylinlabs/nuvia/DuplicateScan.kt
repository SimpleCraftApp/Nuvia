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

internal class DuplicateScan(private val visitBySize: (CancellationSignal, (StorageItem) -> Boolean) -> Unit, private val resolver: ContentResolver, private val scratch: File) {
    private fun original(item: StorageItem, signal: CancellationSignal): InputStream {
        val descriptor = resolver.openAssetFileDescriptor(MediaStore.setRequireOriginal(item.uri), "r", signal)
            ?: throw java.io.FileNotFoundException()
        return try { descriptor.createInputStream() } catch (e: Exception) { descriptor.close(); throw e }
    }

    fun same(a: StorageItem, b: StorageItem, signal: CancellationSignal) =
        original(a, signal).use { left ->
            original(b, signal).use { right -> ExactBytes.same(left, right, signal::throwIfCanceled) }
        }

    data class Result(val groups: List<List<StorageItem>>, val skipped: Int, val limited: Boolean)

    /** The index exists only for the current file-size bucket. It holds identifiers and digests, never media bytes. */
    fun run(signal: CancellationSignal, progress: (Int) -> Unit): Result {
        var visited = 0
        var skipped = 0
        var matches = 0
        val groups = linkedMapOf<StorageItem, MutableList<StorageItem>>()
        check(scratch.isDirectory || scratch.mkdirs())
        val path = File.createTempFile("scan-", ".db", scratch)
        try {
            SQLiteDatabase.openOrCreateDatabase(path, null).use { index ->
                index.execSQL("CREATE TABLE seen(prefix TEXT, digest TEXT, uri TEXT PRIMARY KEY, name TEXT, added INTEGER, generation INTEGER, modified INTEGER, folder TEXT)")
                index.execSQL("CREATE INDEX by_prefix ON seen(prefix, digest)")
                var previous: StorageItem? = null
                var bucketStarted = false
                fun register(item: StorageItem) {
                    try {
                        val prefix = ExactBytes.hash({ original(item, signal) }, 8192, signal::throwIfCanceled)
                        fun full(row: StorageItem) = ExactBytes.hash({ original(row, signal) }, Long.MAX_VALUE, signal::throwIfCanceled)
                        var digest: String? = null
                        var original: StorageItem? = null
                        index.rawQuery("SELECT uri,name,added,generation,modified,digest,folder FROM seen WHERE prefix = ?", arrayOf(prefix)).use { c ->
                            while (original == null && c.moveToNext()) {
                                signal.throwIfCanceled()
                                val other = StorageItem(FavoriteIdentity(c.getString(0), if (c.isNull(2)) null else c.getLong(2),
                                    if (c.isNull(3)) null else c.getLong(3)), c.getString(1), item.bytes, c.getLong(4), null, c.getString(6))
                                if (digest == null) digest = full(item)
                                val known = if (!c.isNull(5)) c.getString(5) else {
                                    val computed = full(other)
                                    index.execSQL("UPDATE seen SET digest = ? WHERE uri = ?", arrayOf(computed, other.identity.uri))
                                    computed
                                }
                                if (known == digest && same(other, item, signal)) original = other
                            }
                        }
                        val keeper = original
                        if (keeper == null) {
                            index.insertOrThrow("seen", null, ContentValues().apply {
                                put("folder", item.folder); put("prefix", prefix); put("digest", digest); put("uri", item.identity.uri); put("name", item.name)
                                put("added", item.identity.added); put("generation", item.identity.generation); put("modified", item.modified)
                            })
                        } else {
                            groups.getOrPut(keeper) { mutableListOf(keeper) }.add(item)
                            matches++
                        }
                    } catch (e: OperationCanceledException) { throw e }
                    catch (_: java.io.IOException) { skipped++ }
                    catch (_: SecurityException) { skipped++ }
                    catch (_: UnsupportedOperationException) { skipped++ }
                }
                visitBySize(signal) { item ->
                    progress(++visited)
                    val prev = previous
                    if (prev != null && prev.bytes == item.bytes) {
                        if (!bucketStarted) { register(prev); bucketStarted = true }
                        register(item)
                    } else {
                        if (bucketStarted) index.delete("seen", null, null)
                        bucketStarted = false
                    }
                    previous = item
                    matches < 256
                }
            }
        } finally { SQLiteDatabase.deleteDatabase(path) }
        return Result(groups.values.toList(), skipped, matches >= 256)
    }
}

