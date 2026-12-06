package com.simplecraft.nuvia

import android.content.ContentValues
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.provider.MediaStore.MediaColumns as C
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.flutter.plugin.common.MethodChannel
import java.util.UUID
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ThumbnailLoaderInstrumentedTest {
    @Test fun sparseAnimatedWebpDecodesTheFirstFrameWithoutReadingItsWholeSource() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val resolver = context.contentResolver
        val collection = MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        val uri = requireNotNull(resolver.insert(collection, ContentValues().apply {
            put(C.DISPLAY_NAME, "Nuvia-sparse-" + UUID.randomUUID() + ".webp")
            put(C.MIME_TYPE, "image/webp")
            put(C.RELATIVE_PATH, "Pictures/NuviaThumbnailTest/")
            put(C.IS_PENDING, 1)
        }))
        try {
            val length = 1_219_545_556L
            val bytes = android.util.Base64.decode(
                "UklGRoQAAABXRUJQVlA4WAoAAAACAAAABwAABwAAQU5JTQYAAAAAAAAAAABBTk1GKAAAAAAAAAAAAAcAAAcAAJYAAAJWUDhMDwAAAC8HwAEABxD9j/4HIqL/AQBBTk1GKAAAAAAAAAAAAAcAAAcAAJYAAABWUDhMDwAAAC8HwAEABxDR//4HIqL/AQA=",
                android.util.Base64.DEFAULT)
            java.nio.ByteBuffer.wrap(bytes).order(java.nio.ByteOrder.LITTLE_ENDIAN).putInt(4, (length - 8).toInt())
            requireNotNull(resolver.openFileDescriptor(uri, "rw")).use {
                android.system.Os.ftruncate(it.fileDescriptor, length)
                assertEquals(bytes.size, android.system.Os.pwrite(it.fileDescriptor, bytes, 0, bytes.size, 0L))
            }
            val routes = mutableListOf<String>()
            val bitmap = requireNotNull(PublicWebpThumbnail.decode(
                resolver, uri, 128, android.os.CancellationSignal(), routes::add))
            try {
                assertEquals(listOf("largeWebpCandidates", "boundedWebpInputs"), routes)
                assertEquals(8, bitmap.width)
                assertEquals(8, bitmap.height)
            } finally { bitmap.recycle() }
        } finally { resolver.delete(uri, null, null) }
    }

    @Test fun coalescedLoadSurvivesOneCancellationAndClearsOnMutationAndTrim() {
        val fixture = InstrumentationRegistry.getInstrumentation()
        val resolver = fixture.targetContext.contentResolver
        val gallery = MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        val uri = requireNotNull(resolver.insert(gallery, ContentValues().apply {
            put(C.DISPLAY_NAME, "Nuvia-thumbnail-" + UUID.randomUUID() + ".png")
            put(C.MIME_TYPE, "image/png")
            put(C.RELATIVE_PATH, "Pictures/NuviaThumbnailTest/")
            put(C.IS_PENDING, 1)
        }))
        val other = requireNotNull(resolver.insert(gallery, ContentValues().apply {
            put(C.DISPLAY_NAME, "Nuvia-thumbnail-" + UUID.randomUUID() + ".png")
            put(C.MIME_TYPE, "image/png")
            put(C.RELATIVE_PATH, "Pictures/NuviaThumbnailTest/")
            put(C.IS_PENDING, 1)
        }))
        val loader = ThumbnailLoader(resolver, Handler(Looper.getMainLooper()), lowRam = true)
        try {
            val image = Bitmap.createBitmap(512, 256, Bitmap.Config.ARGB_8888)
            try {
                image.eraseColor(Color.GREEN)
                requireNotNull(resolver.openOutputStream(uri)).use {
                    check(image.compress(Bitmap.CompressFormat.PNG, 100, it))
                }
                requireNotNull(resolver.openOutputStream(other)).use {
                    check(image.compress(Bitmap.CompressFormat.PNG, 100, it))
                }
            } finally { image.recycle() }
            resolver.update(uri, ContentValues().apply { put(C.IS_PENDING, 0) }, null, null)
            resolver.update(other, ContentValues().apply { put(C.IS_PENDING, 0) }, null, null)
            val key = ThumbnailLoader.Key(uri, 1, 128, 1)
            val otherKey = key.copy(uri = other)
            val first = Result()
            val visible = Result()
            fixture.runOnMainSync {
                loader.setForeground(false)
                loader.load(1, key, ThumbnailPriority.AHEAD, video = false, first)
                loader.load(2, key, ThumbnailPriority.VISIBLE, video = false, visible)
                loader.cancel(1)
            }
            assertNull(first.await())
            assertFalse(visible.completed())
            fixture.runOnMainSync { loader.setForeground(true) }
            val data = requireNotNull(visible.await())
            val unrelated = Result()
            fixture.runOnMainSync { loader.load(4, otherKey, ThumbnailPriority.VISIBLE, false, unrelated) }
            val unrelatedData = requireNotNull(unrelated.await())
            val decoded = BitmapFactory.decodeByteArray(data, 0, data.size)
            try {
                assertTrue(decoded.width <= 128)
                assertTrue(decoded.height <= 128)
                assertTrue(Color.green(decoded.getPixel(decoded.width / 2, decoded.height / 2)) > 200)
            } finally { decoded.recycle() }
            fixture.runOnMainSync {
                assertArrayEquals(data, loader.cached(key))
                assertNull(loader.cached(key.copy(generation = 2)))
                assertNull(loader.cached(key.copy(edge = 192)))
                loader.invalidate(uri)
                assertNull(loader.cached(key))
                assertArrayEquals(unrelatedData, loader.cached(otherKey))
            }
            val warmed = Result()
            fixture.runOnMainSync { loader.load(3, key, ThumbnailPriority.VISIBLE, video = false, warmed) }
            assertNotNull(warmed.await())
            fixture.runOnMainSync {
                assertTrue(loader.cachedBytes() > 0)
                loader.trimForBackground()
                assertNotNull(loader.cached(key))
                loader.invalidate(gallery)
                assertNull(loader.cached(key))
                assertNull(loader.cached(otherKey))
                loader.trim()
                assertEquals(0, loader.cachedBytes())
            }
        } finally {
            fixture.runOnMainSync { loader.close() }
            resolver.delete(uri, null, null)
            resolver.delete(other, null, null)
        }
    }

    private class Result : MethodChannel.Result {
        private val delivered = CountDownLatch(1)
        private var value: ByteArray? = null
        override fun success(result: Any?) {
            value = result as? ByteArray
            delivered.countDown()
        }
        override fun error(code: String, message: String?, details: Any?) = success(null)
        override fun notImplemented() = success(null)
        fun completed() = delivered.count == 0L
        fun await(): ByteArray? {
            check(delivered.await(10, TimeUnit.SECONDS))
            return value
        }
    }
}
