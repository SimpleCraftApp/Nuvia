package com.simplecraft.nuvia

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class VaultMoveTest {
    @Test
    fun conditionalTrashBindsAllMediaStoreRowFields() {
        val stamp = VaultMoveStamp("v1", 127, 128, 1725, 16384)
        assertArrayEquals(arrayOf("127", "128", "1725", "16384"), stamp.arguments())
        assertArrayEquals(
            arrayOf("generation_added=?", "generation_modified=?", "date_added=?", "_size=?",
                "is_pending=0", "is_trashed=0"),
            VaultMoveStamp.MATCH.split(" AND ").toTypedArray()
        )
    }

    @Test
    fun replacedVolumeOrEditedSourceInvalidatesTicket() {
        val stamp = VaultMoveStamp("v1", 127, 128, 1725, 16384)
        assertNotEquals(stamp, stamp.copy(version = "v2"))
        assertNotEquals(stamp, stamp.copy(added = 129))
        assertNotEquals(stamp, stamp.copy(changed = 129))
        assertNotEquals(stamp, stamp.copy(date = 1726))
        assertNotEquals(stamp, stamp.copy(size = 16385))
    }
}
