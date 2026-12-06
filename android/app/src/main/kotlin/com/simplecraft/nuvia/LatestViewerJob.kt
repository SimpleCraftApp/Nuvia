package com.simplecraft.nuvia

import android.os.CancellationSignal
import java.util.concurrent.ArrayBlockingQueue
import java.util.concurrent.Future
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit

/** One pending job per worker, with stale results discarded even if decoding is already running. */
internal class LatestViewerJob {
    private val executor = ThreadPoolExecutor(1, 1, 15L, TimeUnit.SECONDS, ArrayBlockingQueue(1)).apply {
        allowCoreThreadTimeOut(true)
    }
    private var signal: CancellationSignal? = null
    private var task: Future<*>? = null

    fun run(action: (CancellationSignal) -> Unit) {
        cancel()
        val next = CancellationSignal()
        signal = next
        task = executor.submit { action(next) }
    }

    fun cancel() {
        signal?.cancel()
        signal = null
        task?.cancel(false)
        task = null
        executor.purge()
    }

    fun close(cleanup: (() -> Unit)? = null) {
        cancel()
        if (cleanup != null) executor.execute { cleanup() }
        executor.shutdown()
    }
}
