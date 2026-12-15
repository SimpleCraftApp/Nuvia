package com.simplecraft.nuvia

import android.content.ContentUris
import android.content.ContentValues
import android.graphics.Bitmap
import android.net.Uri
import android.os.CancellationSignal
import android.provider.MediaStore
import android.provider.MediaStore.MediaColumns as C
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SearchFavoritesTest {
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private val resolver get() = context.contentResolver

    @Test
    fun providerSearchCombinesLiteralTextFolderTypeAndDateAcrossPages() {
        val folder = "Pictures/Nuvia Search ${System.nanoTime()}/"
        val first = insert(folder, "A clip_100%!.jpg")
        val second = insert(folder, "B CLIP_100%!.jpg")
        val other = insert(folder, "C clipX100Q!.jpg")
        val foreign = insert(folder.replace("Pictures/", "Pictures/Other-"), "D clip_100%!.jpg")
        try {
            val repo = MediaRepository(resolver)
            val signal = CancellationSignal()
            val bucket = album(first)
            val added = repo.favoriteIdentity(first, signal)!!.added!! * 1000
            val sort = GallerySort.nameAscending
            val filter = MediaFilter("clip_100%!", MediaType.photos, added - 86_400_000, added + 86_400_000)
            val row = repo.page(listOf(MediaKind.IMAGE), 1, null, bucket, signal, sort, filter = filter).single()
            assertEquals(first.toString(), row["uri"])
            val metadata = filter.copy(search = "clip_100%! size>0 width>=32 height<=24 is:landscape ext:jpg")
            assertEquals(listOf(first.toString(), second.toString()),
                repo.page(listOf(MediaKind.IMAGE), 10, null, bucket, signal, sort, filter = metadata).map { it["uri"] })
            assertTrue(repo.page(listOf(MediaKind.IMAGE), 10, null, bucket, signal, sort,
                filter = filter.copy(search = "duration>5m")).isEmpty())
            val pivot = OrderKey(row["orderValue"], row["id"] as Long, false)
            val after = repo.page(listOf(MediaKind.IMAGE), 1, pivot, bucket, signal, sort, filter = filter).single()
            assertEquals(second.toString(), after["uri"])
            val last = OrderKey(after["orderValue"], after["id"] as Long, false)
            assertTrue(repo.page(listOf(MediaKind.IMAGE), 1, last, bucket, signal, sort, filter = filter).isEmpty())
            assertEquals(
                setOf(first.toString(), second.toString(), other.toString()),
                repo.page(listOf(MediaKind.IMAGE), 10, null, bucket, signal, sort,
                    filter = MediaFilter(search = folder.trimEnd('/').substringAfterLast('/').lowercase()))
                    .map { it["uri"] }.toSet()
            )
            for (incompatible in listOf(filter.copy(type = MediaType.gif), filter.copy(type = MediaType.webp),
                filter.copy(from = added + 86_400_000, until = null))) {
                assertTrue(repo.page(listOf(MediaKind.IMAGE), 10, null, bucket, signal, sort, filter = incompatible).isEmpty())
            }
        } finally {
            listOf(first, second, other, foreign).forEach { resolver.delete(it, null, null) }
        }
    }

    @Test
    fun favoritesPersistAndOnlyLiveAuthorizedIdentitiesAreListed() {
        val uri = insert("Pictures/Nuvia Favorites ${System.nanoTime()}/", "Favorite.jpg")
        val signal = CancellationSignal()
        val identity = MediaRepository(resolver).favoriteIdentity(uri, signal)!!
        var deleted = false
        try {
            FavoriteStore(context).use { saved ->
                saved.set(identity, true)
                assertTrue(saved.contains(identity))
            }
            FavoriteStore(context).use { saved ->
                assertTrue(saved.contains(identity))
                val repo = MediaRepository(resolver, saved)
                val filter = MediaFilter(favorites = true)
                assertTrue(repo.page(listOf(MediaKind.VIDEO), 10, null, null, signal, GallerySort.addedNewest,
                    filter = filter).none { it["uri"] == uri.toString() })
                assertTrue(repo.page(listOf(MediaKind.IMAGE), 10, null, album(uri), signal, GallerySort.addedNewest,
                    filter = filter).any { it["uri"] == uri.toString() })
                saved.set(identity, false)
                assertFalse(saved.contains(identity))
                saved.set(identity, true)
                val removed = resolver.delete(uri, null, null)
                deleted = removed > 0
                assertEquals(1, removed)
                assertTrue(repo.page(listOf(MediaKind.IMAGE), 10, null, null, signal, GallerySort.addedNewest,
                    filter = filter).none { it["uri"] == uri.toString() })
                repo.reconcileFavorites(MediaStore.getExternalVolumeNames(context), signal)
                assertFalse(saved.contains(identity))
            }
        } finally {
            if (!deleted) resolver.delete(uri, null, null)
        }
    }

    @Test
    fun managementRevalidatesIdentityAndBuildsAndroidConsentForTestMedia() {
        val folder = "Pictures/Nuvia Management ${System.nanoTime()}/"
        val uri = insert(folder, "Selection test.jpg")
        try {
            val repo = MediaRepository(resolver)
            val signal = CancellationSignal()
            val identity = repo.favoriteIdentity(uri, signal)!!
            val added = requireNotNull(identity.added)
            val restricted = repo.page(
                listOf(MediaKind.IMAGE), 800, null, album(uri), signal, GallerySort.addedNewest,
                filter = MediaFilter(search = "Selection test"), identitiesOnly = true,
                section = SelectionDates(false, added * 1000, added * 1000 + 1000).selection()
            ).single()
            assertEquals(uri.toString(), restricted["uri"])
            assertEquals(identity.generation, restricted["generation"])
            val stale = identity.copy(added = added + 1000)
            assertEquals(mapOf(identity to false), repo.batchStatus(listOf(MediaKind.IMAGE), listOf(identity, stale), signal))
            assertTrue(repo.batchStatus(listOf(MediaKind.VIDEO), listOf(identity), signal).isEmpty())

            if (android.os.Build.VERSION.SDK_INT >= 30) {
                val trash = MediaStore.createTrashRequest(resolver, listOf(uri), true)
                val delete = MediaStore.createDeleteRequest(resolver, listOf(uri))
                assertTrue(trash.creatorPackage?.isNotBlank() == true)
                assertTrue(delete.creatorPackage?.isNotBlank() == true)
                assertEquals(mapOf(identity to false),
                    repo.batchStatus(listOf(MediaKind.IMAGE), listOf(identity), signal, includeTrashed = true))
            }

            val share = mediaShareIntent(listOf(uri, uri), listOf(false, true))
            assertEquals(android.content.Intent.ACTION_SEND_MULTIPLE, share.action)
            assertEquals("*/*", share.type)
            assertTrue(share.flags and android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION != 0)
            assertEquals(2, share.clipData!!.itemCount)
            assertEquals(uri, share.clipData!!.getItemAt(0).uri)
            assertEquals(listOf(identity), confirmedChanges(MediaAction.trash,
                listOf(identity, stale), mapOf(identity to true), true, setOf(identity.volume)))
            assertTrue(confirmedChanges(MediaAction.delete,
                listOf(identity), emptyMap(), false, setOf(identity.volume)).isEmpty())
        } finally {
            resolver.delete(uri, null, null)
        }
    }

    private fun album(uri: Uri): AlbumKey =
        resolver.query(uri, arrayOf(C.VOLUME_NAME, C.BUCKET_ID), null, null, null)!!.use {
            assertTrue(it.moveToFirst())
            AlbumKey(it.getString(0), it.getString(1))
        }

    private fun insert(folder: String, name: String): Uri {
        val collection = MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        val uri = resolver.insert(collection, ContentValues().apply {
            put(C.DISPLAY_NAME, name)
            put(C.MIME_TYPE, "image/jpeg")
            put(C.RELATIVE_PATH, folder)
            put(C.IS_PENDING, 1)
        })!!
        resolver.openOutputStream(uri)!!.use { output ->
            val bitmap = Bitmap.createBitmap(32, 24, Bitmap.Config.ARGB_8888)
            try {
                assertTrue(bitmap.compress(Bitmap.CompressFormat.JPEG, 90, output))
            } finally {
                bitmap.recycle()
            }
        }
        resolver.update(uri, ContentValues().apply { put(C.IS_PENDING, 0) }, null, null)
        return ContentUris.withAppendedId(collection, ContentUris.parseId(uri))
    }
}
