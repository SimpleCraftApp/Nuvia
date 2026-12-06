package com.simplecraft.nuvia

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertSame
import org.junit.Test
import java.io.IOException

class VaultBackupOutcomeTest {
    @Test fun completionHeadingsIdentifyEachOperation() {
        assertEquals(3, BackupAction.entries.map { it.completed }.toSet().size)
        assertNotEquals(BackupAction.VERIFY.completed, BackupAction.RESTORE.completed)
    }

    @Test fun uncertainCommitWinsOverCancellation() {
        val failure = VaultFailure(VaultFault.COMMIT_UNCERTAIN)
        assertSame(BackupOutcome.PublicationUncertain, backupFailure(BackupAction.RESTORE, failure, true))
        assertSame(BackupOutcome.Cancelled, backupFailure(BackupAction.RESTORE, IOException(), true))
    }

    @Test fun destinationRejectionKeepsItsSpecificExplanation() {
        val message = R.string.ui_restore_requires_an_empty_vault_without_pending_transfers
        assertEquals(BackupOutcome.Failed(message), backupFailure(BackupAction.RESTORE, BackupProblem(message), false))
    }
}
