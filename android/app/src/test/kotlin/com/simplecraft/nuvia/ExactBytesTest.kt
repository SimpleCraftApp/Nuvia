package com.simplecraft.nuvia

import java.io.ByteArrayInputStream
import java.util.concurrent.CancellationException
import org.junit.Assert.*
import org.junit.Test

class ExactBytesTest {
    @Test fun mixedFixtureStreamingBenchmark() {
        val photo = ByteArray(24 * 1024) { (it % 37).toByte() }
        val video = ByteArray(384 * 1024) { (it % 71).toByte() }
        val standIn = listOf(photo, video)
        val full = standIn.map { bytes -> ExactBytes.hash(bytes::inputStream, Long.MAX_VALUE) {} }
        val started = System.nanoTime()
        repeat(600) { index ->
            val bytes = standIn[index % 2]
            val open = { bytes.inputStream() }
            assertEquals(64, ExactBytes.hash(open, 8192) {}.length)
            assertEquals(full[index % 2], ExactBytes.hash(open, Long.MAX_VALUE) {})
            assertTrue(ExactBytes.same(open(), open()) {})
        }
        println("duplicateStreamItems=600 mediaBytes=${300L * (photo.size + video.size)} elapsedNs=${System.nanoTime() - started}")
    }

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
