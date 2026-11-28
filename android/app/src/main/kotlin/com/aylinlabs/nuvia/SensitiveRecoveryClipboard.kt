package com.aylinlabs.nuvia

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.os.PersistableBundle
import java.security.MessageDigest
import java.util.UUID

/** Clip markers are in memory only. Android may restrict clipboard reads after focus is lost. */
internal object SensitiveRecoveryClipboard {
    private const val TOKEN = "com.aylinlabs.nuvia.recovery.clip"
    private const val SENSITIVE = "android.content.extra.IS_SENSITIVE"
    private val main = Handler(Looper.getMainLooper())

    fun copy(context: Context, secret: CharArray) {
        val manager = context.getSystemService(ClipboardManager::class.java)
        val text = String(secret)
        val token = UUID.randomUUID().toString()
        val expected = digest(text)
        val clip = ClipData.newPlainText("Nuvia recovery key", text)
        clip.description.extras = PersistableBundle().apply {
            putBoolean(SENSITIVE, true)
            putString(TOKEN, token)
        }
        manager.setPrimaryClip(clip)
        main.postDelayed({
            try {
                if (manager.primaryClipDescription?.extras?.getString(TOKEN) == token) {
                    val current = manager.primaryClip
                    if (current?.description?.extras?.getString(TOKEN) == token &&
                        current.itemCount == 1 && current.getItemAt(0).text?.let { same(it, expected) } == true) {
                        manager.clearPrimaryClip()
                    }
                }
            } catch (_: RuntimeException) {
                // Background clipboard access can be denied by Android.
            } finally { expected.fill(0) }
        }, 60_000L)
    }

    private fun same(text: CharSequence, expected: ByteArray): Boolean {
        val other = digest(text)
        return try { MessageDigest.isEqual(expected, other) } finally { other.fill(0) }
    }

    private fun digest(text: CharSequence): ByteArray = MessageDigest.getInstance("SHA-256").run {
        for (char in text) {
            update((char.code ushr 8).toByte())
            update(char.code.toByte())
        }
        digest()
    }
}
