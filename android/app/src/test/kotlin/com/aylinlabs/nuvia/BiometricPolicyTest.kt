package com.aylinlabs.nuvia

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
            return if (challenge.enroll) record.copy(biometric = ByteArray(ENVELOPE)) else record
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
