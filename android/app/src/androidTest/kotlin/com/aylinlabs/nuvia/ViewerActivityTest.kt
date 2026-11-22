package com.aylinlabs.nuvia

import android.Manifest
import android.content.ContentValues
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import android.provider.MediaStore
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.TextView
import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ViewerActivityTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context get() = instrumentation.targetContext
    private val resolver get() = context.contentResolver

    @Test
    fun realAlbumPagingSurvivesBackgroundAndRecreationAndUsesSystemBack() {
        val permissions = if (Build.VERSION.SDK_INT >= 33) {
            listOf(Manifest.permission.READ_MEDIA_IMAGES, Manifest.permission.READ_MEDIA_VIDEO)
        } else listOf(Manifest.permission.READ_EXTERNAL_STORAGE)
        permissions.forEach { instrumentation.uiAutomation.grantRuntimePermission(context.packageName, it) }
        val folder = "DCIM/NuviaViewerTest-${System.nanoTime()}/"
        val first = insert(folder, "a-match.jpg", false, Color.RED)
        val excluded = insert(folder, "ab-excluded.jpg", false, Color.GREEN)
        val middle = insert(folder, "b-match.mp4", true, null)
        val last = insert(folder, "c-match.jpg", false, Color.BLUE)
        val foreign = insert(folder.replace("DCIM/", "DCIM/Other-"), "aa-match.jpg", false, Color.GREEN)
        try {
            val album = resolver.query(first, arrayOf(MediaStore.MediaColumns.BUCKET_ID), null, null, null)!!.use {
                assertTrue(it.moveToFirst())
                AlbumKey(MediaStore.VOLUME_EXTERNAL_PRIMARY, it.getString(0))
            }
            val item = ViewerMedia.parse(first.toString(), "a-match.jpg", GallerySort.nameAscending)!!
            val launch = ViewerLaunch(GallerySort.nameAscending, album, item, MediaFilter(search = "-match"))
            ActivityScenario.launch<MediaViewerActivity>(launch.intent(context)).use { scenario ->
                await(scenario) { pager(it)?.picture?.drawable != null && canGoForward(it) }
                scenario.onActivity {
                    assertFalse(descendants(it.window.decorView).filterIsInstance<TextView>().any { label -> label.text == "Back" })
                    assertTrue(pager(it)!!.performAccessibilityAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD, null))
                }
                await(scenario) { pager(it)?.contentDescription == "Video viewer" && canGoForward(it) }
                await(scenario) { activity ->
                    descendants(activity.window.decorView).filterIsInstance<TextView>()
                        .any { it.text.toString().contains("unavailable or unsupported") }
                }
                scenario.onActivity {
                    assertTrue(pager(it)!!.performAccessibilityAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD, null))
                }
                await(scenario) { pager(it)?.contentDescription == "Photo viewer" && pager(it)?.picture?.drawable != null && canGoBack(it) }
                scenario.onActivity { assertFalse(canGoForward(it)) }
                await(scenario) { favoriteButton(it, "Add to Favorites")?.isEnabled == true }
                scenario.onActivity { assertTrue(favoriteButton(it, "Add to Favorites")!!.performClick()) }
                await(scenario) { favoriteButton(it, "Remove from Favorites")?.isEnabled == true }

                scenario.moveToState(Lifecycle.State.CREATED)
                assertEquals(Lifecycle.State.CREATED, scenario.state)
                scenario.moveToState(Lifecycle.State.RESUMED)
                await(scenario) { pager(it)?.picture?.drawable != null }
                scenario.recreate()
                await(scenario) { pager(it)?.picture?.drawable != null && canGoBack(it) }
                scenario.onActivity { assertFalse(canGoForward(it)) }

                await(scenario) { favoriteButton(it, "Remove from Favorites")?.isEnabled == true }
                scenario.onActivity { assertTrue(favoriteButton(it, "Remove from Favorites")!!.performClick()) }
                await(scenario) { favoriteButton(it, "Add to Favorites")?.isEnabled == true }

                instrumentation.sendKeyDownUpSync(KeyEvent.KEYCODE_BACK)
                val deadline = SystemClock.uptimeMillis() + 5000
                while (scenario.state != Lifecycle.State.DESTROYED && SystemClock.uptimeMillis() < deadline) {
                    SystemClock.sleep(50)
                }
                assertEquals(Lifecycle.State.DESTROYED, scenario.state)
            }
        } finally {
            listOf(first, middle, last, foreign, excluded).forEach { resolver.delete(it, null, null) }
        }
    }

    private fun insert(folder: String, name: String, video: Boolean, color: Int?): Uri {
        val collection = if (video) MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
            else MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        val uri = resolver.insert(collection, ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, name)
            put(MediaStore.MediaColumns.MIME_TYPE, if (video) "video/mp4" else "image/jpeg")
            put(MediaStore.MediaColumns.RELATIVE_PATH, folder)
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        })!!
        resolver.openOutputStream(uri)!!.use { output ->
            if (color == null) {
                output.write("deliberately unsupported video".toByteArray())
            } else {
                val bitmap = Bitmap.createBitmap(64, 40, Bitmap.Config.ARGB_8888)
                try {
                    bitmap.eraseColor(color)
                    assertTrue(bitmap.compress(Bitmap.CompressFormat.JPEG, 90, output))
                } finally {
                    bitmap.recycle()
                }
            }
        }
        resolver.update(uri, ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }, null, null)
        return uri
    }

    private fun await(scenario: ActivityScenario<MediaViewerActivity>, condition: (MediaViewerActivity) -> Boolean) {
        val deadline = SystemClock.uptimeMillis() + 10000
        do {
            var satisfied = false
            scenario.onActivity { satisfied = condition(it) }
            if (satisfied) return
            SystemClock.sleep(50)
        } while (SystemClock.uptimeMillis() < deadline)
        throw AssertionError("Viewer state did not arrive")
    }

    private fun canGoForward(activity: MediaViewerActivity): Boolean =
        pager(activity)?.createAccessibilityNodeInfo()?.actionList
            ?.any { it.id == AccessibilityNodeInfo.ACTION_SCROLL_FORWARD } == true

    private fun canGoBack(activity: MediaViewerActivity): Boolean =
        pager(activity)?.createAccessibilityNodeInfo()?.actionList
            ?.any { it.id == AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD } == true

    private fun favoriteButton(activity: MediaViewerActivity, description: String): View? =
        descendants(activity.window.decorView).firstOrNull { it.contentDescription == description }

    private fun pager(activity: MediaViewerActivity): ViewerPager? =
        descendants(activity.window.decorView).filterIsInstance<ViewerPager>().firstOrNull()

    private fun descendants(view: View): Sequence<View> = sequence {
        yield(view)
        if (view is ViewGroup) {
            for (index in 0 until view.childCount) yieldAll(descendants(view.getChildAt(index)))
        }
    }
}
