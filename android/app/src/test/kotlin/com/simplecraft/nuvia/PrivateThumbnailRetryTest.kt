package com.simplecraft.nuvia

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PrivateThumbnailRetryTest {
    @Test fun transientFailuresShareOneBoundedBudget() {
        val retry = PrivateThumbnailRetry()
        val transient = listOf(ThumbnailOutcome.QUEUE_FULL, ThumbnailOutcome.READER_BUSY, ThumbnailOutcome.STORAGE_BUSY)
        val delays = (0..6).map { index ->
            retry.nextDelay(transient[index % transient.size])!!
        }
        assertTrue(delays.zipWithNext().all { (first, next) -> first < next })
        assertEquals(7, retry.attempts)
        assertNull(retry.nextDelay(ThumbnailOutcome.READER_BUSY))
    }

    @Test fun cancellationAndPermanentFailuresDoNotRetry() {
        val retry = PrivateThumbnailRetry()
        for (outcome in ThumbnailOutcome.entries -
            setOf(ThumbnailOutcome.READER_BUSY, ThumbnailOutcome.STORAGE_BUSY, ThumbnailOutcome.QUEUE_FULL)) {
            assertNull(retry.nextDelay(outcome))
        }
        assertEquals(0, retry.attempts)
    }

    @Test fun readerCapacityAndStorageLockHaveDistinctDiagnosticOutcomes() {
        assertEquals(ThumbnailOutcome.READER_BUSY, ThumbnailOutcome.from(VaultFailure(VaultFault.BUSY)))
        assertEquals(ThumbnailOutcome.STORAGE_BUSY,
            ThumbnailOutcome.from(VaultFailure(VaultFault.BUSY, storageLockBusy = true)))
    }
}
