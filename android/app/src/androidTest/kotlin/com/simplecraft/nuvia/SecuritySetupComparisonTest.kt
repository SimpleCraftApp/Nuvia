package com.simplecraft.nuvia

import android.app.Activity
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.ParcelFileDescriptor
import android.os.SystemClock
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.TextView
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith

/** Uses only platform and test APIs shared by both signed upgrade fixture APKs. */
@RunWith(AndroidJUnit4::class)
class SecuritySetupComparisonTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()

    @Test fun captureBlankCredentialSetupScreens() {
        val revision = InstrumentationRegistry.getArguments().getString("nuviaSecuritySetupPreview")
        assumeTrue(revision == "before" || revision == "after")
        val authDirectory = File(instrumentation.targetContext.noBackupFilesDir, "nuvia-auth")
        // The companion upgrade test uses a separate directory. Never render an enrolled lock.
        assertFalse(File(authDirectory, "app-lock.bin").exists())
        assertFalse(File(authDirectory, "vault.bin").exists())
        ActivityScenario.launch(AppLockSettingsActivity::class.java).use { scenario ->
            press(scenario, "Enable App Lock")
            val method = "4-digit PIN"
            press(scenario, method)
            capture(scenario, "Create $method", "$revision-app-lock-pin")
        }
        ActivityScenario.launch(VaultActivity::class.java).use { scenario ->
            press(scenario, "Set up Private Vault")
            press(scenario, "Pattern")
            capture(scenario, "Create Pattern", "$revision-vault-pattern")
        }
        assertFalse(File(authDirectory, "app-lock.bin").exists())
        assertFalse(File(authDirectory, "vault.bin").exists())
    }

    private fun <A : Activity> visit(scenario: ActivityScenario<A>, label: String, action: (A, View) -> Unit) {
        val deadline = SystemClock.uptimeMillis() + 15_000
        do {
            var found = false
            instrumentation.waitForIdleSync()
            scenario.onActivity { activity ->
                val target = views(activity.window.decorView).filterIsInstance<TextView>()
                    .firstOrNull {
                        it.isShown && it.text.toString().substringBefore('\n').equals(label, ignoreCase = true)
                    }
                if (target != null) {
                    action(activity, target)
                    found = true
                }
            }
            if (found) return
            SystemClock.sleep(40)
        } while (SystemClock.uptimeMillis() < deadline)
        throw AssertionError("Blank setup did not show $label")
    }

    private fun <A : Activity> press(scenario: ActivityScenario<A>, label: String) {
        visit(scenario, label) { _, target ->
            val control = generateSequence(target) { it.parent as? View }.first { it.isClickable }
            assertTrue(control.performClick())
        }
    }

    private fun <A : Activity> capture(scenario: ActivityScenario<A>, title: String, name: String) {
        lateinit var bitmap: Bitmap
        visit(scenario, title) { activity, _ ->
            assertTrue(activity.window.attributes.flags and WindowManager.LayoutParams.FLAG_SECURE != 0)
            val root = activity.window.decorView
            bitmap = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888)
            // Draw only the app's blank view tree inside instrumentation. System capture stays blocked.
            root.draw(Canvas(bitmap))
        }
        try {
            val pipes = instrumentation.uiAutomation.executeShellCommandRw("dd of=/data/local/tmp/nuvia-security-$name.png")
            ParcelFileDescriptor.AutoCloseInputStream(pipes[0]).use { stdout ->
                ParcelFileDescriptor.AutoCloseOutputStream(pipes[1]).use { input ->
                    assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG, 100, input))
                }
                assertEquals(-1, stdout.read())
            }
        } finally {
            bitmap.recycle()
        }
    }

    private fun views(view: View): Sequence<View> = sequence {
        yield(view)
        if (view is ViewGroup) for (index in 0 until view.childCount) yieldAll(views(view.getChildAt(index)))
    }
}
