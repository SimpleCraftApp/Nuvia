package com.simplecraft.nuvia

import android.os.Build
import android.os.SystemClock
import android.view.HapticFeedbackConstants
import android.view.View

/** Each interaction has one owner. View feedback honors Android's touch-feedback setting. */
internal object NuviaHaptics {
    private var lastPulse = -100L

    fun perform(view: View, event: String = "select") {
        if (!view.isAttachedToWindow || !view.hasWindowFocus() ||
            !GalleryPreferences.hapticsEnabled(view.context)) return
        val effect = when (event) {
            "select" -> if (Build.VERSION.SDK_INT >= 34) HapticFeedbackConstants.SEGMENT_TICK
                else HapticFeedbackConstants.CLOCK_TICK
            "longPress" -> HapticFeedbackConstants.LONG_PRESS
            "confirm" -> if (Build.VERSION.SDK_INT >= 30) HapticFeedbackConstants.CONFIRM
                else HapticFeedbackConstants.VIRTUAL_KEY
            "error" -> if (Build.VERSION.SDK_INT >= 30) HapticFeedbackConstants.REJECT
                else HapticFeedbackConstants.CLOCK_TICK
            else -> return
        }
        val now = SystemClock.uptimeMillis()
        if (now - lastPulse >= 65 && view.performHapticFeedback(effect)) lastPulse = now
    }
}
