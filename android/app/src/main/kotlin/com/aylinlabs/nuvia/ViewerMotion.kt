package com.aylinlabs.nuvia

import kotlin.math.abs
import kotlin.math.exp

internal object ViewerMotion {
    const val TOUCH = 100L
    const val CONTROLS = 160L
    const val MORPH_IN = 280L
    const val MORPH_OUT = 220L
    const val SPRING = 240L

    fun dismisses(distance: Float, velocity: Float, height: Int, density: Float): Boolean {
        if (height <= 0 || distance < 26f * density) return false
        if (velocity < -540f * density) return false
        return distance >= height * .23f || velocity >= 950f * density
    }

    fun pages(distance: Float, velocity: Float, width: Int, density: Float, zoomed: Boolean): Boolean {
        if (width <= 0 || zoomed || distance < 26f * density) return false
        return velocity >= 760f * density
    }

    /** Critically damped travel, expressed as a fraction of a bounded settling interval. */
    fun spring(start: Float, target: Float, velocity: Float, fraction: Float): Float {
        if (fraction >= 1f) return target
        val time = fraction.coerceAtLeast(0f) * (SPRING / 1000f)
        val delta = start - target
        val omega = 26f
        val limit = abs(delta) * omega
        val speed = velocity.coerceIn(-limit, limit)
        return target + (delta + (speed + omega * delta) * time) * exp(-omega * time)
    }
}
