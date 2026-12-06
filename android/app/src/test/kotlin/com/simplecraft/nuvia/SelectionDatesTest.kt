package com.simplecraft.nuvia

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SelectionDatesTest {
    @Test
    fun addedTimeBoundsRoundUpToMediaStoreSeconds() {
        val query = SelectionDates(false, 1001, 2001).selection()
        assertEquals(listOf("2", "3"), query.args)
        assertTrue(query.sql.contains("date_added >= ?"))
        assertFalse(query.sql.contains("datetaken"))
    }

    @Test
    fun captureSectionsUseAddedFallbackAndUnknownDatesAreSeparate() {
        val query = SelectionDates(true, 1001, 2001).selection()
        assertEquals(listOf("1001", "2001", "2", "3"), query.args)
        assertTrue(query.sql.contains("datetaken IS NULL"))
        val unknown = SelectionDates(true, null, null).selection()
        assertTrue(unknown.args.isEmpty())
        assertTrue(unknown.sql.contains("datetaken IS NULL"))
        assertTrue(unknown.sql.contains("date_added IS NULL"))
    }
}
