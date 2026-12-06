package com.simplecraft.nuvia

import android.content.ContentUris
import android.content.ContentValues
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.CancellationSignal
import android.os.SystemClock
import android.provider.MediaStore
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PhotoEditorActivityTest {
    @Test fun installsDecorAndEditsASyntheticCopyAcrossLaunches() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val resolver = context.contentResolver
        val images = MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        val source = requireNotNull(resolver.insert(
            images,
            ContentValues().apply {
                put(MediaStore.MediaColumns.RELATIVE_PATH, "Pictures/Nuvia test")
                put(MediaStore.MediaColumns.DISPLAY_NAME, "Editor fixture ${System.nanoTime()}.png")
                put(MediaStore.MediaColumns.MIME_TYPE, "image/png")
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }))
        var copy: Uri? = null
        fun editedCopies(): Set<Uri> {
            val filters = "${MediaStore.MediaColumns.OWNER_PACKAGE_NAME}=? AND " +
                "${MediaStore.MediaColumns.RELATIVE_PATH}=? AND ${MediaStore.MediaColumns.DISPLAY_NAME} LIKE ?"
            return requireNotNull(resolver.query(
                images, arrayOf(MediaStore.MediaColumns._ID), filters,
                arrayOf(context.packageName, "Pictures/Nuvia/", "Nuvia edit %.png"), null,
            )).use { rows ->
                buildSet { while (rows.moveToNext()) add(ContentUris.withAppendedId(images, rows.getLong(0))) }
            }
        }
        try {
            val bitmap = Bitmap.createBitmap(160, 100, Bitmap.Config.ARGB_8888)
            try {
                requireNotNull(resolver.openOutputStream(source)).use {
                    check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it))
                }
            } finally { bitmap.recycle() }
            resolver.update(source, ContentValues().apply {
                put(MediaStore.MediaColumns.IS_PENDING, 0)
            }, null, null)
            val original = requireNotNull(resolver.openInputStream(source)).use { it.readBytes() }
            val identity = requireNotNull(MediaRepository(resolver).favoriteIdentity(source, CancellationSignal()))
            val editor = PhotoEditorActivity.launch(context, identity)
            val previousCopies = editedCopies()
            ActivityScenario.launch<PhotoEditorActivity>(editor).use { scenario ->
                awaitPreview(scenario)
                scenario.recreate()
                awaitPreview(scenario)
                scenario.onActivity {
                    requireNotNull(button(it.window.decorView, "Cancel")).performClick()
                }
                awaitClosed(scenario)
            }
            assertEquals(previousCopies, editedCopies())
            ActivityScenario.launch<PhotoEditorActivity>(editor).use { scenario ->
                awaitPreview(scenario)
                scenario.onActivity { activity ->
                    val decor = activity.window.decorView
                    requireNotNull(button(decor, "4:3")).performClick()
                    requireNotNull(button(decor, "Rotate")).performClick()
                    requireNotNull(button(decor, "Right 90°")).performClick()
                }
                scenario.recreate()
                awaitPreview(scenario)
                scenario.onActivity {
                    requireNotNull(button(it.window.decorView, "Save a copy")).performClick()
                }
                awaitClosed(scenario)
                copy = (editedCopies() - previousCopies).single()
                assertNotEquals(source, copy)
                val size = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                requireNotNull(resolver.openInputStream(requireNotNull(copy))).use {
                    BitmapFactory.decodeStream(it, null, size)
                }
                assertEquals(100, size.outWidth)
                assertEquals(134, size.outHeight)
            }
            assertArrayEquals(original, requireNotNull(resolver.openInputStream(source)).use { it.readBytes() })
        } finally {
            copy?.let { resolver.delete(it, null, null) }
            resolver.delete(source, null, null)
        }
    }

    private fun awaitClosed(scenario: ActivityScenario<PhotoEditorActivity>) {
        val deadline = SystemClock.elapsedRealtime() + 5_000
        while (scenario.state != Lifecycle.State.DESTROYED && SystemClock.elapsedRealtime() < deadline) {
            SystemClock.sleep(25)
        }
        assertEquals(Lifecycle.State.DESTROYED, scenario.state)
    }

    private fun awaitPreview(scenario: ActivityScenario<PhotoEditorActivity>) {
        val deadline = SystemClock.elapsedRealtime() + 5_000
        while (SystemClock.elapsedRealtime() < deadline && scenario.state == Lifecycle.State.RESUMED) {
            var ready = false
            scenario.onActivity { ready = button(it.window.decorView, "Save a copy")?.isEnabled == true }
            if (ready) return
            SystemClock.sleep(25)
        }
        error("Editor preview did not become ready")
    }

    private fun button(root: View, label: String): Button? {
        if (root is Button && root.text.toString() == label) return root
        if (root is ViewGroup) for (index in 0 until root.childCount) {
            button(root.getChildAt(index), label)?.let { return it }
        }
        return null
    }
}
