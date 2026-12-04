package com.aylinlabs.nuvia

import android.app.Activity
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import androidx.core.view.WindowCompat

/** Settings challenges require the current credential even when the application is already unlocked. */
class AppLockSettingsActivity : androidx.fragment.app.FragmentActivity() {
    override fun attachBaseContext(base: android.content.Context) = super.attachBaseContext(GalleryPreferences.localized(base))

    private val lock by lazy { AppLock.get(this) }
    private val gate by lazy { AppLockGate(this, ::settings, ::clear) }
    private val style by lazy { VaultStyle(this) }
    private val owner = Any()
    private val biometric = BiometricDialog(this)
    private val biometricFlow by lazy {
        CombinedBiometricFlow(this, biometric, { active && gate.allowed },
            { operation, done -> lock.request(owner, operation = operation, deliver = done) },
            ::settings)
    }
    private val timer = Handler(Looper.getMainLooper())
    private var input: VaultInput? = null
    private var first: CharArray? = null
    private var active = false
    private var settingsShown = false
    private var backAction: (() -> Unit)? = null

    override fun onCreate(state: Bundle?) {
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        super.onCreate(state)
        window.decorView.importantForContentCapture = View.IMPORTANT_FOR_CONTENT_CAPTURE_NO_EXCLUDE_DESCENDANTS
        window.decorView.importantForAutofill = View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS
        WindowCompat.setDecorFitsSystemWindows(window, false)
        style.applySystemBars(window)
        if (Build.VERSION.SDK_INT >= 33) {
            onBackInvokedDispatcher.registerOnBackInvokedCallback(
                android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT, ::back)
        }
        if (NuviaVisualTheme.reducedMotion(this)) window.setWindowAnimations(0)
        gate.create()
    }
    override fun onStart() { super.onStart(); gate.start() }
    override fun onResume() {
        super.onResume()
        active = true
        gate.resume()
        if (gate.allowed && !settingsShown) settings()
    }
    override fun onPause() {
        active = false
        biometricFlow.clear()
        biometric.cancel()
        settingsShown = false
        clear()
        gate.pause()
        super.onPause()
    }
    override fun onStop() { gate.stop(); super.onStop() }
    override fun onDestroy() { clear(); gate.destroy(); super.onDestroy() }
    @Deprecated("Native navigation on older Android versions")
    override fun onBackPressed() = back()

    private fun back() {
        if (!gate.consumeBack() && !biometricFlow.dismiss()) (backAction ?: ::finish).invoke()
    }

    private fun clear() {
        input?.clear()
        input = null
        first?.fill('\u0000')
        first = null
        timer.removeCallbacksAndMessages(null)
        backAction = null
        lock.abandon(owner)
    }

    private fun settings(message: String? = null) {
        clear()
        val profile = lock.profile ?: return
        settingsShown = true
        page(getString(R.string.text_app_lock), message) {
            val method = profile.method
            if (!profile.enabled) {
                addView(style.infoPanel(getString(R.string.text_app_lock_is_off), getString(R.string.text_require_a_credential_to_open_nuvia)))
                row(getString(R.string.text_enable_app_lock)) {
                    if (method == null) chooseMethod()
                    else verify { save { appLockEnabled(true, it) } }
                }
            } else {
                addView(style.groupHeading(getString(R.string.copy_access)))
                addView(style.setting(getString(R.string.copy_change_pin_or_pattern), getString(R.string.credential_current, method?.let { getString(it.label) }.orEmpty()), VaultGlyph.KEY) {
                    verify(next = ::chooseMethod)
                })
                addView(style.settingWithBadge(getString(R.string.copy_biometric_unlock_recovery),
                    profile.biometricSummary(this@AppLockSettingsActivity), VaultGlyph.SHIELD,
                    if (profile.biometrics && profile.recovery) null else getString(R.string.text_recommended)) { anchor ->
                    biometricFlow.confirm(profile, anchor) { verified -> verify(next = verified) }
                })
                addView(style.groupHeading(getString(R.string.copy_protection)))
                addView(style.setting(getString(R.string.copy_automatic_locking), getString(profile.options.autoLock.label), VaultGlyph.CLOCK) {
                    verify(next = ::chooseInterval)
                })
                if (method == VaultMethod.PATTERN) addView(style.setting(getString(R.string.copy_pattern_trail),
                    if (profile.options.hideTrail) getString(R.string.text_hidden) else getString(R.string.text_visible), VaultGlyph.KEY) {
                    verify { save { options(profile.options.copy(hideTrail = !profile.options.hideTrail), it) } }
                })
                addView(style.setting(getString(R.string.copy_recent_app_preview_protection),
                    if (profile.options.protectScreens) getString(R.string.text_on) else getString(R.string.text_off), VaultGlyph.SHIELD) {
                    verify { save { options(profile.options.copy(protectScreens = !profile.options.protectScreens), it) } }
                })
                row(getString(R.string.text_disable_app_lock)) {
                    verify {
                        page(getString(R.string.text_turn_off_app_lock), getString(R.string.text_nuvia_will_stop_asking_for_this_credential_when)) {
                            row(getString(R.string.text_turn_off_app_lock_2)) { save { appLockEnabled(false, it) } }
                            row(getString(R.string.action_cancel), ::settingsPage)
                        }
                    }
                }
            }
            addView(style.groupHeading(getString(R.string.copy_important_information)))
            addView(style.infoPanel(getString(R.string.text_keep_your_app_lock_credential_safe),
                getString(R.string.text_remember_your_pin_or_pattern_enable_biometric_recovery)))
        }
    }

