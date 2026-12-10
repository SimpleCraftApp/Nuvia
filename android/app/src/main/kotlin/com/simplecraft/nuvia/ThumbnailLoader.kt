package com.simplecraft.nuvia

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
internal class ThumbnailLoader(
    private val resolver: ContentResolver,
    private val main: Handler,
    lowRam: Boolean,
    private val readProvider: (Key, CancellationSignal) -> Bitmap = { key, signal ->
        resolver.loadThumbnail(key.uri, Size(key.edge, key.edge), signal)
    },
) {
    data class Key(val uri: Uri, val modified: Long, val edge: Int, val generation: Long = 0)
    private data class Client(val priority: ThumbnailPriority, val result: MethodChannel.Result)
    private class Work(val video: Boolean, val probe: Boolean, val expensive: Boolean,
                       val telemetry: ThumbnailTelemetry.Ticket?, val cacheGeneration: Int) {
        val signal = CancellationSignal()
        val clients = mutableMapOf<Int, Client>()
        var retry: Runnable? = null
        var attempts = 0
        fun demand() = ThumbnailDemand(clients.values.minOf { it.priority }, video, expensive)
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
    private var cacheGeneration = 0
    private val cache = object : LruCache<Key, ByteArray>((if (lowRam) 4 else 8) * 1024 * 1024) {
        override fun sizeOf(key: Key, value: ByteArray) = value.size + 256
    }
    private val cooldown = LruCache<Key, Long>(128)

    fun cached(key: Key): ByteArray? = cache.get(key)

    fun load(id: Int, key: Key, priority: ThumbnailPriority, video: Boolean, result: MethodChannel.Result,
             probe: Boolean = false, expensive: Boolean = false) {
        if (closed) { result.success(null); return }
        cancel(id)
        cache.get(key)?.let {
            ThumbnailTelemetry.hit(privateMedia = false)
            result.success(it)
            return
        }
        if (android.os.SystemClock.uptimeMillis() < (cooldown.get(key) ?: 0)) {
            result.success(null)
            return
        }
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
        val work = Work(video, probe, expensive, ticket, cacheGeneration)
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
                val started = System.nanoTime()
                var outcome = ThumbnailOutcome.NO_PREVIEW
                var largeWebp = false
                val bytes = try {
                    work.signal.throwIfCanceled()
                    val preview = if (work.probe) PublicWebpThumbnail.decode(resolver, key.uri, key.edge, work.signal) {
                        largeWebp = true
                        work.telemetry?.webp(it)
                    } else null
                    val bitmap = preview ?: run {
                        val before = System.nanoTime()
                        try { readProvider(key, work.signal) }
                        finally { work.telemetry?.provider(System.nanoTime() - before) }
                    }
                    try {
                        work.signal.throwIfCanceled()
                        encode(bitmap, key.edge, preserveAlpha = preview != null, work.signal)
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
                work.telemetry?.decode(System.nanoTime() - started)
                if (largeWebp) {
                    work.telemetry?.webp(if (bytes != null) "COMPLETED" else outcome.name)
                }
                main.post {
                    running.remove(work)
                    if (outcome == ThumbnailOutcome.MEMORY_PRESSURE) trim()
                    if (pending[key] === work && (bytes != null || !scheduleRetry(key, work, outcome))) {
                        complete(key, work, bytes, outcome)
                    }
                    dispatch()
                }
            }
        }
    }

    private fun encode(bitmap: Bitmap, edge: Int, preserveAlpha: Boolean, signal: CancellationSignal): ByteArray? {
        // Older providers can return a bitmap larger than the requested thumbnail.
        val longest = maxOf(bitmap.width, bitmap.height)
        val output = if (longest > edge) Bitmap.createScaledBitmap(bitmap,
            (bitmap.width.toLong() * edge / longest).toInt().coerceAtLeast(1),
            (bitmap.height.toLong() * edge / longest).toInt().coerceAtLeast(1), true) else bitmap
        try {
            signal.throwIfCanceled()
            val format = if (preserveAlpha && output.hasAlpha()) Bitmap.CompressFormat.PNG
                else Bitmap.CompressFormat.JPEG
            return ByteArrayOutputStream().use { if (output.compress(format, 83, it)) it.toByteArray() else null }
        } finally {
            if (output !== bitmap) output.recycle()
        }
    }

    private fun scheduleRetry(key: Key, work: Work, outcome: ThumbnailOutcome): Boolean {
        if (outcome != ThumbnailOutcome.SOURCE_IO || work.attempts != 0 || !dispatchEnabled ||
            work.demand().priority != ThumbnailPriority.VISIBLE || pending.size >= MAX_QUEUED) return false
        work.attempts++
        work.telemetry?.retry(outcome)
        work.retry = Runnable {
            work.retry = null
            if (pending[key] !== work) return@Runnable
            if (!dispatchEnabled || queued.size >= MAX_QUEUED) complete(key, work, null, outcome)
            else {
                queued[key] = work
                dispatch()
            }
        }.also { main.postDelayed(it, 160) }
        return true
    }

    private fun complete(key: Key, work: Work, bytes: ByteArray?, outcome: ThumbnailOutcome) {
        pending.remove(key)
        if (bytes != null) {
            if (work.cacheGeneration == cacheGeneration) cache.put(key, bytes)
        } else if (!outcome.cancellation) cooldown.put(key, android.os.SystemClock.uptimeMillis() +
            if (outcome == ThumbnailOutcome.SOURCE_IO) 1500L else 30000L)
        work.telemetry?.retryResult(work.attempts, bytes != null)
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
        work.retry?.let(main::removeCallbacks)
        work.signal.cancel()
        work.telemetry?.cancel()
        work.clients.forEach { (id, client) ->
            requests.remove(id)
            client.result.success(null)
        }
        work.clients.clear()
    }

    fun invalidate(uri: Uri?) =
        invalidateRows(listOf(uri?.let { ThumbnailMediaIdentity.fromPath(it.authority, it.pathSegments) }))

    fun invalidateRows(rows: Collection<ThumbnailMediaIdentity?>) {
        if (rows.isEmpty()) return
        if (null in rows) {
            clear()
            return
        }
        val identities = rows.filterNotNull().groupBy(ThumbnailMediaIdentity::id)
        ThumbnailTelemetry.publicInvalidation(full = false)
        fun matches(key: Key): Boolean {
            val identity = ThumbnailMediaIdentity.fromPath(key.uri.authority, key.uri.pathSegments) ?: return false
            return identities[identity.id]?.any(identity::matches) == true
        }
        pending.keys.filter(::matches).forEach(::discard)
        cache.snapshot().keys.filter(::matches).forEach(cache::remove)
        cooldown.snapshot().keys.filter(::matches).forEach(cooldown::remove)
        dispatch()
    }

    fun cancelPending() = pending.keys.toList().forEach(::discard)

    fun clear() {
        ThumbnailTelemetry.publicInvalidation(full = true)
        cancelPending()
        cache.evictAll()
        cooldown.evictAll()
    }

    fun trim() {
        cacheGeneration++
        cache.evictAll()
    }

    // Keep the most recent entries through a short foreground return.
    fun trimForBackground() {
        cacheGeneration++
        cache.trimToSize(cache.maxSize() / 2)
    }

    fun cachedBytes() = cache.size()

    fun close() {
        closed = true
        clear()
        workers.shutdownNow()
    }

    private companion object { const val MAX_QUEUED = 48 }
}
