package com.simplecraft.nuvia

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import org.junit.Assert.*
import org.junit.Test

class PublicJpegTest {
    // Minimal structural fixture for testing marker handling. Device tests use a real JPEG.
    private val frame = byteArrayOf(255.toByte(), 192.toByte(), 0, 2)
    private val scan = byteArrayOf(255.toByte(), 218.toByte(), 0, 2, 16, 255.toByte(), 0, 23)
    private val start = byteArrayOf(255.toByte(), 216.toByte())
    private val end = byteArrayOf(255.toByte(), 217.toByte())
    private fun segment(mark: Int, s: String) = byteArrayOf(255.toByte(), mark.toByte(), 0, (s.length + 2).toByte()) + s.toByteArray()

    private fun sanitize(bytes: ByteArray, orientation: Int = 1): ByteArray {
        val out = ByteArrayOutputStream()
        PublicJpeg.copy(ByteArrayInputStream(bytes), out, orientation)
        return out.toByteArray()
    }

    @Test fun dropsGpsXmpCommentsAndTrailingMotionPhotoIncludingBetweenScans() {
        val source = start + segment(225, "EXIF GPS") + frame + scan +
            segment(225, "XMP location") + segment(254, "user comment") + scan + end + "motion trailer".toByteArray()
        assertArrayEquals(start + frame + scan + scan + end, sanitize(source))
        val rotated = sanitize(source, 6)
        assertEquals(rotated[3], 225.toByte())
        assertEquals(34, rotated[5].toInt())
    }

    @Test fun truncatedOrUnsupportedInputFailsClosed() {
        for (bytes in listOf(start + frame + scan, start + end, "GIF89a".toByteArray())) {
            assertThrows(IOException::class.java) { sanitize(bytes) }
        }
    }

    @Test fun canCancelWithoutProducingACompleteCopy() {
        assertThrows(IllegalStateException::class.java) {
            PublicJpeg.copy(ByteArrayInputStream(start + frame + scan + end), ByteArrayOutputStream(), 1) {
                throw IllegalStateException("cancelled")
            }
        }
    }
}
