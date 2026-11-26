package com.aylinlabs.nuvia

import com.google.crypto.tink.subtle.AesGcmHkdfStreaming
import java.io.DataInputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.nio.ByteBuffer
import java.security.MessageDigest
import java.util.UUID
import javax.crypto.Cipher
import javax.crypto.Mac
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/** Immutable v1 object. The encrypted descriptor supplies the authenticated size for seeking. */
internal object VaultContainer {
    const val BUFFER = 64 * 1024
    const val SEGMENT = 256 * 1024
    const val MAX_METADATA = 64 * 1024
    const val MAX_LENGTH = 1L shl 40
    private const val FIXED = 8 + 32
    private val magic = byteArrayOf(0x4e, 0x56, 0x4d, 1)

    class Descriptor(val length: Long, val digest: ByteArray, val metadata: ByteArray) : AutoCloseable {
        override fun close() { digest.fill(0); metadata.fill(0) }
    }

    private fun context(id: UUID, label: String) = "Nuvia/PrivateVault/v1/$label/$id".toByteArray(Charsets.US_ASCII)

    private fun key(root: ByteArray, id: UUID, label: String): ByteArray =
        Mac.getInstance("HmacSHA256").run {
            init(SecretKeySpec(root, "HmacSHA256"))
            doFinal(context(id, label))
        }

    fun stream(root: ByteArray, id: UUID): AesGcmHkdfStreaming {
        val material = key(root, id, "media")
        return try { AesGcmHkdfStreaming(material, "HmacSha256", 32, SEGMENT, 0) }
        finally { material.fill(0) }
    }

    fun aad(id: UUID, length: Long) = context(id, "media/A256GCM-HKDF/$SEGMENT/$length")

    fun writeDescriptor(file: File, root: ByteArray, id: UUID, descriptor: Descriptor) {
        require(descriptor.metadata.size <= MAX_METADATA && descriptor.digest.size == 32)
        val clear = ByteBuffer.allocate(FIXED + descriptor.metadata.size).putLong(descriptor.length)
            .put(descriptor.digest).put(descriptor.metadata).array()
        val material = key(root, id, "descriptor")
        try {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(material, "AES"))
            check(cipher.iv.size == 12)
            cipher.updateAAD(context(id, "descriptor/A256GCM") + magic)
            durableWrite(file, magic + cipher.iv + cipher.doFinal(clear))
        } finally { clear.fill(0); material.fill(0) }
    }

    fun descriptor(file: File, root: ByteArray, id: UUID): Descriptor {
        val count = file.length()
        if (count !in (32L + FIXED)..(32L + FIXED + MAX_METADATA)) throw VaultFailure(VaultFault.CORRUPT)
        val bytes = ByteArray(count.toInt())
        DataInputStream(file.inputStream()).use {
            it.readFully(bytes)
            if (it.read() != -1) throw VaultFailure(VaultFault.CORRUPT)
        }
        if (!bytes.copyOfRange(0, 3).contentEquals(magic.copyOf(3))) throw VaultFailure(VaultFault.CORRUPT)
        if (bytes[3] != magic[3]) throw VaultFailure(VaultFault.UNSUPPORTED)
        val material = key(root, id, "descriptor")
        val clear = try {
            Cipher.getInstance("AES/GCM/NoPadding").run {
                init(Cipher.DECRYPT_MODE, SecretKeySpec(material, "AES"), GCMParameterSpec(128, bytes, 4, 12))
                updateAAD(context(id, "descriptor/A256GCM") + magic)
                doFinal(bytes, 16, bytes.size - 16)
            }
        } finally { material.fill(0) }
        try {
            val length = ByteBuffer.wrap(clear).long
            if (length !in 0..MAX_LENGTH) throw VaultFailure(VaultFault.CORRUPT)
            return Descriptor(length, clear.copyOfRange(8, FIXED), clear.copyOfRange(FIXED, clear.size))
        } finally { clear.fill(0) }
    }

    /** Read the actual EOF, including for empty files. All copying and hashing is bounded. */
    private fun transfer(input: InputStream, length: Long, invalid: VaultFault, check: () -> Unit,
                         consume: (ByteArray, Int) -> Unit): ByteArray {
        val hash = MessageDigest.getInstance("SHA-256")
        val buffer = ByteArray(BUFFER)
        var remaining = length
        try {
            while (remaining > 0) {
                check()
                val count = input.read(buffer, 0, minOf(remaining, buffer.size.toLong()).toInt())
                if (count <= 0) throw VaultFailure(invalid)
                check()
                consume(buffer, count)
                hash.update(buffer, 0, count)
                remaining -= count
            }
            check()
            if (input.read() != -1) throw VaultFailure(invalid)
            return hash.digest()
        } finally { buffer.fill(0) }
    }

    fun write(file: File, input: InputStream, length: Long, cipher: AesGcmHkdfStreaming, aad: ByteArray,
              check: () -> Unit): ByteArray {
        FileOutputStream(file).use { raw ->
            // Tink closes its destination after emitting the mandatory final tag. Keep the fd for fsync.
            val destination = object : java.io.OutputStream() {
                override fun write(b: Int) = raw.write(b)
                override fun write(b: ByteArray, off: Int, len: Int) = raw.write(b, off, len)
            }
            val hash = cipher.newEncryptingStream(destination, aad).use { out ->
                transfer(input, length, VaultFault.SOURCE_CHANGED, check) { bytes, n -> out.write(bytes, 0, n) }
            }
            raw.fd.sync()
            return hash
        }
    }

    fun verify(file: File, cipher: AesGcmHkdfStreaming, aad: ByteArray, descriptor: Descriptor, check: () -> Unit) {
        sizeCheck(file, cipher, descriptor.length)
        FileInputStream(file).use { raw ->
            cipher.newDecryptingStream(raw, aad).use { input ->
                val actual = transfer(input, descriptor.length, VaultFault.CORRUPT, check) { _, _ -> }
                try {
                    if (!MessageDigest.isEqual(actual, descriptor.digest)) throw VaultFailure(VaultFault.CORRUPT)
                } finally { actual.fill(0) }
            }
        }
    }

    fun sizeCheck(file: File, cipher: AesGcmHkdfStreaming, length: Long) {
        if (!file.isFile || file.length() != cipher.expectedCiphertextSize(length)) throw VaultFailure(VaultFault.CORRUPT)
    }
}
