package com.simplecraft.nuvia

import android.app.Activity
import android.widget.LinearLayout

/** This UI holds no authorization beyond the current foreground recovery sequence. */
internal class CredentialRecoveryFlow(
    private val host: Activity,
    private val style: VaultStyle,
    private val dialog: BiometricDialog,
    private val page: (String, String?, LinearLayout.() -> Unit) -> Unit,
    private val request: (CharArray?, VaultEngine.(Long) -> VaultReply, (VaultReply) -> Unit) -> Unit,
    private val done: (String?) -> Unit
) {
    private var input: VaultInput? = null
    private var first: CharArray? = null
    private var generation = 0

    fun cancel() {
        generation++
        input?.clear()
        input = null
        first?.fill('\u0000')
        first = null
    }

    private fun leave(message: String? = null) {
        cancel()
        dialog.cancel()
        // Invalidate a completed prompt even when the activity stays in the foreground.
        request(null, { cancelRecovery(); status() }) { done(message) }
    }

    fun start(profile: VaultProfile, domain: SecurityDomain) {
        cancel()
        val title = if (profile.method == VaultMethod.PATTERN) host.getString(R.string.forgot_pattern) else host.getString(R.string.forgot_pin)
        val vault = domain == SecurityDomain.PRIVATE_VAULT
        val message = if (profile.recovery)
            host.getString(R.string.text_use_your_enrolled_strong_biometrics_then_choose_a)
        else if (vault)
            host.getString(R.string.text_biometric_recovery_must_be_enabled_with_the_current)
        else
            host.getString(R.string.text_biometric_recovery_must_be_enabled_with_the_current_2)
        page(title, message) {
            if (profile.recovery) addView(style.button(host.getString(R.string.copy_reset_using_biometrics), true) { authenticate(profile) })
            addView(style.button(host.getString(R.string.copy_back_to_unlock)) { leave() })
        }
    }

    private fun authenticate(profile: VaultProfile) {
        val stamp = ++generation
        page(host.getString(R.string.text_verify_recovery), host.getString(R.string.text_android_verifies_your_enrolled_biometrics)) {}
        request(null, { beginRecovery(false, it) }) { response ->
            if (stamp != generation) return@request
            val challenge = response.challenge
            dialog.show(challenge, host.getString(R.string.text_authorize_credential_recovery), host.getString(R.string.copy_cancel_recovery)) prompt@{ cipher, _ ->
                if (stamp != generation) return@prompt
                if (cipher == null || challenge == null) {
                    leave(host.getString(R.string.text_biometric_recovery_was_unavailable_or_cancelled))
                    return@prompt
                }
                request(null, { finishRecovery(challenge, cipher, it) }) { reply ->
                    if (stamp == generation) {
                        if (reply.recoveryGrant == null) leave(host.getString(R.string.text_biometric_recovery_could_not_verify_this_lock))
                        else choose(reply.recoveryGrant, profile.options.hideTrail)
                    }
                }
            }
        }
    }

    private fun choose(grant: RecoveryGrant, hideTrail: Boolean) {
        page(host.getString(R.string.text_choose_a_new_credential), host.getString(R.string.text_recovery_replaces_this_lock_s_pin_or_pattern)) {
            for (method in VaultMethod.enrollmentMethods) {
                addView(style.setting(host.getString(method.label), null, VaultGlyph.KEY) { enter(grant, method, hideTrail) })
            }
            addView(style.button(host.getString(R.string.copy_cancel_recovery)) { leave() })
        }
    }

    private fun enter(grant: RecoveryGrant, method: VaultMethod, hideTrail: Boolean, error: String? = null) {
        input?.clear()
        val confirming = first != null
        page(if (confirming) host.getString(R.string.credential_confirm, host.getString(method.label)) else host.getString(R.string.credential_create, host.getString(method.label)),
            error ?: if (confirming) host.getString(R.string.text_enter_the_same_credential_again) else null) {
            val widget = appCredentialInput(host, style, method, hideTrail) submit@{ entered ->
                input?.clear()
                val initial = first
                first = null
                if (initial == null) {
                    first = entered
                    enter(grant, method, hideTrail)
                    return@submit
                }
                var mismatch = initial.size xor entered.size
                for (index in 0 until minOf(initial.size, entered.size)) {
                    mismatch = mismatch or (initial[index].code xor entered[index].code)
                }
                initial.fill('\u0000')
                if (mismatch != 0) {
                    entered.fill('\u0000')
                    enter(grant, method, hideTrail, host.getString(R.string.text_the_entries_didn_t_match_try_again))
                    return@submit
                }
                val stamp = generation
                page(host.getString(R.string.text_saving_your_credential), null) {}
                request(entered, { recoverCredential(grant, method, entered, it) }) {
                    if (stamp == generation) {
                        cancel()
                        done(if (it.outcome == VaultOutcome.SAVED)
                            host.getString(R.string.text_credential_changed_unlock_with_your_new_pin_or)
                        else host.getString(R.string.text_recovery_expired_or_the_credential_could_not_be))
                    }
                }
            }
            input = widget as VaultInput
            addView(widget)
            addView(style.button(host.getString(R.string.copy_cancel_recovery)) { leave() })
        }
    }
}
