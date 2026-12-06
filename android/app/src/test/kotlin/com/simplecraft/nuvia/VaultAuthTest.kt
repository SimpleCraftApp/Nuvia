package com.simplecraft.nuvia

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VaultAuthTest {
    @Test
    fun enrollmentCreatesOnlyPin4AndPatternWhileLegacyRecordsStillReadSixDigits() {
        assertEquals(listOf(VaultMethod.PIN4, VaultMethod.PATTERN), VaultMethod.enrollmentMethods)
        assertEquals(0, VaultMethod.PIN6.ordinal)
        assertTrue(VaultMethod.PIN6.accepts("106503".toCharArray()))
        assertFalse(VaultMethod.PIN6.accepts("1065".toCharArray()))
        assertTrue(VaultMethod.PIN4.accepts("1065".toCharArray()))
    }

    @Test
    fun credentialSetupVerificationAndChangesAreAuthorizedPerSession() {
        var now = VaultClock(1, 1200)
        val records = MemoryRecords()
        val session = VaultSession()
        val engine = VaultEngine(records, { now }, session)
        val pin6 = "026481".toCharArray()
        val pin4 = "6392".toCharArray()
        val pattern = "01258".toCharArray()
        assertNull(engine.status().profile.method)
        assertEquals(VaultEntrance.FOLDER, engine.status().profile.options.entrance)
        assertEquals(VaultOutcome.LOCKED, engine.setCredential(VaultMethod.PIN6, pin6, session.token()).outcome)
        session.resume(now.elapsed, false)
        val token = session.token()
        assertEquals(VaultOutcome.ACCEPTED, engine.setCredential(VaultMethod.PIN6, pin6, token).outcome)
        assertEquals(VaultOutcome.LOCKED, engine.options(VaultOptions(entrance = VaultEntrance.HIDDEN), token).outcome)
        assertEquals(VaultOutcome.WRONG, engine.verify("026482".toCharArray(), token).outcome)
        assertEquals(VaultOutcome.ACCEPTED, engine.verify(pin6, token).outcome)
        assertTrue(session.grant(token))
        val hidden = engine.options(VaultOptions(entrance = VaultEntrance.HIDDEN), token)
        assertEquals(VaultOutcome.SAVED, hidden.outcome)
        assertEquals(VaultEntrance.HIDDEN, hidden.profile.options.entrance)
        assertEquals(VaultOutcome.LOCKED, engine.setCredential(VaultMethod.PIN4, pin4, token).outcome)
        assertEquals(VaultOutcome.ACCEPTED, engine.verify(pin6, token).outcome)
        assertEquals(VaultOutcome.ACCEPTED, engine.setCredential(VaultMethod.PIN4, pin4, token).outcome)
        assertEquals(VaultOutcome.ACCEPTED, engine.verify(pin4, token).outcome)
        assertEquals(VaultOutcome.ACCEPTED, engine.setCredential(VaultMethod.PATTERN, pattern, token).outcome)
        assertEquals(VaultOutcome.ACCEPTED, engine.verify(pattern, token).outcome)
        assertEquals(VaultEntrance.HIDDEN, engine.status().profile.options.entrance)
        session.lock()
        now = now.copy(elapsed = 1400)
        assertEquals(VaultOutcome.LOCKED, engine.setCredential(VaultMethod.PIN6, pin6, token).outcome)
        assertFalse(session.grant(token))
    }

    @Test
    fun retriesPersistAcrossAuthorityRecreationAndRebaseConservativelyAcrossBoots() {
        var now = VaultClock(10, 10_000)
        val records = MemoryRecords()
        val initial = VaultSession()
        initial.resume(now.elapsed, false)
        val engine = VaultEngine(records, { now }, initial)
        val valid = "864231".toCharArray()
        assertEquals(VaultOutcome.ACCEPTED, engine.setCredential(VaultMethod.PIN6, valid, initial.token()).outcome)
        repeat(3) { assertEquals(VaultOutcome.WRONG, engine.verify("000000".toCharArray(), initial.token()).outcome) }

        val restarted = VaultSession()
        val afterRestart = VaultEngine(records, { now }, restarted)
        restarted.resume(now.elapsed, false)
        assertFalse(restarted.isUnlocked())
        assertEquals(5000L, afterRestart.status().profile.waitMillis)
        assertEquals(VaultOutcome.WAIT, afterRestart.verify(valid, restarted.token()).outcome)

        now = VaultClock(11, 800)
        assertEquals(5000L, afterRestart.status().profile.waitMillis)
        now = now.copy(elapsed = 5799)
        assertEquals(1L, afterRestart.status().profile.waitMillis)
        now = now.copy(elapsed = 5800)
        assertEquals(VaultOutcome.ACCEPTED, afterRestart.verify(valid, restarted.token()).outcome)
        assertEquals(0, records.record!!.retries.failures)
    }

    @Test
    fun patternsFillIntermediateDotsAndRejectRepeatedOrShortInput() {
        val dots = PatternDots()
        dots.add(0)
        dots.add(2)
        dots.add(8)
        dots.add(0)
        assertEquals("01258", String(dots.secret()))
        assertTrue(VaultMethod.PATTERN.accepts(dots.secret()))
        assertFalse(VaultMethod.PATTERN.accepts("0287".toCharArray()))
        assertFalse(VaultMethod.PATTERN.accepts("0121".toCharArray()))
        assertFalse(VaultMethod.PATTERN.accepts("012".toCharArray()))
        assertFalse(VaultMethod.PIN4.accepts("12x3".toCharArray()))
        dots.clear()
        assertEquals(0, dots.size)
    }

    @Test
    fun screenLockExpiryAndDomainStateAreIndependent() {
        val vault = VaultSession()
        val appLock = VaultSession()
        assertNotEquals(SecurityDomain.PRIVATE_VAULT.alias, SecurityDomain.APP_LOCK.alias)
        vault.resume(0, false)
        appLock.resume(0, false)
        val oldToken = vault.token()
        assertTrue(vault.grant(oldToken))
        assertFalse(appLock.isUnlocked())
        appLock.grant(appLock.token())
        vault.background(100, VaultAutoLock.SECONDS_30)
        assertFalse(vault.grant(oldToken))
        vault.resume(30_099, false)
        assertTrue(vault.isUnlocked())
        vault.background(30_100, VaultAutoLock.SECONDS_30)
        vault.resume(60_100, false)
        assertFalse(vault.isUnlocked())
        assertTrue(vault.grant(vault.token()))
        vault.pause()
        vault.lock()
        vault.resume(80_000, false)
        assertFalse(vault.isUnlocked())
        assertTrue(appLock.isUnlocked())
        vault.resume(81_000, true)
        assertFalse(vault.grant(vault.token()))
    }

    @Test
    fun unreadableRecordLocksExistingAuthority() {
        val session = VaultSession()
        session.resume(0, false)
        assertTrue(session.grant(session.token()))
        val unavailable = object : VaultRecords {
            override fun read(): VaultRecord = error("test storage fault")
            override fun write(record: VaultRecord) = error("test storage fault")
        }
        val engine = VaultEngine(unavailable, { VaultClock(1, 0) }, session)
        assertEquals(VaultOutcome.UNAVAILABLE, engine.status().outcome)
        assertFalse(session.isUnlocked())
    }

    @Test fun sensitiveSettingsRequireSingleUseRecentCredentialInTheSameForegroundSession() {
        var now = 5000L
        val session = VaultSession(SecurityDomain.APP_LOCK).apply { resume(now, false) }
        val engine = VaultEngine(MemoryRecords(), { VaultClock(1, now) }, session)
        val pin = "7861".toCharArray()
        val epoch = session.token()
        assertEquals(VaultOutcome.ACCEPTED, engine.setCredential(VaultMethod.PIN4, pin, epoch).outcome)
        assertTrue(session.grant(epoch))
        assertEquals(VaultOutcome.LOCKED, engine.appLockEnabled(false, epoch).outcome)
        assertEquals(VaultOutcome.ACCEPTED, engine.verify(pin, epoch).outcome)
        now += 120001
        assertEquals(VaultOutcome.LOCKED, engine.appLockEnabled(false, epoch).outcome)
        assertEquals(VaultOutcome.ACCEPTED, engine.verify(pin, epoch).outcome)
        session.pause()
        session.resume(now, false)
        val fresh = session.token()
        assertTrue(session.grant(fresh))
        assertEquals(VaultOutcome.LOCKED, engine.options(VaultOptions(hideTrail = true), fresh).outcome)
        assertEquals(VaultOutcome.ACCEPTED, engine.verify(pin, fresh).outcome)
        assertEquals(VaultOutcome.SAVED, engine.options(VaultOptions(hideTrail = true), fresh).outcome)
        assertEquals(VaultOutcome.LOCKED, engine.appLockEnabled(false, fresh).outcome)
        assertTrue(engine.status().profile.enabled)
    }

    private class MemoryRecords : VaultRecords {
        var record: VaultRecord? = null
        var writes = 0
        override fun read() = record
        override fun write(record: VaultRecord) { this.record = record; writes++ }
    }

    @Test fun successfulChecksWriteOnlyWhenTheyClearRetries() {
        for (domain in SecurityDomain.entries) {
            val now = VaultClock(1, 12_000)
            val records = MemoryRecords()
            val session = VaultSession(domain)
            session.resume(now.elapsed, false)
            val token = session.token()
            val engine = VaultEngine(records, { now }, session)
            val secret = "1236".toCharArray()
            val wrong = "1025".toCharArray()
            val method = if (domain == SecurityDomain.APP_LOCK) VaultMethod.PIN4 else VaultMethod.PATTERN
            assertEquals(VaultOutcome.ACCEPTED, engine.setCredential(method, secret, token).outcome)
            assertEquals(VaultOutcome.ACCEPTED, engine.verify(secret, token).outcome)
            assertEquals(1, records.writes)
            assertEquals(VaultOutcome.WRONG, engine.verify(wrong, token).outcome)
            assertEquals(2, records.writes)
            assertEquals(VaultOutcome.ACCEPTED, engine.verify(secret, token).outcome)
            assertEquals(3, records.writes)
            assertEquals(VaultRetries(), records.record?.retries)
        }
    }
}
