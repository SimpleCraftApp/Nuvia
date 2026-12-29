package com.simplecraft.nuvia

import android.Manifest
import android.content.ClipboardManager
import android.content.ComponentCallbacks2
import android.content.ContentValues
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.drawable.AnimatedImageDrawable
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.os.SystemClock
import android.provider.MediaStore
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.FrameLayout
import android.widget.TextView
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileDescriptor

@UnstableApi
@RunWith(AndroidJUnit4::class)
class ViewerActivityTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context get() = instrumentation.targetContext
    private val resolver get() = context.contentResolver

    @Test
    fun realAlbumPagingSurvivesBackgroundAndRecreationAndUsesSystemBack() {
        grantAccess()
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

    @Test
    fun cancelledDismissalAndRevokedMorphReleaseTheirSurfaces() {
        grantAccess()
        val folder = "DCIM/NuviaMotionTest-${System.nanoTime()}/"
        val uri = insert(folder, "swipe.jpg", false, Color.GREEN)
        val item = ViewerMedia.parse(uri.toString(), "swipe.jpg", GallerySort.nameAscending)!!
        val intent = ViewerLaunch(GallerySort.nameAscending, null, item).intent(context)
        try {
            ActivityScenario.launch<MediaViewerActivity>(intent).use { scenario ->
                await(scenario) { pager(it)?.picture?.drawable != null }
                scenario.onActivity { activity ->
                    val pager = requireNotNull(pager(activity))
                    val now = SystemClock.uptimeMillis()
                    val x = pager.width / 2f
                    val y = pager.height / 3f
                    fun send(action: Int, offset: Float, elapsed: Long) {
                        MotionEvent.obtain(now, now + elapsed, action, x, y + offset, 0).also { event ->
                            try { pager.onTouchEvent(event) } finally { event.recycle() }
                        }
                    }
                    send(MotionEvent.ACTION_DOWN, 0f, 0)
                    send(MotionEvent.ACTION_MOVE, pager.height * .15f, 64)
                    send(MotionEvent.ACTION_CANCEL, pager.height * .15f, 80)
                    assertEquals(0f, pager.dismissOffset, .01f)
                    assertEquals(1f, pager.dismissScale, .01f)
                    assertFalse(activity.isFinishing)
                }
                val bitmap = Bitmap.createBitmap(48, 32, Bitmap.Config.ARGB_8888)
                var revoked = false
                var completed = false
                lateinit var morph: ViewerMorph
                lateinit var root: FrameLayout
                var childCount = 0
                scenario.onActivity { activity ->
                    val pager = requireNotNull(pager(activity))
                    root = pager.parent as FrameLayout
                    childCount = root.childCount
                    val start = requireNotNull(ViewerOrigin.fromTile(pager, 0f))
                    morph = ViewerMorph(root)
                    assertTrue(morph.start(start, bitmap, closing = false, active = { !revoked }) {
                        completed = true
                    })
                    assertEquals(childCount + 1, root.childCount)
                    revoked = true
                }
                await(scenario) { !morph.playing }
                scenario.onActivity {
                    assertFalse(completed)
                    assertEquals(childCount, root.childCount)
                }
                scenario.moveToState(Lifecycle.State.CREATED)
                scenario.moveToState(Lifecycle.State.RESUMED)
                await(scenario) { pager(it)?.picture?.drawable != null }
            }
        } finally { resolver.delete(uri, null, null) }
    }

    @Test
    fun initialPhotoHasNoTransportEvenWithBothNeighbors() {
        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            val chrome = VideoViewerControls(context, reducedMotion = true, onClose = {}, onPlay = {},
                onMute = {}, onSpeed = {}, onOptions = {}, onOrientation = {}, onSeek = {}, onScrubbing = {})
            chrome.render(null, true, true, false, hasPrevious = true, hasNext = true)
            val transport = (0 until chrome.childCount).map { chrome.getChildAt(it) }
                .filterIsInstance<android.widget.HorizontalScrollView>().single()
            assertEquals(View.GONE, transport.visibility)
        }
    }

    @Test
    fun rotatedLargePhotoGetsVisibleDetailAndKeepsZoomAfterRecreation() {
        grantAccess()
        val folder = "DCIM/NuviaDetailTest-${System.nanoTime()}/"
        val file = File.createTempFile("nuvia-viewer-", ".jpg", context.cacheDir)
        val bitmap = Bitmap.createBitmap(4096, 1152, Bitmap.Config.ARGB_8888)
        try {
            bitmap.eraseColor(Color.RED)
            Canvas(bitmap).drawRect(2048f, 0f, 4096f, 1152f, Paint().apply { color = Color.BLUE })
            file.outputStream().use { check(bitmap.compress(Bitmap.CompressFormat.JPEG, 92, it)) }
        } finally {
            bitmap.recycle()
        }
        ExifInterface(file.path).apply {
            setAttribute(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_ROTATE_90.toString())
            saveAttributes()
        }
        val large = try {
            insertBytes(folder, "a-zoom.jpg", "image/jpeg", file.readBytes())
        } finally {
            file.delete()
        }
        val corrupt = insertBytes(folder, "b-zoom.jpg", "image/jpeg", "not a JPEG".toByteArray())
        val gif = insertBytes(folder, "c-zoom.gif", "image/gif", android.util.Base64.decode(
            "R0lGODlhAgABAIAAAP8AAAAA/yH/C05FVFNDQVBFMi4wAwEAAAAh+QQABQAAACwAAAAAAgABAAACAgQKACH5BAAFAAAALAAAAAACAAEAAAICTAoAOw==",
            android.util.Base64.DEFAULT
        ))
        try {
            val signal = CancellationSignal()
            val decoder = PhotoDecoder(resolver, context.resources)
            val frame = requireNotNull(decoder.frame(large, PhotoSize(600, 900), 2048, 2_200_000, signal))
            assertEquals(PhotoSize(1152, 4096), frame.source)
            assertTrue(frame.raster.pixels < frame.source.pixels)
            requireNotNull(decoder.openRegion(large, frame, signal)).use { region ->
                assertEquals(PhotoSize(4096, 1152), region.raw)
                val tile = requireNotNull(region.decode(PhotoTile(3200, 128, 3584, 512), 1))
                try {
                    assertEquals(384, tile.width)
                    assertTrue(Color.blue(tile.getPixel(180, 180)) > 200)
                } finally {
                    tile.recycle()
                }
            }
            val cancelled = CancellationSignal().apply { cancel() }
            assertEquals(null, decoder.frame(large, PhotoSize(600, 900), 2048, 2_200_000, cancelled))

            val album = resolver.query(large, arrayOf(MediaStore.MediaColumns.BUCKET_ID), null, null, null)!!.use {
                assertTrue(it.moveToFirst())
                AlbumKey(MediaStore.VOLUME_EXTERNAL_PRIMARY, it.getString(0))
            }
            val item = ViewerMedia.parse(large.toString(), "a-zoom.jpg", GallerySort.nameAscending)!!
            ActivityScenario.launch<MediaViewerActivity>(ViewerLaunch(GallerySort.nameAscending, album, item).intent(context)).use { scenario ->
                await(scenario) { pager(it)?.picture?.width?.let { w -> w > 0 } == true && canGoForward(it) }
                scenario.onActivity {
                    val view = requireNotNull(pager(it))
                    val photo = requireNotNull(view.picture)
                    val now = SystemClock.uptimeMillis()
                    val x = view.width * .5f
                    val y = view.height * .5f
                    event(view, now-420, now-420, MotionEvent.ACTION_DOWN, x, y)
                    event(view, now-420, now-400, MotionEvent.ACTION_UP, x, y)
                    event(view, now-310, now-310, MotionEvent.ACTION_DOWN, x, y)
                    event(view, now-310, now-260, MotionEvent.ACTION_MOVE, x, y*1.5f)
                    val enlarged = photo.state.scale
                    assertTrue(enlarged > 1.0)
                    event(view, now-310, now-200, MotionEvent.ACTION_MOVE, x, y*.8f)
                    event(view, now-310, now-150, MotionEvent.ACTION_UP, x, y)
                    assertFalse(photo.zoomed)
                    assertEquals(0f, view.dismissOffset, .01f)
                    pinch(view)
                    assertTrue(photo.zoomed)
                    photo.doubleTap(x, y)
                    assertFalse(photo.zoomed)
                }
                scenario.onActivity { doubleTap(requireNotNull(pager(it))) }
                await(scenario) { pager(it)?.picture?.let { photo -> photo.zoomed && photo.tileCount > 0 } == true }

                lateinit var panned: PhotoZoom
                scenario.onActivity {
                    val view = requireNotNull(pager(it))
                    val picture = requireNotNull(view.picture)
                    val before = picture.state
                    dragDown(view)
                    panned = picture.state
                    assertTrue(panned.center.y < before.center.y)
                }
                scenario.recreate()
                await(scenario) { pager(it)?.picture?.let { photo -> photo.zoomed && photo.tileCount > 0 } == true }
                scenario.onActivity {
                    val view = requireNotNull(pager(it))
                    val restored = requireNotNull(view.picture).state
                    assertEquals(panned.scale, restored.scale, .001)
                    assertEquals(panned.center.y, restored.center.y, .001)
                    doubleTap(view)
                }
                await(scenario) { pager(it)?.picture?.zoomed == false && canGoForward(it) }
                scenario.onActivity { swipeLeft(requireNotNull(pager(it))) }
                await(scenario) { activity ->
                    descendants(activity.window.decorView).filterIsInstance<TextView>()
                        .any { it.text.toString().contains("unavailable or unsupported") } && canGoForward(activity)
                }
                scenario.onActivity { swipeLeft(requireNotNull(pager(it))) }
                await(scenario) { pager(it)?.picture?.drawable is AnimatedImageDrawable }
                scenario.onActivity { doubleTap(requireNotNull(pager(it))) }
                await(scenario) { pager(it)?.picture?.let { photo ->
                    photo.zoomed && photo.tileCount == 0 && photo.drawable is AnimatedImageDrawable
                } == true }
            }
        } finally {
            listOf(large, corrupt, gif).forEach { resolver.delete(it, null, null) }
        }
    }

    @Test
    fun largePngRegionsKeepScreenshotTransparency() {
        val bitmap = Bitmap.createBitmap(3072, 1024, Bitmap.Config.ARGB_8888)
        val bytes = try {
            Canvas(bitmap).drawRect(1536f, 0f, 3072f, 1024f, Paint().apply { color = Color.GREEN })
            ByteArrayOutputStream().use {
                check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it))
                it.toByteArray()
            }
        } finally {
            bitmap.recycle()
        }
        val uri = insertBytes("Pictures/NuviaPngTest-${System.nanoTime()}/", "large-screenshot.png", "image/png", bytes)
        try {
            val decoder = PhotoDecoder(resolver, context.resources)
            val signal = CancellationSignal()
            val frame = requireNotNull(decoder.frame(uri, PhotoSize(600, 900), 2048, 2_200_000, signal))
            assertEquals(PhotoSize(3072, 1024), frame.source)
            assertTrue(frame.raster.width < frame.source.width)
            requireNotNull(decoder.openRegion(uri, frame, signal)).use { region ->
                val tile = requireNotNull(region.decode(PhotoTile(1152, 128, 1920, 896), 2))
                try {
                    assertEquals(384, tile.width)
                    assertEquals(0, Color.alpha(tile.getPixel(40, 100)))
                    assertEquals(Color.GREEN, tile.getPixel(300, 100))
                } finally {
                    tile.recycle()
                }
            }
        } finally {
            resolver.delete(uri, null, null)
        }
    }

    @Test
    fun autoplayWaitsForForegroundAndTheMediaBubbleDismissesWithBack() {
        grantAccess()
        val options = PublicViewerOptions(context)
        val original = options.values()
        val fixture = instrumentation.context.assets.open("nuvia-player-fixture.mkv").use { it.readBytes() }
        val clip = insertBytes("DCIM/NuviaAutoplayTest-${System.nanoTime()}/", "autoplay.mkv", "video/x-matroska", fixture)
        try {
            val sort = GallerySort.nameAscending
            val item = requireNotNull(ViewerMedia.parse(clip.toString(), "autoplay.mkv", sort))
            val launch = ViewerLaunch(sort, null, item)
            assertTrue(options.set("autoplay", true))
            assertTrue(options.set("muted", true))
            ActivityScenario.launch<MediaViewerActivity>(launch.intent(context)).use { scenario ->
                await(scenario, "autoplay and start muted") {
                    playerView(it)?.player?.let { player -> player.isPlaying && player.volume == 0f } == true
                }
                scenario.onActivity { activity ->
                    if (videoControl(activity, "Pause")?.isShown != true) pager(activity)?.performClick()
                    assertTrue(requireNotNull(videoControl(activity, "Pause")).performClick())
                }
                scenario.moveToState(Lifecycle.State.CREATED)
                scenario.moveToState(Lifecycle.State.RESUMED)
                await(scenario, "paused player is restored") { playerView(it)?.player?.playbackState == Player.STATE_READY }
                scenario.onActivity { activity ->
                    assertFalse(requireNotNull(playerView(activity)?.player).playWhenReady)
                    assertTrue(requireNotNull(videoControl(activity, "Media actions")).performClick())
                    assertTrue(descendants(activity.window.decorView).any { it.isShown && it.contentDescription == "Share" })
                }
                instrumentation.sendKeyDownUpSync(KeyEvent.KEYCODE_BACK)
                await(scenario, "bubble dismissed") { activity ->
                    descendants(activity.window.decorView).none { it.isShown && it.contentDescription == "Share" }
                }
            }
            assertTrue(options.set("autoplay", false))
            ActivityScenario.launch<MediaViewerActivity>(launch.intent(context)).use { scenario ->
                await(scenario, "video ready with autoplay off") { playerView(it)?.player?.playbackState == Player.STATE_READY }
                scenario.onActivity { assertFalse(requireNotNull(playerView(it)?.player).playWhenReady) }
            }
        } finally {
            options.set("autoplay", original["autoplay"])
            options.set("muted", original["muted"])
            resolver.delete(clip, null, null)
        }
    }

    @Test
    fun localMedia3VideoSupportsControlsTracksAndPausedRestoration() {
        grantAccess()
        val folder = "DCIM/NuviaMedia3Test-${System.nanoTime()}/"
        val fixture = instrumentation.context.assets.open("nuvia-player-fixture.mkv").use { it.readBytes() }
        val clip = insertBytes(folder, "a-clip.mkv", "video/x-matroska", fixture)
        val photo = insert(folder, "b-photo.jpg", false, Color.BLUE)
        try {
            val album = resolver.query(clip, arrayOf(MediaStore.MediaColumns.BUCKET_ID), null, null, null)!!.use {
                assertTrue(it.moveToFirst())
                AlbumKey(MediaStore.VOLUME_EXTERNAL_PRIMARY, it.getString(0))
            }
            val item = requireNotNull(ViewerMedia.parse(clip.toString(), "a-clip.mkv", GallerySort.nameAscending))
            val launch = ViewerLaunch(GallerySort.nameAscending, album, item)
            ActivityScenario.launch<MediaViewerActivity>(launch.intent(context)).use { scenario ->
                await(scenario, "initial ready and next photo") {
                    it.hasWindowFocus() && playerView(it)?.player?.playbackState == Player.STATE_READY && canGoForward(it)
                }
                scenario.onActivity {
                    val state = requireNotNull(playerView(it)?.player)
                    assertFalse("Opening a video should not play it", state.playWhenReady)
                    assertTrue(state.duration >= 15_000L)
                    assertEquals(96, state.videoSize.width)
                    assertEquals(54, state.videoSize.height)
                    assertTrue(state.currentTracks.isTypeSupported(C.TRACK_TYPE_TEXT))
                    assertFalse(state.currentTracks.isTypeSelected(C.TRACK_TYPE_TEXT))
                    doubleTap(requireNotNull(pager(it)), .8f)
                }
                await(scenario, "double-tap forward") { (playerView(it)?.player?.currentPosition ?: 0) >= 9_000 }
                SystemClock.sleep(350)
                scenario.onActivity { doubleTap(requireNotNull(pager(it)), .2f) }
                await(scenario, "double-tap backward") { (playerView(it)?.player?.currentPosition ?: Long.MAX_VALUE) < 1000 }

                scenario.onActivity { assertTrue(requireNotNull(videoControl(it, "Play")).performClick()) }
                await(scenario, "audible playback started") { playerView(it)?.player?.isPlaying == true }
                scenario.onActivity { assertTrue(requireNotNull(videoControl(it, "Pause")).performClick()) }
                await(scenario, "audio paused") { playerView(it)?.player?.playWhenReady == false }

                scenario.onActivity {
                    val bar = requireNotNull(videoControl(it, "Seek video"))
                    assertTrue(bar.performAccessibilityAction(
                        AccessibilityNodeInfo.AccessibilityAction.ACTION_SET_PROGRESS.id,
                        Bundle().apply { putFloat(AccessibilityNodeInfo.ACTION_ARGUMENT_PROGRESS_VALUE, 270f) }
                    ))
                    assertTrue(requireNotNull(videoControl(it, "Mute")).performClick())
                    assertTrue(requireNotNull(videoControl(it, "Playback speed, 1×")).performClick())
                }
                chooseDialogItem("1.5×")
                await(scenario, "speed, mute and scrub") {
                    playerView(it)?.player?.let { player ->
                        player.playbackParameters.speed == 1.5f && player.volume == 0f && player.currentPosition > 4000
                    } == true
                }

                clickVideoOptions(scenario)
                chooseDialogItem("Audio tracks")
                chooseDialogItem("French · 2")
                await(scenario, "French audio selection") { playerView(it)?.player?.trackSelectionParameters?.overrides?.values?.any { override ->
                    override.mediaTrackGroup.type == C.TRACK_TYPE_AUDIO &&
                        override.mediaTrackGroup.getFormat(override.trackIndices.first()).language in listOf("fra", "fr", "fre")
                } == true }

                clickVideoOptions(scenario)
                chooseDialogItem("Subtitles")
                chooseDialogItem("English · 1")
                await(scenario, "embedded subtitle selection") { playerView(it)?.player?.currentTracks?.isTypeSelected(C.TRACK_TYPE_TEXT) == true }

                scenario.onActivity { assertTrue(requireNotNull(videoControl(it, "Aspect ratio")).performClick()) }
                chooseDialogItem("Fill / Crop")
                await(scenario, "crop resize mode") {
                    it.hasWindowFocus() && playerView(it)?.resizeMode == AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                }

                scenario.onActivity { assertTrue(requireNotNull(videoControl(it, "Play")).performClick()) }
                await(scenario, "playback started") { playerView(it)?.player?.isPlaying == true }
                await(scenario, "controls hid while playing") { videoControl(it, "Pause")?.isShown == false }
                scenario.onActivity {
                    assertTrue(requireNotNull(pager(it)).performClick())
                    assertTrue(requireNotNull(videoControl(it, "Pause")).isShown)
                }

                lateinit var outgoing: PlayerView
                var position = 0L
                scenario.onActivity {
                    outgoing = requireNotNull(playerView(it))
                    position = requireNotNull(outgoing.player).currentPosition
                }
                scenario.moveToState(Lifecycle.State.CREATED)
                scenario.onActivity { assertEquals("Backgrounding detaches the video surface", null, outgoing.player) }
                scenario.moveToState(Lifecycle.State.RESUMED)
                await(scenario, "foreground ready") { playerView(it)?.player?.playbackState == Player.STATE_READY }
                scenario.recreate()
                await(scenario, "restored tracks after recreation") {
                    playerView(it)?.player?.let { player ->
                        player.playbackState == Player.STATE_READY &&
                            player.currentTracks.isTypeSelected(C.TRACK_TYPE_TEXT)
                    } == true && canGoForward(it)
                }

                scenario.onActivity {
                    outgoing = requireNotNull(playerView(it))
                    val restored = requireNotNull(outgoing.player)
                    assertFalse(restored.playWhenReady)
                    assertTrue(kotlin.math.abs(restored.currentPosition - position) < 1500)
                    assertEquals(1.5f, restored.playbackParameters.speed, .001f)
                    assertEquals(0f, restored.volume, .001f)
                    assertEquals(AspectRatioFrameLayout.RESIZE_MODE_ZOOM, outgoing.resizeMode)
                    assertTrue(restored.trackSelectionParameters.overrides.values.any { override ->
                        override.mediaTrackGroup.type == C.TRACK_TYPE_AUDIO
                    })
                    swipeLeft(requireNotNull(pager(it)))
                }
                await(scenario, "photo after swipe") { pager(it)?.picture?.drawable != null && canGoBack(it) }
                scenario.onActivity {
                    assertEquals(null, outgoing.player)
                    assertEquals(null, playerView(it))
                    assertTrue(requireNotNull(pager(it)).performAccessibilityAction(AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD, null))
                }
                await(scenario, "video after back swipe") {
                    playerView(it)?.player?.let { player -> player.playbackState == Player.STATE_READY && !player.playWhenReady } == true
                }
                clickVideoOptions(scenario)
                chooseDialogItem("Subtitles")
                chooseDialogItem("Off")
                await(scenario, "subtitles off") { playerView(it)?.player?.trackSelectionParameters?.disabledTrackTypes?.contains(C.TRACK_TYPE_TEXT) == true }
            }
        } finally {
            listOf(clip, photo).forEach { resolver.delete(it, null, null) }
        }
    }

    @Test
    fun launchPreviewIsSingleUseAndBelongsToTheOpeningUri() {
        val uri = Uri.parse("content://media/external_primary/images/media/123")
        val bytes = byteArrayOf(1, 2, 3)
        instrumentation.runOnMainSync {
            val launch = Intent().setData(uri)
            ViewerLaunchPreview.attach(launch, bytes)
            val unrelated = Intent(launch).setData(Uri.parse("content://media/external_primary/images/media/124"))
            assertNull(ViewerLaunchPreview.take(unrelated))
            assertTrue(ViewerLaunchPreview.take(launch) === bytes)
            assertNull(ViewerLaunchPreview.take(launch))
            ViewerLaunchPreview.attach(launch, ByteArray(128 * 1024))
            assertNull(ViewerLaunchPreview.take(launch))
        }
    }

    @Suppress("DEPRECATION")
    @Test
    fun rapidMixedPagingPreservesNavigationUnderMemoryPressureAndReleasesVideo() {
        grantAccess()
        val prefs = context.getSharedPreferences("nuvia_preferences", android.content.Context.MODE_PRIVATE)
        val previousMotion = prefs.all["reduceMotion"] as? Boolean
        prefs.edit().putBoolean("reduceMotion", true).apply()
        val folder = "DCIM/NuviaRapid-${System.nanoTime()}/"
        val clip = insertBytes(folder, "a-clip.mkv", "video/x-matroska",
            instrumentation.context.assets.open("nuvia-player-fixture.mkv").use { it.readBytes() })
        val first = insert(folder, "b-photo.jpg", false, Color.RED)
        val last = insert(folder, "c-photo.jpg", false, Color.BLUE, width = 80)
        val fixtures = mutableListOf(clip, first, last)
        try {
            val album = resolver.query(clip, arrayOf(MediaStore.MediaColumns.BUCKET_ID), null, null, null)!!.use {
                assertTrue(it.moveToFirst())
                AlbumKey(MediaStore.VOLUME_EXTERNAL_PRIMARY, it.getString(0))
            }
            val sort = GallerySort.nameAscending
            val item = requireNotNull(ViewerMedia.parse(clip.toString(), "a-clip.mkv", sort))
            val launch = ViewerLaunch(sort, album, item)
            ActivityScenario.launch<MediaViewerActivity>(launch.intent(context)).use { scenario ->
                await(scenario, "clip ready and next photo") {
                    playerView(it)?.player?.playbackState == Player.STATE_READY && canGoForward(it)
                }
                lateinit var originalSurface: PlayerView
                scenario.onActivity { activity ->
                    originalSurface = requireNotNull(playerView(activity))
                    val pager = requireNotNull(pager(activity))
                    activity.onTrimMemory(ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW)
                    swipeLeft(pager)
                    swipeLeft(pager)
                    assertNull(originalSurface.player)
                    assertFalse(originalSurface.isAttachedToWindow)
                }
                await(scenario, "second photo after rapid swipes") {
                    pager(it)?.picture?.frame?.source == PhotoSize(80, 40)
                }
                scenario.onActivity { activity ->
                    val pager = requireNotNull(pager(activity))
                    repeat(2) {
                        assertTrue(pager.performAccessibilityAction(AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD, null))
                    }
                }
                await(scenario, "fresh player after returning to video") {
                    playerView(it)?.let { surface ->
                        surface !== originalSurface && surface.player?.playbackState == Player.STATE_READY
                    } == true
                }
                val removed = resolver.delete(clip, null, null)
                if (removed > 0) fixtures.remove(clip)
                assertEquals(1, removed)
                await(scenario, "deleted clip released and paging retained") { playerView(it) == null && canGoForward(it) }
            }
        } finally {
            try {
                fixtures.forEach { resolver.delete(it, null, null) }
            } finally {
                prefs.edit().apply {
                    if (previousMotion == null) remove("reduceMotion") else putBoolean("reduceMotion", previousMotion)
                }.apply()
            }
        }
    }

    @Test
    fun immersiveControlsRetainTheVideoSurfaceAcrossRotation() {
        grantAccess()
        val prefs = context.getSharedPreferences("nuvia_preferences", android.content.Context.MODE_PRIVATE)
        val oldAppearance = prefs.getString("appearance", null)
        val oldMotion = prefs.getString("motion", null)
        val oldFilenames = prefs.all["showFilenames"] as? Boolean
        val options = PublicViewerOptions(context)
        val defaults = options.values()
        val folder = "DCIM/NuviaViewerPreview-${System.nanoTime()}/"
        val photo = insertBytes(folder, "a-alpine-lake.jpg", "image/jpeg", viewerPhoto())
        val clip = insertBytes(folder, "b-motion-study.mkv", "video/x-matroska",
            instrumentation.context.assets.open("nuvia-player-fixture.mkv").use { it.readBytes() })
        try {
            prefs.edit().putString("appearance", "amoled").putString("motion", "reduced")
                .putBoolean("showFilenames", true).commit()
            options.set("autoplay", false)
            options.set("muted", true)
            options.set("speed", 1.25)
            val album = resolver.query(photo, arrayOf(MediaStore.MediaColumns.BUCKET_ID), null, null, null)!!.use {
                assertTrue(it.moveToFirst())
                AlbumKey(MediaStore.VOLUME_EXTERNAL_PRIMARY, it.getString(0))
            }
            val sort = GallerySort.nameAscending
            val launch = ViewerLaunch(sort, album, requireNotNull(ViewerMedia.parse(photo.toString(), "a-alpine-lake.jpg", sort)))
            ActivityScenario.launch<MediaViewerActivity>(launch.intent(context)).use { scenario ->
                await(scenario, "immersive photo and adjacent video") { photoReady(it) && canGoForward(it) }
                scenario.onActivity {
                    assertFalse(videoControl(it, "Close viewer")!!.isShown)
                }
                captureViewer("immersive-photo")
                scenario.onActivity { pager(it)!!.performClick() }
                await(scenario, "filename and photo controls") {
                    videoControl(it, "Media details")?.isShown == true &&
                        descendants(it.window.decorView).filterIsInstance<TextView>().any { v ->
                            v.isShown && v.text.toString().contains("a-alpine-lake.jpg")
                        }
                }
                scenario.onActivity {
                    val overlay = descendants(it.window.decorView).filterIsInstance<VideoViewerControls>().single()
                    assertEquals(1f, overlay.alpha, 0f)
                    assertTrue(videoControl(it, "Close viewer")!!.height >=
                        (48 * it.resources.displayMetrics.density).toInt())
                }
                captureViewer("photo-controls-amoled")
                scenario.onActivity { videoControl(it, "Media details")!!.performClick() }
                awaitDialog("a-alpine-lake.jpg")
                captureViewer("media-details")
                instrumentation.sendKeyDownUpSync(KeyEvent.KEYCODE_BACK)
                await(scenario) { canGoForward(it) && it.hasWindowFocus() }
                scenario.onActivity {
                    assertTrue(pager(it)!!.performAccessibilityAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD, null))
                }
                await(scenario, "video first frame and stored defaults") {
                    playerView(it)?.player?.let { player ->
                        player.playbackState == Player.STATE_READY && player.volume == 0f &&
                            player.playbackParameters.speed == 1.25f && !player.playWhenReady
                    } == true
                }
                captureViewer("video-controls")
                scenario.onActivity { videoControl(it, "Playback speed, 1.25×")!!.performClick() }
                awaitDialog("1.25×")
                captureViewer("playback-speed")
                chooseDialogItem("1.25×")
                clickVideoOptions(scenario)
                chooseDialogItem("Audio tracks")
                awaitDialog("French · 2")
                captureViewer("audio-tracks")
                instrumentation.sendKeyDownUpSync(KeyEvent.KEYCODE_BACK)
                await(scenario) { it.hasWindowFocus() }
                clickVideoOptions(scenario)
                chooseDialogItem("Subtitles")
                awaitDialog("English · 1")
                captureViewer("subtitle-tracks")
                instrumentation.sendKeyDownUpSync(KeyEvent.KEYCODE_BACK)
                await(scenario) { it.hasWindowFocus() }

                lateinit var surface: PlayerView
                lateinit var player: Player
                var seekStarted = 0L
                scenario.onActivity {
                    surface = requireNotNull(playerView(it))
                    player = requireNotNull(surface.player)
                    seekStarted = SystemClock.uptimeMillis()
                    doubleTap(requireNotNull(pager(it)), .8f)
                }
                awaitReadiness(scenario, "forward seek") { playerView(it)?.player?.currentPosition?.let { n -> n >= 9_000 } == true }
                val seekMs = SystemClock.uptimeMillis() - seekStarted
                scenario.onActivity { activity ->
                    if (activity.resources.configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE) {
                        assertTrue(requireNotNull(videoControl(activity, "Switch to portrait")).performClick())
                    }
                }
                await(scenario, "initial portrait layout") {
                    it.resources.configuration.orientation == android.content.res.Configuration.ORIENTATION_PORTRAIT
                }
                var positionBeforeRotate = 0L
                scenario.onActivity { positionBeforeRotate = player.currentPosition }
                clickVideoOptions(scenario)
                chooseDialogItem("Rotate picture 90°")
                await(scenario, "picture rotated without changing player") { activity ->
                    descendants(activity.window.decorView).filterIsInstance<RotatingVideoSurface>()
                        .singleOrNull()?.orientation == VideoRotation.RIGHT && playerView(activity)?.player === player
                }
                clickVideoOptions(scenario)
                chooseDialogItem("Reset picture rotation")
                await(scenario) { activity ->
                    descendants(activity.window.decorView).filterIsInstance<RotatingVideoSurface>()
                        .singleOrNull()?.orientation == VideoRotation.ORIGINAL
                }
                scenario.onActivity {
                    assertSame(surface, playerView(it))
                    assertEquals(positionBeforeRotate, player.currentPosition)
                    assertFalse(player.playWhenReady)
                    assertTrue(requireNotNull(videoControl(it, "Switch to landscape")).performClick())
                }
                await(scenario, "landscape layout with the same player") {
                    (pager(it)?.width ?: 0) > (pager(it)?.height ?: Int.MAX_VALUE) && it.hasWindowFocus()
                }
                scenario.onActivity {
                    assertTrue(playerView(it) === surface && surface.player === player)
                    assertEquals(positionBeforeRotate, player.currentPosition)
                    assertTrue(videoControl(it, "Seek video")!!.isShown)
                    assertTrue(requireNotNull(videoControl(it, "Play")).performClick())
                }
                await(scenario, "playing in landscape") { playerView(it)?.player?.isPlaying == true }
                scenario.onActivity {
                    if (videoControl(it, "Switch to portrait")?.isShown != true) pager(it)!!.performClick()
                    assertTrue(requireNotNull(videoControl(it, "Switch to portrait")).performClick())
                }
                await(scenario, "portrait while staying in active playback") {
                    (pager(it)?.height ?: 0) > (pager(it)?.width ?: Int.MAX_VALUE) &&
                        playerView(it)?.player === player && player.playWhenReady
                }
                scenario.onActivity {
                    if (videoControl(it, "Switch to landscape")?.isShown != true) pager(it)!!.performClick()
                    assertTrue(requireNotNull(videoControl(it, "Switch to landscape")).performClick())
                }
                await(scenario, "landscape restored for capture") { (pager(it)?.width ?: 0) > (pager(it)?.height ?: Int.MAX_VALUE) }
                captureViewer("landscape-video")
                android.util.Log.i("NuviaViewerPerf", "seekPositionObservedMs=$seekMs retainedSurfaceOnRotation=true")
                clickVideoOptions(scenario)
                chooseDialogItem("Hide controls")
                await(scenario) { videoControl(it, "Seek video")?.isShown == false }
                scenario.onActivity { pager(it)!!.performClick() }
                await(scenario) { videoControl(it, "Seek video")?.isShown == true }
            }
        } finally {
            prefs.edit().putString("appearance", oldAppearance).putString("motion", oldMotion).apply {
                if (oldFilenames == null) remove("showFilenames") else putBoolean("showFilenames", oldFilenames)
            }.commit()
            for (key in listOf("autoplay", "muted", "speed")) options.set(key, defaults[key])
            listOf(photo, clip).forEach { resolver.delete(it, null, null) }
        }
    }

    @Test
    fun sideGesturesRespectPlaybackLockAndRestoreWindowBrightnessOnPause() {
        grantAccess()
        val clip = insertBytes("DCIM/NuviaVideoLevels/", "test-levels.mkv", "video/x-matroska",
            instrumentation.context.assets.open("nuvia-player-fixture.mkv").use { it.readBytes() })
        val audio = context.getSystemService(android.media.AudioManager::class.java)
        val stream = android.media.AudioManager.STREAM_MUSIC
        val oldVolume = audio.getStreamVolume(stream)
        val oldMuted = audio.isStreamMute(stream)
        val systemBrightness = android.view.WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
        val options = PublicViewerOptions(context)
        val defaults = options.values()
        try {
            options.set("autoplay", false)
            val sort = GallerySort.nameAscending
            val item = requireNotNull(ViewerMedia.parse(clip.toString(), "test-levels.mkv", sort))
            ActivityScenario.launch<MediaViewerActivity>(ViewerLaunch(sort, null, item).intent(context)).use { scenario ->
                await(scenario, "ready video") {
                    it.hasWindowFocus() && playerView(it)?.player?.playbackState == Player.STATE_READY
                }
                scenario.onActivity { activity ->
                    val surface = requireNotNull(pager(activity))
                    val overlay = requireNotNull(surface.videoLevels)
                    assertEquals(systemBrightness, activity.window.attributes.screenBrightness, .001f)
                    dragLevel(surface, .25f, up = true)
                    assertTrue(overlay.isShown)
                    assertTrue(activity.window.attributes.screenBrightness > 0f)
                    assertEquals(oldVolume, audio.getStreamVolume(stream))
                    assertEquals(0f, surface.dismissOffset, .001f)
                    if (!audio.isVolumeFixed) {
                        val brightness = activity.window.attributes.screenBrightness
                        dragLevel(surface, .75f, up = false)
                        assertTrue(overlay.isShown)
                        assertTrue(audio.getStreamVolume(stream) <= oldVolume)
                        assertEquals(brightness, activity.window.attributes.screenBrightness, .001f)
                    }
                }
                if (!audio.isVolumeFixed) {
                    scenario.onActivity { requireNotNull(pager(it)).cancelInteraction() }
                    val beforeKey = audio.getStreamVolume(stream)
                    instrumentation.sendKeyDownUpSync(KeyEvent.KEYCODE_VOLUME_UP)
                    await(scenario, "volume feedback after the Android hardware key") {
                        pager(it)?.videoLevels?.isShown == true
                    }
                    assertTrue(audio.getStreamVolume(stream) >= beforeKey)
                }
                clickVideoOptions(scenario)
                chooseDialogItem("Brightness")
                chooseDialogItem("Reset brightness to system default")
                await(scenario) { it.window.attributes.screenBrightness == systemBrightness }
                scenario.onActivity {
                    assertTrue(requireNotNull(videoControl(it, "Lock playback controls")).performClick())
                    dragLevel(requireNotNull(pager(it)), .25f, up = true)
                    assertEquals(systemBrightness, it.window.attributes.screenBrightness, .001f)
                    assertFalse(requireNotNull(pager(it)?.videoLevels).isShown)
                }
                scenario.moveToState(Lifecycle.State.CREATED)
                scenario.moveToState(Lifecycle.State.RESUMED)
                await(scenario) { it.hasWindowFocus() && playerView(it)?.player?.playbackState == Player.STATE_READY }
                scenario.onActivity {
                    dragLevel(requireNotNull(pager(it)), .25f, up = true)
                    assertTrue(it.window.attributes.screenBrightness >= 0f)
                }
                scenario.moveToState(Lifecycle.State.STARTED)
                scenario.onActivity {
                    assertEquals(systemBrightness, it.window.attributes.screenBrightness, .001f)
                    assertFalse(requireNotNull(pager(it)?.videoLevels).isShown)
                }
            }
        } finally {
            options.set("autoplay", defaults["autoplay"])
            if (!audio.isVolumeFixed) {
                audio.setStreamVolume(stream, oldVolume, 0)
                if (oldMuted && !audio.isStreamMute(stream)) audio.adjustStreamVolume(stream, android.media.AudioManager.ADJUST_MUTE, 0)
            }
            resolver.delete(clip, null, null)
        }
    }

    private fun dragLevel(pager: ViewerPager, xFraction: Float, up: Boolean) {
        val now = SystemClock.uptimeMillis()
        val x = pager.width * xFraction
        val from = pager.height * if (up) .66f else .33f
        val to = pager.height * if (up) .33f else .66f
        event(pager, now - 200, now - 200, MotionEvent.ACTION_DOWN, x, from)
        event(pager, now - 200, now - 70, MotionEvent.ACTION_MOVE, x, to)
        event(pager, now - 200, now, MotionEvent.ACTION_UP, x, to)
    }

    private fun photoReady(activity: MediaViewerActivity) =
        activity.hasWindowFocus() && pager(activity)?.picture?.drawable != null

    private fun awaitDialog(text: String) {
        val deadline = SystemClock.uptimeMillis() + 7_000
        do {
            if (instrumentation.uiAutomation.rootInActiveWindow?.findAccessibilityNodeInfosByText(text)?.isNotEmpty() == true) return
            SystemClock.sleep(60)
        } while (SystemClock.uptimeMillis() < deadline)
        throw AssertionError("Dialog content did not appear: $text")
    }

    private fun captureViewer(name: String) {
        if (InstrumentationRegistry.getArguments().getString("captureViewer") != "true") return
        instrumentation.waitForIdleSync()
        SystemClock.sleep(280)
        check(Build.VERSION.SDK_INT >= 31 && name.matches(Regex("[a-z-]+")))
        val automation = instrumentation.uiAutomation
        val image = requireNotNull(automation.takeScreenshot())
        try {
            // The test runner can uninstall the instrumented app before artifact collection.
            val pipes = automation.executeShellCommandRw("dd of=/data/local/tmp/nuvia-viewer-$name.png")
            ParcelFileDescriptor.AutoCloseInputStream(pipes[0]).use { stdout ->
                ParcelFileDescriptor.AutoCloseOutputStream(pipes[1]).use { input ->
                    assertTrue(image.compress(Bitmap.CompressFormat.PNG, 100, input))
                }
                assertEquals(-1, stdout.read())
            }
        } finally {
            image.recycle()
        }
    }

    private fun viewerPhoto(): ByteArray {
        val image = Bitmap.createBitmap(900, 1440, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(image)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        fun ridge(color: Int, vararg coordinates: Float) {
            paint.color = color
            val shape = android.graphics.Path().apply {
                moveTo(coordinates[0], coordinates[1])
                var i = 2
                while (i < coordinates.size) { lineTo(coordinates[i], coordinates[i + 1]); i += 2 }
                close()
            }
            canvas.drawPath(shape, paint)
        }
        paint.shader = android.graphics.LinearGradient(0f, 0f, 0f, 900f,
            0xff243b5b.toInt(), 0xffeac5a2.toInt(), android.graphics.Shader.TileMode.CLAMP)
        canvas.drawRect(0f, 0f, 900f, 1440f, paint)
        paint.shader = null
        paint.color = 0xfff5d2a7.toInt()
        canvas.drawCircle(674f, 470f, 70f, paint)
        ridge(0xff4c6469.toInt(), 0f, 820f, 174f, 695f, 338f, 526f, 520f, 696f, 683f, 584f,
            900f, 741f, 900f, 995f, 0f, 995f)
        ridge(0xffdbd8c2.toInt(), 232f, 633f, 338f, 526f, 459f, 639f, 363f, 609f, 329f, 628f)
        ridge(0xff243e41.toInt(), 0f, 770f, 107f, 786f, 260f, 876f, 417f, 852f, 565f, 922f,
            789f, 817f, 900f, 812f, 900f, 1020f, 0f, 1020f)
        paint.shader = android.graphics.LinearGradient(0f, 930f, 0f, 1440f,
            0xff6a9994.toInt(), 0xff183e49.toInt(), android.graphics.Shader.TileMode.CLAMP)
        canvas.drawRect(0f, 966f, 900f, 1440f, paint)
        paint.shader = null
        val random = java.util.Random(41L)
        repeat(420) {
            val x = random.nextFloat() * 900f
            val y = 980f + random.nextFloat() * 460f
            paint.color = if (it % 3 == 0) 0x44ddddb0 else 0x55244754
            paint.strokeWidth = 1f + random.nextFloat() * 1.8f
            canvas.drawLine(x, y, x + random.nextFloat() * 125f, y, paint)
        }
        return try {
            ByteArrayOutputStream().use { out -> check(image.compress(Bitmap.CompressFormat.JPEG, 94, out)); out.toByteArray() }
        } finally { image.recycle() }
    }

    @Test
    fun recordViewerReadinessAcrossRepeatedOpensAndMixedPages() {
        grantAccess()
        val folder = "DCIM/NuviaViewerPerf-${System.nanoTime()}/"
        val bitmap = Bitmap.createBitmap(3200, 1800, Bitmap.Config.ARGB_8888)
        val jpeg = try {
            bitmap.eraseColor(Color.BLUE)
            Canvas(bitmap).drawRect(800f, 450f, 2400f, 1350f, Paint().apply { color = Color.GREEN })
            ByteArrayOutputStream().use { output ->
                assertTrue(bitmap.compress(Bitmap.CompressFormat.JPEG, 95, output))
                output.toByteArray()
            }
        } finally {
            bitmap.recycle()
        }
        val photo = insertBytes(folder, "a-preview.jpg", "image/jpeg", jpeg)
        val clip = insertBytes(folder, "b-clip.mkv", "video/x-matroska",
            instrumentation.context.assets.open("nuvia-player-fixture.mkv").use { it.readBytes() })
        try {
            val album = resolver.query(photo, arrayOf(MediaStore.MediaColumns.BUCKET_ID), null, null, null)!!.use {
                assertTrue(it.moveToFirst())
                AlbumKey(MediaStore.VOLUME_EXTERNAL_PRIMARY, it.getString(0))
            }
            val sort = GallerySort.nameAscending
            val photoLaunch = ViewerLaunch(sort, album, requireNotNull(ViewerMedia.parse(photo.toString(), "a-preview.jpg", sort)))
            val videoLaunch = ViewerLaunch(sort, album, requireNotNull(ViewerMedia.parse(clip.toString(), "b-clip.mkv", sort)))
            val photoOpen = mutableListOf<Long>()
            val videoOpen = mutableListOf<Long>()
            val photoToVideo = mutableListOf<Long>()
            val videoToPhoto = mutableListOf<Long>()
            fun now() = SystemClock.uptimeMillis()
            fun videoReady(activity: MediaViewerActivity) = playerView(activity)?.player?.playbackState == Player.STATE_READY
            repeat(5) {
                val startPhoto = now()
                ActivityScenario.launch<MediaViewerActivity>(photoLaunch.intent(context)).use { scenario ->
                    awaitReadiness(scenario, "photo surface") { pager(it)?.picture?.isShown == true }
                    photoOpen += now() - startPhoto
                    awaitReadiness(scenario, "next video page", ::canGoForward)
                    var startSwitch = 0L
                    scenario.onActivity { activity ->
                        startSwitch = now()
                        assertTrue(requireNotNull(pager(activity)).performAccessibilityAction(
                            AccessibilityNodeInfo.ACTION_SCROLL_FORWARD, null))
                    }
                    awaitReadiness(scenario, "video ready after paging", ::videoReady)
                    photoToVideo += now() - startSwitch
                }

                val startVideo = now()
                ActivityScenario.launch<MediaViewerActivity>(videoLaunch.intent(context)).use { scenario ->
                    awaitReadiness(scenario, "video ready after open", ::videoReady)
                    videoOpen += now() - startVideo
                    awaitReadiness(scenario, "previous photo page", ::canGoBack)
                    var startSwitch = 0L
                    scenario.onActivity { activity ->
                        startSwitch = now()
                        assertTrue(requireNotNull(pager(activity)).performAccessibilityAction(
                            AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD, null))
                    }
                    awaitReadiness(scenario, "photo ready after paging") { pager(it)?.picture?.isShown == true }
                    videoToPhoto += now() - startSwitch
                }
            }
            android.util.Log.i("NuviaViewerPerf",
                "milliseconds photoOpen=$photoOpen videoReady=$videoOpen photoToVideo=$photoToVideo videoToPhoto=$videoToPhoto")
        } finally {
            listOf(photo, clip).forEach { resolver.delete(it, null, null) }
        }
    }

    private fun awaitReadiness(
        scenario: ActivityScenario<MediaViewerActivity>,
        label: String,
        condition: (MediaViewerActivity) -> Boolean
    ) {
        val deadline = SystemClock.uptimeMillis() + 10_000
        do {
            var ready = false
            scenario.onActivity { ready = condition(it) }
            if (ready) return
            SystemClock.sleep(16)
        } while (SystemClock.uptimeMillis() < deadline)
        throw AssertionError("Timed out waiting for $label")
    }

    private fun videoControl(activity: MediaViewerActivity, label: String): View? =
        descendants(activity.window.decorView).filterIsInstance<VideoViewerControls>().firstOrNull()
            ?.let { panel -> descendants(panel).firstOrNull { it.contentDescription == label } }

    private fun playerView(activity: MediaViewerActivity): PlayerView? =
        descendants(activity.window.decorView).filterIsInstance<PlayerView>().firstOrNull()

    private fun clickVideoOptions(scenario: ActivityScenario<MediaViewerActivity>) {
        scenario.onActivity { assertTrue(requireNotNull(videoControl(it, "Video options")).performClick()) }
    }

    private fun chooseDialogItem(label: String) {
        val deadline = SystemClock.uptimeMillis() + 5000
        do {
            val matches = instrumentation.uiAutomation.rootInActiveWindow?.findAccessibilityNodeInfosByText(label).orEmpty()
            for (node in matches) {
                if (node.text?.toString() != label) continue
                if (node.performAction(AccessibilityNodeInfo.ACTION_CLICK) ||
                    node.parent?.performAction(AccessibilityNodeInfo.ACTION_CLICK) == true) return
            }
            SystemClock.sleep(50)
        } while (SystemClock.uptimeMillis() < deadline)
        throw AssertionError("Menu item did not respond: $label")
    }

    @Test
    fun detailsSheetCopiesTheCurrentFilenameAndBackRestoresScopedNavigation() {
        grantAccess()
        val folder = "DCIM/NuviaDetailsSheet-${System.nanoTime()}/"
        val first = insert(folder, "a-details.jpg", false, Color.RED)
        val second = insert(folder, "b-details.jpg", false, Color.BLUE)
        try {
            val album = resolver.query(first, arrayOf(MediaStore.MediaColumns.BUCKET_ID), null, null, null)!!.use {
                assertTrue(it.moveToFirst())
                AlbumKey(MediaStore.VOLUME_EXTERNAL_PRIMARY, it.getString(0))
            }
            val item = requireNotNull(ViewerMedia.parse(first.toString(), "a-details.jpg", GallerySort.nameAscending))
            val launch = ViewerLaunch(GallerySort.nameAscending, album, item)
            ActivityScenario.launch<MediaViewerActivity>(launch.intent(context)).use { scenario ->
                await(scenario) { pager(it)?.picture?.drawable != null && canGoForward(it) }
                scenario.onActivity { requireNotNull(pager(it)).performClick() }
                await(scenario) { videoControl(it, "Media details")?.isShown == true }
                scenario.onActivity { assertTrue(requireNotNull(videoControl(it, "Media details")).performClick()) }

                clickDetailsValue("a-details.jpg")
                scenario.onActivity {
                    val clip = it.getSystemService(ClipboardManager::class.java).primaryClip
                    assertEquals("a-details.jpg", clip?.getItemAt(0)?.text?.toString())
                    assertFalse("A modal sheet blocks the viewer's paging action",
                        requireNotNull(pager(it)).performAccessibilityAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD, null))
                }
                instrumentation.sendKeyDownUpSync(KeyEvent.KEYCODE_BACK)
                await(scenario) { canGoForward(it) }
                assertEquals(Lifecycle.State.RESUMED, scenario.state)
                scenario.onActivity {
                    assertTrue(requireNotNull(pager(it)).performAccessibilityAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD, null))
                }
                await(scenario) { pager(it)?.picture?.drawable != null && canGoBack(it) && !canGoForward(it) }
                scenario.onActivity { assertTrue(requireNotNull(videoControl(it, "Media details")).performClick()) }
                clickDetailsValue("b-details.jpg")
                scenario.onActivity {
                    val clip = it.getSystemService(ClipboardManager::class.java).primaryClip
                    assertEquals("b-details.jpg", clip?.getItemAt(0)?.text?.toString())
                }
            }
        } finally {
            listOf(first, second).forEach { resolver.delete(it, null, null) }
        }
    }

    private fun clickDetailsValue(filename: String) {
        val deadline = SystemClock.uptimeMillis() + 7000
        do {
            val matches = instrumentation.uiAutomation.rootInActiveWindow?.findAccessibilityNodeInfosByText(filename).orEmpty()
            for (node in matches) {
                val row = generateSequence(node) { it.parent }.take(4)
                    .firstOrNull { it.contentDescription?.toString()?.contains("Tap to copy") == true }
                if (row?.contentDescription?.toString()?.contains("Tap to copy") == true &&
                    row.performAction(AccessibilityNodeInfo.ACTION_CLICK)) {
                    instrumentation.waitForIdleSync()
                    return
                }
            }
            SystemClock.sleep(50)
        } while (SystemClock.uptimeMillis() < deadline)
        throw AssertionError("Unable to copy the visible filename")
    }

    @Test
    fun metadataReadsSyntheticExifAndVideoTracksAndRejectsStaleLocationScope() {
        grantAccess()
        instrumentation.uiAutomation.grantRuntimePermission(context.packageName, Manifest.permission.ACCESS_MEDIA_LOCATION)
        val folder = "DCIM/NuviaMetadata-${System.nanoTime()}/"
        val file = File.createTempFile("nuvia-metadata-", ".jpg", context.cacheDir)
        val photo = try {
            val bitmap = Bitmap.createBitmap(96, 64, Bitmap.Config.ARGB_8888)
            try {
                file.outputStream().use { check(bitmap.compress(Bitmap.CompressFormat.JPEG, 90, it)) }
            } finally {
                bitmap.recycle()
            }
            androidx.exifinterface.media.ExifInterface(file).apply {
                setAttribute(androidx.exifinterface.media.ExifInterface.TAG_MAKE, "Nuvia Test Camera")
                setAttribute(androidx.exifinterface.media.ExifInterface.TAG_MODEL, "Synthetic Model")
                setAttribute(androidx.exifinterface.media.ExifInterface.TAG_DATETIME_ORIGINAL, "2025:09:03 17:06:05")
                setAttribute(androidx.exifinterface.media.ExifInterface.TAG_OFFSET_TIME_ORIGINAL, "+05:30")
                setAttribute(androidx.exifinterface.media.ExifInterface.TAG_EXPOSURE_TIME, "1/125")
                setLatLong(12.5, -45.25)
                saveAttributes()
            }
            insertBytes(folder, "test-details.jpg", "image/jpeg", file.readBytes())
        } finally {
            file.delete()
        }
        val clip = insertBytes(folder, "test-details.mkv", "video/x-matroska",
            instrumentation.context.assets.open("nuvia-player-fixture.mkv").use { it.readBytes() })
        val malformed = insertBytes(folder, "bad-details.jpg", "image/jpeg", "invalid JPEG".toByteArray())
        try {
            val reader = MediaDetailsReader(context, resolver, MediaDetailsFormat(java.util.Locale.US, java.time.ZoneOffset.UTC))
            val signal = CancellationSignal()
            val restricted = requireNotNull(reader.read(photo, false, false, null, signal))
            val photoValues = restricted.details.sections.flatMap { it.rows }.associate { it.label to it.value }
            assertEquals("Nuvia Test Camera", photoValues["Manufacturer"])
            assertEquals("Synthetic Model", photoValues["Camera model"])
            assertTrue(photoValues.getValue("Captured").endsWith("UTC+05:30"))
            assertEquals("1/125 s", photoValues["Exposure time"])
            assertEquals("96 × 64 px", photoValues["Pixel dimensions"])
            assertNull(photoValues["Coordinates"])
            assertNull(photoValues["Lens"])
            assertEquals(PhotoLocation.LOCKED, restricted.details.location)
            val authorized = requireNotNull(reader.read(photo, false, true, restricted, signal))
            assertEquals(PhotoLocation.AVAILABLE, authorized.details.location)
            assertEquals("12.500000, -45.250000",
                authorized.details.sections.flatMap { it.rows }.single { it.sensitive }.value)
            val revoked = requireNotNull(reader.read(photo, false, false, authorized, signal))
            assertTrue(revoked.details.sections.flatMap { it.rows }.none { it.sensitive })
            assertTrue(reader.read(photo, false, false, revoked, signal) === revoked)

            val video = requireNotNull(reader.read(clip, true, false, null, signal))
            val videoRows = video.details.sections.flatMap { it.rows }
            assertTrue(videoRows.any { it.label == "Video codec" && it.value == "H.264 / AVC" })
            assertTrue(videoRows.any { it.label == "Resolution" && it.value == "96 × 54 px" })
            assertTrue(videoRows.count { it.label == "Audio codec" && it.value == "AAC" } == 2)
            assertTrue(videoRows.any { it.label == "Sample rate" && it.value == "48,000 Hz" })
            assertNull(video.details.location)
            assertTrue(videoRows.none { it.label == "HDR" })

            val corrupt = reader.read(malformed, false, false, null, signal)
            assertNotNull(corrupt)
            assertTrue(requireNotNull(corrupt).details.sections.flatMap { it.rows }.any { it.label == "Filename" })
            val opens = mutableListOf<FileDescriptor>()
            val canceled = CancellationSignal()
            val checkedReader = MediaDetailsReader(context, resolver, openPhotoAsset = { uri, request ->
                requireNotNull(resolver.openAssetFileDescriptor(uri, "r", request)).also { asset ->
                    opens += asset.fileDescriptor
                    if (request === canceled) request.cancel()
                }
            })
            assertNotNull(checkedReader.read(photo, false, false, null, signal))
            assertNotNull(checkedReader.read(malformed, false, false, null, signal))
            assertTrue(runCatching { checkedReader.read(photo, false, false, null, canceled) }
                .exceptionOrNull() is android.os.OperationCanceledException)
            assertEquals(3, opens.size)
            assertTrue(opens.none { it.valid() })
        } finally {
            listOf(photo, clip, malformed).forEach { resolver.delete(it, null, null) }
        }
    }

    private fun grantAccess() {
        val permissions = if (Build.VERSION.SDK_INT >= 33) {
            listOf(Manifest.permission.READ_MEDIA_IMAGES, Manifest.permission.READ_MEDIA_VIDEO)
        } else listOf(Manifest.permission.READ_EXTERNAL_STORAGE)
        permissions.forEach { instrumentation.uiAutomation.grantRuntimePermission(context.packageName, it) }
    }

    private fun insertBytes(folder: String, name: String, mime: String, data: ByteArray): Uri {
        val kind = if (mime.startsWith("video/")) MediaKind.VIDEO else MediaKind.IMAGE
        val uri = resolver.insert(kind.collection(MediaStore.VOLUME_EXTERNAL_PRIMARY), ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, name)
            put(MediaStore.MediaColumns.MIME_TYPE, mime)
            put(MediaStore.MediaColumns.RELATIVE_PATH, folder)
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        })!!
        resolver.openOutputStream(uri)!!.use { it.write(data) }
        resolver.update(uri, ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }, null, null)
        return uri
    }

    private fun pinch(view: ViewerPager) {
        val down = SystemClock.uptimeMillis() - 140
        val x = view.width / 2f
        val y = view.height / 2f
        fun pair(action: Int, span: Float, elapsed: Long) {
            val pointers = Array(2) { MotionEvent.PointerProperties().apply { id = it; toolType = MotionEvent.TOOL_TYPE_FINGER } }
            val coords = Array(2) { MotionEvent.PointerCoords().apply {
                this.x = x + (if (it == 0) -span else span)
                this.y = y
                pressure = 1f
            } }
            val motion = MotionEvent.obtain(down, down + elapsed, action, 2, pointers, coords,
                0, 0, 1f, 1f, 0, 0, android.view.InputDevice.SOURCE_TOUCHSCREEN, 0)
            try { assertTrue(view.dispatchTouchEvent(motion)) } finally { motion.recycle() }
        }
        event(view, down, down, MotionEvent.ACTION_DOWN, x*.7f, y)
        pair(MotionEvent.ACTION_POINTER_DOWN or (1 shl MotionEvent.ACTION_POINTER_INDEX_SHIFT), x*.3f, 5)
        pair(MotionEvent.ACTION_MOVE, x*.6f, 12)
        pair(MotionEvent.ACTION_MOVE, x*.9f, 20)
        pair(MotionEvent.ACTION_POINTER_UP or (1 shl MotionEvent.ACTION_POINTER_INDEX_SHIFT), x*.9f, 25)
        event(view, down, down+30, MotionEvent.ACTION_UP, x*.1f, y)
    }

    private fun doubleTap(pager: ViewerPager, fraction: Float = .48f) {
        val now = SystemClock.uptimeMillis()
        val x = pager.width * fraction
        val y = pager.height * .52f
        event(pager, now - 120, now - 120, MotionEvent.ACTION_DOWN, x, y)
        event(pager, now - 120, now - 105, MotionEvent.ACTION_UP, x, y)
        event(pager, now - 15, now - 15, MotionEvent.ACTION_DOWN, x, y)
        event(pager, now - 15, now, MotionEvent.ACTION_UP, x, y)
    }

    private fun dragDown(pager: ViewerPager) {
        val now = SystemClock.uptimeMillis()
        val x = pager.width * .5f
        event(pager, now - 200, now - 200, MotionEvent.ACTION_DOWN, x, pager.height * .45f)
        event(pager, now - 200, now - 80, MotionEvent.ACTION_MOVE, x, pager.height * .62f)
        event(pager, now - 200, now, MotionEvent.ACTION_UP, x, pager.height * .62f)
    }

    private fun swipeLeft(pager: ViewerPager) {
        val now = SystemClock.uptimeMillis()
        val y = pager.height * .5f
        event(pager, now - 200, now - 200, MotionEvent.ACTION_DOWN, pager.width * .8f, y)
        event(pager, now - 200, now - 80, MotionEvent.ACTION_MOVE, pager.width * .4f, y)
        event(pager, now - 200, now, MotionEvent.ACTION_UP, pager.width * .2f, y)
    }

    private fun event(pager: ViewerPager, down: Long, time: Long, action: Int, x: Float, y: Float) {
        val event = MotionEvent.obtain(down, time, action, x, y, 0)
        try {
            assertTrue(pager.dispatchTouchEvent(event))
        } finally {
            event.recycle()
        }
    }

    private fun insert(folder: String, name: String, video: Boolean, color: Int?, width: Int = 64): Uri {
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
                val bitmap = Bitmap.createBitmap(width, 40, Bitmap.Config.ARGB_8888)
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

    private fun await(
        scenario: ActivityScenario<MediaViewerActivity>,
        step: String = "viewer state",
        condition: (MediaViewerActivity) -> Boolean
    ) {
        val deadline = SystemClock.uptimeMillis() + 10000
        do {
            var satisfied = false
            scenario.onActivity { satisfied = condition(it) }
            if (satisfied) return
            SystemClock.sleep(50)
        } while (SystemClock.uptimeMillis() < deadline)
        var observed = ""
        scenario.onActivity {
            val player = playerView(it)?.player
            val labels = descendants(it.window.decorView).filterIsInstance<TextView>()
                .filter { view -> view.isShown }.map { view -> view.text }.take(8).toList()
            observed = "player=${player?.playbackState}, time=${player?.currentPosition}, " +
                "duration=${player?.duration}, requested=${player?.playWhenReady}, " +
                "suppression=${player?.playbackSuppressionReason}, focused=${it.hasWindowFocus()}, " +
                "next=${canGoForward(it)}, labels=$labels"
        }
        throw AssertionError("Timed out at $step ($observed)")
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
