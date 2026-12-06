package com.simplecraft.nuvia

import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.ByteArrayInputStream
import java.io.File
import java.io.IOException
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.UUID

class VaultContainerTest {
    @get:Rule val folder = TemporaryFolder()
    private val id = UUID.randomUUID()
    private val root = ByteArray(32).also(SecureRandom()::nextBytes)
    private val cipher = VaultContainer.stream(root, id)
    private val segment = VaultContainer.SEGMENT

    private fun encrypt(file: File, bytes: ByteArray, identity: UUID = id) =
        VaultContainer.write(file, ByteArrayInputStream(bytes), bytes.size.toLong(),
            VaultContainer.stream(root, identity), VaultContainer.aad(identity, bytes.size.toLong())) {}

    @Test fun emptySmallBoundaryAndMultiSegmentRoundTrips() {
        for (size in listOf(0, 1, segment - 56, segment - 55, segment * 3 + 91)) {
            val bytes = ByteArray(size) { (it % 251).toByte() }
            val file = folder.newFile()
            val digest = encrypt(file, bytes)
            assertArrayEquals(MessageDigest.getInstance("SHA-256").digest(bytes), digest)
            val descriptor = VaultContainer.Descriptor(size.toLong(), digest, byteArrayOf())
            VaultContainer.verify(file, cipher, VaultContainer.aad(id, size.toLong()), descriptor) {}
            assertEquals(cipher.expectedCiphertextSize(size.toLong()), file.length())
        }
        for (length in listOf(Int.MAX_VALUE + 1L, (1L shl 32) + 17, VaultContainer.MAX_LENGTH)) {
            val segments = (length + 40 + segment - 17) / (segment - 16)
            assertEquals(length + 40 + segments * 16, cipher.expectedCiphertextSize(length))
        }
    }

    @Test fun identityOrderFinalityLengthAndKeysAreAuthenticated() {
        val plain = ByteArray(segment * 4 + 17) { (it * 13).toByte() }
        val file = folder.newFile()
        val descriptor = VaultContainer.Descriptor(plain.size.toLong(), encrypt(file, plain), byteArrayOf())
        val bytes = file.readBytes()
        val other = folder.newFile()
        encrypt(other, plain, UUID.randomUUID())
        val substitute = other.readBytes()
        val aad = VaultContainer.aad(id, descriptor.length)
        fun reject(changed: ByteArray) {
            file.writeBytes(changed)
            assertThrows(IOException::class.java) { VaultContainer.verify(file, cipher, aad, descriptor) {} }
        }
        reject(bytes.copyOf().apply { this[0] = 0 })
        for (index in listOf(2, 39, 90, segment - 1, bytes.lastIndex)) {
            reject(bytes.copyOf().apply { this[index] = (this[index].toInt() xor 1).toByte() })
        }
        reject(bytes.copyOf(bytes.size - 1))
        reject(bytes + 0.toByte())
        reject(bytes.copyOf().apply { bytes.copyInto(this, 2 * segment, segment, 2 * segment) })
        reject(bytes.copyOf().apply {
            bytes.copyInto(this, 2 * segment, segment, 2 * segment)
            bytes.copyInto(this, segment, 2 * segment, 3 * segment)
        })
        reject(bytes.copyOf().apply { substitute.copyInto(this, segment, segment, 2 * segment) })
        file.writeBytes(bytes)
        assertThrows(IOException::class.java) {
            VaultContainer.verify(file, VaultContainer.stream(ByteArray(32), id), aad, descriptor) {}
        }
        assertThrows(IOException::class.java) {
            VaultContainer.verify(file, cipher, VaultContainer.aad(UUID.randomUUID(), descriptor.length), descriptor) {}
        }
        encrypt(other, plain)
        assertFalse(bytes.copyOf(40).contentEquals(other.inputStream().use { it.readNBytes(40) }))
    }

    @Test fun sourceLengthMustMatchAndCancellationStopsReads() {
        val file = folder.newFile()
        for (declared in listOf(0L, 77L)) {
            val failure = assertThrows(VaultFailure::class.java) {
                VaultContainer.write(file, ByteArrayInputStream(ByteArray(12)), declared, cipher, byteArrayOf()) {}
            }
            assertEquals(VaultFault.SOURCE_CHANGED, failure.fault)
        }
        var checks = 0
        assertThrows(VaultFailure::class.java) {
            VaultContainer.write(file, ByteArrayInputStream(ByteArray(segment * 2)), segment * 2L, cipher, byteArrayOf()) {
                if (++checks == 3) throw VaultFailure(VaultFault.CANCELLED)
            }
        }
        assertEquals(3, checks)
    }
}
