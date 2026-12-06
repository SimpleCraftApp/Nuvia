package com.simplecraft.nuvia

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneOffset
import java.util.Locale

class MediaDetailsFormatTest {
    @Test
    fun vaultImportCaptureTimestampKeepsOffsetAndFraction() {
        val capture = MediaDetailsFormat.Companion::originalCaptureMillis
        assertEquals(java.time.Instant.parse("2024-02-29T07:04:56.120Z").toEpochMilli(),
            capture("2024:02:29 12:34:56", "+05:30", "12"))
        assertEquals(java.time.Instant.parse("2024-02-29T12:34:56.987Z").toEpochMilli(),
            capture("2024-02-29 12:34:56", null, "9876"))
        assertNull(capture("0000:00:00 00:00:00", null, null))
        assertNull(capture("2025:02:29 12:34:56", null, null))
    }

    private val values = MediaDetailsFormat(Locale.US, ZoneOffset.UTC)

    @Test
    fun sizeHandlesZeroBytesLargeValuesAndInvalidSizes() {
        assertEquals("0 B", values.size(0))
        assertEquals("1.5 KiB", values.size(1536))
        assertEquals("1 GiB", values.size(1073741824))
        assertNull(values.size(-1))
        assertNull(values.size(null))
    }

    @Test
    fun datesPreserveExifOffsetsAndRejectMalformedOrImpossibleDates() {
        assertTrue(values.capture("2024:02:29 12:34:56", "-03:30")!!.endsWith("UTC-03:30"))
        assertNull(values.capture("2025:02:29 12:34:56", null))
        assertNull(values.capture("0000:00:00 00:00:00", null))
        assertNull(values.timestamp(-1000))
        assertNull(values.timestamp(Long.MAX_VALUE))
        assertTrue(values.timestamp(1704067200000)!!.contains("2024"))
    }

    @Test
    fun validatesCoordinatesAndFormatsActualExposureAndBitrate() {
        assertEquals("0.000000, -0.500000", values.coordinates(0.0, -.5))
        assertNull(values.coordinates(200.0, 0.0))
        assertNull(values.coordinates(0.0, Double.NaN))
        assertEquals("1/125 s", values.exposure(.008))
        assertEquals("0.3 s", values.exposure(.3))
        assertEquals("2.5 Mb/s", values.bitrate(2500000))
        assertNull(values.bitrate(0))
    }
}
