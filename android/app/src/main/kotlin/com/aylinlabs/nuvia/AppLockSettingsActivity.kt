package com.aylinlabs.nuvia

import android.app.Activity
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.ScrollView
import androidx.core.view.WindowCompat

/** Settings challenges require the current credential even when the application is already unlocked. */
class AppLockSettingsActivity : androidx.fragment.app.FragmentActivity() {
    override fun attachBaseContext(base: android.content.Context) = super.attachBaseContext(GalleryPreferences.localized(base))

    private val lock by lazy { AppLock.get(this) }
    private val gate by lazy { AppLockGate(this, ::settings, ::clear) }
    private val style by lazy { VaultStyle(this) }
    private val owner = Any()
    private val biometric = BiometricDialog(this)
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
        if (!gate.consumeBack()) (backAction ?: ::finish).invoke()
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
        page("App Lock", message) {
            val method = profile.method
            if (!profile.enabled) {
                addView(style.infoPanel("App Lock is off", "Require a credential to open Nuvia."))
                row("Enable App Lock") {
                    if (method == null) chooseMethod()
                    else verify { save { appLockEnabled(true, it) } }
                }
            } else {
                addView(style.groupHeading("Access"))
                addView(style.setting("Change PIN or pattern", "Current method: ${method?.label.orEmpty()}", VaultGlyph.KEY) {
                    verify(next = ::chooseMethod)
                })
                addView(style.setting("Biometric unlock & recovery",
                    if (profile.recovery) "Credential recovery enabled" else "Manage biometric access",
                    VaultGlyph.SHIELD) { biometricSettings() })
                addView(style.groupHeading("Protection"))
                addView(style.setting("Automatic locking", profile.options.autoLock.label, VaultGlyph.CLOCK) {
                    verify(next = ::chooseInterval)
                })
                if (method == VaultMethod.PATTERN) addView(style.setting("Pattern trail",
                    if (profile.options.hideTrail) "Hidden" else "Visible", VaultGlyph.KEY) {
                    verify { save { options(profile.options.copy(hideTrail = !profile.options.hideTrail), it) } }
                })
                addView(style.setting("Recent-app preview protection",
                    if (profile.options.protectScreens) "On" else "Off", VaultGlyph.SHIELD) {
                    verify { save { options(profile.options.copy(protectScreens = !profile.options.protectScreens), it) } }
                })
                row("Disable App Lock") {
                    verify {
                        page("Turn off App Lock?", "Nuvia will stop asking for this credential when it opens.") {
                            row("Turn off App Lock") { save { appLockEnabled(false, it) } }
                            row("Cancel", ::settingsPage)
                        }
                    }
                }
            }
            addView(style.groupHeading("Important information"))
            addView(style.infoPanel("Keep your App Lock credential safe",
                "Remember your PIN or pattern. Enable biometric recovery while you still know it to reset a forgotten credential. Without prior enrollment, a forgotten credential cannot be reset. Changes to device biometrics may invalidate recovery. App Lock and Private Vault use independent credentials."))
        }
    }

    private fun biometricSettings(message: String? = null) {
        val profile = lock.profile ?: return
        page("Biometric unlock & recovery", message) {
            addView(style.setting("Biometric unlock", if (profile.biometrics) "On" else "Off", VaultGlyph.LOCK) {
                verify { if (profile.biometrics) saveBiometrics { disableBiometric(it) } else enrollBiometric(false) }
            })
            addView(style.setting("Credential recovery", if (profile.recovery) "On" else "Off", VaultGlyph.SHIELD) {
                verify { if (profile.recovery) saveBiometrics { disableRecovery(it) } else enrollBiometric(true) }
            })
            addView(style.text("Unlock opens Nuvia. Recovery can replace this lock’s forgotten credential using a separate strong biometric check.", 13f, style.secondary))
            row("Back to App Lock settings", ::settingsPage)
        }
    }

    private fun saveBiometrics(update: VaultEngine.(Long) -> VaultReply) {
        lock.request(owner, operation = update) { reply ->
            if (active) biometricSettings(if (reply.outcome == VaultOutcome.SAVED) "Settings saved." else "Couldn’t save settings.")
        }
    }

    private fun enrollBiometric(forRecovery: Boolean) {
        val title = if (forRecovery) "Enable App Lock recovery" else "Enable biometric unlock"
        page(title, null) {}
        lock.request(owner, operation = { if (forRecovery) beginRecovery(true, it) else beginBiometric(true, it) }) { reply ->
            val challenge = reply.challenge
            biometric.show(challenge, title) { cipher, message ->
                if (!active) return@show
                if (cipher == null || challenge == null) biometricSettings(message ?: "Enrollment cancelled.")
                else saveBiometrics {
                    if (forRecovery) finishRecovery(challenge, cipher, it) else finishBiometric(challenge, cipher, it)
                }
            }
        }
    }

    private fun chooseInterval() {
        val options = lock.profile?.options ?: return
        page("Automatic locking", "Choose how long Nuvia can stay unlocked in the background.") {
            for (choice in VaultAutoLock.values()) row(choice.label) { save { options(options.copy(autoLock=choice),it) } }
            row("Cancel", ::settingsPage)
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
            if (delay > 0) "Try again shortly" else "Verify App Lock",
            if (delay > 0) "Too many incorrect attempts. You can try again when the timer ends."
            else "Confirm your App Lock credential to continue.",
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
                        surface.message(if (pattern) "That pattern didn’t match." else "That PIN didn’t match.", error = true)
                    }
                    VaultOutcome.WAIT -> verify(wait = reply.profile.waitMillis, next = next)
                    else -> settings("Couldn’t verify the credential.")
                }
            }
        }
        input = pad as VaultInput
        surface.addCredential(pad)
    }

    private fun chooseMethod() {
        first?.fill('\u0000')
        first = null
        enrollmentSurface("Choose App Lock credential", "Choose how to unlock Nuvia.", compact = true)
            .addCredentialChoices(style) { method -> if (active && gate.allowed) enter(method) }
    }

    private fun enter(method: VaultMethod, error: String? = null) {
        val confirming = first != null
        val verb = if (confirming) "Confirm" else "Create"
        val instructions = when {
            confirming -> "Enter the same credential again."
            method == VaultMethod.PATTERN -> "Draw a pattern of at least four dots."
            else -> "Choose a four-digit PIN."
        }
        val surface = enrollmentSurface("$verb ${method.label}", instructions)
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
                    enter(method, "The entries didn’t match. Start again.")
                } else {
                    input?.clear()
                    surface.checking(true)
                    surface.message("Saving credential…")
                    backAction = {}
                    lock.request(owner, secret, authorizeApp = true, operation = { token ->
                        setCredential(method, secret, token)
                    }) { reply ->
                        if (active) settings(if (reply.outcome == VaultOutcome.ACCEPTED) "Credential saved."
                            else "Couldn’t save the credential.")
                    }
                }
            }
        }
        input = control as VaultInput
        surface.addCredential(control)
        surface.actions.row("Cancel", ::settingsPage)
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
        page("Saving App Lock settings…",null) {}
        lock.request(owner,authorizeApp=true,operation=update) {
            if (active) settings(if (it.outcome == VaultOutcome.SAVED) "Settings saved." else "Couldn’t save settings.")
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
        backAction = if (title == "App Lock") null else ::settingsPage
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
        install(ScrollView(this).apply {
            isFillViewport = true
            clipToPadding = false
            setBackgroundColor(style.surface)
            applySecurityInsets()
            addView(column)
        })
    }

    private fun install(view: View) {
        setContentView(view)
        gate.contentChanged()
        view.requestApplyInsets()
    }
}
