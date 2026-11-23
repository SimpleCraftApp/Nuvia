package com.aylinlabs.nuvia

import android.content.ContentResolver
import android.graphics.Bitmap
import android.net.Uri
import android.os.CancellationSignal
import android.os.Handler
import android.util.LruCache
import android.util.Size
import io.flutter.plugin.common.MethodChannel
import java.io.ByteArrayOutputStream
import java.util.concurrent.ArrayBlockingQueue
import java.util.concurrent.Future
import java.util.concurrent.RejectedExecutionException
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit

/** Calls and cache bookkeeping are confined to the Android main thread. */
internal class ThumbnailLoader(
    private val main: Handler,
    private val read: (Key, CancellationSignal) -> Bitmap
) {
    constructor(resolver: ContentResolver, main: Handler) : this(main, { key, signal ->
        resolver.loadThumbnail(key.uri, Size(key.edge, key.edge), signal)
    })
    data class Key(val uri: Uri, val modified: Long, val edge: Int)

    private class Work(val cacheEpoch: Int) {
        val signal = CancellationSignal()
        val clients = mutableMapOf<Int, MethodChannel.Result>()
        var future: Future<*>? = null
    }

    private val workers = ThreadPoolExecutor(3, 3, 0L, TimeUnit.MILLISECONDS, ArrayBlockingQueue(48))
    private var cacheEpoch = 0
    private val requests = mutableMapOf<Int, Key>()
    private val pending = mutableMapOf<Key, Work>()
    private val cache = object : LruCache<Key, ByteArray>(8 * 1024 * 1024) {
        override fun sizeOf(key: Key, value: ByteArray) = value.size + 256
    }

    fun load(id: Int, key: Key, result: MethodChannel.Result) {
        cache.get(key)?.let { result.success(it); return }
        requests[id] = key
        pending[key]?.let { it.clients[id] = result; return }
        val work = Work(cacheEpoch)
        work.clients[id] = result
        pending[key] = work
        try {
            work.future = workers.submit {
                val bytes = try {
                    work.signal.throwIfCanceled()
                    val bitmap = read(key, work.signal)
                    try {
                        work.signal.throwIfCanceled()
                        ByteArrayOutputStream().use {
                            if (bitmap.compress(Bitmap.CompressFormat.JPEG, 83, it)) it.toByteArray() else null
                        }
                    } finally {
                        bitmap.recycle()
                    }
                } catch (_: Exception) {
                    null
                } catch (_: OutOfMemoryError) {
                    // FutureTask otherwise swallows the error and leaves every client waiting.
                    null
                }
                main.post {
                    if (pending[key] === work) complete(key, work, bytes)
                }
            }
        } catch (_: RejectedExecutionException) {
            complete(key, work, null)
        }
    }

    private fun complete(key: Key, work: Work, bytes: ByteArray?) {
        pending.remove(key)
        if (bytes != null && work.cacheEpoch == cacheEpoch) cache.put(key, bytes)
        work.clients.forEach { (id, result) ->
            requests.remove(id)
            result.success(bytes)
        }
    }

    fun cancel(id: Int) {
        val key = requests.remove(id) ?: return
        val work = pending[key] ?: return
        work.clients.remove(id)?.success(null)
        if (work.clients.isEmpty()) {
            pending.remove(key)
            work.signal.cancel()
            val future = work.future
            future?.cancel(false)
            (future as? Runnable)?.let { workers.remove(it) }
        }
    }

    fun clear() {
        requests.keys.toList().forEach(::cancel)
        trim()
    }

    fun trim() {
        cacheEpoch++
        cache.evictAll()
    }

    fun close() {
        clear()
        workers.shutdownNow()
    }
}
