package com.simplecraft.nuvia

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VaultMoveOutcomeTest {
    @Test fun publishedCopyWithoutTrashIsNotACompletedMove() {
        val summary = VaultMoveSummary(listOf(VaultMoveOutcome(VaultMoveCopy.CONFIRMED, VaultMoveOriginal.RETAINED)))
        assertEquals(1, summary.copies)
        assertEquals(1, summary.retained)
        assertEquals(0, summary.moved)
        assertFalse(summary.complete)
    }

    @Test fun mixedOutcomesKeepUncertaintyAndUnprocessedItemsVisible() {
        val summary = VaultMoveSummary(listOf(
            VaultMoveOutcome(VaultMoveCopy.CONFIRMED, VaultMoveOriginal.TRASHED),
            VaultMoveOutcome(VaultMoveCopy.CONFIRMED, VaultMoveOriginal.UNCERTAIN),
            VaultMoveOutcome(VaultMoveCopy.UNCERTAIN, VaultMoveOriginal.RETAINED),
            VaultMoveOutcome(VaultMoveCopy.UNPROCESSED, VaultMoveOriginal.RETAINED)
        ))
        assertEquals(listOf(2, 1, 2, 1, 2),
            listOf(summary.copies, summary.moved, summary.retained, summary.unprocessed, summary.uncertain))
        assertFalse(summary.complete)
        assertTrue(VaultMoveSummary(listOf(
            VaultMoveOutcome(VaultMoveCopy.CONFIRMED, VaultMoveOriginal.TRASHED)
        )).complete)
    }
}
