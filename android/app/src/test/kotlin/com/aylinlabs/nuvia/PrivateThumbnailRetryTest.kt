package com.aylinlabs.nuvia

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PrivateThumbnailRetryTest {
    @Test fun transientFailuresShareOneBoundedBudget() {
        val retry = PrivateThumbnailRetry()
        val delays = (0..6).map { index ->
            retry.nextDelay(if (index % 2 == 0) ThumbnailOutcome.QUEUE_FULL else ThumbnailOutcome.READER_BUSY)!!
        }
        assertTrue(delays.zipWithNext().all { (first, next) -> first < next })
        assertEquals(7, retry.attempts)
        assertNull(retry.nextDelay(ThumbnailOutcome.READER_BUSY))
    }

    @Test fun cancellationAndPermanentFailuresDoNotRetry() {
        val retry = PrivateThumbnailRetry()
        for (outcome in ThumbnailOutcome.entries - setOf(ThumbnailOutcome.READER_BUSY, ThumbnailOutcome.QUEUE_FULL)) {
            assertNull(retry.nextDelay(outcome))
        }
        assertEquals(0, retry.attempts)
    }
}
