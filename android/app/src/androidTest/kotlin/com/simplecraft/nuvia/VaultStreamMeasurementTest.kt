package com.simplecraft.nuvia

import android.os.SystemClock
import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.io.InputStream
import java.security.SecureRandom
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class VaultStreamMeasurementTest {
    /** Build a sparse test vector with a valid final segment beyond 4 GiB.
     * The omitted middle segments deliberately fail a full scrub. No multi-GiB allocation or write. */
    @Test fun authenticatedSeekPastFourGiB() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val file = File.createTempFile("synthetic-seek-", ".cipher", context.cacheDir)
        val seed = ByteArray(32).also(SecureRandom()::nextBytes)
        val cipher = com.google.crypto.tink.subtle.AesGcmHkdfStreaming(seed, "HmacSha256", 32, VaultContainer.SEGMENT, 0)
        val segment = 17_001
        val offset = segment.toLong() * (VaultContainer.SEGMENT - 16) - 40
        assertTrue(offset > (1L shl 32))
        val expected = "authenticated tail".toByteArray()
        val aad = VaultContainer.aad(UUID.randomUUID(), offset + expected.size)
        val salt = ByteArray(32).also(SecureRandom()::nextBytes)
        val prefix = ByteArray(7).also(SecureRandom()::nextBytes)
        val key = com.google.crypto.tink.subtle.Hkdf.computeHkdf("HmacSha256", seed, salt, aad, 32)
        try {
            val nonce = java.nio.ByteBuffer.allocate(12).put(prefix).putInt(segment).put(1.toByte()).array()
            val sealed = javax.crypto.Cipher.getInstance("AES/GCM/NoPadding").run {
                init(javax.crypto.Cipher.ENCRYPT_MODE, javax.crypto.spec.SecretKeySpec(key, "AES"),
                    javax.crypto.spec.GCMParameterSpec(128, nonce))
                doFinal(expected)
            }
            java.io.RandomAccessFile(file, "rw").use {
                it.write(byteArrayOf(40) + salt + prefix)
                it.seek(segment.toLong() * VaultContainer.SEGMENT)
                it.write(sealed)
            }
            val buffer = java.nio.ByteBuffer.allocate(expected.size)
            file.inputStream().use { raw ->
                cipher.newSeekableDecryptingChannel(raw.channel, aad).use { channel ->
                    channel.position(offset)
                    assertEquals(expected.size, channel.read(buffer))
                }
            }
            assertArrayEquals(expected, buffer.array())
        } finally { key.fill(0); seed.fill(0); file.delete() }
    }

    @Test fun measureBoundedStreamingOnGeneratedInput() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val file = File.createTempFile("synthetic-", ".cipher", context.cacheDir)
        val root = ByteArray(32).also(SecureRandom()::nextBytes)
        val id = UUID.randomUUID()
        val cipher = VaultContainer.stream(root, id)
        val length = 16L * 1024 * 1024
        val aad = VaultContainer.aad(id, length)
        val runtime = Runtime.getRuntime()
        fun heap() = runtime.totalMemory() - runtime.freeMemory()
        val startHeap = heap()
        var high = startHeap
        fun sample() { high = maxOf(high, heap()) }
        var left = length
        val source = object : InputStream() {
            override fun read(): Int = if (left == 0L) -1 else error("Unexpected single byte read")
            override fun read(b: ByteArray, off: Int, len: Int): Int {
                assertTrue(len <= VaultContainer.BUFFER)
                if (left == 0L) return -1
                val n = minOf(left, len.toLong()).toInt()
                b.fill(83, off, off + n)
                left -= n
                return n
            }
        }
        try {
            val start = SystemClock.elapsedRealtimeNanos()
            val hash = VaultContainer.write(file, source, length, cipher, aad, ::sample)
            val written = SystemClock.elapsedRealtimeNanos()
            VaultContainer.Descriptor(length, hash, byteArrayOf()).use {
                VaultContainer.verify(file, cipher, aad, it, ::sample)
            }
            val end = SystemClock.elapsedRealtimeNanos()
            assertEquals(0L, left)
            assertEquals(cipher.expectedCiphertextSize(length), file.length())
            Log.i("NuviaVaultPerf", "syntheticBytes=$length encryptedBytes=${file.length()} " +
                "encryptNs=${written - start} verifyNs=${end - written} sampledHeapGrowthBytes=${high - startHeap}")
        } finally { root.fill(0); file.delete() }
    }
}
