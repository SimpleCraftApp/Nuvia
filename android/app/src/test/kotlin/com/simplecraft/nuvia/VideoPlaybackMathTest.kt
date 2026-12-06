package com.simplecraft.nuvia

import org.junit.Assert.assertEquals
import org.junit.Test

class VideoPlaybackMathTest {
    @Test
    fun timelineHandlesUnknownAndLongDurationsWithoutIntOverflow() {
        assertEquals(0, videoProgress(30_000, -1))
        assertEquals(0L, videoPosition(800, -1))
        val duration = 10_800_000_000L
        assertEquals(375, videoProgress(duration * 3 / 8, duration))
        assertEquals(duration * 3 / 8, videoPosition(375, duration))
        assertEquals(duration, videoPosition(2000, duration))
        assertEquals(0L, videoPosition(-1, duration))
    }

    @Test
    fun seekingUsesPhysicalLeftAndRightAndLeavesTheCenterForControls() {
        assertEquals(-10_000L, videoJump(.2f))
        assertEquals(10_000L, videoJump(.8f))
        assertEquals(0L, videoJump(.5f))
        assertEquals(0L, videoJump(Float.NaN))
    }
}
