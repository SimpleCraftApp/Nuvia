package com.simplecraft.nuvia

import android.app.Activity
import android.app.AlertDialog
import android.view.WindowManager
import android.view.View
import android.widget.FrameLayout

internal fun VaultProfile.biometricSummary(context: android.content.Context) = when {
    biometrics && recovery -> context.getString(R.string.text_unlock_and_reset_your_pin_or_pattern_using)
    biometrics -> context.getString(R.string.text_unlock_is_on_set_up_biometric_recovery)
    recovery -> context.getString(R.string.text_recovery_is_on_set_up_biometric_unlock)
    else -> context.getString(R.string.text_unlock_faster_and_securely_reset_your_pin_or)
}

internal enum class RecoveryStatus(val label: Int) {
    RECOMMENDED(R.string.text_recommended),
    ENABLED(R.string.orbit_recovery_enabled),
    ACTION_REQUIRED(R.string.orbit_recovery_action_required),
    UNAVAILABLE(R.string.orbit_recovery_unavailable);

    companion object {
        fun resolve(configured: Boolean, invalid: Boolean, available: Boolean) = when {
            configured && invalid -> ACTION_REQUIRED
            !available -> UNAVAILABLE
            configured -> ENABLED
            else -> RECOMMENDED
        }
    }
}

internal fun VaultProfile.recoveryStatus(context: android.content.Context): RecoveryStatus {
    val available = androidx.biometric.BiometricManager.from(context).canAuthenticate(
        androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG
    ) == androidx.biometric.BiometricManager.BIOMETRIC_SUCCESS
    return RecoveryStatus.resolve(recovery, recoveryKeyInvalid, available)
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
        val title = if (enabled) host.getString(R.string.text_disable_biometric_unlock_recovery) else host.getString(R.string.text_enable_biometric_unlock_recovery)
        val body = if (enabled) host.getString(R.string.text_turn_off_biometric_unlock_and_recovery_for_this)
            else host.getString(R.string.text_use_your_enrolled_biometrics_to_unlock_and_securely)
        val action = if (enabled) host.getString(R.string.text_disable_biometrics) else host.getString(R.string.text_enable_biometrics)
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
            val alternative: Pair<String, () -> Unit>? = if (incomplete) host.getString(R.string.text_disable_biometrics) to { choose(false) } else null
            if (menu.showPanel(anchor, v4Confirmation(host, title, body, VaultGlyph.SHIELD, action,
                    alternative = alternative, cancel = { menu.dismiss() }, confirm = { choose(!enabled) }),
                    NativeFluidKind.PREFERENCE, fill = VaultStyle(host).raised,
                    onDismiss = { if (panel === menu) panel = null })) return
            panel = null
        }
        val builder = AlertDialog.Builder(host)
            .setTitle(title)
            .setMessage(body)
            .setNegativeButton(host.getString(R.string.action_cancel), null)
            .setPositiveButton(if (enabled) host.getString(R.string.text_disable_biometrics) else host.getString(R.string.text_enable_biometrics)) { _, _ ->
                changeAfterVerification(verify, enable = !enabled)
            }
        if (incomplete) {
            builder.setNeutralButton(host.getString(R.string.text_disable_biometrics)) { _, _ -> changeAfterVerification(verify, enable = false) }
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
                        host.getString(R.string.text_biometrics_disabled) else host.getString(R.string.text_couldn_t_disable_biometrics))
                }
            }
        }
    }

    private fun continueEnrollment(reply: VaultReply, stamp: Int, second: Boolean) {
        if (!active() || stamp != generation) return
        if (reply.outcome == VaultOutcome.SAVED) {
            done(host.getString(R.string.text_biometric_unlock_and_recovery_enabled))
            return
        }
        val challenge = reply.challenge
        if (challenge == null) {
            done(host.getString(R.string.text_couldn_t_enable_biometrics_check_your_enrolled_biometrics))
            return
        }
        prompt.show(challenge, if (second) host.getString(R.string.text_confirm_biometric_recovery) else host.getString(R.string.text_enable_biometrics)) { cipher, message ->
            if (!active() || stamp != generation) return@show
            if (cipher == null) request({ cancelRecovery(); status() }) {
                if (active() && stamp == generation) done(message ?: host.getString(R.string.text_enrollment_cancelled))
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
