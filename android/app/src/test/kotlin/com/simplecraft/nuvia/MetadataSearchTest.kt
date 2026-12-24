package com.simplecraft.nuvia

import org.junit.Assert.*
import org.junit.Test

class MetadataSearchTest {
    @Test fun combinesBoundFiltersWithLiteralName() {
        val terms = MediaFilter("旅% size>100MB duration>=٥m is:landscape ext:MP4").selection()
        assertEquals(listOf("100000000", "300000", "%.mp4"), terms.take(4).flatMap { it.args })
        assertEquals("%旅!%%", terms.last().args.first())
        assertTrue(MediaFilter("duration>1s").selection(false).single().sql.contains("IS NULL"))
        assertEquals("%size>1mb%", MediaFilter("\"size>1mb\"").selection().single().args.first())
    }
}
