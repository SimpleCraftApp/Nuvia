package com.aylinlabs.nuvia

import android.app.Activity
import android.content.Intent
import android.os.SystemClock
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.Button
import android.widget.TextView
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
                    pin(it,"7319")
                }
                awaitText(scenario,"Disable App Lock")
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
                scenario.onActivity { pin(it,"7319") }
                awaitText(scenario,"Disable App Lock")
                scenario.onActivity { press(it,"Disable App Lock"); pin(it,"0000") }
                awaitText(scenario,"That credential didn’t match.")
                scenario.onActivity { pin(it,"7319") }
                awaitText(scenario,"Turn off App Lock")
                scenario.onActivity { press(it,"Turn off App Lock") }
                awaitText(scenario,"Enable App Lock")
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
        for ((id, count) in listOf(R.xml.backup_rules to 1, R.xml.data_extraction_rules to 2)) {
            context.resources.getXml(id).use { xml ->
                var seen = 0
                while (xml.next() != org.xmlpull.v1.XmlPullParser.END_DOCUMENT) {
                    if (xml.eventType == org.xmlpull.v1.XmlPullParser.START_TAG && xml.name == "include") {
                        assertEquals("sharedpref", xml.getAttributeValue(null, "domain"))
                        assertEquals("nuvia_preferences.xml", xml.getAttributeValue(null, "path"))
                        seen++
                    }
                }
                assertEquals(count, seen)
            }
        }
    }

    private fun pin(activity: Activity, digits: String) {
        for (digit in digits) press(activity,digit.toString())
        press(activity,"Continue")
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
