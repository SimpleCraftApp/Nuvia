package com.simplecraft.nuvia

import java.io.IOException
import java.security.InvalidKeyException
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.spec.GCMParameterSpec
import org.junit.Assert.*
import org.junit.Test

class CredentialRecoveryTest {
    private class Keys(domain: SecurityDomain, private val recovery: Boolean) : BiometricKeys(domain, recovery) {
        private val key = KeyGenerator.getInstance("AES").apply { init(256) }.generateKey()
        var invalid = false
        var cancelled = false
        override fun prepare(record: VaultRecord, enroll: Boolean, epoch: Long): BiometricChallenge {
            if (invalid) throw InvalidKeyException()
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            if (enroll) cipher.init(Cipher.ENCRYPT_MODE, key)
            else cipher.init(Cipher.DECRYPT_MODE, key,
                GCMParameterSpec(128, requireNotNull(if (recovery) record.recovery else record.biometric), 0, 12))
            return BiometricChallenge(cipher, enroll, epoch)
        }
        override fun complete(record: VaultRecord, challenge: BiometricChallenge): VaultRecord {
            if (cancelled) throw InvalidKeyException()
            return super.complete(record, challenge)
        }
        override fun remove() {}
    }

    private class Fixture(domain: SecurityDomain) {
        val recovery = Keys(domain, true)
        val session = VaultSession(domain)
        var now = 100L
        val token get() = session.token()
        var rejectWrites = false
        var record: VaultRecord? = null
        val engine = VaultEngine(object : VaultRecords {
            override fun read() = record
            override fun write(record: VaultRecord) {
                if (rejectWrites) throw IOException("Interrupted atomic replacement")
                this@Fixture.record = record
            }
        }, { VaultClock(1, now) }, session, biometrics = Keys(domain, false), recoveryBiometrics = recovery)
        val pin get() = "801329".toCharArray()
        init {
            session.resume(0, false)
            assertEquals(VaultOutcome.ACCEPTED, engine.setCredential(VaultMethod.PIN6, pin, token).outcome)
            assertTrue(session.grant(token))
        }

        fun optIn(secret: CharArray = pin) {
            assertEquals(VaultOutcome.ACCEPTED, engine.verify(secret, token).outcome)
            assertTrue(session.grant(token))
            val challenge = requireNotNull(engine.beginRecovery(true, token).challenge)
            assertEquals(VaultOutcome.SAVED, engine.finishRecovery(challenge, challenge.cipher, token).outcome)
        }

        fun grant(): RecoveryGrant {
            session.lock()
            val challenge = requireNotNull(engine.beginRecovery(false, token).challenge)
            val reply = engine.finishRecovery(challenge, challenge.cipher, token)
            assertEquals(VaultOutcome.RECOVERY_READY, reply.outcome)
            assertFalse(session.isUnlocked())
            assertEquals(VaultOutcome.LOCKED, engine.finishRecovery(challenge, challenge.cipher, token).outcome)
            return requireNotNull(reply.recoveryGrant)
        }
    }

    @Test fun combinedEnrollmentCommitsBothBindingsOnlyAfterBothPrompts() {
        val fixture = Fixture(SecurityDomain.PRIVATE_VAULT)
        val engine = fixture.engine
        val token = fixture.token
        assertNull(engine.beginCombinedBiometrics(token).challenge)
        assertEquals(VaultOutcome.ACCEPTED, engine.verify(fixture.pin, token).outcome)
        val unlock = requireNotNull(engine.beginCombinedBiometrics(token).challenge)
        val recovery = requireNotNull(engine.finishCombinedBiometrics(unlock, unlock.cipher, token).challenge)
        assertFalse(engine.status().profile.biometrics)
        assertFalse(engine.status().profile.recovery)
        assertEquals(VaultOutcome.SAVED, engine.finishCombinedBiometrics(recovery, recovery.cipher, token).outcome)
        assertTrue(engine.status().profile.biometrics)
        assertTrue(engine.status().profile.recovery)
        assertEquals(VaultOutcome.LOCKED, engine.disableBiometric(token).outcome)
        engine.verify(fixture.pin, token)
        assertEquals(VaultOutcome.SAVED, engine.disableBiometric(token).outcome)
        assertFalse(engine.status().profile.biometrics)
        assertFalse(engine.status().profile.recovery)
        assertEquals(VaultOutcome.ACCEPTED, engine.verify(fixture.pin, token).outcome)
    }

