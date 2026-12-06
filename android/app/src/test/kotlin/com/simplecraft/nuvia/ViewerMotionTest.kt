package com.simplecraft.nuvia

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ViewerMotionTest {
    @Test
    fun shortFlickOrDeliberateTravelDismissesButUpwardReversalDoesNot() {
        assertFalse(ViewerMotion.dismisses(10f, 2000f, 800, 1f))
        assertFalse(ViewerMotion.dismisses(110f, 180f, 800, 1f))
        assertTrue(ViewerMotion.dismisses(45f, 1200f, 800, 1f))
        assertTrue(ViewerMotion.dismisses(210f, 20f, 800, 1f))
        assertFalse(ViewerMotion.dismisses(210f, -1000f, 800, 1f))
    }

    @Test
    fun flingPagingRequiresForwardTravelAndDoesNotShortcutZoomBoundary() {
        assertTrue(ViewerMotion.pages(46f, 1020f, 400, 1f, false))
        assertFalse(ViewerMotion.pages(46f, -1020f, 400, 1f, false))
        assertFalse(ViewerMotion.pages(8f, 1800f, 400, 1f, false))
        assertFalse(ViewerMotion.pages(46f, 1020f, 400, 1f, true))
    }

    @Test
    fun cancelledSpringStartsAtReleaseAndEndsAtRest() {
        val start = 120f
        assertEquals(start, ViewerMotion.spring(start, 0f, -350f, 0f), .01f)
        assertTrue(ViewerMotion.spring(start, 0f, -350f, .3f) < start)
        assertTrue(ViewerMotion.spring(start, 0f, 350f, .3f) > ViewerMotion.spring(start, 0f, -350f, .3f))
        assertEquals(0f, ViewerMotion.spring(start, 0f, 350f, 1f), 0f)
        assertEquals(0f, ViewerMotion.spring(-start, 0f, -350f, 1f), 0f)
    }

    @Test
    fun doubleTapKeepsThePhotoPointThroughIntermediateFrames() {
        val image = PhotoTransform(PhotoSize(1920, 1080)).apply { resize(800, 600) }
        val focus = PhotoPoint(450.0, 315.0)
        val anchor = image.imageAt(focus)
        val initial = image.state
        image.doubleTap(focus)
        val target = image.state
        image.settle(initial, target, .5)
        assertEquals(anchor.x, image.imageAt(focus).x, .001)
        assertEquals(anchor.y, image.imageAt(focus).y, .001)
        image.settle(initial, target, 1.0)
        assertEquals(target.scale, image.state.scale, .001)
    }
}
