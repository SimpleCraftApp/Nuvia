package com.aylinlabs.nuvia

import android.app.Activity
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.ScrollView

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

    override fun onCreate(state: Bundle?) {
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        super.onCreate(state)
        window.decorView.importantForContentCapture = View.IMPORTANT_FOR_CONTENT_CAPTURE_NO_EXCLUDE_DESCENDANTS
        window.decorView.importantForAutofill = View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS
        style.applySystemBars(window)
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
    override fun onBackPressed() { if (!gate.consumeBack()) super.onBackPressed() }

    private fun clear() {
        input?.clear()
        input = null
        first?.fill('\u0000')
        first = null
        timer.removeCallbacksAndMessages(null)
        lock.abandon(owner)
    }

    private fun settings(message: String? = null) {
        clear()
        val profile = lock.profile ?: return
        settingsShown = true
        page("App Lock", message ?: if (profile.enabled) "Protect access to Nuvia." else "App Lock is off.") {
            if (!profile.enabled) {
                row("Enable App Lock") {
                    if (profile.method == null) chooseMethod()
                    else verify { save { appLockEnabled(true,it) } }
                }
            } else {
                row(if (profile.biometrics) "Disable biometric unlocking" else "Enable biometric unlocking") {
                    verify { if (profile.biometrics) save { disableBiometric(it) } else enrollBiometric() }
                }
                row("Change PIN or pattern") { verify(next = ::chooseMethod) }
                row("Automatic locking Â· ${profile.options.autoLock.label}") { verify(next = ::chooseInterval) }
                if (profile.method == VaultMethod.PATTERN) {
                    row("Hide pattern trail Â· ${if (profile.options.hideTrail) "On" else "Off"}") {
                        verify { save { options(profile.options.copy(hideTrail = !profile.options.hideTrail),it) } }
                    }
                }
                row("Recent-app preview protection Â· ${if (profile.options.protectScreens) "On" else "Off"}") {
                    verify { save { options(profile.options.copy(protectScreens = !profile.options.protectScreens),it) } }
                }
                row("Disable App Lock") { verify { save { appLockEnabled(false,it) } } }
            }
            addView(style.text("Private Vault has its own credential. Other apps can still open ordinary device media.",
                color = style.secondary))
        }
    }

    private fun enrollBiometric() {
        page("Enable App Lock biometrics", null) {}
        lock.request(owner, operation = { beginBiometric(true, it) }) { reply ->
            val challenge = reply.challenge
            biometric.show(challenge, "Enable App Lock biometrics") { cipher, message ->
                if (cipher == null || challenge == null) settings(message ?: "Enrollment cancelled.")
                else save { finishBiometric(challenge, cipher, it) }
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
        if (delay > 0) {
            page("Verify App Lock", null) {
                val info = style.text("", color=style.secondary)
                addView(info)
                val until = SystemClock.elapsedRealtime() + delay
                val tick = object : Runnable {
                    override fun run() {
                        val left = until - SystemClock.elapsedRealtime()
                        if (left <= 0) verify(wait=0,next=next)
                        else { info.text = "Try again in ${(left+999)/1000} s."; timer.postDelayed(this,minOf(left,250)) }
                    }
                }
                tick.run()
                row("Cancel", ::settingsPage)
            }
            return
        }
        page("Verify App Lock", message ?: "Enter your current credential to continue.") {
            credential(method,profile.options.hideTrail) { secret ->
                page("Checking credentialâ€¦",null) {}
                lock.request(owner,secret,operation={ token -> this.verify(secret,token) }) { reply ->
                    if (!active) return@request
                    when (reply.outcome) {
                        VaultOutcome.ACCEPTED -> next()
                        VaultOutcome.WRONG -> verify("That credential didnâ€™t match.",reply.profile.waitMillis,next)
                        VaultOutcome.WAIT -> verify(wait=reply.profile.waitMillis,next=next)
                        else -> settings("Couldnâ€™t verify the credential.")
                    }
                }
            }
            row("Cancel", ::settingsPage)
        }
    }

    private fun chooseMethod() = page("Choose App Lock credential", "Choose a PIN or pattern for Nuvia.") {
        VaultMethod.values().forEach { method -> row(method.label) { enter(method) } }
        row("Cancel", ::settingsPage)
    }

    private fun enter(method: VaultMethod, message: String? = null) {
        page(if (first == null) "Create ${method.label}" else "Confirm ${method.label}",message) {
            credential(method,lock.profile?.options?.hideTrail == true) { secret ->
                val original = first
                first = null
                if (original == null) {
                    first = secret
                    enter(method,"Enter the same credential again.")
                } else {
                    var difference = original.size xor secret.size
                    for (i in 0 until minOf(original.size,secret.size)) difference = difference or (original[i].code xor secret[i].code)
                    original.fill('\u0000')
                    if (difference != 0) {
                        secret.fill('\u0000')
                        enter(method,"The entries didnâ€™t match. Start again.")
                    } else {
                        page("Saving credentialâ€¦",null) {}
                        lock.request(owner,secret,authorizeApp=true,operation={ token -> setCredential(method,secret,token) }) {
                            if (active) settings(if (it.outcome == VaultOutcome.ACCEPTED) "Credential saved." else "Couldnâ€™t save the credential.")
                        }
                    }
                }
            }
            row("Cancel", ::settingsPage)
        }
    }

    private fun save(update: VaultEngine.(Long) -> VaultReply) {
        page("Saving App Lock settingsâ€¦",null) {}
        lock.request(owner,authorizeApp=true,operation=update) {
            if (active) settings(if (it.outcome == VaultOutcome.SAVED) "Settings saved." else "Couldnâ€™t save settings.")
        }
    }

    private fun LinearLayout.credential(method: VaultMethod, hideTrail: Boolean, submit: (CharArray) -> Unit) {
        val widget = appCredentialInput(this@AppLockSettingsActivity,style,method,hideTrail,submit)
        input = widget as VaultInput
        addView(widget)
    }

    private fun LinearLayout.row(text: String, click: () -> Unit) {
        addView(style.button(text) { if (active && gate.allowed) click() },
            LinearLayout.LayoutParams(-1,-2).apply { topMargin = style.dp(8) })
    }

    private fun page(title: String, description: String?, content: LinearLayout.() -> Unit) {
        input?.clear()
        input = null
        timer.removeCallbacksAndMessages(null)
        val column = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            val gutter = style.dp(NuviaVisualTheme.GUTTER)
            setPadding(gutter, style.dp(20), gutter, style.dp(20))
            addView(style.text(title,26f,strong=true).apply { isAccessibilityHeading = true })
            description?.let { addView(style.text(it,color=style.secondary)) }
            content()
        }
        setContentView(ScrollView(this).apply {
            isFillViewport = true
            setBackgroundColor(style.surface)
            addView(column)
        })
        gate.contentChanged()
    }
}