    @Test fun legacyUnlockBindingSurvivesCancelledRecoveryEnrollment() {
        val fixture = Fixture(SecurityDomain.APP_LOCK)
        val engine = fixture.engine
        val token = fixture.token
        engine.verify(fixture.pin, token)
        val unlock = requireNotNull(engine.beginBiometric(true, token).challenge)
        engine.finishBiometric(unlock, unlock.cipher, token)
        val before = fixture.record?.biometric?.copyOf()
        engine.verify(fixture.pin, token)
        val recovery = requireNotNull(engine.beginCombinedBiometrics(token).challenge)
        assertEquals(VaultOutcome.LOCKED, engine.finishCombinedBiometrics(recovery, null, token).outcome)
        assertArrayEquals(before, fixture.record?.biometric)
        assertFalse(engine.status().profile.recovery)
        engine.verify(fixture.pin, token)
        val retry = requireNotNull(engine.beginCombinedBiometrics(token).challenge)
        assertEquals(VaultOutcome.SAVED, engine.finishCombinedBiometrics(retry, retry.cipher, token).outcome)
        assertArrayEquals(before, fixture.record?.biometric)
        assertNotNull(fixture.grant())
    }

    @Test fun existingBiometricUnlockRequiresSeparateOptInAndReplacementsAreOneUse() {
        val f = Fixture(SecurityDomain.PRIVATE_VAULT)
        f.engine.verify(f.pin, f.token)
        val unlock = requireNotNull(f.engine.beginBiometric(true, f.token).challenge)
        f.engine.finishBiometric(unlock, unlock.cipher, f.token)
        assertTrue(f.engine.status().profile.biometrics)
        assertNull(f.engine.beginRecovery(false, f.token).challenge)
        assertNull(f.engine.beginRecovery(true, f.token).challenge)

        f.optIn()
        val first = f.grant()
        val pattern = "01258".toCharArray()
        val other = Fixture(SecurityDomain.APP_LOCK)
        assertEquals(VaultOutcome.LOCKED, other.engine.recoverCredential(first, VaultMethod.PATTERN, pattern, other.token).outcome)
        assertEquals(VaultOutcome.SAVED, f.engine.recoverCredential(first, VaultMethod.PATTERN, pattern, f.token).outcome)
        assertEquals(VaultOutcome.LOCKED, f.engine.recoverCredential(first, VaultMethod.PIN6, f.pin, f.token).outcome)
        assertFalse(f.engine.status().profile.biometrics)
        assertFalse(f.engine.status().profile.recovery)
        f.optIn(pattern)
        val second = f.grant()
        assertEquals(VaultOutcome.SAVED, f.engine.recoverCredential(second, VaultMethod.PIN6, f.pin, f.token).outcome)
        assertEquals(VaultOutcome.ACCEPTED, f.engine.verify(f.pin, f.token).outcome)
    }

    @Test fun cancellationKeyInvalidationLockoutAndInterruptedWriteFailClosed() {
        val f = Fixture(SecurityDomain.APP_LOCK)
        f.optIn()
        var prompt = requireNotNull(f.engine.beginRecovery(false, f.token).challenge)
        assertNull(f.engine.finishRecovery(prompt, null, f.token).recoveryGrant)
        prompt = requireNotNull(f.engine.beginRecovery(false, f.token).challenge)
        f.recovery.cancelled = true
        assertNull(f.engine.finishRecovery(prompt, prompt.cipher, f.token).recoveryGrant)
        f.recovery.cancelled = false
        f.recovery.invalid = true
        assertNull(f.engine.beginRecovery(false, f.token).challenge)
        f.recovery.invalid = false
        repeat(3) { f.engine.verify("000000".toCharArray(), f.token) }
        assertNull(f.engine.beginRecovery(false, f.token).challenge)
        f.now += 5001
        val stale = f.grant()
        f.session.pause()
        f.session.resume(f.now, false)
        assertEquals(VaultOutcome.LOCKED,
            f.engine.recoverCredential(stale, VaultMethod.PIN4, "7781".toCharArray(), f.token).outcome)

        val last = f.grant()
        val before = f.record
        f.rejectWrites = true
        assertEquals(VaultOutcome.UNAVAILABLE,
            f.engine.recoverCredential(last, VaultMethod.PIN4, "7781".toCharArray(), f.token).outcome)
        assertSame(before, f.record)
        f.rejectWrites = false
        f.session.resume(f.now, false)
        assertEquals(VaultOutcome.ACCEPTED, f.engine.verify(f.pin, f.token).outcome)
    }
}
