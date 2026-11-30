package com.aylinlabs.nuvia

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
                    tap(activity, "4-digit PIN")
                    submitPin(activity)
                    submitPin(activity)
                }
                waitFor(scenario, "No private media yet")
                val access = vault.session.storageAccess()
                val folders = vault.storage.catalog(access) { catalog ->
                    val parent = catalog.create("Field notes", null)
                    parent to catalog.create("Night walk", parent)
                }
                val png = File.createTempFile("nuvia-synthetic-photo", ".png", context.cacheDir)
                try {
                    val bitmap = Bitmap.createBitmap(600, 400, Bitmap.Config.ARGB_8888)
                    try {
                        bitmap.eraseColor(Color.MAGENTA)
                        png.outputStream().use { assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)) }
                    } finally { bitmap.recycle() }
                    for (name in listOf("Bridge.png", "River.png")) {
                        png.inputStream().use { source ->
                            vault.storage.importItem(access,
                                PrivateItem(UUID.randomUUID(), folders.second, name, "image/png", 0, 0,
                                    png.length(), 600, 400),
                                source, CancellationSignal(), { _, _ -> }) {}
                        }
                    }
                } finally { png.delete() }

                scenario.recreate()
                waitFor(scenario, "Unlock Private Vault")
                scenario.onActivity { submitPin(it) }
                waitFor(scenario, "Private Vault")
                scenario.onActivity { tap(it, "Albums") }
                waitFor(scenario, "Field notes")
                scenario.onActivity { activity -> item(activity, "Field notes") }
                waitFor(scenario, "Night walk")
                scenario.onActivity { activity -> item(activity, "Night walk") }
                waitFor(scenario, "Bridge.png")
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
                scenario.onActivity { tap(it, "Back") }
                waitFor(scenario, "Night walk")
                scenario.onActivity { activity ->
                    item(activity, "Night walk", long = true)
                    assertTrue(visible(activity, "Organize selection"))
                    assertFalse(visible(activity, "Delete selected private media"))
                    assertFalse(visible(activity, "Up one album"))
                    assertFalse(visible(activity, "In album"))
                    tap(activity, "Clear selection")
                }
                instrumentation.sendKeyDownUpSync(KeyEvent.KEYCODE_BACK)
                waitFor(scenario, "Field notes")
                val currentAccess = vault.session.storageAccess()
                scenario.moveToState(Lifecycle.State.CREATED)
                assertFalse(vault.session.authorized(currentAccess.epoch))
            }
        } finally {
            vault.session.lock()
            root.deleteRecursively()
            authFiles.forEach(File::delete)
            aliases.filter(keys::containsAlias).forEach(keys::deleteEntry)
        }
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

    private fun submitPin(activity: VaultActivity) {
        for (digit in "4826") tap(activity, digit.toString())
        tap(activity, "Continue")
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
        error("Private gallery did not reach the expected UI state")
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
