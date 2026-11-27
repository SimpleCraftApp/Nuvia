package com.aylinlabs.nuvia

import android.os.SystemClock
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.Button
import android.widget.TextView
import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.security.KeyStore
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class VaultActivityTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context get() = instrumentation.targetContext

    @Test
    fun deviceKeyEncryptsAndAuthenticatesAnIsolatedRecord() {
        val tag = UUID.randomUUID().toString()
        val path = File(context.noBackupFilesDir, "vault-test-$tag")
        val domain = SecurityDomain.PRIVATE_VAULT
        val alias = "${domain.alias}.test.$tag"
        val store = AndroidVaultRecords(context, domain, directory = path, alias = alias)
        try {
            val credential = VaultDerivation().create(VaultMethod.PIN6, "418062".toCharArray())
            store.write(VaultRecord(credential, VaultOptions(entrance = VaultEntrance.BOTH)))
            val file = File(path, "vault.bin")
            val original = file.readBytes()
            assertFalse(String(original, Charsets.ISO_8859_1).contains("418062"))
            assertEquals(VaultEntrance.BOTH, store.read()?.options?.entrance)
            assertTrue(VaultDerivation().matches(requireNotNull(store.read()).credential, "418062".toCharArray()))

            file.writeBytes(original.copyOf().apply { this[lastIndex] = (this[lastIndex].toInt() xor 1).toByte() })
            assertTrue(runCatching { store.read() }.isFailure)
            file.writeBytes(original)
            val keys = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
            keys.deleteEntry(alias)
            assertTrue(runCatching { store.read() }.isFailure)
            assertTrue(file.exists())
        } finally {
            val keys = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
            if (keys.containsAlias(alias)) keys.deleteEntry(alias)
            File(path, "vault.bin").delete()
            path.delete()
        }
    }

    @Test
    fun firstCredentialEntryAndSystemBackKeepTheWindowProtected() {
        val directory = File(context.noBackupFilesDir, "nuvia-auth")
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        // This test only exercises the setup form; it never writes the actual vault record.
        assumeTrue(!directory.exists() && !store.containsAlias(SecurityDomain.PRIVATE_VAULT.alias))
        ActivityScenario.launch(VaultActivity::class.java).use { scenario ->
            awaitText(scenario, "Set up Private Vault")
            scenario.onActivity { activity ->
                assertTrue(activity.window.attributes.flags and WindowManager.LayoutParams.FLAG_SECURE != 0)
                assertEquals(View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS, activity.window.decorView.importantForAutofill)
                assertEquals(View.IMPORTANT_FOR_CONTENT_CAPTURE_NO_EXCLUDE_DESCENDANTS, activity.window.decorView.importantForContentCapture)
                button(activity, "6-digit PIN").performClick()
                for (digit in "085716") button(activity, digit.toString()).performClick()
                assertTrue(button(activity, "Continue").performClick())
                assertNotNull(views(activity.window.decorView).filterIsInstance<TextView>()
                    .firstOrNull { it.text == "Confirm 6-digit PIN" })
                assertFalse(button(activity, "Continue").isEnabled)
                for (digit in "085717") button(activity, digit.toString()).performClick()
                assertTrue(button(activity, "Continue").performClick())
                assertTrue(views(activity.window.decorView).filterIsInstance<TextView>()
                    .any { it.text.toString().startsWith("The entries didn’t match") })
                button(activity, "Choose another method").performClick()
                button(activity, "4-digit PIN").performClick()
                for (digit in "0936") button(activity, digit.toString()).performClick()
                assertTrue(button(activity, "Continue").isEnabled)
            }
            instrumentation.sendKeyDownUpSync(KeyEvent.KEYCODE_BACK)
            val until = SystemClock.uptimeMillis() + 5000
            while (scenario.state != Lifecycle.State.DESTROYED && SystemClock.uptimeMillis() < until) {
                SystemClock.sleep(40)
            }
            assertEquals(Lifecycle.State.DESTROYED, scenario.state)
            assertFalse(directory.exists())
        }
    }

    @Test
    fun patternDotsExposeAnAccessibleAlternativeToDragging() {
        instrumentation.runOnMainSync {
            var entered: CharArray? = null
            val pad = VaultPatternPad(context, VaultStyle(context), true) { entered = it }
            for (dot in listOf(1, 3, 9)) {
                assertTrue(views(pad).first { it.contentDescription == "Dot $dot" }.performClick())
            }
            val submit = views(pad).filterIsInstance<Button>().first { it.text == "Continue" }
            assertTrue(submit.isEnabled)
            assertTrue(submit.performClick())
            assertEquals("01258", String(requireNotNull(entered)))
            entered?.fill('\u0000')
            pad.clear()
            assertFalse(submit.isEnabled)
        }
    }

    private fun awaitText(scenario: ActivityScenario<VaultActivity>, text: String) {
        val deadline = SystemClock.uptimeMillis() + 8000
        do {
            var found = false
            scenario.onActivity { activity ->
                found = views(activity.window.decorView).filterIsInstance<TextView>().any { it.text == text }
            }
            if (found) return
            SystemClock.sleep(40)
        } while (SystemClock.uptimeMillis() < deadline)
        throw AssertionError("Timed out waiting for $text")
    }

    private fun button(activity: VaultActivity, text: String) =
        views(activity.window.decorView).filterIsInstance<Button>().first { it.text.toString().startsWith(text) }

    private fun views(view: View): Sequence<View> = sequence {
        yield(view)
        if (view is ViewGroup) for (index in 0 until view.childCount) yieldAll(views(view.getChildAt(index)))
    }
}
