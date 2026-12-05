package com.aylinlabs.nuvia

import org.junit.Assert.*
import org.junit.Test

class PublicPhotoOcrTest {
    @Test fun regionUsesOrientedRasterAndTracksFitZoomAndPan() {
        val region = requireNotNull(OcrRegion.fromPixels(20, 40, 80, 80, 200, 100))
        val fit = region.map(0f, 75f, 400f, 200f)
        assertEquals(40f, fit.left, .01f)
        assertEquals(155f, fit.top, .01f)
        val zoom = region.map(-200f, -45f, 800f, 400f)
        assertEquals(-120f, zoom.left, .01f)
        assertEquals(115f, zoom.top, .01f)
        assertTrue(zoom.contains(20f, 200f))
        assertFalse(zoom.contains(200f, 200f))
        assertNull(OcrRegion.fromPixels(-40, 10, -20, 40, 200, 100))
    }

    @Test fun copyUsesReadingOrderAndPreservesParagraphsAndUnicode() {
        val lines = listOf(OcrLine(0, "Café", null), OcrLine(0, "Second line", null),
            OcrLine(1, "São Paulo", null))
        assertEquals("Café\nSecond line\n\nSão Paulo", ocrText(lines))
        assertEquals("Café\n\nSão Paulo", ocrText(lines, setOf(2, 0)))
        assertEquals("", ocrText(lines, emptySet()))
    }

    @Test fun cancelledRevokedAndStaleJobsCannotPublish() {
        val requests = OcrRequest()
        val first = requests.next()
        assertTrue(requests.accepts(first, authorized = true, cancelled = false))
        assertFalse(requests.accepts(first, authorized = false, cancelled = false))
        assertFalse(requests.accepts(first, authorized = true, cancelled = true))
        val replacement = requests.next()
        assertFalse(requests.accepts(first, authorized = true, cancelled = false))
        requests.cancel()
        assertFalse(requests.accepts(replacement, authorized = true, cancelled = false))
    }
}
