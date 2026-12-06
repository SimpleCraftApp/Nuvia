package com.simplecraft.nuvia

import android.os.SystemClock
import android.view.View
import androidx.core.view.doOnPreDraw

internal enum class UnlockStep {
    CHECKING_SHOWN, CHECKING_COMMITTED, VERIFY_STARTED, VERIFY_FINISHED, CALLBACK,
    ROUTE, COLLECTION_SURFACE, COLLECTION_READY, GALLERY_COMMITTED, ABANDONED,
}

/** A recording-only sequence. It never receives the credential, method or security token. */
internal class VaultUnlockTrace(private val attempt: Int, private val start: Long) {
    private val steps = linkedMapOf<UnlockStep, Long>()

    fun mark(step: UnlockStep) = mark(step, SystemClock.elapsedRealtimeNanos())

    @Synchronized fun mark(step: UnlockStep, now: Long) {
        steps.putIfAbsent(step, now)
    }

    fun committed(view: View, step: UnlockStep, eligible: () -> Boolean) {
        view.doOnPreDraw { drawn ->
            if (drawn.isHardwareAccelerated && eligible()) {
                drawn.viewTreeObserver.registerFrameCommitCallback {
                    if (drawn.isShown && eligible()) mark(step)
                }
            }
        }
    }

    @Synchronized fun report(origin: Long) = mapOf(
        "attempt" to attempt, "submittedElapsedMs" to (start - origin) / 1_000_000.0,
        "elapsedFromSubmissionMs" to steps.mapKeys { it.key.name }.mapValues { (_, at) -> (at - start) / 1_000_000.0 },
    )

    companion object {
        fun start(): VaultUnlockTrace? = MemoryTelemetry.recording?.unlockAttempt(SystemClock.elapsedRealtimeNanos())
    }
}
