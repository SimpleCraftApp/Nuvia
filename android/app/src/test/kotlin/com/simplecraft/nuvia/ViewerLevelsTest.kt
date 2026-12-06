package com.simplecraft.nuvia

import android.content.res.Configuration
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ViewerLevelsTest {
    @Test fun orientationActionAlwaysTargetsTheOtherActualOrientation() {
        assertEquals(ViewerScreen.LANDSCAPE, ViewerScreen.opposite(Configuration.ORIENTATION_PORTRAIT))
        assertEquals(ViewerScreen.PORTRAIT, ViewerScreen.opposite(Configuration.ORIENTATION_LANDSCAPE))
        assertEquals(R.string.screen_switch_portrait, ViewerScreen.PORTRAIT.actionLabel)
        assertEquals(R.string.screen_switch_landscape, ViewerScreen.LANDSCAPE.actionLabel)
    }

    @Test fun verticalGesturesLeaveSystemEdgesAndCenterDismissalFree() {
        assertEquals(VideoLevel.BRIGHTNESS, side(200f, 3f, -30f))
        assertEquals(VideoLevel.VOLUME, side(800f, 3f, 30f))
        assertNull(side(500f, 0f, 30f))
        assertNull(side(16f, 0f, 30f))
        assertNull(side(984f, 0f, -30f))
    }

    @Test fun tapsDiagonalAndHorizontalMotionDoNotAdjustLevels() {
        assertNull(side(200f, 2f, 8f))
        assertNull(side(200f, 40f, 42f))
        assertNull(side(800f, 110f, 20f))
        assertEquals(VideoLevel.VOLUME, videoLevelForDrag(1_200f, 1_600, 15f, 80f, 12f, 24f))
    }

    @Test fun dragUsesRelativeDistanceAndClampsBothLimits() {
        assertEquals(.75f, levelAfterDrag(.5f, 130f, 800), .0001f)
        assertEquals(.25f, levelAfterDrag(.5f, -65f, 400), .0001f)
        assertEquals(1f, levelAfterDrag(.8f, 800f, 800), .0001f)
        assertEquals(0f, levelAfterDrag(.2f, -800f, 800), .0001f)
        assertEquals(.5f, levelAfterDrag(.5f, 100f, 0), .0001f)
    }

    private fun side(x: Float, dx: Float, dy: Float) = videoLevelForDrag(x, 1000, dx, dy, 12f, 24f)
}
