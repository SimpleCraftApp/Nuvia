package com.aylinlabs.nuvia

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
        val title = if (profile.method == VaultMethod.PATTERN) "Forgot pattern?" else "Forgot PIN?"
        val vault = domain == SecurityDomain.PRIVATE_VAULT
        val message = if (profile.recovery)
            "Use your enrolled strong biometrics, then choose a new credential for this lock. You’ll verify the new credential to continue."
        else if (vault)
            "Biometric recovery must be enabled with the current vault credential before it is lost. A usable encrypted backup can restore a copy of its contents to a separate empty vault."
        else
            "Biometric recovery must be enabled with the current App Lock credential before it is lost. App Lock and Private Vault use separate credentials."
        page(title, message) {
            if (profile.recovery) addView(style.button(host.getString(R.string.copy_reset_using_biometrics), true) { authenticate(profile) })
            addView(style.button(host.getString(R.string.copy_back_to_unlock)) { leave() })
        }
    }

    private fun authenticate(profile: VaultProfile) {
        val stamp = ++generation
        page("Verify recovery", "Android verifies your enrolled biometrics.") {}
        request(null, { beginRecovery(false, it) }) { response ->
            if (stamp != generation) return@request
            val challenge = response.challenge
            dialog.show(challenge, "Authorize credential recovery", "Cancel recovery") prompt@{ cipher, _ ->
                if (stamp != generation) return@prompt
                if (cipher == null || challenge == null) {
                    leave("Biometric recovery was unavailable or cancelled.")
                    return@prompt
                }
                request(null, { finishRecovery(challenge, cipher, it) }) { reply ->
                    if (stamp == generation) {
                        if (reply.recoveryGrant == null) leave("Biometric recovery could not verify this lock.")
                        else choose(reply.recoveryGrant, profile.options.hideTrail)
                    }
                }
            }
        }
    }

    private fun choose(grant: RecoveryGrant, hideTrail: Boolean) {
        page("Choose a new credential", "Recovery replaces this lock’s PIN or pattern.") {
            for (method in VaultMethod.enrollmentMethods) {
                addView(style.setting(method.label, null, VaultGlyph.KEY) { enter(grant, method, hideTrail) })
            }
            addView(style.button(host.getString(R.string.copy_cancel_recovery)) { leave() })
        }
    }

    private fun enter(grant: RecoveryGrant, method: VaultMethod, hideTrail: Boolean, error: String? = null) {
        input?.clear()
        val confirming = first != null
        page(if (confirming) "Confirm ${method.label}" else "Create ${method.label}",
            error ?: if (confirming) "Enter the same credential again." else null) {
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
                    enter(grant, method, hideTrail, "The entries didn’t match. Try again.")
                    return@submit
                }
                val stamp = generation
                page("Saving your credential", null) {}
                request(entered, { recoverCredential(grant, method, entered, it) }) {
                    if (stamp == generation) {
                        cancel()
                        done(if (it.outcome == VaultOutcome.SAVED)
                            "Credential changed. Unlock with your new PIN or pattern."
                        else "Recovery expired or the credential could not be saved.")
                    }
                }
            }
            input = widget as VaultInput
            addView(widget)
            addView(style.button(host.getString(R.string.copy_cancel_recovery)) { leave() })
        }
    }
}
