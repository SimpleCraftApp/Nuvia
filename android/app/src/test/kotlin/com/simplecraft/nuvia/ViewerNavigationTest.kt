package com.simplecraft.nuvia

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ViewerNavigationTest {
    private val photo = ViewerMedia("photo", OrderKey("a.jpg", 8, false))
    private val video = ViewerMedia("video", OrderKey("b.mp4", 2, true))
    private val last = ViewerMedia("last", OrderKey("c.jpg", 6, false))

    @Test
    fun followsRepositoryOrderAcrossMixedKindsAndStopsAtBoundaries() {
        val viewer = ViewerNavigation(photo)
        viewer.replaceNeighbors(photo, emptyList(), listOf(video, last))
        assertFalse(viewer.move(PageDirection.PREVIOUS))
        assertTrue(viewer.move(PageDirection.NEXT))
        assertEquals(video, viewer.current)
        assertTrue(viewer.move(PageDirection.NEXT))
        assertEquals(last, viewer.current)
        assertFalse(viewer.move(PageDirection.NEXT))
        assertTrue(viewer.move(PageDirection.PREVIOUS))
        assertEquals(video, viewer.current)
    }

    @Test
    fun staleResultsCannotReplaceNeighborsAndUnavailablePivotCanMove() {
        val viewer = ViewerNavigation(video)
        viewer.replaceNeighbors(video, listOf(photo), listOf(last))
        assertTrue(viewer.move(PageDirection.NEXT))
        viewer.replaceNeighbors(video, listOf(photo), listOf(video))
        assertNull(viewer.neighbor(PageDirection.NEXT))
        viewer.replaceNeighbors(last, listOf(photo), emptyList())
        assertEquals(photo, viewer.neighbor(PageDirection.PREVIOUS))
        viewer.clearNeighbors()
        assertEquals(last, viewer.current)
        assertFalse(viewer.move(PageDirection.PREVIOUS))
    }

    @Test
    fun pinchAndPanTakePriorityAndPagingAtZoomNeedsADeliberateEdgeSwipe() {
        val normal = ViewerSwipe(false, true, true)
        assertEquals(PageDirection.NEXT, normal.direction(-100f, 10f, 12f, false))
        assertEquals(PageDirection.PREVIOUS, normal.direction(100f, 10f, 12f, false))
        assertNull(normal.direction(-100f, 10f, 12f, true))
        assertNull(normal.direction(-50f, 60f, 12f, false))
        assertNull(ViewerSwipe(true, false, false).direction(-200f, 0f, 12f, false))

        val edge = ViewerSwipe(true, false, true)
        assertEquals(PageDirection.NEXT, edge.direction(-100f, 0f, 12f, false))
        assertNull(edge.direction(100f, 0f, 12f, false))
        assertTrue(normal.commits(PageDirection.NEXT, -70f, 400, 1f))
        assertFalse(edge.commits(PageDirection.NEXT, -70f, 400, 1f))
        assertTrue(edge.commits(PageDirection.NEXT, -110f, 400, 1f))
    }

    @Test
    fun backgroundAndPageChangesInvalidateOutstandingMediaWork() {
        val work = ViewerWork()
        work.start()
        val first = work.newPage()
        assertTrue(work.accepts(first))
        val second = work.newPage()
        assertFalse(work.accepts(first))
        assertTrue(work.accepts(second))
        work.stop()
        assertFalse(work.accepts(second))
        work.start()
        assertFalse(work.accepts(second))
        assertTrue(work.accepts(work.newPage()))
    }
}
