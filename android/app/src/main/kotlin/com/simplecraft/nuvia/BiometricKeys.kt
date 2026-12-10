package com.simplecraft.nuvia

import android.os.Build
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.security.KeyStore
import java.security.MessageDigest
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

internal class BiometricChallenge(val cipher: Cipher, val enroll: Boolean, val epoch: Long)

internal open class BiometricKeys(private val domain: SecurityDomain, private val recovery: Boolean = false) {
    private val alias = domain.alias + if (recovery) ".biometric-recovery" else ".biometric"
    private fun store() = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }

    private fun binding(record: VaultRecord) = if (recovery) record.recovery else record.biometric

    @Suppress("DEPRECATION")
    private fun newKey(): SecretKey {
        val policy = KeyGenParameterSpec.Builder(alias, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
            .setKeySize(256).setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setUserAuthenticationRequired(true).setInvalidatedByBiometricEnrollment(true)
        if (Build.VERSION.SDK_INT >= 30) policy.setUserAuthenticationParameters(0, KeyProperties.AUTH_BIOMETRIC_STRONG)
        else policy.setUserAuthenticationValidityDurationSeconds(-1)
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore").run {
            init(policy.build()); generateKey()
        }
    }

    open fun prepare(record: VaultRecord, enroll: Boolean, epoch: Long): BiometricChallenge {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        if (enroll) {
            check(binding(record) == null)
            cipher.init(Cipher.ENCRYPT_MODE, newKey())
        } else {
            val sealed = requireNotNull(binding(record))
            cipher.init(Cipher.DECRYPT_MODE, store().getKey(alias, null), GCMParameterSpec(128, sealed, 0, 12))
        }
        return BiometricChallenge(cipher, enroll, epoch)
    }

    open fun complete(record: VaultRecord, challenge: BiometricChallenge): VaultRecord {
        val cipher = challenge.cipher
        cipher.updateAAD(((if (recovery) "Nuvia/biometric-recovery/v1/" else "Nuvia/biometric/v1/") + domain.id).toByteArray() + record.credential.salt)
        // The encrypted record and this per-use key must both match the current local credential.
        return if (challenge.enroll) {
            check(binding(record) == null && cipher.iv.size == 12)
            val envelope = cipher.iv + cipher.doFinal(record.credential.verifier)
            if (recovery) record.copy(recovery = envelope) else record.copy(biometric = envelope)
        } else {
            val sealed = requireNotNull(binding(record))
            val clear = cipher.doFinal(sealed, 12, sealed.size - 12)
            try { check(MessageDigest.isEqual(clear, record.credential.verifier)) } finally { clear.fill(0) }
            record
        }
    }

    internal fun recoveryKeyInvalid(record: VaultRecord): Boolean = try {
        val sealed = requireNotNull(record.recovery)
        val key = store().getKey(alias, null)
        if (key == null) true else {
            Cipher.getInstance("AES/GCM/NoPadding").init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, sealed, 0, 12))
            false
        }
    } catch (_: android.security.keystore.KeyPermanentlyInvalidatedException) {
        true
    } catch (_: Exception) {
        // A temporarily unavailable Keystore is not evidence of permanent invalidation.
        false
    }

    open fun remove() { runCatching { store().deleteEntry(alias) } }

    companion object { const val ENVELOPE = 12 + VaultDerivation.VERIFIER_BYTES + 16 }
}
