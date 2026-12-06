package com.simplecraft.nuvia

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.exifinterface.media.ExifInterface
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PublicViewerSettingsTest {
    @Test fun bookmarkAndDefaultsPersistAndDisablingMemoryClearsOldPositions() {
        val context = InstrumentationRegistry.getInstrumentation().context
        val options = PublicViewerOptions(context)
        val item = FavoriteIdentity("content://media/external_primary/video/media/12345", 50, 4)
        try {
            assertTrue(options.set("remember", true))
            assertTrue(options.set("speed", 1.5))
            assertTrue(options.set("crop", true))
            assertTrue(options.set("muted", true))
            assertTrue(options.set("repeat", true))
            assertTrue(options.set("autoplay", true))
            assertTrue(options.set("sanitizeShare", true))
            assertFalse(options.set("speed", 9.0))
            options.save(item, 1234)
            val reopened = PublicViewerOptions(context)
            assertEquals(1234L, reopened.position(item))
            assertEquals(0L, reopened.position(item.copy(generation = 5)))
            assertEquals(1.5f, reopened.defaults().speed, 0f)
            assertEquals(VideoFit.CROP, reopened.defaults().fit)
            assertTrue(reopened.defaults().muted && reopened.autoplay && reopened.repeat && reopened.sanitizeShare)
            assertTrue(reopened.set("remember", false))
            assertTrue(reopened.set("remember", true))
            assertEquals(0L, reopened.position(item))
        } finally {
            context.deleteSharedPreferences("public_viewer_options")
            context.deleteSharedPreferences("public_video_bookmarks")
        }
    }

    @Test fun realJpegRetainsPixelsAndOrientationWithoutGps() {
        val cache = InstrumentationRegistry.getInstrumentation().targetContext.cacheDir
        check(cache.isDirectory || cache.mkdirs())
        val dir = java.nio.file.Files.createTempDirectory(cache.toPath(), "jpeg-share-test-").toFile()
        val original = File(dir, "synthetic.jpg")
        val clean = File(dir, "sanitized.jpg")
        try {
            val image = Bitmap.createBitmap(16, 8, Bitmap.Config.ARGB_8888)
            image.eraseColor(android.graphics.Color.MAGENTA)
            original.outputStream().use { assertTrue(image.compress(Bitmap.CompressFormat.JPEG, 88, it)) }
            ExifInterface(original).apply {
                setLatLong(12.5, -27.25)
                setAttribute(ExifInterface.TAG_ORIENTATION, "6")
                saveAttributes()
            }
            original.inputStream().use { input ->
                clean.outputStream().use { output -> PublicJpeg.copy(input, output, 6) }
            }
            assertTrue(BitmapFactory.decodeFile(original.path).sameAs(BitmapFactory.decodeFile(clean.path)))
            assertNotNull(ExifInterface(original).latLong)
            val tags = ExifInterface(clean)
            assertNull(tags.latLong)
            assertEquals(6, tags.getAttributeInt(ExifInterface.TAG_ORIENTATION, 1))
        } finally {
            original.delete()
            clean.delete()
            dir.delete()
        }
    }
}