    private fun chooseInterval() {
        val options = lock.profile?.options ?: return
        page(getString(R.string.copy_automatic_locking), getString(R.string.text_choose_how_long_nuvia_can_stay_unlocked_in)) {
            for (choice in VaultAutoLock.values()) row(getString(choice.label)) { save { options(options.copy(autoLock=choice),it) } }
            row(getString(R.string.action_cancel), ::settingsPage)
        }
    }

    private fun settingsPage() = settings()

    private fun verify(message: String? = null, wait: Long? = null, next: () -> Unit) {
        val profile = lock.profile ?: return
        val method = profile.method ?: return
        val delay = wait ?: lock.remainingWait
        input?.clear()
        input = null
        timer.removeCallbacksAndMessages(null)
        val pattern = method == VaultMethod.PATTERN
        val surface = CredentialSurface(this, style, SecurityDomain.APP_LOCK,
            if (delay > 0) getString(R.string.copy_try_again_shortly) else getString(R.string.text_verify_app_lock),
            if (delay > 0) getString(R.string.retry_instructions)
            else getString(R.string.text_confirm_your_app_lock_credential_to_continue),
            ::settingsPage
        )
        backAction = ::settingsPage
        install(surface)
        if (delay > 0) {
            surface.retryTimer(delay, timer) { verify(wait = 0, next = next) }.run()
            return
        }
        surface.message(message, error = message != null)
        val pad = appCredentialInput(this, style, method, profile.options.hideTrail) { secret ->
            if (!active || !gate.allowed || !surface.isAttachedToWindow) {
                secret.fill('\u0000')
                return@appCredentialInput
            }
            input?.clear()
            surface.checking(true)
            lock.request(owner, secret, operation = { token -> this.verify(secret, token) }) { reply ->
                if (!active || !gate.allowed || !surface.isAttachedToWindow) return@request
                when (reply.outcome) {
                    VaultOutcome.ACCEPTED -> next()
                    VaultOutcome.WRONG -> if (reply.profile.waitMillis > 0) {
                        verify(wait = reply.profile.waitMillis, next = next)
                    } else {
                        surface.checking(false)
                        surface.message(if (pattern) getString(R.string.pattern_mismatch) else getString(R.string.pin_mismatch), error = true)
                    }
                    VaultOutcome.WAIT -> verify(wait = reply.profile.waitMillis, next = next)
                    else -> settings(getString(R.string.text_couldn_t_verify_the_credential))
                }
            }
        }
        input = pad as VaultInput
        surface.addCredential(pad)
    }

    private fun chooseMethod() {
        first?.fill('\u0000')
        first = null
        enrollmentSurface(getString(R.string.text_choose_app_lock_credential), getString(R.string.text_choose_how_to_unlock_nuvia), compact = true)
            .addCredentialChoices(style) { method -> if (active && gate.allowed) enter(method) }
    }

