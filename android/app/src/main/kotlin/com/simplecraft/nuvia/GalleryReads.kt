package com.simplecraft.nuvia

import android.os.CancellationSignal
import android.os.Handler
import java.util.concurrent.ArrayBlockingQueue
import java.util.concurrent.RejectedExecutionException
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit

/** Client and job ownership live on main. Only admitted reads run on the worker pool. */
internal class GalleryReads(
    private val main: Handler,
    capacity: Int = 16,
    private val maxClients: Int = 32,
) {
    private class Read(val group: Any?) {
        val signal = CancellationSignal()
        val clients = linkedMapOf<Int, (Result<Any?>?) -> Unit>()
        lateinit var task: Runnable
    }

    private val workers = ThreadPoolExecutor(2, 2, 20L, TimeUnit.SECONDS, ArrayBlockingQueue(capacity)).apply {
        allowCoreThreadTimeOut(true)
    }
    private val requests = mutableMapOf<Int, Read>()
    private val shared = mutableMapOf<Any, Read>()

    fun contains(id: Int): Boolean = id in requests

    fun submit(id: Int, group: Any?, read: (CancellationSignal) -> Any?, reply: (Result<Any?>?) -> Unit) {
        check(!contains(id))
        if (requests.size >= maxClients) {
            reply(Result.failure(RejectedExecutionException()))
            return
        }
        group?.let(shared::get)?.let { active ->
            requests[id] = active
            active.clients[id] = reply
            return
        }
        val job = Read(group)
        job.clients[id] = reply
        requests[id] = job
        if (group != null) shared[group] = job
        job.task = Runnable {
            val response = runCatching {
                job.signal.throwIfCanceled()
                read(job.signal)
            }
            main.post { finish(job, response) }
        }
        try {
            workers.execute(job.task)
        } catch (error: RejectedExecutionException) {
            finish(job, Result.failure(error))
        }
    }

    private fun finish(job: Read, response: Result<Any?>) {
        forgetGroup(job)
        val replies = job.clients.values.toList()
        job.clients.keys.forEach { requests.remove(it) }
        job.clients.clear()
        replies.forEach { it(response) }
    }

    fun cancel(id: Int) {
        val job = requests.remove(id) ?: return
        val reply = job.clients.remove(id)
        if (job.clients.isEmpty()) {
            forgetGroup(job)
            workers.remove(job.task)
            runCatching { job.signal.cancel() }
        }
        reply?.invoke(null)
    }

    private fun forgetGroup(job: Read) {
        if (job.group != null && shared[job.group] === job) shared.remove(job.group)
    }

    fun cancelAll() = requests.keys.toList().forEach(::cancel)

    fun close() {
        cancelAll()
        workers.shutdownNow()
    }
}
