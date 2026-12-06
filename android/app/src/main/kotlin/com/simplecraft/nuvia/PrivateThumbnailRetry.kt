package com.simplecraft.nuvia

internal enum class PrivateThumbnailState { AWAITING_LAYOUT, REQUESTED, READY, FAILED, SUPERSEDED, REVOKED }

/** One retry budget per decode flight. Every attached target shares that budget. */
internal class PrivateThumbnailRetry {
    var attempts = 0
        private set

    fun nextDelay(outcome: ThumbnailOutcome): Long? {
        if (outcome != ThumbnailOutcome.READER_BUSY && outcome != ThumbnailOutcome.STORAGE_BUSY &&
            outcome != ThumbnailOutcome.QUEUE_FULL) return null
        if (attempts >= DELAYS.size) return null
        return DELAYS[attempts++]
    }

    private companion object { val DELAYS = longArrayOf(80, 160, 320, 640, 1_200, 2_000, 3_000) }
}
