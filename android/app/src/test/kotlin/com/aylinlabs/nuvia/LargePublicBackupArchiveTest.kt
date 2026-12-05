package com.aylinlabs.nuvia

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.security.MessageDigest
import java.util.UUID

class LargePublicBackupArchiveTest {
    @get:Rule val scratch = TemporaryFolder()

    @Test fun streamsTheKnownLargeFileLengthWithFixedBuffers() {
        val length = 1_219_545_556L
        val manifest = PublicBackupArchive.Manifest(UUID.randomUUID(), 1, PublicBackupArchive.MEDIA,
            listOf("Pictures/Test/"), listOf(PublicBackupArchive.Item(
                "size-fixture.webp", "Pictures/Test/", "image/webp", 1, length, true, false,
            )), emptyMap())
        val key = BackupRecoveryKey.generate()
        val file = scratch.newFile("large.npb")
        val block = ByteArray(PublicBackupArchive.BUFFER) { ((it * 131) xor (it / 29)).toByte() }
        val hash = MessageDigest.getInstance("SHA-256")
        file.outputStream().use { destination ->
            PublicBackupArchive.write(destination, key, BackupUnlock.RECOVERY_KEY, manifest, {}) { _, _, out ->
                var left = length
                while (left > 0) {
                    val n = minOf(left, block.size.toLong()).toInt()
                    out.write(block, 0, n)
                    hash.update(block, 0, n)
                    left -= n
                }
                hash.digest()
            }
        }
        assertTrue(file.length() in (length + 1)..(length + 1_000_000))
        val restored = MessageDigest.getInstance("SHA-256")
        var processed = 0L
        file.inputStream().use { input ->
            assertEquals(manifest, PublicBackupArchive.read(input, key, {},
                payload = { _, _, data ->
                    val buffer = ByteArray(PublicBackupArchive.BUFFER)
                    while (true) {
                        val count = data.read(buffer)
                        if (count < 0) break
                        restored.update(buffer, 0, count)
                        processed += count
                    }
                },
                digestRead = { _, _, expected -> assertArrayEquals(expected, restored.digest()) }))
        }
        assertEquals(length, processed)
    }
}
