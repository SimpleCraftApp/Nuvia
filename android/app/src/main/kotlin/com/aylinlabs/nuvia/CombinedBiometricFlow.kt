package com.aylinlabs.nuvia

import android.app.Activity
import android.app.AlertDialog
import android.view.WindowManager

internal fun VaultProfile.biometricSummary() = when {
    biometrics && recovery -> "Unlock and reset your PIN or pattern using biometrics."
    biometrics -> "Unlock is on. Set up biometric recovery."
    recovery -> "Recovery is on. Set up biometric unlock."
    else -> "Unlock or reset a forgotten PIN or pattern."
}

internal class CombinedBiometricFlow(
    private val host: Activity,
    private val prompt: BiometricDialog,
    private val active: () -> Boolean,
    private val request: (VaultEngine.(Long) -> VaultReply, (VaultReply) -> Unit) -> Unit,
    private val done: (String) -> Unit,
) {
    private var dialog: AlertDialog? = null
    private var generation = 0

    fun confirm(profile: VaultProfile, verify: (() -> Unit) -> Unit) {
        if (!active()) return
        val enabled = profile.biometrics && profile.recovery
        val incomplete = profile.biometrics != profile.recovery
        dialog?.dismiss()
        val builder = AlertDialog.Builder(host)
            .setTitle("Biometric unlock & recovery")
            .setMessage(if (enabled) "Turn off biometric unlock and recovery for this lock. Your PIN or pattern will still work."
                else "Use your enrolled biometrics to unlock and securely reset your PIN or pattern if you forget it.")
            .setNegativeButton("Cancel", null)
            .setPositiveButton(if (enabled) "Disable biometrics" else "Enable biometrics") { _, _ ->
                changeAfterVerification(verify, enable = !enabled)
            }
        if (incomplete) {
            builder.setNeutralButton("Disable biometrics") { _, _ -> changeAfterVerification(verify, enable = false) }
        }
        dialog = builder.create()
        dialog?.window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        dialog?.show()
        dialog?.window?.decorView?.let { NuviaVisualTheme.applyDialogTypography(it) }
    }

    private fun changeAfterVerification(verify: (() -> Unit) -> Unit, enable: Boolean) {
        verify {
            if (active()) {
                val stamp = ++generation
                if (enable) request({ beginCombinedBiometrics(it) }) { continueEnrollment(it, stamp, false) }
                else request({ disableBiometric(it) }) { reply ->
                    if (active() && stamp == generation) done(if (reply.outcome == VaultOutcome.SAVED)
                        "Biometrics disabled." else "Couldn’t disable biometrics.")
                }
            }
        }
    }

    private fun continueEnrollment(reply: VaultReply, stamp: Int, second: Boolean) {
        if (!active() || stamp != generation) return
        if (reply.outcome == VaultOutcome.SAVED) {
            done("Biometric unlock and recovery enabled.")
            return
        }
        val challenge = reply.challenge
        if (challenge == null) {
            done("Couldn’t enable biometrics. Check your enrolled biometrics and try again.")
            return
        }
        prompt.show(challenge, if (second) "Confirm biometric recovery" else "Enable biometrics") { cipher, message ->
            if (!active() || stamp != generation) return@show
            if (cipher == null) request({ cancelRecovery(); status() }) {
                if (active() && stamp == generation) done(message ?: "Enrollment cancelled.")
            } else {
                request({ finishCombinedBiometrics(challenge, cipher, it) }) { continueEnrollment(it, stamp, true) }
            }
        }
    }

    fun clear() {
        generation++
        dialog?.dismiss()
        dialog = null
    }
}
