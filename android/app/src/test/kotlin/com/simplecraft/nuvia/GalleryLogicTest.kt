package com.simplecraft.nuvia

import org.junit.Assert.assertEquals
import org.junit.Test

class GalleryLogicTest {
    @Test
    fun accessModesReflectBothGranularAndSelectedGrants() {
        assertEquals(LibraryAccess.NONE, libraryAccess(false, false, false))
        assertEquals(LibraryAccess.LIMITED, libraryAccess(false, false, true))
        assertEquals(LibraryAccess.LIMITED, libraryAccess(true, false, false))
        assertEquals(LibraryAccess.LIMITED, libraryAccess(false, true, false))
        assertEquals(LibraryAccess.FULL, libraryAccess(true, true, true))
    }

    @Test
    fun continuationAndOrderingAgreeForTies() {
        val image = MediaKey(123, 4, false)
        val video = image.copy(video = true)
        val older = image.copy(added = 122, id = 100)
        val undated = image.copy(added = null, id = 101)
        assertEquals(listOf(video, image, older, undated), listOf(undated, older, image, video).sortedWith(MediaKey.newestFirst))
        assertEquals("<=", video.continuation(MediaKind.IMAGE))
        assertEquals("<", video.continuation(MediaKind.VIDEO))
        assertEquals("<", image.continuation(MediaKind.IMAGE))
        assertEquals("<", image.continuation(MediaKind.VIDEO))
    }
}
