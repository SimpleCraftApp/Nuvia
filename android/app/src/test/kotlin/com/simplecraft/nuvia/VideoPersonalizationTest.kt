package com.simplecraft.nuvia

import org.junit.Assert.*
import org.junit.Test

class VideoPersonalizationTest {
    @Test fun autoplaySurvivesReadyBeforeResumeAndConsumesOnlyOnce() {
        val playback = VideoAutoplay(true)
        assertFalse(playback.consume(ready = true, foreground = false))
        assertTrue(playback.consume(ready = true, foreground = true))
        assertFalse(playback.consume(ready = true, foreground = true))
    }

    @Test fun foregroundCanPrecedeReadyAndDisabledAutoplayStaysPaused() {
        val playback = VideoAutoplay(true)
        assertFalse(playback.consume(ready = false, foreground = true))
        assertTrue(playback.consume(ready = true, foreground = true))
        assertFalse(VideoAutoplay(false).consume(ready = true, foreground = true))
    }

    @Test fun manualInteractionAndReplacingPageCancelTheOldLaunchRequest() {
        val old = VideoAutoplay(true)
        old.cancel()
        assertFalse(old.consume(ready = true, foreground = true))
        val next = VideoAutoplay(true)
        assertFalse(next.consume(ready = true, foreground = false))
        assertTrue(next.consume(ready = true, foreground = true))
    }

    @Test fun viewingRotationCyclesRightAndSwapsOnlyPerpendicularAxes() {
        val original = VideoPlaybackState(position = 18_410L, speed = 1.25f, muted = true)
        var state = original
        for (angle in listOf(90, 180, 270, 0)) {
            state = state.copy(rotation = state.rotation.next())
            assertEquals(angle, state.rotation.degrees)
            assertEquals(angle == 90 || angle == 270, state.rotation.swapsAxes)
            assertEquals(original, state.copy(rotation = VideoRotation.ORIGINAL))
        }
    }

    @Test fun menuAlignsToEndAndStaysInBoundsAtEdges() {
        val right = viewerMenuPosition(260, 40, 308, 88, 236, 100, 10, 24, 310, 620, 6, false)
        assertEquals(ViewerMenuPosition(72, 94, false), right)
        val rtl = viewerMenuPosition(6, 40, 54, 88, 236, 100, 10, 24, 310, 620, 6, true)
        assertEquals(ViewerMenuPosition(10, 94, false), rtl)
        val nearBottom = viewerMenuPosition(260, 554, 308, 602, 236, 100, 10, 24, 310, 620, 6, false)
        assertEquals(ViewerMenuPosition(72, 448, true), nearBottom)
    }
}
