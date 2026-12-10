package com.simplecraft.nuvia

import java.io.InputStream
import java.io.PushbackInputStream

internal enum class BackupArchiveKind {
    GALLERY, VAULT;

    private fun validateType(input: InputStream): InputStream {
        val stream = PushbackInputStream(input, 4)
        val magic = ByteArray(4)
        java.io.DataInputStream(stream).readFully(magic)
        val actual = fromMagic(String(magic, Charsets.US_ASCII))
        if (actual != null && actual != this) throw WrongBackupType(actual)
        stream.unread(magic)
        return stream
    }

    fun inspect(input: InputStream): BackupUnlock = when (this) {
        GALLERY -> PublicBackupArchive.inspect(validateType(input))
        VAULT -> PortableBackup.inspect(validateType(input))
    }

    companion object {
        fun fromMagic(magic: String): BackupArchiveKind? = when (magic) {
            "NPB1" -> GALLERY
            "NVB1", "NVB2" -> VAULT
            else -> null
        }
    }
}

internal class WrongBackupType(val actual: BackupArchiveKind) : java.io.IOException()

internal val BackupArchiveKind.wrongTitle get() =
    if (this == BackupArchiveKind.VAULT) R.string.backup_wrong_vault else R.string.backup_wrong_gallery

internal val BackupArchiveKind.wrongBody get() =
    if (this == BackupArchiveKind.VAULT) R.string.backup_use_vault else R.string.backup_use_gallery
