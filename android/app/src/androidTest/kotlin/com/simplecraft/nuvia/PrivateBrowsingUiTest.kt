package com.simplecraft.nuvia

import android.graphics.Bitmap
import android.graphics.Color
import android.os.CancellationSignal
import android.os.SystemClock
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.GridView
import android.widget.TextView
import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import java.security.KeyStore
import java.util.UUID
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith

/** Opt in only on a fresh, disposable app installation. The fixture never uses device media. */
@RunWith(AndroidJUnit4::class)
class PrivateBrowsingUiTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context get() = instrumentation.targetContext

    @Test fun nestedBackAndSelectionKeepTheAuthorizedGridAndLoadThePhotoRenderer() {
        assumeTrue(InstrumentationRegistry.getArguments().getString("nuviaDisposableVaultUi") == "true")
        val auth = File(context.noBackupFilesDir, "nuvia-auth/vault.bin")
        val authFiles = listOf(auth, File(auth.path + ".new"), File(auth.path + ".bak"))
        val root = File(context.noBackupFilesDir, VaultRoot.DIRECTORY)
        val keys = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        val aliases = listOf(SecurityDomain.PRIVATE_VAULT.alias, VaultRoot.ALIAS)
        assumeTrue(!File(auth.parentFile, "app-lock.bin").exists() &&
            !root.exists() && authFiles.none(File::exists) && aliases.none(keys::containsAlias))

        val vault = VaultService.get(context)
        try {
            ActivityScenario.launch(VaultActivity::class.java).use { scenario ->
                waitFor(scenario, "Set up Private Vault")
                scenario.onActivity { activity ->
                    tap(activity, "Set up Private Vault")
                    tap(activity, "4-digit PIN")
                    submitPin(activity)
                    submitPin(activity)
                }
                waitFor(scenario, "No private media yet")
                assertCapture(scenario, expected = false)
                val access = vault.session.storageAccess()
                val folders = vault.storage.catalog(access) { catalog ->
                    val parent = catalog.create("Field notes", null)
                    parent to catalog.create("Night walk", parent)
                }
                val png = File.createTempFile("nuvia-synthetic-photo", ".png", context.cacheDir)
                try {
                    for ((name, width, height) in listOf(
                        Triple("Bridge.png", 600, 400), Triple("River.png", 400, 600),
                        Triple("Square.png", 600, 600),
                    )) {
                        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                        try {
                            bitmap.eraseColor(Color.MAGENTA)
                            png.outputStream().use { assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)) }
                        } finally { bitmap.recycle() }
                        png.inputStream().use { source ->
                            vault.storage.importItem(access,
                                PrivateItem(UUID.randomUUID(), folders.second, name, "image/png", 0, 0,
                                    png.length(), width, height),
                                source, CancellationSignal(), { _, _ -> }) {}
                        }
                    }
                } finally { png.delete() }

                scenario.recreate()
                waitFor(scenario, "Unlock Private Vault")
                scenario.onActivity { submitPin(it, explicit = false) }
                waitFor(scenario) { activity ->
                    tree(activity.window.decorView).any { it is GridView && it.isShown && it.isLaidOut } &&
                        visible(activity, "Albums")
                }
                scenario.onActivity { tap(it, "Albums") }
                waitForCell(scenario, "Field notes")
                scenario.onActivity { activity -> item(activity, "Field notes") }
                waitForCell(scenario, "Night walk")
                scenario.onActivity { activity -> item(activity, "Night walk") }
                waitFor(scenario, "Bridge.png")
                fun loadedImages(activity: VaultActivity) = tree(grid(activity))
                    .filterIsInstance<android.widget.ImageView>()
                    .filter { it.scaleType == android.widget.ImageView.ScaleType.CENTER_CROP &&
                        it.drawable is android.graphics.drawable.BitmapDrawable }.toList()
                waitFor(scenario) { loadedImages(it).size == 3 }
                // Use a different size bucket so the target needs a fresh decode. Hide it while
                // the shared storage slot is held, then show it without a new adapter bind.
                val firstVisible = java.util.concurrent.CountDownLatch(1)
                val storageHeld = java.util.concurrent.CountDownLatch(1)
                val releaseStorage = java.util.concurrent.CountDownLatch(1)
                val gridAccess = vault.session.storageAccess()
                val hold = java.util.concurrent.FutureTask {
                    vault.storage.catalog(gridAccess) {
                        storageHeld.countDown()
                        releaseStorage.await(5, java.util.concurrent.TimeUnit.SECONDS)
                    }
                }
                val holdThread = Thread(hold).also { it.start() }
                lateinit var overlay: android.widget.FrameLayout
                lateinit var testCell: View
                lateinit var thumb: PrivateThumbnailView
                var overlayAttached = false
                try {
                    assertTrue(storageHeld.await(5, java.util.concurrent.TimeUnit.SECONDS))
                    scenario.onActivity { activity ->
                        val grid = grid(activity)
                        overlay = android.widget.FrameLayout(activity)
                        val content = activity.findViewById<ViewGroup>(android.R.id.content)
                        content.addView(overlay, android.widget.FrameLayout.LayoutParams(-1, -1))
                        overlayAttached = true
                        testCell = grid.adapter.getView(0, null, grid)
                        thumb = tree(testCell).filterIsInstance<PrivateThumbnailView>().first()
                        overlay.addView(testCell, android.widget.FrameLayout.LayoutParams(48, 64))
                        thumb.viewTreeObserver.addOnGlobalLayoutListener(object : android.view.ViewTreeObserver.OnGlobalLayoutListener {
                            override fun onGlobalLayout() {
                                if (thumb.width > 0) {
                                    thumb.viewTreeObserver.removeOnGlobalLayoutListener(this)
                                    firstVisible.countDown()
                                }
                            }
                        })
                    }
                    assertTrue(firstVisible.await(5, java.util.concurrent.TimeUnit.SECONDS))
                    scenario.onActivity { thumb.visibility = View.INVISIBLE }
                    releaseStorage.countDown()
                    hold.get(5, java.util.concurrent.TimeUnit.SECONDS)
                    SystemClock.sleep(250)
                    scenario.onActivity {
                        assertNull(thumb.drawable)
                        thumb.visibility = View.VISIBLE
                    }
                    waitFor(scenario) { thumb.drawable is android.graphics.drawable.BitmapDrawable &&
                        thumb.getLocalVisibleRect(android.graphics.Rect()) }
                    scenario.onActivity {
                        overlay.removeView(testCell)
                        assertNull(thumb.drawable)
                        overlay.addView(testCell, android.widget.FrameLayout.LayoutParams(48, 64))
                    }
                    waitFor(scenario) { thumb.drawable is android.graphics.drawable.BitmapDrawable &&
                        thumb.getLocalVisibleRect(android.graphics.Rect()) }
                } finally {
                    releaseStorage.countDown()
                    holdThread.join(5_000)
                    if (overlayAttached) scenario.onActivity { (overlay.parent as? ViewGroup)?.removeView(overlay) }
                }
                var finalColumns = 0
                scenario.onActivity { activity ->
                    for (image in loadedImages(activity)) {
                        assertEquals(image.width, image.height)
                        val drawable = image.drawable as android.graphics.drawable.BitmapDrawable
                        val painted = android.graphics.RectF(drawable.bounds)
                        image.imageMatrix.mapRect(painted)
                        assertTrue(painted.width() >= image.width - 1)
                        assertTrue(painted.height() >= image.height - 1)
                    }
                    val grid = grid(activity)
                    val startColumns = grid.numColumns
                    finalColumns = startColumns
                    if (startColumns > 2) {
                        spread(grid)
                        finalColumns = startColumns - 1
                        assertEquals(finalColumns, GalleryPreferences.privateGridColumns(activity, startColumns))
                    }
                }
                waitFor(scenario) { grid(it).numColumns == finalColumns && loadedImages(it).isNotEmpty() }
                scenario.onActivity { activity ->
                    val grid = grid(activity)
                    val adapter = grid.adapter
                    val firstCell = adapter.getView(0, null, grid)
                    val secondCell = adapter.getView(1, firstCell, grid)
                    assertSame(firstCell, secondCell)
                    assertNotEquals(adapter.getItem(0), adapter.getItem(1))
                    assertTrue(secondCell.contentDescription.startsWith((adapter.getItem(1) as PrivateItem).name))
                    assertNull(tree(secondCell).filterIsInstance<android.widget.ImageView>().first().drawable)
                    item(activity, "Bridge.png", long = true)
                    assertSame(grid, grid(activity))
                    assertTrue(visible(activity, "1 selected"))
                    assertTrue(visible(activity, "Delete selected private media"))
                    assertTrue(visible(activity, "Organize selection"))
                    item(activity, "River.png")
                    assertTrue(visible(activity, "2 selected"))
                    item(activity, "Bridge.png")
                    assertTrue(visible(activity, "1 selected"))
                    assertSame(grid, grid(activity))
                }
                instrumentation.sendKeyDownUpSync(KeyEvent.KEYCODE_BACK)
                scenario.onActivity { activity ->
                    assertFalse(visible(activity, "1 selected"))
                    item(activity, "Bridge.png")
                }
                waitFor(scenario, "Private photo viewer")
                waitFor(scenario) { tree(it.window.decorView).any { view -> view is ZoomPicture && view.isShown } }
                scenario.onActivity { activity ->
                    assertTrue(activity.window.attributes.flags and WindowManager.LayoutParams.FLAG_SECURE != 0)
                }
                instrumentation.sendKeyDownUpSync(KeyEvent.KEYCODE_BACK)
                waitFor(scenario, "Bridge.png")
                waitFor(scenario) { loadedImages(it).size == 3 }
                scenario.onActivity { tap(it, "Back") }
                waitForCell(scenario, "Night walk")
                scenario.onActivity { activity ->
                    item(activity, "Night walk", long = true)
                    assertTrue(visible(activity, "Organize selection"))
                    assertFalse(visible(activity, "Delete selected private media"))
                    assertFalse(visible(activity, "Up one album"))
                    assertFalse(visible(activity, "In album"))
                    tap(activity, "Clear selection")
                }
                instrumentation.sendKeyDownUpSync(KeyEvent.KEYCODE_BACK)
                waitForCell(scenario, "Field notes")
                scenario.onActivity { activity ->
                    val count = tree(grid(activity)).filterIsInstance<TextView>()
                        .first { it.isShown && it.text == "1 item" }
                    val footer = count.parent as View
                    assertTrue(count.bottom <= footer.height)
                    assertTrue(count.height >= count.layout.height)
                }
                val clip = File.createTempFile("nuvia-synthetic-video", ".mkv", context.cacheDir)
                try {
                    instrumentation.context.assets.open("nuvia-player-fixture.mkv").use { source ->
                        clip.outputStream().use { source.copyTo(it) }
                    }
                    clip.inputStream().use { source ->
                        vault.storage.importItem(vault.session.storageAccess(),
                            PrivateItem(UUID.randomUUID(), folders.second, "Test clip.mkv", "video/x-matroska",
                                0, 18_000, clip.length(), 96, 54),
                            source, CancellationSignal(), { _, _ -> }) {}
                    }
                } finally { clip.delete() }
                val saved = java.util.concurrent.CountDownLatch(1)
                scenario.onActivity {
                    val token = vault.session.token()
                    vault.dispatch(operation = { options(VaultOptions(protectScreens = false), token) }) {
                        assertEquals(VaultOutcome.SAVED, it.outcome)
                        saved.countDown()
                    }
                }
                assertTrue(saved.await(10, java.util.concurrent.TimeUnit.SECONDS))
                scenario.recreate()
                waitFor(scenario, "Unlock Private Vault")
                assertCapture(scenario, expected = false)
                scenario.onActivity { submitPin(it, explicit = false) }
                waitFor(scenario, "Private Vault")
                scenario.onActivity { tap(it, "Albums") }
                waitForCell(scenario, "Field notes")
                scenario.onActivity { item(it, "Field notes") }
                waitForCell(scenario, "Night walk")
                scenario.onActivity { item(it, "Night walk") }
                waitFor(scenario, "Test clip.mkv")
                scenario.onActivity { item(it, "Test clip.mkv") }
                waitFor(scenario, "Private video viewer")
                waitFor(scenario) { activity ->
                    tree(activity.window.decorView).filterIsInstance<androidx.media3.ui.PlayerView>()
                        .any { it.player?.playbackState == androidx.media3.common.Player.STATE_READY }
                }
                val captureAllowed = android.os.Build.VERSION.SDK_INT >= 33
                assertCapture(scenario, expected = captureAllowed)
                val firstPanel = Any()
                val secondPanel = Any()
                scenario.onActivity {
                    it.protectPrivatePanel(firstPanel, true)
                    it.protectPrivatePanel(secondPanel, true)
                    it.protectPrivatePanel(firstPanel, false)
                }
                assertCapture(scenario, expected = false)
                scenario.onActivity { it.protectPrivatePanel(secondPanel, false) }
                assertCapture(scenario, expected = captureAllowed)
                lateinit var slider: ViewerLevels
                scenario.onActivity { activity ->
                    val pager = tree(activity.window.decorView).filterIsInstance<ViewerPager>().first { it.isShown }
                    slider = requireNotNull(pager.videoLevels)
                    val time = SystemClock.uptimeMillis()
                    val x = pager.width * .25f
                    fun event(action: Int, y: Float) {
                        val motion = android.view.MotionEvent.obtain(time, SystemClock.uptimeMillis(), action, x, y, 0)
                        try { assertTrue(pager.dispatchTouchEvent(motion)) } finally { motion.recycle() }
                    }
                    event(android.view.MotionEvent.ACTION_DOWN, pager.height * .7f)
                    event(android.view.MotionEvent.ACTION_MOVE, pager.height * .3f)
                    assertTrue(slider.isShown)
                    assertTrue(activity.window.attributes.screenBrightness > 0f)
                }
                val currentAccess = vault.session.storageAccess()
                scenario.moveToState(Lifecycle.State.STARTED)
                scenario.onActivity {
                    assertFalse(vault.session.authorized(currentAccess.epoch))
                    assertFalse(slider.isShown)
                    assertEquals(WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE,
                        it.window.attributes.screenBrightness, .001f)
                    assertTrue(it.window.attributes.flags and WindowManager.LayoutParams.FLAG_SECURE != 0)
                }
            }
        } finally {
            vault.session.lock()
            root.deleteRecursively()
            authFiles.forEach(File::delete)
            aliases.filter(keys::containsAlias).forEach(keys::deleteEntry)
        }
    }

    private fun spread(grid: GridView) {
        val now = SystemClock.uptimeMillis()
        val centerX = grid.width / 2f
        val centerY = grid.getChildAt(0).height / 2f
        val left = centerX - grid.width / 8f
        val right = centerX + grid.width / 8f
        fun event(action: Int, vararg x: Float) {
            val properties = Array(x.size) { index -> android.view.MotionEvent.PointerProperties().apply {
                id = index
                toolType = android.view.MotionEvent.TOOL_TYPE_FINGER
            } }
            val coordinates = Array(x.size) { index -> android.view.MotionEvent.PointerCoords().apply {
                this.x = x[index]
                y = centerY
                pressure = 1f
                size = 1f
            } }
            val motion = android.view.MotionEvent.obtain(now, SystemClock.uptimeMillis(), action, x.size,
                properties, coordinates, 0, 0, 1f, 1f, 0, 0, android.view.InputDevice.SOURCE_TOUCHSCREEN, 0)
            try { grid.dispatchTouchEvent(motion) } finally { motion.recycle() }
        }
        val pointer = 1 shl android.view.MotionEvent.ACTION_POINTER_INDEX_SHIFT
        event(android.view.MotionEvent.ACTION_DOWN, left)
        event(android.view.MotionEvent.ACTION_POINTER_DOWN or pointer, left, right)
        event(android.view.MotionEvent.ACTION_MOVE, left - grid.width / 12f, right + grid.width / 12f)
        event(android.view.MotionEvent.ACTION_POINTER_UP or pointer, left, right)
        event(android.view.MotionEvent.ACTION_UP, left)
    }

    private fun grid(activity: VaultActivity) = tree(activity.window.decorView)
        .filterIsInstance<GridView>().first { it.isShown }

    private fun item(activity: VaultActivity, title: String, long: Boolean = false) {
        val grid = grid(activity)
        val cell = (0 until grid.childCount).map(grid::getChildAt)
            .first { it.contentDescription?.startsWith(title) == true }
        val position = grid.getPositionForView(cell)
        if (long) assertTrue(grid.onItemLongClickListener.onItemLongClick(grid, cell, position, grid.getItemIdAtPosition(position)))
        else assertTrue(grid.performItemClick(cell, position, grid.getItemIdAtPosition(position)))
    }

    private fun submitPin(activity: VaultActivity, explicit: Boolean = true) {
        for (digit in "4826") tap(activity, digit.toString())
        if (explicit) tap(activity, "Continue")
    }

    private fun tap(activity: VaultActivity, label: String) {
        val target = tree(activity.window.decorView).first { it.isShown && matches(it, label) }
        assertTrue(generateSequence(target) { it.parent as? View }.first { it.isClickable }.performClick())
    }

    private fun waitFor(scenario: ActivityScenario<VaultActivity>, label: String) =
        waitFor(scenario) { visible(it, label) }

    private fun waitFor(scenario: ActivityScenario<VaultActivity>, condition: (VaultActivity) -> Boolean) {
        val until = SystemClock.uptimeMillis() + 15_000
        do {
            instrumentation.waitForIdleSync()
            var ready = false
            scenario.onActivity { ready = condition(it) }
            if (ready) return
            SystemClock.sleep(40)
        } while (SystemClock.uptimeMillis() < until)
        var state = ""
        scenario.onActivity { activity ->
            val views = tree(activity.window.decorView).filter { it.isShown }.toList()
            val knownLabels = listOf("Unlock Private Vault", "Photos", "Albums", "No private media yet",
                "Field notes", "Night walk", activity.getString(R.string.text_the_vault_is_busy_try_again),
                activity.getString(R.string.text_operation_could_not_finish_check_access_and_available))
            val labels = knownLabels.filter { label -> views.any { matches(it, label) } }
            val grids = views.filterIsInstance<GridView>().map { "${it.count} items, ${it.childCount} laid out" }
            state = "labels=$labels grids=$grids"
        }
        error("Private gallery did not reach the expected UI state ($state)")
    }

    private fun waitForCell(scenario: ActivityScenario<VaultActivity>, title: String) =
        waitFor(scenario) { activity ->
            tree(activity.window.decorView).filterIsInstance<GridView>().any { grid ->
                grid.isShown && (0 until grid.childCount).any { index ->
                    grid.getChildAt(index).contentDescription?.startsWith(title) == true
                }
            }
        }

    private fun visible(activity: VaultActivity, label: String) =
        tree(activity.window.decorView).any { it.isShown && matches(it, label) }

    private fun matches(view: View, label: String): Boolean =
        (view is TextView && view.text == label) || view.contentDescription == label

    private fun tree(view: View): Sequence<View> = sequence {
        yield(view)
        if (view is ViewGroup) for (index in 0 until view.childCount) yieldAll(tree(view.getChildAt(index)))
    }
}
