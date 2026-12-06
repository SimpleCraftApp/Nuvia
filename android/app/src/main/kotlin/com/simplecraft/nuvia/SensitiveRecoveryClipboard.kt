package com.simplecraft.nuvia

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
    private const val TOKEN = "com.simplecraft.nuvia.recovery.clip"
    private const val SENSITIVE = "android.content.extra.IS_SENSITIVE"
    private val main = Handler(Looper.getMainLooper())

    fun copy(context: Context, secret: CharArray) {
        val manager = context.getSystemService(ClipboardManager::class.java)
        val text = String(secret)
        val token = UUID.randomUUID().toString()
        val expected = digest(text)
        manager.setPrimaryClip(marked(text, token))
        main.postDelayed({
            try {
                if (manager.primaryClipDescription?.extras?.getString(TOKEN) == token) {
                    val current = manager.primaryClip
                    if (unchanged(current, token, expected)) {
                        manager.clearPrimaryClip()
                    }
                }
            } catch (_: RuntimeException) {
                // Background clipboard access can be denied by Android.
            } finally { expected.fill(0) }
        }, 60_000L)
    }

    internal fun marked(text: CharSequence, token: String) = ClipData.newPlainText("Nuvia recovery key", text).apply {
        description.extras = PersistableBundle().apply {
            putBoolean(SENSITIVE, true)
            putString(TOKEN, token)
        }
    }

    internal fun unchanged(clip: ClipData?, token: String, expected: ByteArray): Boolean {
        if (clip == null || clip.description.extras?.getString(TOKEN) != token || clip.itemCount != 1) return false
        val text = clip.getItemAt(0).text ?: return false
        val other = digest(text)
        return try { MessageDigest.isEqual(expected, other) } finally { other.fill(0) }
    }

    internal fun digest(text: CharSequence): ByteArray = MessageDigest.getInstance("SHA-256").run {
        for (char in text) {
            update((char.code ushr 8).toByte())
            update(char.code.toByte())
        }
        digest()
    }
}
