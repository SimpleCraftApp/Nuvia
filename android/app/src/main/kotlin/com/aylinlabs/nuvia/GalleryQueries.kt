package com.aylinlabs.nuvia

import android.os.CancellationSignal
import android.os.Handler
import java.util.concurrent.ArrayBlockingQueue
import java.util.concurrent.FutureTask
import java.util.concurrent.RejectedExecutionException
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit

/** Main-thread registration, bounded background reads, and exactly one reply per request. */
internal class GalleryQueries(main: Handler, capacity: Int = 16) {
    private val handler = main
    private val workers = ThreadPoolExecutor(2, 2, 0L, TimeUnit.MILLISECONDS, ArrayBlockingQueue(capacity))
    private class Pending(val signal: CancellationSignal, val cancel: () -> Unit) {
        lateinit var task: FutureTask<Unit>
    }
    private val requests = mutableMapOf<Int, Pending>()

    fun <T> submit(id: Int, read: (CancellationSignal) -> T, reply: (Result<T>?) -> Unit) {
        cancel(id)
        val pending = Pending(CancellationSignal()) { reply(null) }
        pending.task = FutureTask {
            val response = runCatching {
                pending.signal.throwIfCanceled()
                read(pending.signal)
            }
            handler.post {
                if (requests[id] === pending) {
                    requests.remove(id)
                    reply(response)
                }
            }
            Unit
        }
        requests[id] = pending
        try {
            workers.execute(pending.task)
        } catch (rejected: RejectedExecutionException) {
            requests.remove(id)
            reply(Result.failure(rejected))
        }
    }

    fun cancel(id: Int) {
        val pending = requests.remove(id) ?: return
        pending.task.cancel(false)
        workers.remove(pending.task)
        pending.signal.cancel()
        pending.cancel()
    }

    fun cancelAll(include: (Int) -> Boolean = { true }) = requests.keys.filter(include).forEach(::cancel)

    fun close() {
        cancelAll()
        workers.shutdownNow()
    }
}

internal typealias DeviceAlbums = List<Map<String, Any?>>

/** Shares one current catalog among Albums and the folder picker. Holds only one access scope. */
internal class AlbumCatalog(
    private val queries: GalleryQueries,
    private val main: Handler,
    private val read: (List<MediaKind>, CancellationSignal) -> DeviceAlbums
) {
    private var scope = emptyList<MediaKind>()
    private var snapshot: DeviceAlbums? = null
    private var scanInFlight = false
    private var dirty = false
    private val cancelIdle = Runnable { if (clients.isEmpty()) queries.cancel(ALBUM_SCAN) }
    private val clients = mutableMapOf<Int, (Result<DeviceAlbums>?) -> Unit>()

    fun load(id: Int, kinds: List<MediaKind>, reply: (Result<DeviceAlbums>?) -> Unit) {
        main.removeCallbacks(cancelIdle)
        if (scope != kinds) {
            invalidate()
            scope = kinds
        }
        snapshot?.let {
            reply(Result.success(it))
            return
        }
        if (clients.size >= 16 && id !in clients) {
            reply(Result.failure(RejectedExecutionException("Album request queue is full")))
            return
        }
        clients.put(id, reply)?.invoke(null)
        if (scanInFlight) return
        scanInFlight = true
        dirty = false
        queries.submit(ALBUM_SCAN, { signal -> read(kinds, signal) }) { response ->
            scanInFlight = false
            snapshot = if (dirty) null else response?.getOrNull()
            val waiting = clients.values.toList()
            clients.clear()
            waiting.forEach { it(response) }
        }
    }

    fun cancel(id: Int) {
        clients.remove(id)?.invoke(null)
        // A refresh can replace its request on the next Flutter frame.
        if (scanInFlight && clients.isEmpty()) main.postDelayed(cancelIdle, 200)
    }

    fun invalidateContents() {
        snapshot = null
        dirty = true
    }

    fun invalidate() {
        main.removeCallbacks(cancelIdle)
        invalidateContents()
        queries.cancel(ALBUM_SCAN)
    }

    companion object {
        private const val ALBUM_SCAN = Int.MIN_VALUE
    }
}
