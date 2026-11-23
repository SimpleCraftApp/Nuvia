package com.aylinlabs.nuvia

import android.content.ContentUris
import android.content.ContentValues
import android.graphics.Bitmap
import android.net.Uri
import android.os.CancellationSignal
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.provider.MediaStore.MediaColumns as C
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.flutter.plugin.common.MethodChannel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.util.concurrent.CountDownLatch
import java.util.concurrent.RejectedExecutionException
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

@RunWith(AndroidJUnit4::class)
class MediaPipelineReliabilityTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context get() = instrumentation.targetContext
    private val resolver get() = context.contentResolver
    private val main = Handler(Looper.getMainLooper())

    @Test
    fun cancelledQueueEntriesAreRemovedAndBusyReadsNeverBlockTheCaller() {
        val queries = GalleryQueries(main, capacity = 2)
        val started = CountDownLatch(2)
        val release = CountDownLatch(1)
        val finished = CountDownLatch(4)
        val obsoleteReads = AtomicInteger()
        val cancelled = AtomicInteger()
        val rejected = AtomicInteger()
        try {
            onMain {
                for (id in 1..2) queries.submit(id, {
                    started.countDown()
                    await(release)
                    id
                }) { if (it?.getOrNull() == id) finished.countDown() }
            }
            await(started)
            onMain {
                for (id in 3..70) {
                    queries.submit(id, { obsoleteReads.incrementAndGet() }) {
                        if (it == null) cancelled.incrementAndGet()
                    }
                    queries.cancel(id)
                }
                for (id in 71..72) queries.submit(id, { id }) {
                    if (it?.getOrNull() == id) finished.countDown()
                }
                queries.submit(73, { obsoleteReads.incrementAndGet() }) {
                    if (it?.exceptionOrNull() is RejectedExecutionException) rejected.incrementAndGet()
                }
            }
            assertEquals(68, cancelled.get())
            assertEquals(1, rejected.get())
            release.countDown()
            await(finished)
            assertEquals(0, obsoleteReads.get())
        } finally {
            release.countDown()
            onMain { queries.close() }
        }
    }

    @Test
    fun albumReadsShareOneScanAndDiscardThePreviousAccessScope() {
        val reads = AtomicInteger()
        val queries = GalleryQueries(main)
        val catalog = AlbumCatalog(queries, main) { kinds, _ ->
            reads.incrementAndGet()
            listOf(mapOf("count" to kinds.size))
        }
        val mixed = listOf(MediaKind.IMAGE, MediaKind.VIDEO)
        val first = CountDownLatch(2)
        val limited = CountDownLatch(1)
        val refreshed = CountDownLatch(1)
        try {
            onMain {
                for (id in 1..2) catalog.load(id, mixed) {
                    if (it?.getOrNull()?.single()?.get("count") == 2) first.countDown()
                }
            }
            await(first)
            onMain {
                catalog.load(3, mixed) { assertEquals(2, it?.getOrNull()?.single()?.get("count")) }
            }
            assertEquals(1, reads.get())
            onMain {
                catalog.load(4, listOf(MediaKind.IMAGE)) {
                    if (it?.getOrNull()?.single()?.get("count") == 1) limited.countDown()
                }
            }
            await(limited)
            onMain {
                catalog.invalidate()
                catalog.load(5, listOf(MediaKind.IMAGE)) {
                    if (it?.getOrNull()?.single()?.get("count") == 1) refreshed.countDown()
                }
            }
            await(refreshed)
            assertEquals(3, reads.get())
        } finally {
            onMain { catalog.invalidate(); queries.close() }
        }
    }

    @Test
    fun refreshRejoinsAnAlbumScanAndDoesNotCacheAChangedSnapshot() {
        val started = CountDownLatch(1)
        val release = CountDownLatch(1)
        val reads = AtomicInteger()
        val queries = GalleryQueries(main)
        val catalog = AlbumCatalog(queries, main) { _, _ ->
            reads.incrementAndGet()
            started.countDown()
            await(release)
            emptyList()
        }
        val kinds = listOf(MediaKind.IMAGE)
        val replacement = CountDownLatch(1)
        val refreshed = CountDownLatch(1)
        try {
            onMain { catalog.load(1, kinds) {} }
            await(started)
            onMain {
                catalog.invalidateContents()
                catalog.cancel(1)
                catalog.load(2, kinds) { if (it?.isSuccess == true) replacement.countDown() }
            }
            release.countDown()
            await(replacement)
            assertEquals(1, reads.get())
            onMain { catalog.load(3, kinds) { if (it?.isSuccess == true) refreshed.countDown() } }
            await(refreshed)
            assertEquals(2, reads.get())
        } finally {
            release.countDown()
            onMain { catalog.invalidate(); queries.close() }
        }
    }

    @Test
    fun thumbnailsRecoverFromAllocationFailureAndRapidCancellation() {
        val attempts = AtomicInteger()
        val loader = ThumbnailLoader(main) { _, signal ->
            signal.throwIfCanceled()
            if (attempts.incrementAndGet() == 1) throw OutOfMemoryError("synthetic allocation failure")
            Bitmap.createBitmap(16, 16, Bitmap.Config.ARGB_8888)
        }
        val key = ThumbnailLoader.Key(Uri.parse("content://media/external_primary/images/media/10"), 1, 96)
        try {
            val failed = ThumbnailResult()
            onMain { loader.load(1, key, failed) }
            await(failed.done)
            assertNull(failed.bytes)

            val recovered = ThumbnailResult()
            onMain { loader.load(2, key, recovered) }
            await(recovered.done)
            assertNotNull(recovered.bytes)

            val cancelled = (3..110).map { ThumbnailResult() }
            onMain {
                cancelled.forEachIndexed { index, result ->
                    val id = index + 3
                    loader.load(id, key.copy(modified = id.toLong()), result)
                    loader.cancel(id)
                }
                loader.trim()
            }
            for (result in cancelled) {
                await(result.done)
                assertNull(result.bytes)
            }
            val visible = ThumbnailResult()
            onMain { loader.load(111, key, visible) }
            await(visible.done)
            assertNotNull(visible.bytes)
        } finally {
            onMain { loader.close() }
        }
    }

    @Test
    fun providerBurstsCoalesceAndStopCancelsPendingRefresh() {
        val calls = AtomicInteger()
        val observed = CountDownLatch(1)
        val observer = MediaChanges(resolver, main) {
            calls.incrementAndGet()
            observed.countDown()
        }
        try {
            onMain {
                observer.start()
                repeat(100) { observer.onChange(false) }
            }
            await(observed)
            onMain {
                repeat(100) { observer.onChange(false) }
                observer.stop()
            }
            val timeout = CountDownLatch(1)
            main.postDelayed({ timeout.countDown() }, 650)
            await(timeout)
            assertEquals(1, calls.get())
        } finally {
            onMain { observer.stop() }
        }
    }

    @Test
    fun manyOwnedPhotoAndVideoRowsKeepCorrectAlbumCountsAcrossPages() {
        val folder = "DCIM/NuviaReliability-${System.nanoTime()}/"
        val kinds = listOf(MediaKind.IMAGE, MediaKind.VIDEO)
        try {
            // Empty, owned MediaStore rows exercise paging without allocating hundreds of media payloads.
            assertEquals(320, insertRows(folder, MediaKind.IMAGE, 320))
            assertEquals(96, insertRows(folder, MediaKind.VIDEO, 96))
            val repo = MediaRepository(resolver)
            val signal = CancellationSignal()
            val album = repo.albums(kinds, signal).single { it["name"] == folder.substringAfter('/').trimEnd('/') }
            assertEquals(416, album["count"])
            val key = AlbumKey(album["volume"] as String, album["bucket"] as String?)
            val seen = mutableSetOf<String>()
            var after: OrderKey? = null
            do {
                val page = repo.page(kinds, 48, after, key, signal, GallerySort.addedNewest)
                if (page.isEmpty()) break
                assertTrue(page.size <= 48)
                for (row in page) assertTrue(seen.add(row["uri"] as String))
                val tail = page.last()
                after = OrderKey(tail["orderValue"], tail["id"] as Long, tail["video"] as Boolean)
            } while (true)
            assertEquals(416, seen.size)
            assertEquals(320, repo.albums(listOf(MediaKind.IMAGE), signal)
                .single { it["bucket"] == key.bucket && it["volume"] == key.volume }["count"])
        } finally {
            for (kind in kinds) deleteOwnedFixtures(folder, kind)
        }
    }

    @Test
    fun corruptFormatsAndNonCanonicalUrisFailSafely() {
        val folder = "Pictures/NuviaCorrupt-${System.nanoTime()}/"
        val decoder = PhotoDecoder(resolver, context.resources)
        val fixtures = mapOf(
            "image/jpeg" to ("bad.jpg" to byteArrayOf(0xff.toByte(), 0xd8.toByte(), 0xff.toByte())),
            "image/png" to ("bad.png" to byteArrayOf(0x89.toByte(), 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a)),
            "image/webp" to ("bad.webp" to "RIFF0000WEBPVP8 ".toByteArray())
        )
        try {
            for ((mime, fixture) in fixtures) {
                val uri = resolver.insert(MediaKind.IMAGE.collection(MediaStore.VOLUME_EXTERNAL_PRIMARY), ContentValues().apply {
                    put(C.DISPLAY_NAME, fixture.first)
                    put(C.MIME_TYPE, mime)
                    put(C.RELATIVE_PATH, folder)
                    put(C.IS_PENDING, 1)
                })!!
                resolver.openOutputStream(uri)!!.use { it.write(fixture.second) }
                resolver.update(uri, ContentValues().apply { put(C.IS_PENDING, 0) }, null, null)
                assertNull(decoder.frame(uri, PhotoSize(500, 900), 1600, 1_100_000, CancellationSignal()))
                assertNull(decoder.preview(uri, CancellationSignal()))
            }
            val uri = "content://media/external_primary/images/media/"
            assertEquals(MediaKind.IMAGE, GalleryBridge.mediaKind(Uri.parse(uri + "10")))
            for (invalid in listOf("-1", "0", "010", "10?limit=1", "10/")) {
                assertNull(GalleryBridge.mediaKind(Uri.parse(uri + invalid)))
            }
            assertNull(GalleryBridge.mediaKind(Uri.parse("file:///example.jpg")))
        } finally {
            deleteOwnedFixtures(folder, MediaKind.IMAGE)
        }
    }

    private fun insertRows(folder: String, kind: MediaKind, count: Int): Int =
        resolver.bulkInsert(kind.collection(MediaStore.VOLUME_EXTERNAL_PRIMARY), Array(count) { index ->
            ContentValues().apply {
                put(C.DISPLAY_NAME, if (kind.video) "video-$index.mp4" else "photo-$index.jpg")
                put(C.MIME_TYPE, if (kind.video) "video/mp4" else "image/jpeg")
                put(C.RELATIVE_PATH, folder)
                put(C.IS_PENDING, 0)
            }
        })

    private fun deleteOwnedFixtures(folder: String, kind: MediaKind) {
        val collection = kind.collection(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        val ids = resolver.query(collection, arrayOf(C._ID), "${C.RELATIVE_PATH} = ?", arrayOf(folder), null)
            ?.use { cursor -> buildList { while (cursor.moveToNext()) add(cursor.getLong(0)) } }.orEmpty()
        for (id in ids) resolver.delete(ContentUris.withAppendedId(collection, id), null, null)
    }

    private fun onMain(action: () -> Unit) = instrumentation.runOnMainSync(action)

    private fun await(latch: CountDownLatch) = assertTrue("Timed out waiting for media work", latch.await(15, TimeUnit.SECONDS))

    private class ThumbnailResult : MethodChannel.Result {
        val done = CountDownLatch(1)
        var bytes: ByteArray? = null

        override fun success(result: Any?) {
            bytes = result as? ByteArray
            done.countDown()
        }

        override fun error(errorCode: String, errorMessage: String?, errorDetails: Any?) = error(errorCode)
        override fun notImplemented() = error("thumbnail not implemented")
    }
}
