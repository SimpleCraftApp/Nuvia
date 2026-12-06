package com.simplecraft.nuvia

import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PhotoResourceOwnershipTest {
    @Test fun releasedViewerDropsFramesAndClosesItsSourceOnlyOnce() {
        val instrument = InstrumentationRegistry.getInstrumentation()
        instrument.runOnMainSync {
            val context = instrument.targetContext
            val base = Bitmap.createBitmap(2, 2, Bitmap.Config.ARGB_8888)
            val refined = Bitmap.createBitmap(4, 4, Bitmap.Config.ARGB_8888)
            var releases = 0
            val original = PhotoFrame(BitmapDrawable(context.resources, base), PhotoSize(4, 4),
                "image/jpeg", releaseSource = { releases++ })
            val picture = ZoomPicture(context, original, PhotoZoom()) {}
            try {
                picture.showDetail(PhotoDetail.Frame(
                    PhotoFrame(BitmapDrawable(context.resources, refined), PhotoSize(4, 4), "image/jpeg")))
                assertTrue(picture.hasRefinedFrame)
                picture.releaseMedia()
                picture.clearDetail(releaseFrame = true)
                picture.releaseMedia()
                assertNull(picture.frame)
                assertNull(picture.drawable)
                assertFalse(picture.hasRefinedFrame)
                assertEquals(1, releases)
                // Published or shared frames may still be referenced by a renderer.
                assertFalse(base.isRecycled)
                assertFalse(refined.isRecycled)
            } finally {
                picture.releaseMedia()
                base.recycle()
                refined.recycle()
            }
        }
    }

    @Test fun currentViewerRequestCancelsRunningInputAndSkipsTheQueuedObsoleteDecode() {
        val job = LatestViewerJob()
        val started = java.util.concurrent.CountDownLatch(1)
        val cancelled = java.util.concurrent.CountDownLatch(1)
        val release = java.util.concurrent.CountDownLatch(1)
        val latest = java.util.concurrent.CountDownLatch(1)
        val obsolete = java.util.concurrent.atomic.AtomicBoolean()
        try {
            job.run { signal ->
                signal.setOnCancelListener { cancelled.countDown() }
                started.countDown()
                release.await(5, java.util.concurrent.TimeUnit.SECONDS)
            }
            assertTrue(started.await(5, java.util.concurrent.TimeUnit.SECONDS))
            job.run { obsolete.set(true) }
            job.run { latest.countDown() }
            assertTrue(cancelled.await(5, java.util.concurrent.TimeUnit.SECONDS))
            release.countDown()
            assertTrue(latest.await(5, java.util.concurrent.TimeUnit.SECONDS))
            assertFalse(obsolete.get())
        } finally {
            release.countDown()
            job.close()
        }
    }

    @Test fun discardedTilesRecycleOnlyNeverDisplayedBitmaps() {
        val displayed = Bitmap.createBitmap(2, 2, Bitmap.Config.ARGB_8888)
        val unpublished = Bitmap.createBitmap(2, 2, Bitmap.Config.ARGB_8888)
        try {
            val existing = PhotoTile(0, 0, 2, 2)
            val newTile = PhotoTile(2, 0, 4, 2)
            val old = PhotoLayer(PhotoSize(4, 2), PhotoOrientation(1), PhotoTilePlan(1, listOf(existing)),
                listOf(DecodedPhotoTile(existing, displayed)))
            val pending = old.copy(plan = PhotoTilePlan(1, listOf(existing, newTile)),
                tiles = old.tiles + DecodedPhotoTile(newTile, unpublished))
            PhotoDetail.Tiles(pending).discardUnpublished(old)
            assertFalse(displayed.isRecycled)
            assertTrue(unpublished.isRecycled)
        } finally {
            displayed.recycle()
            if (!unpublished.isRecycled) unpublished.recycle()
        }
    }

    @Test fun independentlyOpenedCodecReusesDisplayedTilesAndRejectsCancelledWork() {
        val app = InstrumentationRegistry.getInstrumentation().targetContext
        val image = File.createTempFile("photo-ownership", ".jpg", app.cacheDir)
        var first: PhotoDetail.Tiles? = null
        try {
            val dimensions = PhotoSize(768, 768)
            val bitmap = Bitmap.createBitmap(dimensions.width, dimensions.height, Bitmap.Config.ARGB_8888)
            try {
                image.outputStream().use { assertTrue(bitmap.compress(Bitmap.CompressFormat.JPEG, 90, it)) }
            } finally {
                bitmap.recycle()
            }
            fun open() = requireNotNull(PhotoRegion.open(
                ParcelFileDescriptor.open(image, ParcelFileDescriptor.MODE_READ_ONLY), dimensions, null))
            val viewport = PhotoViewport(PhotoRect(0.0, 0.0, 1.0, 1.0), 1.0)
            val visible = open().use { requireNotNull(it.detail(viewport, 8, null, CancellationSignal())) }
            first = visible
            open().use { decoder ->
                assertTrue(visible.layer.tiles.size in 1..8)
                assertSame(visible.layer, decoder.detail(viewport, 8, visible.layer, CancellationSignal())?.layer)
                val cancelled = CancellationSignal().apply { cancel() }
                assertNull(decoder.detail(viewport, 8, visible.layer, cancelled))
                assertTrue(visible.layer.tiles.none { it.bitmap.isRecycled })
            }
        } finally {
            first?.discardUnpublished(null)
            image.delete()
        }
    }
}
