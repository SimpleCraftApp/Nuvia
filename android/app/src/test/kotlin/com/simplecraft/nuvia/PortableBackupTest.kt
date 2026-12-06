package com.simplecraft.nuvia

import java.io.*
import java.nio.ByteBuffer
import java.security.MessageDigest
import java.util.UUID
import org.junit.Assert.*
import org.junit.Test

class PortableBackupTest {
    private val pass = "synthetic café phrase only".toCharArray()
    private fun album(parent: UUID? = null) = PrivateItem(UUID.randomUUID(), parent, "Folder", "album", 1, 2, 0, state = "ready")
    private fun row() = PrivateItem(UUID.randomUUID(), null, "../display only.jpg", "image/jpeg", 10, 11, 3, state = "ready")
    private fun manifest(vararg rows: PrivateItem) = PortableBackup.Manifest(UUID.randomUUID(), 100, rows.toList())
    private fun archive(m: PortableBackup.Manifest, block: (PrivateItem, DataOutputStream) -> Unit): ByteArray {
        val output = ByteArrayOutputStream()
        PortableBackup.write(output, pass, m, payload = block)
        return output.toByteArray()
    }
    private fun read(bytes: ByteArray, secret: CharArray = pass) = PortableBackup.read(bytes.inputStream(), secret, {})
    private fun writeItem(out: DataOutputStream) {
        val body = byteArrayOf(11, 22, 33)
        out.writeInt(1); out.writeByte(1)
        out.write(MessageDigest.getInstance("SHA-256").digest(body)); out.write(body)
    }

    @Test fun mixedAndEmptyArchivesAuthenticateToFinalEof() {
        val first = album()
        val nested = album(first.id)
        val photo = row().copy(parent = nested.id, favorite = true)
        val video = row().copy(mime = "video/mp4")
        val m = manifest(photo, nested.copy(cover = photo.id), video, first)
        val bytes = archive(m) { _, out -> writeItem(out) }
        val decoded = read(bytes)
        assertEquals(m, decoded)
        assertEquals(1, decoded.duplicateMedia)
        assertFalse(String(bytes, Charsets.ISO_8859_1).contains(photo.name))
        val empty = manifest()
        assertEquals(empty, read(archive(empty) { _, _ -> fail() }))
    }

    @Test fun incorrectPassphraseModifiedHeaderTagAndTruncationAreRejected() {
        val bytes = archive(manifest(row())) { _, out -> writeItem(out) }
        for (offset in listOf(0, 7, 11, 23, 38, 87, bytes.lastIndex)) {
            val bad = bytes.clone()
            bad[offset] = (bad[offset].toInt() xor 1).toByte()
            assertThrows(Exception::class.java) { read(bad) }
        }
        assertThrows(Exception::class.java) { read(bytes.copyOf(bytes.size - 1)) }
        assertThrows(Exception::class.java) { read(bytes, "different phrase".toCharArray()) }
        val excessive = bytes.clone()
        ByteBuffer.wrap(excessive).putInt(8, Int.MAX_VALUE)
        assertThrows(IllegalArgumentException::class.java) { read(excessive) }
        val malformed = archive(manifest(row())) { _, out -> out.writeInt(Int.MAX_VALUE) }
        assertThrows(IllegalArgumentException::class.java) { read(malformed) }
        val wrongDigest = archive(manifest(row())) { _, out ->
            out.writeInt(0); out.write(ByteArray(32)); out.write(byteArrayOf(1,2,3))
        }
        assertThrows(IllegalArgumentException::class.java) { read(wrongDigest) }
    }

    @Test fun recoveryKeyFormatAuthenticatesItsHeaderAndPayloadAndRejectsWrongKeys() {
        val key = BackupRecoveryKey.generate()
        val wrong = BackupRecoveryKey.generate()
        val transcribed = key.clone().also { it[it.lastIndex] = if (it.last() == 'A') 'B' else 'A' }
        val m = manifest(row())
        try {
            assertNull(BackupRecoveryKey.decode(transcribed))
            val before = requireNotNull(BackupRecoveryKey.fingerprint(key))
            val pasted = String(key).lowercase(java.util.Locale.ROOT).replace('-', ' ').toCharArray()
            val resumed = requireNotNull(BackupRecoveryKey.fingerprint(pasted))
            try { assertArrayEquals(before, resumed) } finally { before.fill(0); resumed.fill(0); pasted.fill('\u0000') }
            val output = ByteArrayOutputStream()
            PortableBackup.write(output, key, m, unlock = BackupUnlock.RECOVERY_KEY) { _, out -> writeItem(out) }
            val sealed = output.toByteArray()
            assertEquals(BackupUnlock.RECOVERY_KEY, PortableBackup.inspect(sealed.inputStream()))
            assertEquals(BackupUnlock.PASSPHRASE, PortableBackup.inspect(archive(manifest()) { _, _ -> }.inputStream()))
            assertEquals(m, read(sealed, key))
            assertEquals(2, read(sealed, key).version)
            assertThrows(Exception::class.java) { read(sealed, wrong) }
            assertThrows(Exception::class.java) { read(sealed, pass) }
            for (offset in listOf(4, 8, 16, 29, 43, sealed.lastIndex)) {
                val modified = sealed.clone().also { it[offset] = (it[offset].toInt() xor 1).toByte() }
                assertThrows(Exception::class.java) { read(modified, key) }
            }
        } finally {
            key.fill('\u0000')
            wrong.fill('\u0000')
            transcribed.fill('\u0000')
        }
    }

    @Test fun generatedAlbumTreesRejectCyclesAndDuplicateIdentifiersRegardlessOfRowOrder() {
        val random = java.util.Random(5829)
        repeat(64) {
            val tree = mutableListOf(album())
            repeat(2 + random.nextInt(30)) { tree.add(album(tree[random.nextInt(tree.size)].id)) }
            val valid = tree.shuffled(random)
            PortableBackup.validate(manifest(*valid.toTypedArray()))
            val bad = tree.toMutableList().apply { this[0] = first().copy(parent = last().id) }
            assertThrows(IllegalArgumentException::class.java) {
                PortableBackup.validate(manifest(*bad.shuffled(random).toTypedArray()))
            }
            assertThrows(IllegalArgumentException::class.java) {
                PortableBackup.validate(manifest(*(valid + valid.first()).toTypedArray()))
            }
        }
    }

    @Test fun malformedRelationshipsAndExcessiveManifestsAreRejected() {
        val a = album()
        val b = album(a.id)
        val media = row()
        for (m in listOf(manifest(a, a), manifest(a.copy(parent = b.id), b),
            manifest(a.copy(parent = media.id), media), manifest(a.copy(cover = media.id), media),
            manifest(media.copy(parent = UUID.randomUUID())),
            manifest(*Array(PortableBackup.LIMIT + 1) { a }))) {
            assertThrows(IllegalArgumentException::class.java) { PortableBackup.validate(m) }
        }
        assertThrows(IllegalArgumentException::class.java) { media.copy(bytes = Long.MAX_VALUE) }
    }
}
