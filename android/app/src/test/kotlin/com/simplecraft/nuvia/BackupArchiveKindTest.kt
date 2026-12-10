package com.simplecraft.nuvia

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

class BackupArchiveKindTest {
    @Test fun validatesArchiveIdentityBeforeReadingTheRestOfTheHeader() {
        for (magic in listOf("NVB1", "NVB2")) {
            val wrong = assertThrows(WrongBackupType::class.java) {
                BackupArchiveKind.GALLERY.inspect(magic.byteInputStream())
            }
            assertEquals(BackupArchiveKind.VAULT, wrong.actual)
        }
        val wrong = assertThrows(WrongBackupType::class.java) {
            BackupArchiveKind.VAULT.inspect("NPB1".byteInputStream())
        }
        assertEquals(BackupArchiveKind.GALLERY, wrong.actual)
        assertNull(BackupArchiveKind.fromMagic("NVB3"))
        assertThrows(java.io.EOFException::class.java) {
            BackupArchiveKind.GALLERY.inspect("NPB1".byteInputStream())
        }
    }
}
