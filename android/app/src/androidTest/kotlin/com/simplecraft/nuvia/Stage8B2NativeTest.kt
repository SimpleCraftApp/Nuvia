package com.simplecraft.nuvia

import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

@RunWith(AndroidJUnit4::class)
class Stage8B2NativeTest {
    private val instrumentation get() = InstrumentationRegistry.getInstrumentation()

    @Test fun startupTokenSurvivesRecreationAndRejectsOldChannelMessages() {
        val name = "test-startup-" + UUID.randomUUID()
        val root = instrumentation.targetContext
        val prefs = root.getSharedPreferences(name, Context.MODE_PRIVATE)
        val isolated = object : ContextWrapper(root) {
            override fun getSharedPreferences(name: String?, mode: Int) = prefs
        }
        var time = 1000L
        val armed = CountDownLatch(1)
        try {
            instrumentation.runOnMainSync {
                val previous = StartupRecorder(isolated, time) { time }
                previous.arm { if (it) armed.countDown() }
            }
            assertTrue(armed.await(3, TimeUnit.SECONDS))
            instrumentation.runOnMainSync {
                time += 500
                val recreated = StartupRecorder(isolated, time) { time }
                val id = requireNotNull(recreated.state()["sessionId"] as? String)
                assertFalse(recreated.mark("flutterFirstFrame", "stale"))
                time += 20
                assertTrue(recreated.mark("activityResumed"))
                assertTrue(recreated.mark("galleryAuthorized"))
                assertTrue(recreated.mark("flutterFirstFrame", id))
                assertTrue(recreated.mark("galleryContent", id))
                assertTrue(recreated.mark("firstVisibleThumbnail", id))
                assertEquals("complete", recreated.report()?.get("status"))
                assertNotNull(recreated.report()?.get("activityResumedMs"))
                time += 400
                val reopened = StartupRecorder(isolated, time) { time }
                assertFalse(reopened.state()["recording"] as Boolean)
                assertEquals(id, reopened.report()?.get("sessionId"))
                assertEquals("complete", reopened.report()?.get("status"))
            }
        } finally { root.deleteSharedPreferences(name) }
    }

    @Test fun launcherManifestHasExactlyOneDefaultAndTenAvailableAliases() {
        val context = instrumentation.targetContext
        val query = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setPackage(context.packageName)
        val active = context.packageManager.queryIntentActivities(query, 0)
        assertEquals(1, active.size)
        val all = context.packageManager.queryIntentActivities(query,
            android.content.pm.PackageManager.MATCH_DISABLED_COMPONENTS)
        assertEquals(LauncherIcon.entries.map { it.component(context).className }.toSet(),
            all.map { it.activityInfo.name }.toSet())
        assertTrue(all.all { it.activityInfo.targetActivity == MainActivity::class.java.name })
    }

    @Test fun interruptedLauncherChangeFinishesWithTheNewAliasOnly() {
        val context = instrumentation.targetContext
        val manager = context.packageManager
        val prefs = context.getSharedPreferences("nuvia_launcher_icon", Context.MODE_PRIVATE)
        val previous = LauncherIcons.selected(context)
        val desired = if (previous == LauncherIcon.Blue) LauncherIcon.Mint else LauncherIcon.Blue
        val previousStates = LauncherIcon.entries.associateWith { manager.getComponentEnabledSetting(it.component(context)) }
        val previousSelected = prefs.getString("selected", null)
        val previousPending = prefs.getString("pending", null)
        val query = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setPackage(context.packageName)
        try {
            assertTrue(prefs.edit().putString("pending", desired.name).commit())
            manager.setComponentEnabledSetting(desired.component(context),
                android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                android.content.pm.PackageManager.DONT_KILL_APP)
            LauncherIcons.reconcile(context)
            val deadline = android.os.SystemClock.uptimeMillis() + 4_000
            while (prefs.getString("pending", null) != null && android.os.SystemClock.uptimeMillis() < deadline) {
                android.os.SystemClock.sleep(30)
            }
            assertNull(prefs.getString("pending", null))
            assertEquals(desired, LauncherIcons.selected(context))
            assertEquals(listOf(desired.component(context).className),
                manager.queryIntentActivities(query, 0).map { it.activityInfo.name })
        } finally {
            val ordered = listOf(previous) + LauncherIcon.entries.filter { it != previous }
            for (icon in ordered) {
                manager.setComponentEnabledSetting(icon.component(context), previousStates.getValue(icon),
                    android.content.pm.PackageManager.DONT_KILL_APP)
            }
            prefs.edit().putString("selected", previousSelected).putString("pending", previousPending).commit()
        }
    }

    @Test fun cancelledWallpaperKeepsTheConfirmedCopyAndSuccessReplacesIt() {
        val context = instrumentation.targetContext
        val isolate = "test-wallpaper-" + UUID.randomUUID()
        val prefs = context.getSharedPreferences(isolate, Context.MODE_PRIVATE)
        val folder = java.io.File(context.cacheDir, isolate).apply { mkdirs() }
        val isolated = object : ContextWrapper(context) {
            override fun getApplicationContext(): Context = this
            override fun getNoBackupFilesDir(): java.io.File = folder
            override fun getSharedPreferences(name: String?, mode: Int) = prefs
        }
        val directory = java.io.File(folder, "video-wallpaper").apply { mkdirs() }
        fun fixture(): Pair<String, java.io.File> {
            val id = UUID.randomUUID().toString()
            return id to java.io.File(directory, id + ".video").apply { writeBytes(byteArrayOf(1, 2, 3)) }
        }
        try {
            val assets = WallpaperAssets(isolated)
            val (active, oldFile) = fixture()
            val (candidate, cancelledFile) = fixture()
            prefs.edit().putString(WallpaperAssets.ACTIVE, active).putString(WallpaperAssets.PENDING, candidate).commit()
            assertTrue(assets.finish(candidate, confirmed = false))
            assertFalse(cancelledFile.exists())
            assertTrue(oldFile.exists())
            assertEquals(active, assets.read(preview = false)?.id)
            val (applied, appliedFile) = fixture()
            prefs.edit().putString(WallpaperAssets.PENDING, applied).commit()
            assertTrue(assets.finish(applied, confirmed = true))
            assertFalse(oldFile.exists())
            assertTrue(appliedFile.exists())
            assertEquals(applied, assets.read(preview = false)?.id)
        } finally {
            folder.walkBottomUp().forEach { it.delete() }
            context.deleteSharedPreferences(isolate)
        }
    }

    @Test fun wallpaperPreviewOnlyAcceptsPublicMediaStoreIdentity() {
        val forbidden = listOf("nuvia-private:/media", "file:///sdcard/photo.jpg",
            "content://com.simplecraft.nuvia.publicshares/wallpaper.jpg", "https://example.org/video.mp4")
        for (value in forbidden) assertNull(WallpaperPreviewActivity.readInput(Intent().setData(Uri.parse(value))))
        val photo = WallpaperPreviewActivity.readInput(Intent()
            .setData(Uri.parse("content://media/external_primary/images/media/20"))
            .putExtra("added", 100L))
        assertNotNull(photo)
        assertFalse(requireNotNull(photo).video)
        assertEquals(100L, photo.identity.added)
    }
}
