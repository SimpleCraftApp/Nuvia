package com.aylinlabs.nuvia

import java.io.ByteArrayInputStream
import java.util.concurrent.CancellationException
import org.junit.Assert.*
import org.junit.Test

class ExactBytesTest {
    private val fixture = ByteArray(150_001) { (it % 127).toByte() }
    private fun shortReads(bytes: ByteArray) = object : ByteArrayInputStream(bytes) {
        override fun read(target: ByteArray, offset: Int, length: Int) =
            super.read(target, offset, minOf(length, 731))
    }

    @Test fun equalPrefixNeedsFullComparison() {
        val other = fixture.copyOf().also { it[it.lastIndex] = 0 }
        fun digest(bytes: ByteArray, length: Long) = ExactBytes.hash({ shortReads(bytes) }, length) {}
        assertEquals(digest(fixture, 8192), digest(other, 8192))
        assertNotEquals(digest(fixture, Long.MAX_VALUE), digest(other, Long.MAX_VALUE))
        assertFalse(ExactBytes.same(fixture.inputStream(), shortReads(other)) {})
        assertTrue(ExactBytes.same(fixture.inputStream(), shortReads(fixture)) {})
    }

    @Test(expected = CancellationException::class)
    fun cancellationInterruptsStreamingVerification() {
        var reads = 0
        ExactBytes.same(shortReads(fixture), fixture.inputStream()) {
            if (++reads == 4) throw CancellationException()
        }
    }
}
