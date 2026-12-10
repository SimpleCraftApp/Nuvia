package com.simplecraft.nuvia

import org.junit.Assert.assertEquals
import org.junit.Test

class RecoveryStatusTest {
    @Test fun recommendationRequiresAvailableStrongBiometricsAndNoRecovery() {
        assertEquals(RecoveryStatus.RECOMMENDED, RecoveryStatus.resolve(false, false, true))
        assertEquals(RecoveryStatus.UNAVAILABLE, RecoveryStatus.resolve(false, false, false))
    }

    @Test fun configuredRecoveryDistinguishesInvalidKeysFromUnavailableBiometrics() {
        assertEquals(RecoveryStatus.ENABLED, RecoveryStatus.resolve(true, false, true))
        assertEquals(RecoveryStatus.UNAVAILABLE, RecoveryStatus.resolve(true, false, false))
        assertEquals(RecoveryStatus.ACTION_REQUIRED, RecoveryStatus.resolve(true, true, true))
        assertEquals(RecoveryStatus.ACTION_REQUIRED, RecoveryStatus.resolve(true, true, false))
    }
}
