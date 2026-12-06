package com.simplecraft.nuvia

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.system.Os
import android.system.OsConstants
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.security.GeneralSecurityException
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

internal enum class VaultFault {
    LOCKED, CANCELLED, BUSY, KEY_UNAVAILABLE, UNSUPPORTED, CORRUPT, SOURCE_CHANGED,
    INVALID_RANGE, MISSING, ALREADY_EXISTS, NO_SPACE, ACCESS_DENIED, IO, COMMIT_UNCERTAIN
}

internal class VaultFailure(
    val fault: VaultFault,
    cause: Throwable? = null,
    val storageLockBusy: Boolean = false,
) : IOException(fault.name, cause)

internal fun syncDirectory(dir: File) {
    val fd = Os.open(dir.path, OsConstants.O_NOFOLLOW or OsConstants.O_RDONLY or OsConstants.O_CLOEXEC, 0)
    try {
        if (!OsConstants.S_ISDIR(Os.fstat(fd).st_mode)) throw IOException("Expected vault directory")
        Os.fsync(fd)
    } finally { Os.close(fd) }
}

internal fun directory(dir: File): File {
    if (!dir.isDirectory) {
        try {
            Files.createDirectory(dir.toPath())
        } catch (exists: java.nio.file.FileAlreadyExistsException) {
            if (!dir.isDirectory) throw exists
        }
        syncDirectory(requireNotNull(dir.parentFile))
    }
    return dir
}

internal fun durableWrite(file: File, bytes: ByteArray) {
    FileOutputStream(file).use { out -> out.write(bytes); out.fd.sync() }
}

/** Called only by the serialized, authorized storage operation. The returned root belongs to that operation. */
internal class VaultRoot(private val home: File, private val alias: String) {
    fun load(create: Boolean): ByteArray {
        val keys = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        val record = File(home, "root.v1")
        val pending = File(home, "root.pending")
        val installed = keys.containsAlias(alias)
        try {
            if (record.exists()) {
                if (!installed) throw VaultFailure(VaultFault.KEY_UNAVAILABLE)
                return unwrap(record, key(keys))
            }
            // Never replace an existing hierarchy, even if both its record and alias disappeared.
            if (listOf("collection", "objects", "staging", VaultBackupFiles.JOURNAL).any {
                !Files.notExists(File(home, it).toPath(), java.nio.file.LinkOption.NOFOLLOW_LINKS)
            }) {
                throw VaultFailure(VaultFault.KEY_UNAVAILABLE)
            }
            if (pending.exists() && installed) {
                val clear = unwrap(pending, key(keys))
                try {
                    Files.move(pending.toPath(), record.toPath(), StandardCopyOption.ATOMIC_MOVE)
                    syncDirectory(home)
                    return clear
                } catch (failure: Throwable) {
                    clear.fill(0)
                    throw failure
                }
            }
            if (installed || pending.exists() || !create) throw VaultFailure(VaultFault.KEY_UNAVAILABLE)
            val wrap = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore").run {
                init(KeyGenParameterSpec.Builder(alias, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                    .setKeySize(256).setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setRandomizedEncryptionRequired(true).build())
                generateKey()
            }
            val clear = ByteArray(32).also(SecureRandom()::nextBytes)
            try {
                val cipher = Cipher.getInstance("AES/GCM/NoPadding")
                cipher.init(Cipher.ENCRYPT_MODE, wrap)
                check(cipher.iv.size == 12)
                cipher.updateAAD(AAD)
                durableWrite(pending, byteArrayOf(1) + cipher.iv + cipher.doFinal(clear))
                val verified = unwrap(pending, wrap)
                try {
                    if (!java.security.MessageDigest.isEqual(clear, verified)) throw VaultFailure(VaultFault.CORRUPT)
                } finally { verified.fill(0) }
                Files.move(pending.toPath(), record.toPath(), StandardCopyOption.ATOMIC_MOVE)
                syncDirectory(home)
                return clear
            } catch (failure: Throwable) {
                clear.fill(0)
                throw failure
            }
        } catch (failure: GeneralSecurityException) {
            throw VaultFailure(VaultFault.KEY_UNAVAILABLE, failure)
        }
    }

    private fun key(store: KeyStore) = store.getKey(alias, null) as? SecretKey
        ?: throw VaultFailure(VaultFault.KEY_UNAVAILABLE)

    private fun unwrap(file: File, key: SecretKey): ByteArray {
        if (file.length() != 61L) throw VaultFailure(VaultFault.CORRUPT)
        val bytes = ByteArray(61)
        java.io.DataInputStream(file.inputStream()).use {
            it.readFully(bytes)
            if (it.read() != -1) throw VaultFailure(VaultFault.CORRUPT)
        }
        if (bytes[0].toInt() != 1) throw VaultFailure(VaultFault.UNSUPPORTED)
        return Cipher.getInstance("AES/GCM/NoPadding").run {
            init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, bytes, 1, 12))
            updateAAD(AAD)
            doFinal(bytes, 13, 48)
        }
    }

    companion object {
        const val DIRECTORY = "nuvia-vault"
        // Keep the existing Keystore label separate from the application identity.
        const val ALIAS = "com.aylinlabs.nuvia.storage.vault.wrap.v1"
        private val AAD = "Nuvia/PrivateVault/root/A256GCM/v1".toByteArray(Charsets.US_ASCII)
    }
}