    private fun enter(method: VaultMethod, error: String? = null) {
        val confirming = first != null
        val verb = if (confirming) R.string.credential_confirm else R.string.credential_create
        val instructions = when {
            confirming -> getString(R.string.text_enter_the_same_credential_again)
            method == VaultMethod.PATTERN -> getString(R.string.text_draw_a_pattern_of_at_least_four_dots)
            else -> getString(R.string.text_choose_a_four_digit_pin)
        }
        val surface = enrollmentSurface(getString(verb, getString(method.label)), instructions)
        surface.message(error, error = error != null)
        val control = appCredentialInput(this, style, method, lock.profile?.options?.hideTrail == true) { secret ->
            if (!active || !gate.allowed || !surface.isAttachedToWindow) {
                secret.fill('\u0000')
                return@appCredentialInput
            }
            val original = first
            first = null
            if (original == null) {
                first = secret
                enter(method)
            } else {
                var difference = original.size xor secret.size
                for (i in 0 until minOf(original.size, secret.size)) {
                    difference = difference or (original[i].code xor secret[i].code)
                }
                original.fill('\u0000')
                if (difference != 0) {
                    secret.fill('\u0000')
                    enter(method, getString(R.string.text_the_entries_didn_t_match_start_again))
                } else {
                    input?.clear()
                    surface.checking(true)
                    surface.message(getString(R.string.copy_saving_credential))
                    backAction = {}
                    lock.request(owner, secret, authorizeApp = true, operation = { token ->
                        setCredential(method, secret, token)
                    }) { reply ->
                        if (active) settings(if (reply.outcome == VaultOutcome.ACCEPTED) getString(R.string.text_credential_saved)
                            else getString(R.string.text_couldn_t_save_the_credential))
                    }
                }
            }
        }
        input = control as VaultInput
        surface.addCredential(control)
        surface.actions.row(getString(R.string.action_cancel), ::settingsPage)
    }

    private fun enrollmentSurface(title: String, instructions: String, compact: Boolean = false): CredentialSurface {
        input?.clear()
        input = null
        timer.removeCallbacksAndMessages(null)
        backAction = ::settingsPage
        return CredentialSurface(this, style, SecurityDomain.APP_LOCK, title, instructions,
            onBack = { if (backAction != null && active && gate.allowed) backAction?.invoke() },
            compact = compact).also(::install)
    }

    private fun save(update: VaultEngine.(Long) -> VaultReply) {
        page(getString(R.string.text_saving_app_lock_settings),null) {}
        lock.request(owner,authorizeApp=true,operation=update) {
            if (active) settings(if (it.outcome == VaultOutcome.SAVED) getString(R.string.text_settings_saved) else getString(R.string.text_couldn_t_save_settings))
        }
    }

    private fun LinearLayout.row(text: String, click: () -> Unit) {
        addView(style.button(text) { if (active && gate.allowed) click() },
            LinearLayout.LayoutParams(-1,-2).apply { topMargin = style.dp(8) })
    }

    private fun page(title: String, description: String?, content: LinearLayout.() -> Unit) {
        input?.clear()
        input = null
        timer.removeCallbacksAndMessages(null)
        backAction = if (title == getString(R.string.text_app_lock)) null else ::settingsPage
        val column = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            val gutter = style.dp(NuviaVisualTheme.GUTTER)
            setPadding(gutter, style.dp(4), gutter, style.dp(20))
            addView(style.backButton(this@AppLockSettingsActivity, ::back))
            addView(style.text(title,27f,strong=true).apply {
                isAccessibilityHeading = true
                letterSpacing = -.01f
                setPadding(0, style.dp(10), 0, style.dp(8))
            })
            description?.let { addView(style.text(it,color=style.secondary)) }
            content()
        }
        install(ReadableScrollView(this, style.dp(680)).apply {
            isFillViewport = true
            clipToPadding = false
            setBackgroundColor(style.surface)
            applySecurityInsets()
            addView(column, android.widget.FrameLayout.LayoutParams(-1, -2, android.view.Gravity.CENTER_HORIZONTAL))
        })
    }

    private fun install(view: View) {
        setAdaptiveContentView(view)
        gate.contentChanged()
        view.requestApplyInsets()
    }
}
