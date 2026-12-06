package com.simplecraft.nuvia

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PublicAlbumsTest {
    @Test fun destinationsStayWithinSupportedSharedMediaFolders() {
        assertTrue(PublicAlbums.eligible("DCIM/Camera/Travel/"))
        assertTrue(PublicAlbums.eligible("Pictures/家族/"))
        assertTrue(PublicAlbums.eligible("Movies/Clips/"))
        for (path in listOf("DCIM/", "Documents/Travel/", "Pictures/../Vault/",
            "Pictures//Travel/", "/Pictures/Travel/", "Pictures/Travel")) {
            assertFalse(path, PublicAlbums.eligible(path))
        }
    }

    @Test fun rejectsHiddenInvalidAndOversizeNames() {
        assertTrue(PublicAlbums.validName("Weekend photos"))
        for (name in listOf("", ".", "..", ".nomedia", "Trips/June", "Trailing.", "旅行".repeat(30))) {
            assertFalse(name, PublicAlbums.validName(name))
        }
    }
}
