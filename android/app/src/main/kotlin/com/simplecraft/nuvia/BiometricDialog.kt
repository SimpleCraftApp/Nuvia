package com.simplecraft.nuvia

import android.app.Activity
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.fragment.app.FragmentActivity
import javax.crypto.Cipher

/** Only the authenticated Cipher is returned. All authorization happens on the domain worker. */
internal class BiometricDialog(private val activity: Activity) {
    private var current: BiometricPrompt? = null
    private var generation = 0
    fun cancel() {
        generation++
        current?.cancelAuthentication()
        current = null
    }

    fun show(challenge: BiometricChallenge?, title: String, negative: String = "Use Nuvia credential", result: (Cipher?, String?) -> Unit) {
        cancel()
        val host = activity as FragmentActivity
        val strong = BiometricManager.Authenticators.BIOMETRIC_STRONG
        if (challenge == null || BiometricManager.from(host).canAuthenticate(strong) != BiometricManager.BIOMETRIC_SUCCESS) {
            result(null, activity.getString(R.string.ui_strong_biometrics_are_unavailable_use_your_nuvia_credential))
            return
        }
        val id = generation
        fun finish(cipher: Cipher?, message: String?) {
            if (id != generation) return
            generation++
            current = null
            result(cipher, message)
        }
        val prompt = BiometricPrompt(host, host.mainExecutor, object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationError(code: Int, message: CharSequence) = finish(null, message.toString())
            override fun onAuthenticationSucceeded(auth: BiometricPrompt.AuthenticationResult) = finish(auth.cryptoObject?.cipher, null)
        })
        current = prompt
        try {
            val info = BiometricPrompt.PromptInfo.Builder().setTitle(title).setAllowedAuthenticators(strong)
                .setNegativeButtonText(negative).build()
            prompt.authenticate(info, BiometricPrompt.CryptoObject(challenge.cipher))
        } catch (_: RuntimeException) { finish(null, activity.getString(R.string.ui_biometrics_unavailable_use_your_nuvia_credential)) }
    }
}
