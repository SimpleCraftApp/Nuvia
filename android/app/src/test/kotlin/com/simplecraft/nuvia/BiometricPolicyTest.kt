package com.simplecraft.nuvia

import java.security.InvalidKeyException
import javax.crypto.Cipher
import org.junit.Assert.*
import org.junit.Test

class BiometricPolicyTest {
    // Simulates only the sensor/Keystore boundary. The real engine, retry state and epoch checks run.
    private class Keys(domain: SecurityDomain) : BiometricKeys(domain) {
        var unavailable = false
        var rejects = false
        override fun prepare(record: VaultRecord, enroll: Boolean, epoch: Long): BiometricChallenge {
            if (unavailable) throw InvalidKeyException()
            return BiometricChallenge(Cipher.getInstance("AES/GCM/NoPadding"), enroll, epoch)
        }
        override fun complete(record: VaultRecord, challenge: BiometricChallenge): VaultRecord {
            if (rejects) throw InvalidKeyException()
            return if (challenge.enroll) record.copy(biometric = ByteArray(BiometricKeys.ENVELOPE)) else record
        }
        override fun remove() {}
    }
    private class Domain(domain: SecurityDomain) {
        val keys = Keys(domain)
        val pin = "107456".toCharArray()
        val session = VaultSession(domain)
        var elapsed = 100L
        val records = object : VaultRecords {
            var current: VaultRecord? = null
            override fun read() = current
            override fun write(record: VaultRecord) { current = record }
        }
        val engine = VaultEngine(records, { VaultClock(1, elapsed) }, session, biometrics = keys)
        val token get() = session.token()
        init {
            session.resume(0, false)
            assertEquals(VaultOutcome.ACCEPTED, engine.setCredential(VaultMethod.PIN6, pin, token).outcome)
            session.grant(token)
        }
        fun enroll() {
            assertNull(engine.beginBiometric(true, token).challenge)
            assertEquals(VaultOutcome.ACCEPTED, engine.verify(pin, token).outcome)
            val c = engine.beginBiometric(true, token).challenge!!
            assertEquals(VaultOutcome.SAVED, engine.finishBiometric(c, c.cipher, token).outcome)
        }
    }

