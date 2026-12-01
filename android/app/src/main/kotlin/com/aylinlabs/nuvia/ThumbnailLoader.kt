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
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit

/** Request, result and cache bookkeeping stay on main. Only admitted decoding reaches the workers. */
internal class ThumbnailLoader(private val resolver: ContentResolver, private val main: Handler, lowRam: Boolean) {
    data class Key(val uri: Uri, val modified: Long, val edge: Int, val generation: Long = 0)
    private data class Client(val priority: ThumbnailPriority, val result: MethodChannel.Result)
    private class Work(val video: Boolean, val telemetry: ThumbnailTelemetry.Ticket?) {
        val signal = CancellationSignal()
        val clients = mutableMapOf<Int, Client>()
        fun demand() = ThumbnailDemand(clients.values.minOf { it.priority }, video)
    }

    private val slots = if (lowRam || Runtime.getRuntime().availableProcessors() <= 4) 1 else 2
    private val workers = ThreadPoolExecutor(slots, slots, 15L, TimeUnit.SECONDS, LinkedBlockingQueue()).apply {
        allowCoreThreadTimeOut(true)
    }
    private var dispatchEnabled = true
    private val requests = mutableMapOf<Int, Key>()
    private val pending = mutableMapOf<Key, Work>()
    private val queued = linkedMapOf<Key, Work>()
    private val running = mutableMapOf<Work, ThumbnailDemand>()
    private var closed = false
    private val cache = object : LruCache<Key, ByteArray>((if (lowRam) 4 else 8) * 1024 * 1024) {
        override fun sizeOf(key: Key, value: ByteArray) = value.size + 256
    }

    fun cached(key: Key): ByteArray? = cache.get(key)

    fun load(id: Int, key: Key, priority: ThumbnailPriority, video: Boolean, result: MethodChannel.Result) {
        if (closed) { result.success(null); return }
        cache.get(key)?.let {
            ThumbnailTelemetry.hit(privateMedia = false)
            result.success(it)
            return
        }
        cancel(id)
        pending[key]?.let {
            ThumbnailTelemetry.coalesced(privateMedia = false)
            requests[id] = key
            it.clients[id] = Client(priority, result)
            dispatch()
            return
        }
        val ticket = ThumbnailTelemetry.miss(privateMedia = false)
        if (queued.size >= MAX_QUEUED) {
            val replace = ThumbnailAdmission.replaceFor(queued.mapValues { it.value.demand() }, priority)
            if (replace == null) {
                ticket?.cancel()
                result.success(null)
                return
            }
            discard(replace)
        }
        requests[id] = key
        val work = Work(video, ticket)
        work.clients[id] = Client(priority, result)
        pending[key] = work
        queued[key] = work
        ticket?.queue(queued.size)
        dispatch()
    }

    fun setForeground(visible: Boolean) {
        dispatchEnabled = visible
        if (visible) dispatch()
    }

    private fun dispatch() {
        if (!dispatchEnabled || closed || running.size >= slots || queued.isEmpty()) return
        while (running.size < slots && queued.isNotEmpty()) {
            val key = ThumbnailAdmission.next(queued.mapValues { it.value.demand() }, running.values, slots) ?: break
            val work = queued.remove(key) ?: break
            running[work] = work.demand()
            work.telemetry?.start(running.size)
            workers.execute {
                var outcome = ThumbnailOutcome.NO_PREVIEW
                val bytes = try {
                    work.signal.throwIfCanceled()
                    val bitmap = resolver.loadThumbnail(key.uri, Size(key.edge, key.edge), work.signal)
                    try {
                        work.signal.throwIfCanceled()
                        ByteArrayOutputStream().use {
                            if (bitmap.compress(Bitmap.CompressFormat.JPEG, 83, it)) it.toByteArray() else null
                        }
                    } finally {
                        bitmap.recycle()
                    }
                } catch (_: OutOfMemoryError) {
                    outcome = ThumbnailOutcome.MEMORY_PRESSURE
                    null
                } catch (error: Exception) {
                    outcome = ThumbnailOutcome.from(error)
                    null
                }
                main.post {
                    running.remove(work)
                    if (outcome == ThumbnailOutcome.MEMORY_PRESSURE) trim()
                    if (pending[key] === work) complete(key, work, bytes, outcome)
                    dispatch()
                }
            }
        }
    }

    private fun complete(key: Key, work: Work, bytes: ByteArray?, outcome: ThumbnailOutcome) {
        pending.remove(key)
        if (bytes != null) cache.put(key, bytes)
        work.telemetry?.finish(if (bytes == null) outcome else ThumbnailOutcome.COMPLETED)
        work.clients.forEach { (id, client) ->
            requests.remove(id)
            client.result.success(bytes)
        }
    }

    fun cancel(id: Int) {
        val key = requests.remove(id) ?: return
        val work = pending[key] ?: return
        work.clients.remove(id)?.result?.success(null)
        if (work.clients.isEmpty()) discard(key)
        dispatch()
    }

    private fun discard(key: Key) {
        val work = pending.remove(key) ?: return
        queued.remove(key)
        work.signal.cancel()
        work.telemetry?.cancel()
        work.clients.forEach { (id, client) ->
            requests.remove(id)
            client.result.success(null)
        }
        work.clients.clear()
    }

    fun invalidate(uri: Uri?) = invalidate(listOf(uri))

    fun invalidate(uris: Collection<Uri?>) {
        if (uris.isEmpty()) return
        val identities = uris.map { uri ->
            uri?.let { ThumbnailMediaIdentity.fromPath(it.authority, it.pathSegments) } ?: run {
                clear()
                return
            }
        }.groupBy(ThumbnailMediaIdentity::id)
        fun matches(key: Key): Boolean {
            val identity = ThumbnailMediaIdentity.fromPath(key.uri.authority, key.uri.pathSegments) ?: return false
            return identities[identity.id]?.any(identity::matches) == true
        }
        pending.keys.filter(::matches).forEach(::discard)
        cache.snapshot().keys.filter(::matches).forEach(cache::remove)
        dispatch()
    }

    fun cancelPending() = pending.keys.toList().forEach(::discard)

    fun clear() {
        cancelPending()
        cache.evictAll()
    }

    fun trim() = cache.evictAll()

    // Keep the most recent entries through a short foreground return.
    fun trimForBackground() = cache.trimToSize(cache.maxSize() / 2)

    fun cachedBytes() = cache.size()

    fun close() {
        closed = true
        clear()
        workers.shutdownNow()
    }

    private companion object { const val MAX_QUEUED = 48 }
}
