package com.simplecraft.nuvia

import android.Manifest
import android.content.ContentValues
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.CancellationSignal
import android.os.SystemClock
import android.provider.MediaStore
import android.provider.MediaStore.MediaColumns as C
import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.UUID
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class StorageToolsInstrumentedTest {
    @Test fun commonPrefixUsesOneFullReadPerDistinctFileAndKeepsExactCopies() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val cache = File(context.cacheDir, "duplicate-scaling-${UUID.randomUUID()}")
        val scratch = File(cache, "duplicate-review")
        val input = List(1002) { i ->
            StorageItem(FavoriteIdentity("content://media/external_primary/video/media/$i", 1, 2),
                "$i", 8196L, 3, null, "Movies/Test/", 3500, 16, 12)
        }
        val opens = IntArray(input.size)
        val detector = DuplicateScan({ _, visit -> input.forEach { visit(it) } }, scratch) { item, _ ->
            val i = item.name.toInt()
            opens[i]++
            val payload = ByteArray(8196)
            val contentId = if (i >= 1000) 713 else i
            java.nio.ByteBuffer.wrap(payload).putInt(8192, contentId)
            payload.inputStream()
        }
        try {
            val result = detector.run(CancellationSignal()) {}
            try {
                val removable = RemovableCache(cache)
                assertTrue(removable.orphanIndexes().isEmpty())
                assertEquals(2, result.copies)
                assertEquals(input[713], result.keeper(input[1000]))
                assertEquals(input[713], result.keeper(input[1001]))
                assertNull(result.keeper(input[713]))
                assertTrue(opens.take(1000).withIndex().filter { it.index != 713 }.all { it.value == 2 })
                assertEquals(4, opens[713])
            } finally {
                result.close()
            }
            assertTrue(scratch.listFiles().orEmpty().isEmpty())
            val cancelled = CancellationSignal()
            assertThrows(android.os.OperationCanceledException::class.java) {
                detector.run(cancelled) { if (it == input.size) cancelled.cancel() }
            }
            assertTrue(scratch.listFiles().orEmpty().isEmpty())
        } finally {
            cache.deleteRecursively()
        }
    }

    @Test fun scansBeyond256CopiesAndPreservesVideoSnapshotAcrossPages() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val scratch = File(context.cacheDir, "duplicate-benchmark-${UUID.randomUUID()}")
        val photo = ByteArray(4096) { 1 }
        val video = ByteArray(12288) { 2 }
        val input = (0 until 5000).map { i ->
            val isVideo = i < 320
            val kind = if (isVideo) "video" else "images"
            val size = if (isVideo) video.size else if (i < 640) photo.size else 2048 - i / 8
            StorageItem(FavoriteIdentity("content://media/external_primary/$kind/media/$i", 1, 2),
                "fixture-$i", size.toLong(), 3, null, "Pictures/Test/", if (isVideo) 3500 else null, 16, 12)
        }
        val detector = DuplicateScan({ _, visit -> input.forEach { visit(it) } }, scratch) { item, _ ->
            val id = item.name.substringAfter('-').toInt()
            when {
                id < 320 -> video.inputStream()
                id < 640 -> photo.inputStream()
                else -> throw java.io.FileNotFoundException()
            }
        }
        val start = SystemClock.elapsedRealtimeNanos()
        val result = detector.run(CancellationSignal()) {}
        try {
            assertEquals(638, result.copies)
            assertEquals(319L * (photo.size + video.size), result.bytes)
            assertEquals(input.first(), result.keeper(input[319]))
            assertNull(result.keeper(input[319].copy(duration = null)))
            assertNull(result.keeper(input.first()))
            var count = 0
            var end = 0L
            do {
                val page = result.page(end)
                end = page["next"] as Long
                count += (page["groups"] as List<*>).sumOf { (it as List<*>).size - 1 }
            } while (page["more"] == true)
            assertEquals(638, count)
            Log.i("NuviaSettingsTest", "duplicateMixed5000Us=${(SystemClock.elapsedRealtimeNanos() - start) / 1000}")
        } finally {
            result.close()
            scratch.delete()
        }
    }

    @Test fun similarPhotosUsesProviderThumbnailsAndReleasesCancelledReview() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val resolver = context.contentResolver
        val source = MediaKind.IMAGE.collection(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        val fixture = UUID.randomUUID().toString()
        val created = mutableListOf<Uri>()
        val scratch = File(context.cacheDir, "similar-$fixture")
        val media = StorageMedia(context) { listOf(MediaKind.IMAGE) }
        val signal = CancellationSignal()
        val image = Bitmap.createBitmap(256, 192, Bitmap.Config.ARGB_8888)
        try {
            val rows = listOf(95, 50, 80).mapIndexed { index, quality ->
                val uri = requireNotNull(resolver.insert(source, ContentValues().apply {
                    put(C.DISPLAY_NAME, "sample-$index.jpg")
                    put(C.RELATIVE_PATH, "Pictures/$fixture/")
                    put(C.MIME_TYPE, "image/jpeg")
                    put(C.IS_PENDING, 1)
                }))
                created += uri
                for (x in 0 until 256) for (y in 0 until 192) {
                    val gray = if (index == 2) x else 255 - x
                    image.setPixel(x, y, Color.rgb(gray, gray, gray))
                }
                requireNotNull(resolver.openOutputStream(uri)).use {
                    check(image.compress(Bitmap.CompressFormat.JPEG, quality, it))
                }
                resolver.update(uri, ContentValues().apply { put(C.IS_PENDING, 0) }, null, null)
                val probe = StorageItem(FavoriteIdentity(uri.toString(), null, null), "", 0L, 0L, null, "")
                requireNotNull(media.current(probe, false, signal))
            }
            val detector = DuplicateScan({ _, visit -> rows.forEach { visit(it) } }, resolver, scratch)
            val result = detector.similar(resolver, signal) {}
            try {
                assertTrue(result.similar)
                assertEquals(1, result.copies)
                assertEquals(rows.first(), result.keeper(rows[1]))
                assertNull(result.keeper(rows.last()))
                assertNull(result.keeper(rows[1].copy(bytes = 1)))
            } finally {
                result.close()
            }
            assertThrows(android.os.OperationCanceledException::class.java) {
                detector.similar(resolver, signal) { if (it == 2) signal.cancel() }
            }
            assertTrue(scratch.listFiles().orEmpty().isEmpty())
        } finally {
            image.recycle()
            created.forEach { resolver.delete(it, null, null) }
            scratch.delete()
        }
    }

    @Test fun readsDeviceCapacityAndVerifiesOnlyDisposableMedia() {
        val instrument = InstrumentationRegistry.getInstrumentation()
        val context = instrument.targetContext
        val resolver = context.contentResolver
        val source = MediaKind.IMAGE.collection(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        val fixture = UUID.randomUUID().toString()
        val created = mutableListOf<Uri>()
        val scratch = File(context.cacheDir, "storage-test-$fixture")
        val media = StorageMedia(context) { listOf(MediaKind.IMAGE) }
        val signal = CancellationSignal()
        val image = Bitmap.createBitmap(16, 12, Bitmap.Config.ARGB_8888)
        val bytes = ByteArrayOutputStream().use {
            image.eraseColor(Color.GREEN)
            check(image.compress(Bitmap.CompressFormat.JPEG, 90, it))
            it.toByteArray()
        }
        image.recycle()
        instrument.uiAutomation.adoptShellPermissionIdentity(Manifest.permission.ACCESS_MEDIA_LOCATION)
        try {
            val rows = (1..2).map { index ->
                val uri = requireNotNull(resolver.insert(source, ContentValues().apply {
                    put(C.DISPLAY_NAME, "copy-$index.jpg")
                    put(C.RELATIVE_PATH, "Pictures/$fixture/")
                    put(C.MIME_TYPE, "image/jpeg")
                    put(C.IS_PENDING, 1)
                }))
                created += uri
                requireNotNull(resolver.openOutputStream(uri)).use { it.write(bytes) }
                resolver.update(uri, ContentValues().apply { put(C.IS_PENDING, 0) }, null, null)
                val probe = StorageItem(FavoriteIdentity(uri.toString(), null, null), "", 0L, 0L, null, "")
                requireNotNull(media.current(probe, false, signal))
            }
            val start = SystemClock.elapsedRealtimeNanos()
            val first = media.stats(signal)
            val cold = SystemClock.elapsedRealtimeNanos() - start
            val again = SystemClock.elapsedRealtimeNanos()
            val second = media.stats(signal)
            val warm = SystemClock.elapsedRealtimeNanos() - again
            assertTrue(first["total"] as Long >= first["available"] as Long)
            assertTrue(first["photos"] as Long >= bytes.size * 2L)
            assertEquals(first["photos"], second["photos"])
            val detector = DuplicateScan({ _, visit -> rows.forEach { visit(it) } }, resolver, scratch)
            val before = SystemClock.elapsedRealtimeNanos()
            val matches = detector.run(signal) {}
            val elapsed = SystemClock.elapsedRealtimeNanos() - before
            assertEquals(rows.first(), matches.keeper(rows.last()))
            assertEquals(1, matches.copies)
            matches.close()
            assertTrue(scratch.listFiles().orEmpty().isEmpty())
            Log.i("NuviaSettingsTest", "api=${Build.VERSION.SDK_INT} statsColdUs=${cold / 1000} statsWarmUs=${warm / 1000} duplicatePairUs=${elapsed / 1000} fixtureBytes=${bytes.size}")
            if (Build.VERSION.SDK_INT >= 30) {
                // Only the URI created by this test is modified. The app uses Android consent for user files.
                val own = rows.last()
                resolver.update(own.uri, ContentValues().apply { put(C.IS_TRASHED, 1) }, null, null)
                assertNull(media.current(own, false, signal))
                val trashed = requireNotNull(media.current(own, true, signal))
                assertEquals(trashed, media.currentBin(own.identity, signal))
                assertNull(media.currentBin(own.identity.copy(added = Long.MIN_VALUE), signal))
                val thumb = runCatching { resolver.loadThumbnail(own.uri, android.util.Size(64, 64), signal) }.getOrNull()
                if (thumb != null) {
                    assertTrue(thumb.width <= 64 && thumb.height <= 64)
                    thumb.recycle()
                }
                assertTrue(media.list(true, 2000, 0, signal).any { it.uri == own.uri })
                val matchTrash = android.os.Bundle().apply {
                    putInt(MediaStore.QUERY_ARG_MATCH_TRASHED, MediaStore.MATCH_ONLY)
                }
                resolver.update(trashed.uri, ContentValues().apply { put(C.IS_TRASHED, 0) }, matchTrash)
                assertNotNull(media.current(own, false, signal))
                assertNull(media.currentBin(own.identity, signal))
            }
        } finally {
            created.forEach { uri ->
                if (Build.VERSION.SDK_INT >= 30) {
                    resolver.delete(uri, android.os.Bundle().apply {
                        putInt(MediaStore.QUERY_ARG_MATCH_TRASHED, MediaStore.MATCH_INCLUDE)
                    })
                } else resolver.delete(uri, null, null)
            }
            scratch.delete()
            instrument.uiAutomation.dropShellPermissionIdentity()
        }
    }
}
