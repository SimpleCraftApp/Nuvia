package com.simplecraft.nuvia

import org.junit.Assert.*
import org.junit.Test

class PrivateGridInteractionTest {
    @Test fun pinchStepsRespectPublicThresholdsAndScreenLimits() {
        val gesture = PrivateGridPinch(100f, 3)
        assertEquals(3, gesture.update(115f, 4))
        assertEquals(2, gesture.update(126f, 4))
        assertEquals(2, gesture.update(160f, 4))
        assertEquals(3, gesture.update(125f, 4))
        assertEquals(4, gesture.update(95f, 4))
        assertEquals(4, gesture.update(70f, 4))
        assertEquals(2, effectivePrivateColumns(160, 5))
        assertEquals(4, effectivePrivateColumns(330, 5))
        assertEquals(6, effectivePrivateColumns(600, 5))
    }

    @Test fun dockKeepsHysteresisAcrossSmallMovementAndRestoresAtTop() {
        val travel = GalleryDockTravel()
        assertFalse(travel.scroll(30f, false, true))
        assertTrue(travel.scroll(11f, false, true))
        assertTrue(travel.scroll(-10f, false, true))
        assertTrue(travel.scroll(1f, false, true))
        assertTrue(travel.scroll(-10f, false, true))
        assertFalse(travel.scroll(-10f, false, true))
        assertTrue(travel.scroll(50f, false, true))
        assertFalse(travel.scroll(-1f, true, true))
        assertFalse(travel.scroll(100f, false, false))
    }
}
