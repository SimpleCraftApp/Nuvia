package com.simplecraft.nuvia

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.security.MessageDigest
import java.util.UUID

class PublicBackupArchiveTest {
    private val bytes = ByteArray(204_800) { (it % 251).toByte() }
    private val manifest = PublicBackupArchive.Manifest(UUID.randomUUID(), 1234, 7,
        listOf("Pictures/Travel/", "Movies/Empty/"),
        listOf(
            PublicBackupArchive.Item("family.webp", "Pictures/Travel/", "image/webp", 123, bytes.size.toLong(), true, true),
            PublicBackupArchive.Item("movie.mp4", "Movies/Trips/", "video/mp4", 321, 1_219_545_556L, false, true),
        ),
        mapOf("appearance" to "dark"))

    @Test fun preservesBytesScopeAndContentIdentityInBothUnlockModes() {
        for (mode in BackupUnlock.entries) {
            val secret = secret(mode)
            val ciphertext = encode(secret, mode)
            assertEquals(mode, PublicBackupArchive.inspect(ciphertext.inputStream()))
            assertFalse(String(ciphertext, Charsets.ISO_8859_1).contains("family.webp"))
            assertFalse(String(ciphertext, Charsets.ISO_8859_1).contains("Pictures/Travel/"))
            var records = 0
            val checked = PublicBackupArchive.read(ciphertext.inputStream(), secret, {},
                payload = { index, _, input ->
                    if (index == 0) assertArrayEquals(bytes, input.readBytes()) else assertEquals(-1, input.read())
                }, digestRead = { index, _, digest ->
                    assertArrayEquals(hash(index), digest)
                    records++
                })
            assertEquals(2, records)
            assertEquals(manifest, checked)
            assertEquals(bytes.size.toLong(), checked.mediaBytes)
        }
    }

    @Test fun rejectsCorruptionWrongSecretsAndUnknownVersions() {
        val key = secret(BackupUnlock.RECOVERY_KEY)
        val raw = encode(key, BackupUnlock.RECOVERY_KEY)
        fun reject(archive: ByteArray, secret: CharArray = key) {
            assertThrows(Exception::class.java) {
                PublicBackupArchive.read(archive.inputStream(), secret, {})
            }
        }
        reject(raw.copyOf(raw.size - 1))
        reject(raw + 0.toByte())
        reject(raw.copyOf().apply { this[0] = 0 })
        reject(raw.copyOf().apply { this[3] = 50 })
        reject(raw.copyOf().apply { this[12] = (this[12].toInt() xor 2).toByte() })
        reject(raw.copyOf().apply { this[50_000] = (this[50_000].toInt() xor 2).toByte() })
        reject(raw, BackupRecoveryKey.generate())
    }

    @Test fun rejectsTraversalUnsafeMetadataAndInvalidPreferences() {
        for (folder in listOf("Pictures/../DCIM/", "/Pictures/", "Movies//New/", "Android/data/nope/", "../")) {
            assertFalse(folder, PublicBackupArchive.folderValid(folder))
        }
        assertTrue(PublicBackupArchive.folderValid("Android/media/com.example/Photos/"))
        for (name in listOf("..", "path/file", "path\\file", "profile\u0000.jpg", "x".repeat(256)))
            assertFalse(name, PublicBackupArchive.nameValid(name))
        assertThrows(IllegalArgumentException::class.java) {
            PublicBackupArchive.validate(manifest.copy(items = listOf(manifest.items[0].copy(size = Long.MAX_VALUE))))
        }
        assertThrows(IllegalArgumentException::class.java) {
            PublicBackupPreferences.validate(mapOf("vaultPin" to "1234"))
        }
        assertThrows(IllegalArgumentException::class.java) {
            PublicBackupPreferences.validate(mapOf("interfaceScale" to "161", "playerSpeed" to "20"))
        }
        assertEquals(mapOf("appearance" to "amoled", "playerSpeed" to 1.25f),
            PublicBackupPreferences.validate(mapOf("appearance" to "amoled", "playerSpeed" to "1.25")))
    }

    @Test fun cancellationStopsStreamingAndCollisionSuffixRespectsUtf8Limit() {
        val key = secret(BackupUnlock.RECOVERY_KEY)
        val raw = encode(key, BackupUnlock.RECOVERY_KEY)
        var calls = 0
        assertThrows(Stopped::class.java) {
            PublicBackupArchive.read(raw.inputStream(), key, { if (++calls == 9) throw Stopped() })
        }
        val conflict = PublicBackupMedia.suffixed("🌅".repeat(62) + ".jpg", 99)
        assertTrue(PublicBackupArchive.nameValid(conflict))
        assertTrue(conflict.endsWith(" (99).jpg"))
        assertFalse(conflict.contains('\ufffd'))
    }

    @Test fun emptyPreferenceSnapshotHasNoMediaPayload() {
        val key = secret(BackupUnlock.RECOVERY_KEY)
        val empty = manifest.copy(scope = PublicBackupArchive.PREFERENCES, albums = emptyList(), items = emptyList())
        val out = ByteArrayOutputStream()
        PublicBackupArchive.write(out, key, BackupUnlock.RECOVERY_KEY, empty, {}) { _, _, _ -> error("unexpected payload") }
        assertEquals(empty, PublicBackupArchive.read(out.toByteArray().inputStream(), key, {}))
    }

    private fun encode(pass: CharArray, mode: BackupUnlock): ByteArray {
        val output = ByteArrayOutputStream()
        PublicBackupArchive.write(output, pass, mode, manifest, {}) { index, item, out ->
            if (item.media) out.write(bytes)
            hash(index)
        }
        return output.toByteArray()
    }

    private fun hash(index: Int) = MessageDigest.getInstance("SHA-256").digest(if (index == 0) bytes else byteArrayOf(7))
    private fun secret(mode: BackupUnlock) = if (mode == BackupUnlock.RECOVERY_KEY) BackupRecoveryKey.generate()
        else "summer clouds below the mountain".toCharArray()
    private class Stopped : RuntimeException()
}
