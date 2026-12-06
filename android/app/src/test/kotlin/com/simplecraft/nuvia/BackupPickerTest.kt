package com.simplecraft.nuvia

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BackupPickerTest {
    @Test fun cancellationAndRepeatedResultsConsumeOnlyTheMatchingRequest() {
        val picker = BackupPicker<BackupAction>()
        val cancelled = requireNotNull(picker.begin(BackupAction.CREATE))
        assertNull(picker.begin(BackupAction.RESTORE))
        assertEquals(BackupAction.CREATE, picker.take(cancelled))
        val selected = requireNotNull(picker.begin(BackupAction.VERIFY))
        assertNull(picker.take(cancelled))
        assertEquals(BackupAction.VERIFY, picker.take(selected))
        assertNull(picker.take(selected))
    }

    @Test fun recreatedActivityHasNoOutstandingRequest() {
        val previous = BackupPicker<BackupAction>()
        val stale = requireNotNull(previous.begin(BackupAction.RESTORE))
        val recreated = BackupPicker<BackupAction>()
        val current = requireNotNull(recreated.begin(BackupAction.VERIFY))
        assertNull(recreated.take(stale))
        assertEquals(BackupAction.VERIFY, recreated.take(current))
    }
}
