package com.aylinlabs.nuvia

import android.app.Activity
import android.app.AlertDialog
import android.view.WindowManager
import android.view.View
import android.widget.FrameLayout

internal fun VaultProfile.biometricSummary() = when {
    biometrics && recovery -> "Unlock and reset your PIN or pattern using biometrics."
    biometrics -> "Unlock is on. Set up biometric recovery."
    recovery -> "Recovery is on. Set up biometric unlock."
    else -> "Unlock faster and securely reset your PIN or pattern if forgotten."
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
    private var panel: AnchoredViewerMenu? = null

    fun confirm(profile: VaultProfile, anchor: View, verify: (() -> Unit) -> Unit) {
        if (!active()) return
        val enabled = profile.biometrics && profile.recovery
        val incomplete = profile.biometrics != profile.recovery
        dialog?.dismiss()
        panel?.dismiss(animated = false)
        val title = if (enabled) "Disable biometric unlock & recovery?" else "Enable biometric unlock & recovery?"
        val body = if (enabled) "Turn off biometric unlock and recovery for this lock. Your PIN or pattern will still work."
            else "Use your enrolled biometrics to unlock and securely reset your PIN or pattern if you forget it."
        val action = if (enabled) "Disable biometrics" else "Enable biometrics"
        val secure = host.window.attributes.flags and WindowManager.LayoutParams.FLAG_SECURE != 0
        val frame = host.findViewById<FrameLayout>(android.R.id.content)
        if (secure && frame != null) {
            val menu = AnchoredViewerMenu(host, frame, NuviaVisualTheme.reducedMotion(host)) {}
            panel = menu
            fun choose(enable: Boolean) {
                if (panel !== menu || !menu.showing || !active()) return
                menu.dismiss(animated = false)
                changeAfterVerification(verify, enable)
            }
            val alternative: Pair<String, () -> Unit>? = if (incomplete) "Disable biometrics" to { choose(false) } else null
            if (menu.showPanel(anchor, v4Confirmation(host, title, body, VaultGlyph.SHIELD, action,
                    alternative = alternative, cancel = { menu.dismiss() }, confirm = { choose(!enabled) }),
                    NativeFluidKind.PREFERENCE, fill = VaultStyle(host).raised,
                    onDismiss = { if (panel === menu) panel = null })) return
            panel = null
        }
        val builder = AlertDialog.Builder(host)
            .setTitle(title)
            .setMessage(body)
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

    fun dismiss() = panel?.dismiss() == true

    fun clear() {
        generation++
        panel?.dismiss(animated = false)
        panel = null
        dialog?.dismiss()
        dialog = null
    }
}
