package com.simplecraft.nuvia

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.InputStream

class LegacyIdentityBackupTest {
    private val payload = "synthetic-media-v55".toByteArray()

    private fun fixture(name: String): InputStream =
        requireNotNull(javaClass.getResourceAsStream("/identity-v55/$name")) { "Missing fixture $name" }

    private fun secret(mode: BackupUnlock): CharArray = when (mode) {
        BackupUnlock.PASSPHRASE -> "Nuvia fixture password 55".toCharArray()
        BackupUnlock.RECOVERY_KEY -> fixture("recovery.txt").bufferedReader().use {
            it.readText().trim().toCharArray()
        }
    }

    @Test fun legacyGalleryArchiveAuthenticatesBothUnlockModes() {
        assertEquals("com.simplecraft.nuvia", BuildConfig.APPLICATION_ID)
        for (mode in BackupUnlock.entries) {
            val name = "gallery-v${mode.version}.npb"
            val material = secret(mode)
            try {
                fixture(name).use { assertEquals(mode, PublicBackupArchive.inspect(it)) }
                val manifest = fixture(name).use {
                    PublicBackupArchive.read(it, material, check = {}, payload = { _, item, body ->
                        assertEquals("sample.jpg", item.name)
                        assertEquals("Pictures/Sample/", item.folder)
                        assertArrayEquals(payload, body.readBytes())
                    })
                }
                assertEquals(1, manifest.mediaCount)
                assertEquals(1, manifest.favoriteCount)
                assertEquals(listOf("Pictures/Sample/"), manifest.albums)
                assertEquals("dark", manifest.preferences["appearance"])
            } finally {
                material.fill('\u0000')
            }
        }
    }

    @Test fun legacyVaultArchivesAuthenticateAndPreserveAlbumMembership() {
        for (mode in BackupUnlock.entries) {
            val name = "vault-v${mode.version}.nvb"
            val material = secret(mode)
            try {
                fixture(name).use { assertEquals(mode, PortableBackup.inspect(it)) }
                val manifest = fixture(name).use {
                    PortableBackup.read(it, material, check = {}) { row, _, _, body ->
                        assertTrue(row.favorite)
                        assertArrayEquals(payload, body.readBytes())
                    }
                }
                assertEquals(mode.version, manifest.version)
                assertEquals(1, manifest.media)
                assertEquals(1, manifest.albums)
                val album = manifest.rows.single { it.album }
                assertEquals("Sample Vault album", album.name)
                assertEquals(album.id, manifest.rows.single { !it.album }.parent)
            } finally {
                material.fill('\u0000')
            }
        }
    }
}
