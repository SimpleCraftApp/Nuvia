package com.simplecraft.nuvia

/** One outstanding document request. No result or authorization survives activity recreation. */
internal class BackupPicker<T : Any> {
    private var outstanding: Pair<Int, T>? = null

    fun begin(action: T): Int? {
        if (outstanding != null) return null
        val request = next.getAndIncrement()
        if (request > 0xffff) return null
        outstanding = request to action
        return request
    }

    fun take(request: Int): T? {
        val entry = outstanding ?: return null
        if (entry.first != request) return null
        outstanding = null
        return entry.second
    }

    private companion object {
        val next = java.util.concurrent.atomic.AtomicInteger(8400)
    }
}
