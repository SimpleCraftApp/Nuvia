package com.simplecraft.nuvia

import android.app.Activity
import android.content.Intent
import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.Button
import android.widget.TextView
import androidx.core.view.WindowInsetsCompat
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.security.KeyStore
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

@RunWith(AndroidJUnit4::class)
class AppLockActivityTest {
    @Test fun settingsEnableNativeGatesAndRequireVerificationToDisable() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        val alias = SecurityDomain.APP_LOCK.alias
        val record = File(context.noBackupFilesDir, "nuvia-auth/app-lock.bin")
        val authDirectoryExisted = record.parentFile?.exists() == true
        assumeTrue(!listOf(record, File(record.path+".new"), File(record.path+".bak")).any(File::exists) &&
            !keyStore.containsAlias(alias))
        var authority: AppLock? = null
        try {
            ActivityScenario.launch(AppLockSettingsActivity::class.java).use { scenario ->
                scenario.onActivity { authority = AppLock.get(it) }
                awaitText(scenario,"Enable App Lock")
                scenario.onActivity {
                    assertBackIsBelowBars(it)
                    press(it, "Enable App Lock")
                    assertTrue(views(it.window.decorView).filterIsInstance<TextView>()
                        .any { label -> label.isShown && label.text == "Choose App Lock credential" })
                    assertFalse(views(it.window.decorView).filterIsInstance<Button>()
                        .any { button -> button.isShown && button.text == "Continue" })
                    press(it, "Pattern")
                }
                instrumentation.waitForIdleSync()
                scenario.onActivity {
                    assertBackIsBelowBars(it)
                    drawPattern(it, 0, 1, 4, 7)
                    press(it, "Continue")
                }
                instrumentation.waitForIdleSync()
                scenario.onActivity {
                    assertTrue(views(it.window.decorView).filterIsInstance<TextView>()
                        .any { label -> label.isShown && label.text == "Confirm Pattern" })
                    drawPattern(it, 0, 1, 4, 7)
                    assertTrue(views(it.window.decorView).filterIsInstance<Button>()
                        .first { button -> button.isShown && button.text == "Continue" }.isEnabled)
                    press(it, "Cancel")
                    assertFalse(record.exists())
                    press(it,"Enable App Lock")
                    press(it,"4-digit PIN")
                    pin(it,"7319")
                    pin(it,"7319")
                }
                awaitText(scenario,"Disable App Lock")
                scenario.recreate()
                awaitText(scenario,"Unlock Nuvia")
                scenario.onActivity {
                    assertTrue(it.window.attributes.flags and WindowManager.LayoutParams.FLAG_SECURE != 0)
                    pin(it,"7319", explicit = false)
                }
                awaitText(scenario,"Disable App Lock")
            }

            ActivityScenario.launch(MainActivity::class.java).use { scenario ->
                awaitText(scenario, "Unlock Nuvia")
                assertCapture(scenario, expected = false)
                scenario.onActivity { pin(it, "7319", explicit = false) }
                // Include asynchronous credential verification on software-rendered CI emulators.
                assertCapture(scenario, expected = true, timeoutMs = 30_000)
                scenario.recreate()
                awaitText(scenario, "Unlock Nuvia")
                assertCapture(scenario, expected = false)
            }

            val external = Intent(Intent.ACTION_VIEW, android.net.Uri.parse("content://invalid/preview"))
                .setClass(context, MediaViewerActivity::class.java)
            ActivityScenario.launch<MediaViewerActivity>(external).use { scenario ->
                awaitText(scenario,"Unlock Nuvia")
                scenario.onActivity {
                    assertEquals(View.INVISIBLE,it.findViewById<View>(android.R.id.content).visibility)
                }
            }
            ActivityScenario.launch(VaultActivity::class.java).use { scenario ->
                awaitText(scenario,"Unlock Nuvia")
                scenario.onActivity {
                    assertTrue(views(it.window.decorView).filterIsInstance<TextView>().none {
                        it.isShown && it.text == "Unlock Private Vault"
                    })
                }
            }

            ActivityScenario.launch(AppLockSettingsActivity::class.java).use { scenario ->
                awaitText(scenario,"Unlock Nuvia")
                scenario.onActivity { pin(it,"7319", explicit = false) }
                awaitText(scenario,"Disable App Lock")
                scenario.onActivity { press(it,"Disable App Lock"); pin(it,"0000") }
                awaitText(scenario,"That PIN didn’t match.")
                scenario.onActivity { pin(it,"7319") }
                awaitText(scenario,"Turn off App Lock")
                scenario.onActivity { press(it,"Turn off App Lock") }
                awaitText(scenario,"Enable App Lock")
                scenario.onActivity { press(it, "Enable App Lock") }
                awaitText(scenario, "Verify App Lock")
                scenario.onActivity { pin(it, "7319") }
                awaitText(scenario, "Disable App Lock")
            }
        } finally {
            // Drain pending PBKDF and atomic writes before deleting the disposable record.
            val drained = CountDownLatch(1)
            VaultService.get(context,SecurityDomain.APP_LOCK).dispatch(operation = { status() }) { drained.countDown() }
            check(drained.await(60,TimeUnit.SECONDS)) { "App Lock worker did not finish" }
            if (keyStore.containsAlias(alias)) keyStore.deleteEntry(alias)
            for (file in listOf(record, File(record.path+".new"), File(record.path+".bak"))) file.delete()
            if (!authDirectoryExisted) record.parentFile?.delete()
            authority?.let { coordinator ->
                instrumentation.runOnMainSync { coordinator.load() }
                val deadline = SystemClock.uptimeMillis()+30000
                var disabled = false
                do {
                    instrumentation.runOnMainSync { disabled = coordinator.profile?.enabled == false && coordinator.allowed }
                    if (disabled) break
                    SystemClock.sleep(40)
                } while (SystemClock.uptimeMillis()<deadline)
                assertTrue("Expected the disposable App Lock state to reset",disabled)
            }
        }
    }

    @Test fun launcherKeepsOnlyAppOwnedInputsAndPrivateActivitiesAreInternal() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        // ActivityScenario matches callbacks by the launch intent's action/category/component.
        val intent = Intent(Intent.ACTION_MAIN).setClass(context, MainActivity::class.java)
            .addCategory(Intent.CATEGORY_LAUNCHER).putExtra("test-marker", "disposable")
        ActivityScenario.launch<MainActivity>(intent).use { scenario ->
            scenario.onActivity {
                assertEquals(Intent.ACTION_MAIN, it.intent.action)
                assertTrue(it.intent.hasCategory(Intent.CATEGORY_LAUNCHER))
                assertFalse(it.intent.hasExtra("test-marker"))
                assertNull(it.intent.data)
            }
        }
        for (type in listOf(VaultActivity::class.java, AppLockSettingsActivity::class.java, MediaViewerActivity::class.java)) {
            val component = android.content.ComponentName(context,type)
            assertFalse(context.packageManager.getActivityInfo(component,0).exported)
        }
        assertEquals(0, context.applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_ALLOW_BACKUP)
        val domains = setOf(
            "root", "file", "database", "sharedpref", "external",
            "device_root", "device_file", "device_database", "device_sharedpref",
        )
        val rules = mapOf(
            R.xml.backup_rules to setOf("full-backup-content"),
            R.xml.data_extraction_rules to setOf("cloud-backup", "device-transfer"),
        )
        for ((id, sections) in rules) {
            context.resources.getXml(id).use { xml ->
                val exclusions = mutableMapOf<String, MutableSet<String>>()
                var section: String? = null
                while (xml.next() != org.xmlpull.v1.XmlPullParser.END_DOCUMENT) {
                    if (xml.eventType != org.xmlpull.v1.XmlPullParser.START_TAG) continue
                    when (xml.name) {
                        in sections -> section = xml.name
                        "include" -> fail("Manual Nuvia archives must remain separate from Android Auto Backup")
                        "exclude" -> {
                            assertEquals(".", xml.getAttributeValue(null, "path"))
                            assertTrue(exclusions.getOrPut(requireNotNull(section)) { mutableSetOf() }
                                .add(xml.getAttributeValue(null, "domain")))
                        }
                    }
                }
                assertEquals(sections.associateWith { domains }, exclusions)
            }
        }
    }

    @Test fun providerAndCloudRedirectAreScopedToSimpleCraft() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val packageName = context.packageName
        assertEquals("com.simplecraft.nuvia", packageName)

        val manager = context.packageManager
        val shares = requireNotNull(manager.resolveContentProvider("$packageName.publicshares", 0))
        assertEquals(packageName, shares.packageName)
        assertFalse(shares.exported)
        assertTrue(shares.grantUriPermissions)

    }

    private fun assertBackIsBelowBars(activity: Activity) {
        val root = activity.window.decorView
        val back = views(root).first { it.contentDescription == "Back" && it.isShown }
        val insets = WindowInsetsCompat.toWindowInsetsCompat(requireNotNull(root.rootWindowInsets), root)
        val top = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()).top
        val location = IntArray(2).also(back::getLocationInWindow)
        assertTrue(location[1] >= top)
        assertTrue(back.height >= (48 * back.resources.displayMetrics.density).toInt())
    }

    private fun drawPattern(activity: Activity, vararg path: Int) {
        val dots = views(activity.window.decorView).filter { it.isShown && it.contentDescription?.startsWith("Dot ") == true }
            .toList()
        assertEquals(9, dots.size)
        val board = dots.first().let { (it.parent.parent.parent as View) }
        assertTrue(board.width > 0 && board.height > 0)
        assertEquals(board.width, board.height)
        val down = SystemClock.uptimeMillis()
        fun point(dot: Int, action: Int) {
            val x = board.width * (dot % 3 + .5f) / 3
            val y = board.height * (dot / 3 + .5f) / 3
            val event = MotionEvent.obtain(down, SystemClock.uptimeMillis(), action, x, y, 0)
            try { assertTrue(board.dispatchTouchEvent(event)) } finally { event.recycle() }
        }
        point(path.first(), MotionEvent.ACTION_DOWN)
        for (dot in path.drop(1)) point(dot, MotionEvent.ACTION_MOVE)
        point(path.last(), MotionEvent.ACTION_UP)
    }

    private fun pin(activity: Activity, digits: String, explicit: Boolean = true) {
        for (digit in digits) press(activity,digit.toString())
        if (explicit) press(activity,"Continue")
    }

    private fun press(activity: Activity, label: String) {
        val text = views(activity.window.decorView).filterIsInstance<TextView>().first { it.isShown && it.text == label }
        val control = generateSequence<View>(text) { it.parent as? View }.first { it.isClickable }
        assertTrue(control.isEnabled)
        assertTrue(control.performClick())
    }

    private fun <A: Activity> awaitText(scenario: ActivityScenario<A>, label: String) {
        val deadline = SystemClock.uptimeMillis()+60000
        var visibleLabels = emptyList<String>()
        do {
            var shown = false
            scenario.onActivity { activity ->
                visibleLabels = views(activity.window.decorView).filterIsInstance<TextView>()
                    .filter { it.isShown }.map { it.text.toString() }.filter { it.length > 1 }.toList()
                shown = label in visibleLabels
            }
            if (shown) return
            SystemClock.sleep(50)
        } while (SystemClock.uptimeMillis()<deadline)
        throw AssertionError("Visible label not found: $label. Visible labels: $visibleLabels")
    }

    private fun views(view: View): Sequence<View> = sequence {
        yield(view)
        if (view is ViewGroup) for (i in 0 until view.childCount) yieldAll(views(view.getChildAt(i)))
    }
}
