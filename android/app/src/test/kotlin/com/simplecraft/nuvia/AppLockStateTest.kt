package com.simplecraft.nuvia

import org.junit.Assert.*
import org.junit.Test

class AppLockStateTest {
    @Test fun coldStartAndCredentialRecordFailureAreClosed() {
        val state = AppLockState()
        assertFalse(state.allows)
        state.update(VaultProfile())
        assertTrue(state.allows)
        state.update(VaultProfile(VaultMethod.PIN4, enabled = true))
        assertFalse(state.allows)
        state.update(state.profile, authorize = true)
        assertTrue(state.allows)
        state.update(null)
        assertFalse(state.allows)
    }

    @Test fun enteringAnotherWindowKeepsAuthorizationAndBackgroundHonorsPolicy() {
        for (policy in VaultAutoLock.values()) {
            val state = AppLockState()
            val profile = VaultProfile(VaultMethod.PATTERN,VaultOptions(autoLock = policy),enabled = true)
            state.update(profile,authorize = true)
            state.foreground(999)
            assertTrue(state.allows)
            if (policy.millis > 0) {
                state.background(1000)
                state.foreground(1000 + policy.millis - 1)
                assertTrue(state.allows)
            }
            state.background(5000)
            state.foreground(5000 + policy.millis)
            assertFalse(state.allows)
            assertFalse(AppLockState().apply { update(profile) }.allows)
        }
    }

    @Test fun explicitLockOverridesGraceAndOtherDomain() {
        val profile = VaultProfile(VaultMethod.PIN6,VaultOptions(autoLock = VaultAutoLock.MINUTES_5),enabled = true)
        val state = AppLockState().apply { update(profile, authorize = true); background(0); lock(); foreground(10) }
        assertFalse(state.allows)
        val vault = VaultSession().apply { resume(10,false); grant(token()) }
        assertTrue(vault.isUnlocked())
        assertFalse(state.allows)
        vault.lock()
        state.update(profile, authorize = true)
        assertFalse(vault.isUnlocked())
    }
}
