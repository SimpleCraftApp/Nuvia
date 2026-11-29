package com.aylinlabs.nuvia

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
            assertEquals(listOf(rows), matches.groups)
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