    @Test fun sealedProofRejectsAnotherCredentialDomainAndCorruptCiphertext() {
        // Standard JCE here exercises the production AAD and proof format. Hardware authorization is separate.
        val app = BiometricKeys(SecurityDomain.APP_LOCK)
        val vault = BiometricKeys(SecurityDomain.PRIVATE_VAULT)
        val key = javax.crypto.KeyGenerator.getInstance("AES").apply { init(256) }.generateKey()
        val record = VaultRecord(VaultDerivation().create(VaultMethod.PIN4, "9386".toCharArray()))
        val writer = Cipher.getInstance("AES/GCM/NoPadding").apply { init(Cipher.ENCRYPT_MODE, key) }
        val sealed = app.complete(record, BiometricChallenge(writer, true, 1))
        fun decrypt(keys: BiometricKeys, r: VaultRecord) {
            val iv = requireNotNull(r.biometric)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding").apply {
                init(Cipher.DECRYPT_MODE, key, javax.crypto.spec.GCMParameterSpec(128, iv, 0, 12))
            }
            keys.complete(r, BiometricChallenge(cipher, false, 1))
        }
        decrypt(app, sealed)
        assertThrows(Exception::class.java) { decrypt(vault, sealed) }
        assertThrows(Exception::class.java) { decrypt(app, sealed.copy(credential = record.credential.copy(salt = ByteArray(16)))) }
        val tampered = sealed.biometric!!.clone().also { it[it.lastIndex] = (it.last().toInt() xor 1).toByte() }
        assertThrows(Exception::class.java) { decrypt(app, sealed.copy(biometric = tampered)) }
    }

    @Test fun independentOneShotDomainAndLifecycleChallenges() {
        val app = Domain(SecurityDomain.APP_LOCK)
        val vault = Domain(SecurityDomain.PRIVATE_VAULT)
        app.enroll()
        assertFalse(vault.engine.status().profile.biometrics)
        vault.enroll()
        val c = app.engine.beginBiometric(false, app.token).challenge!!
        assertEquals(VaultOutcome.LOCKED, vault.engine.finishBiometric(c, c.cipher, vault.token).outcome)
        assertEquals(VaultOutcome.ACCEPTED, app.engine.finishBiometric(c, c.cipher, app.token).outcome)
        assertEquals(VaultOutcome.LOCKED, app.engine.finishBiometric(c, c.cipher, app.token).outcome)
        val stale = vault.engine.beginBiometric(false, vault.token).challenge!!
        vault.session.pause()
        vault.session.resume(200, false)
        assertEquals(VaultOutcome.LOCKED, vault.engine.finishBiometric(stale, stale.cipher, vault.token).outcome)
    }

    @Test fun backupAccessSurvivesTheFreshnessWindowAndUsesConfiguredBiometrics() {
        val d = Domain(SecurityDomain.PRIVATE_VAULT)
        d.enroll()
        d.session.lock()
        assertNull(d.engine.authorizeBackup(d.token).backupAccess)
        val biometric = d.engine.beginBiometric(false, d.token).challenge!!
        assertEquals(VaultOutcome.ACCEPTED, d.engine.finishBiometric(biometric, biometric.cipher, d.token).outcome)
        assertNull(d.engine.authorizeBackup(d.token).backupAccess)
        assertTrue(d.session.grant(d.token))
        val permit = d.engine.authorizeBackup(d.token).backupAccess!!
        d.elapsed += 120_001
        assertNotNull(d.engine.authorizeBackup(d.token).backupAccess)
        assertNotNull(d.engine.authorizeBackup(d.token).backupAccess)
        assertEquals(VaultOutcome.LOCKED, d.engine.disableBiometric(d.token).outcome)
        assertThrows(VaultFailure::class.java) { Domain(SecurityDomain.PRIVATE_VAULT).session.withStorageAccess(permit) {} }
        val stale = d.token
        d.session.pause()
        assertThrows(VaultFailure::class.java) { d.session.withStorageAccess(permit) {} }
        d.session.resume(d.elapsed, false)
        assertNull(d.engine.authorizeBackup(stale).backupAccess)
        assertNotNull(d.engine.authorizeBackup(d.token).backupAccess)
        val app = Domain(SecurityDomain.APP_LOCK)
        assertNull(app.engine.authorizeBackup(app.token).backupAccess)
    }

    @Test fun backupAuthorizationFollowsTheRealAutoLockAndScreenLockBoundaries() {
        val d = Domain(SecurityDomain.PRIVATE_VAULT)
        val delayed = VaultAutoLock.entries.first { it.millis > 0 }
        d.session.background(500, delayed)
        d.session.resume(500 + delayed.millis - 1, false)
        assertNotNull(d.engine.authorizeBackup(d.token).backupAccess)
        d.session.background(1_000, delayed)
        d.session.resume(1_000 + delayed.millis, false)
        assertNull(d.engine.authorizeBackup(d.token).backupAccess)
        assertTrue(d.session.grant(d.token))
        d.session.background(2_000, VaultAutoLock.IMMEDIATE)
        d.session.resume(2_000, false)
        assertNull(d.engine.authorizeBackup(d.token).backupAccess)
        assertTrue(d.session.grant(d.token))
        d.session.resume(2_100, true)
        assertNull(d.engine.authorizeBackup(d.token).backupAccess)
    }

    @Test fun cancellationInvalidationLockoutsAndFallbackKeepCredentialsUsable() {
        val d = Domain(SecurityDomain.PRIVATE_VAULT)
        d.enroll()
        val cancelled = d.engine.beginBiometric(false, d.token).challenge!!
        assertEquals(VaultOutcome.LOCKED, d.engine.finishBiometric(cancelled, null, d.token).outcome)
        d.keys.unavailable = true
        assertNull(d.engine.beginBiometric(false, d.token).challenge)
        d.keys.unavailable = false
        d.keys.rejects = true
        val bad = d.engine.beginBiometric(false, d.token).challenge!!
        assertEquals(VaultOutcome.LOCKED, d.engine.finishBiometric(bad, bad.cipher, d.token).outcome)
        repeat(3) { d.engine.verify("000000".toCharArray(), d.token) }
        assertNull(d.engine.beginBiometric(false, d.token).challenge)
        assertEquals(VaultOutcome.WAIT, d.engine.verify(d.pin, d.token).outcome)
        d.elapsed += 5001
        assertEquals(VaultOutcome.ACCEPTED, d.engine.verify(d.pin, d.token).outcome)
        d.elapsed += 120001
        assertEquals(VaultOutcome.LOCKED, d.engine.disableBiometric(d.token).outcome)
        d.engine.verify(d.pin, d.token)
        assertEquals(VaultOutcome.SAVED, d.engine.disableBiometric(d.token).outcome)
        assertFalse(d.engine.status().profile.biometrics)
    }
}
