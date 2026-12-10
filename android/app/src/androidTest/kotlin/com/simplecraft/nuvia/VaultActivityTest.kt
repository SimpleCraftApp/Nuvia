package com.simplecraft.nuvia

import android.os.Build
import android.os.SystemClock
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.view.contentcapture.ContentCaptureManager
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
    fun recoveryClipboardMarksTheSecretAndIgnoresChangedClips() {
        val token = UUID.randomUUID().toString()
        val text = "Synthetic recovery clipboard sample"
        val fingerprint = SensitiveRecoveryClipboard.digest(text)
        try {
            val clip = SensitiveRecoveryClipboard.marked(text, token)
            assertTrue(clip.description.extras?.getBoolean("android.content.extra.IS_SENSITIVE") == true)
            assertTrue(SensitiveRecoveryClipboard.unchanged(clip, token, fingerprint))
            assertFalse(SensitiveRecoveryClipboard.unchanged(clip, "different token", fingerprint))
            assertFalse(SensitiveRecoveryClipboard.unchanged(
                SensitiveRecoveryClipboard.marked("Altered clipboard", token), token, fingerprint))
            assertFalse(SensitiveRecoveryClipboard.unchanged(
                android.content.ClipData.newPlainText("Another app", text), token, fingerprint))
        } finally { fingerprint.fill(0) }
    }

    @Test
    fun credentialRecoveryPreservesTheExistingEncryptedVault() {
        val id = UUID.randomUUID()
        val authDir = File(context.noBackupFilesDir, "recovery-auth-$id")
        val mediaDir = File(context.noBackupFilesDir, "recovery-media-$id")
        val authAlias = "nuvia.test.recovery.auth.$id"
        val rootAlias = "nuvia.test.recovery.media.$id"
        val domain = SecurityDomain.PRIVATE_VAULT
        val records = AndroidVaultRecords(context, domain, authDir, authAlias)
        val session = VaultSession(domain)
        val media = VaultStorage(mediaDir, session, rootAlias)
        val source = File(context.cacheDir, "recovery-source-$id")
        val pin = "486073".toCharArray()
        val pattern = "01258".toCharArray()
        val cipherKey = javax.crypto.KeyGenerator.getInstance("AES").apply { init(256) }.generateKey()
        val biometric = object : BiometricKeys(domain, recovery = true) {
            override fun prepare(record: VaultRecord, enroll: Boolean, epoch: Long): BiometricChallenge {
                val cipher = javax.crypto.Cipher.getInstance("AES/GCM/NoPadding")
                if (enroll) cipher.init(javax.crypto.Cipher.ENCRYPT_MODE, cipherKey)
                else cipher.init(javax.crypto.Cipher.DECRYPT_MODE, cipherKey,
                    javax.crypto.spec.GCMParameterSpec(128, requireNotNull(record.recovery), 0, 12))
                return BiometricChallenge(cipher, enroll, epoch)
            }
            override fun remove() {}
        }
        val engine = VaultEngine(records, { VaultClock(1, SystemClock.elapsedRealtime()) }, session,
            recoveryBiometrics = biometric)
        try {
            session.resume(0L, false)
            val initial = session.token()
            assertEquals(VaultOutcome.ACCEPTED, engine.setCredential(VaultMethod.PIN6, pin, initial).outcome)
            assertTrue(session.grant(initial))
            source.writeBytes(ByteArray(4096) { (it % 181).toByte() })
            val access = session.storageAccess()
            media.write(access, id, source, byteArrayOf(8))
            val wrappedRoot = File(mediaDir, "root.v1").readBytes()
            assertEquals(VaultOutcome.ACCEPTED, engine.verify(pin, initial).outcome)
            val enabled = requireNotNull(engine.beginRecovery(true, initial).challenge)
            assertEquals(VaultOutcome.SAVED, engine.finishRecovery(enabled, enabled.cipher, initial).outcome)
            assertTrue(requireNotNull(records.read()).recovery != null)

            session.lock()
            val epoch = session.token()
            val proof = requireNotNull(engine.beginRecovery(false, epoch).challenge)
            val grant = requireNotNull(engine.finishRecovery(proof, proof.cipher, epoch).recoveryGrant)
            assertFalse(session.isUnlocked())
            assertEquals(VaultOutcome.SAVED, engine.recoverCredential(grant, VaultMethod.PATTERN, pattern, epoch).outcome)
            assertFalse(session.isUnlocked())
            assertEquals(VaultOutcome.WRONG, engine.verify(pin, epoch).outcome)
            assertEquals(VaultOutcome.ACCEPTED, engine.verify(pattern, epoch).outcome)
            assertTrue(session.grant(epoch))
            assertTrue(wrappedRoot.contentEquals(File(mediaDir, "root.v1").readBytes()))
            media.reader(session.storageAccess(), id).use { reader ->
                val restored = ByteArray(source.length().toInt())
                assertEquals(restored.size, reader.readAt(0L, restored, 0, restored.size))
                assertTrue(source.readBytes().contentEquals(restored))
            }
        } finally {
            session.lock()
            pin.fill('\u0000')
            pattern.fill('\u0000')
            source.delete()
            authDir.deleteRecursively()
            mediaDir.deleteRecursively()
            KeyStore.getInstance("AndroidKeyStore").apply { load(null); deleteEntry(authAlias); deleteEntry(rootAlias) }
        }
    }

    @Test
    fun firstCredentialEntryAndBackDispatchKeepTheWindowProtected() {
        val directory = File(context.noBackupFilesDir, "nuvia-auth")
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        // This test only exercises the setup form; it never writes the actual vault record.
        assumeTrue(!directory.exists() && !store.containsAlias(SecurityDomain.PRIVATE_VAULT.alias))
        ActivityScenario.launch(VaultActivity::class.java).use { scenario ->
            awaitText(scenario, "Set up Private Vault")
            scenario.onActivity { activity ->
                assertTrue(activity.window.attributes.flags and WindowManager.LayoutParams.FLAG_SECURE != 0)
                assertEquals(View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS, activity.window.decorView.importantForAutofill)
                assertFalse(activity.getSystemService(ContentCaptureManager::class.java)?.isContentCaptureEnabled == true)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    val forms = views(activity.window.decorView).filterIsInstance<CredentialSurface>().toList()
                    assertTrue(forms.isNotEmpty())
                    for (form in forms) {
                        assertEquals(View.IMPORTANT_FOR_CONTENT_CAPTURE_NO_EXCLUDE_DESCENDANTS, form.importantForContentCapture)
                    }
                }
                button(activity, "Set up Private Vault").performClick()
                assertFalse(views(activity.window.decorView).filterIsInstance<TextView>().any { it.text == "6-digit PIN" })
                pressMethod(activity, "4-digit PIN")
                for (digit in "0857") button(activity, digit.toString()).performClick()
                assertTrue(button(activity, "Continue").performClick())
                assertNotNull(views(activity.window.decorView).filterIsInstance<TextView>()
                    .firstOrNull { it.text == "Confirm 4-digit PIN" })
                assertFalse(button(activity, "Continue").isEnabled)
                for (digit in "0858") button(activity, digit.toString()).performClick()
                assertTrue(button(activity, "Continue").performClick())
                assertTrue(views(activity.window.decorView).filterIsInstance<TextView>()
                    .any { it.text.toString().startsWith("The entries didn’t match") })
                button(activity, "Choose another method").performClick()
                pressMethod(activity, "4-digit PIN")
                for (digit in "0936") button(activity, digit.toString()).performClick()
                assertTrue(button(activity, "Continue").isEnabled)
            }
            scenario.onActivity { activity ->
                activity.onBackPressedDispatcher.onBackPressed()
                assertTrue(activity.isFinishing)
                assertTrue(activity.window.attributes.flags and WindowManager.LayoutParams.FLAG_SECURE != 0)
            }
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

    private fun pressMethod(activity: VaultActivity, label: String) {
        val text = views(activity.window.decorView).filterIsInstance<TextView>().first { it.isShown && it.text == label }
        val control = generateSequence<View>(text) { it.parent as? View }.first { it.isClickable }
        assertTrue(control.performClick())
    }

    private fun button(activity: VaultActivity, text: String) =
        views(activity.window.decorView).filterIsInstance<Button>().first { it.text.toString().startsWith(text) }

    private fun views(view: View): Sequence<View> = sequence {
        yield(view)
        if (view is ViewGroup) for (index in 0 until view.childCount) yieldAll(views(view.getChildAt(index)))
    }
}
