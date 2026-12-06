package com.simplecraft.nuvia

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.AtomicFile
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File
import java.io.FileNotFoundException
import java.io.IOException
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/** A versioned credential and policy record backed by a device-local, domain-specific AES key. */
internal class AndroidVaultRecords(
    context: Context,
    private val domain: SecurityDomain,
    private val directory: File = File(context.noBackupFilesDir, "nuvia-auth"),
    private val alias: String = domain.alias
) : VaultRecords {
    private val storageFootprint = File(context.noBackupFilesDir, VaultRoot.DIRECTORY)
    private val protectsMedia = domain == SecurityDomain.PRIVATE_VAULT && alias == domain.alias
    private val file = AtomicFile(File(directory, "${domain.id}.bin"))
    private val aad = "nuvia-auth:${domain.id}:$VERSION".toByteArray(Charsets.UTF_8)

    override fun read(): VaultRecord? {
        val envelope = try {
            file.openRead().use { stream ->
                DataInputStream(stream).use { input ->
                    check(input.readInt() == VERSION)
                    val nonce = ByteArray(NONCE_BYTES).also(input::readFully)
                    val length = input.readInt()
                    check(length in 16..MAX_CIPHERTEXT)
                    val data = ByteArray(length).also(input::readFully)
                    check(input.read() == -1)
                    nonce to data
                }
            }
        } catch (missing: FileNotFoundException) {
            // A missing record with an existing key is treated as damage, even after an interrupted first setup.
            if (file.baseFile.exists() || keyStore().containsAlias(alias) ||
                (protectsMedia && storageFootprint.exists())) throw missing
            return null
        }
        val cipher = Cipher.getInstance(TRANSFORMATION)
        val key = VaultTiming.measure(VaultStage.CREDENTIAL_KEYSTORE) {
            keyStore().getKey(alias, null) as? SecretKey ?: throw IOException("Credential key unavailable")
        }
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, envelope.first))
        cipher.updateAAD(aad)
        val clear = cipher.doFinal(envelope.second)
        return try {
            deserialize(clear, domain)
        } finally {
            clear.fill(0)
        }
    }

    override fun write(record: VaultRecord) {
        val store = keyStore()
        val key = if (store.containsAlias(alias)) {
            store.getKey(alias, null) as? SecretKey ?: throw IOException("Credential key unavailable")
        } else {
            check(!file.baseFile.exists())
            KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE).run {
                init(KeyGenParameterSpec.Builder(alias, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setKeySize(256)
                    .setRandomizedEncryptionRequired(true)
                    .build())
                generateKey()
            }
        }
        if (!directory.isDirectory && !directory.mkdirs()) throw IOException("Credential directory unavailable")
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, key)
        check(cipher.iv.size == NONCE_BYTES)
        cipher.updateAAD(aad)
        val plaintext = serialize(record, domain)
        val sealed = try {
            cipher.doFinal(plaintext)
        } finally {
            plaintext.fill(0)
        }
        val envelope = ByteArrayOutputStream().use { raw ->
            DataOutputStream(raw).use { output ->
                output.writeInt(VERSION)
                output.write(cipher.iv)
                output.writeInt(sealed.size)
                output.write(sealed)
            }
            raw.toByteArray()
        }
        val stream = file.startWrite()
        try {
            stream.write(envelope)
            stream.fd.sync()
            file.finishWrite(stream)
        } catch (failure: Exception) {
            file.failWrite(stream)
            throw failure
        }
        // AtomicFile can log a failed rename instead of throwing. Check the committed ciphertext.
        file.openRead().use { committed ->
            val buffer = ByteArray(envelope.size)
            DataInputStream(committed).readFully(buffer)
            check(buffer.contentEquals(envelope) && committed.read() == -1)
        }
    }

    private fun keyStore() = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }

    companion object {
        private const val VERSION = 1
        private const val MAX_CIPHERTEXT = 512
        private const val NONCE_BYTES = 12
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"

        private fun serialize(record: VaultRecord, domain: SecurityDomain): ByteArray = ByteArrayOutputStream().use { raw ->
            DataOutputStream(raw).use { out ->
                out.writeUTF(record.credential.method.name)
                out.write(record.credential.salt)
                out.write(record.credential.verifier)
                out.writeUTF(record.options.entrance.name)
                out.writeUTF(record.options.autoLock.name)
                out.writeBoolean(record.options.hideTrail)
                out.writeBoolean(record.options.protectScreens)
                out.writeInt(record.retries.failures)
                out.writeInt(record.retries.boot)
                out.writeLong(record.retries.until)
                if (domain == SecurityDomain.APP_LOCK) out.writeBoolean(record.enabled)
                val recovery = record.recovery
                if (recovery != null) out.writeByte(if (record.biometric == null) 2 else 3)
                record.biometric?.let { require(it.size == BiometricKeys.ENVELOPE); out.write(it) }
                recovery?.let { require(it.size == BiometricKeys.ENVELOPE); out.write(it) }
            }
            raw.toByteArray()
        }

        private fun deserialize(clear: ByteArray, domain: SecurityDomain): VaultRecord = DataInputStream(ByteArrayInputStream(clear)).use { input ->
            val method = VaultMethod.valueOf(input.readUTF())
            val salt = ByteArray(VaultDerivation.SALT_BYTES).also(input::readFully)
            val verifier = ByteArray(VaultDerivation.VERIFIER_BYTES).also(input::readFully)
            val entrance = VaultEntrance.valueOf(input.readUTF())
            val policy = VaultAutoLock.valueOf(input.readUTF())
            val options = VaultOptions(entrance, policy, input.readBoolean(), input.readBoolean())
            val retry = VaultRetries(input.readInt(), input.readInt(), input.readLong())
            check(retry.failures in 0..VaultRetries.MAX_FAILURES && retry.until >= 0)
            check(retry.until == 0L || retry.failures >= 3)
            val enabled = if (domain == SecurityDomain.APP_LOCK) input.readBoolean() else true
            fun envelope() = ByteArray(BiometricKeys.ENVELOPE).also(input::readFully)
            val (biometric, recovery) = when (input.available()) {
                0 -> null to null
                BiometricKeys.ENVELOPE -> envelope() to null
                1 + BiometricKeys.ENVELOPE -> {
                    check(input.readUnsignedByte() == 2)
                    null to envelope()
                }
                1 + 2 * BiometricKeys.ENVELOPE -> {
                    check(input.readUnsignedByte() == 3)
                    envelope() to envelope()
                }
                else -> error("Invalid biometric bindings")
            }
            check(input.read() == -1)
            VaultRecord(VaultCredential(method, salt, verifier), options, retry, enabled, biometric, recovery)
        }
    }
}
