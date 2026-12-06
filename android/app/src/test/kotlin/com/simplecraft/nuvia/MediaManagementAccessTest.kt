package com.simplecraft.nuvia

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MediaManagementAccessTest {
    private val photo = FavoriteIdentity("content://media/external_primary/images/media/1", 1L, 11L)
    private val video = FavoriteIdentity("content://media/external_primary/video/media/2", 1L, 12L)

    @Test fun firstOfferNeedsFullReadAccessForEachKindInTheRequest() {
        val photosOnly = MediaReadAccess(images = true, videos = false, selected = true)
        val videosOnly = MediaReadAccess(images = false, videos = true, selected = false)
        val mixed = listOf(false, true)
        assertTrue(photosOnly.covers(video = false))
        assertTrue(videosOnly.covers(video = true))
        assertFalse(mixed.all(photosOnly::covers))
        assertFalse(mixed.all(videosOnly::covers))
        assertFalse(MediaReadAccess(false, false, true).covers(video = false))
        assertTrue(mixed.all(MediaReadAccess(true, true, false)::covers))
    }

    @Test fun cancellationOrRevocationDoesNotTurnMissingRowsIntoConfirmedChanges() {
        val items = listOf(photo, video)
        val mounted = setOf("external_primary")
        assertTrue(confirmedChanges(MediaAction.delete, items, emptyMap(), sameAccess = false, mounted = mounted).isEmpty())
        assertEquals(listOf(photo), confirmedChanges(MediaAction.trash, items,
            mapOf(photo to true), sameAccess = true, mounted = mounted))
    }
}
