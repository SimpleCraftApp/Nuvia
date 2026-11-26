package com.aylinlabs.nuvia

import android.app.Activity
import android.app.KeyguardManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.view.Gravity
import android.view.View
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView

class VaultActivity : Activity() {
    private enum class Target { SHELL, SETTINGS }

    private val service by lazy { VaultService.get(this) }
    private val session get() = service.session
    private val style by lazy { VaultStyle(this) }
    private val main = Handler(Looper.getMainLooper())
    private lateinit var target: Target
    private var profile = VaultProfile()
    private var input: VaultInput? = null
    private var confirmation: CharArray? = null
    private var viewEpoch = 0
    private var active = false
    private var busy = false
    private var shellAlbums = false
    private var countdown: Runnable? = null
    private val screen = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action != Intent.ACTION_SCREEN_OFF) return
            session.pause()
            session.lock()
            abandonInput()
            if (active) progress()
        }
    }

    @Suppress("DEPRECATION")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        session.lock()
        target = if (intent.getBooleanExtra(EXTRAS_SETTINGS, false)) Target.SETTINGS else Target.SHELL
        setSecure(true)
        if (Build.VERSION.SDK_INT >= 33) setRecentsScreenshotEnabled(false)
        if (ViewerWindow.reducedMotion(this)) window.setWindowAnimations(0)
        window.statusBarColor = style.surface
        window.navigationBarColor = style.surface
        val filter = IntentFilter(Intent.ACTION_SCREEN_OFF)
        if (Build.VERSION.SDK_INT >= 33) registerReceiver(screen, filter, Context.RECEIVER_NOT_EXPORTED)
        else registerReceiver(screen, filter)
        progress()
    }

    @Suppress("DEPRECATION")
    override fun onResume() {
        super.onResume()
        active = true
        val locked = getSystemService(KeyguardManager::class.java).isDeviceLocked ||
            !getSystemService(PowerManager::class.java).isInteractive
        session.resume(SystemClock.elapsedRealtime(), locked)
        val light = if (style.dark) 0 else 1
        if (Build.VERSION.SDK_INT >= 30) {
            val bars = WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS or
                WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS
            window.insetsController?.setSystemBarsAppearance(if (light == 1) bars else 0, bars)
        } else {
            window.decorView.systemUiVisibility = if (light == 1) View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or
                View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR else 0
        }
        if (!locked) reload()
    }

    override fun onPause() {
        setSecure(true)
        active = false
        session.pause()
        abandonInput()
        super.onPause()
    }

    override fun onStop() {
        session.background(SystemClock.elapsedRealtime(), profile.options.autoLock)
        super.onStop()
    }

    override fun finish() {
        session.lock()
        abandonInput()
        super.finish()
    }

    override fun onDestroy() {
        session.lock()
        unregisterReceiver(screen)
        abandonInput()
        super.onDestroy()
    }

    private fun abandonInput() {
        viewEpoch++
        busy = false
        input?.clear()
        input = null
        confirmation?.fill('\u0000')
        confirmation = null
        countdown?.let(main::removeCallbacks)
        countdown = null
    }

    private fun setSecure(secure: Boolean) {
        if (secure) window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        else window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
    }

    private fun reload() {
        progress()
        request(operation = { status() }) { route() }
    }

    private fun request(
        secret: CharArray? = null,
        operation: VaultEngine.() -> VaultReply,
        accept: (VaultReply) -> Unit
    ) {
        if (!active || busy || isFinishing) {
            secret?.fill('\u0000')
            return
        }
        busy = true
        val epoch = viewEpoch
        val token = session.token()
        service.dispatch(secret, operation) { reply ->
            if (!active || isFinishing || epoch != viewEpoch) return@dispatch
            busy = false
            if (reply.outcome == VaultOutcome.UNAVAILABLE) {
                unavailable()
            } else if (session.accepts(token)) {
                profile = reply.profile
                accept(reply)
            }
        }
    }

    private fun route() {
        if (profile.method == null) {
            if (target == Target.SETTINGS) showSettings() else chooseMethod()
        } else if (!session.isUnlocked()) {
            showUnlock()
        } else if (target == Target.SETTINGS) {
            showSettings()
        } else {
            showVault()
        }
    }

    private fun showUnlock(message: String? = null) {
        val method = profile.method ?: return route()
        val wait = profile.waitMillis
        if (wait > 0) {
            val ends = SystemClock.elapsedRealtime() + wait
            screen("Unlock Private Vault", "Too many unsuccessful attempts.") {
                val label = style.text("", color = style.secondary)
                addView(label)
                val timer = object : Runnable {
                    override fun run() {
                        val remaining = ends - SystemClock.elapsedRealtime()
                        if (remaining <= 0) {
                            profile = profile.copy(waitMillis = 0)
                            showUnlock()
                        } else {
                            label.text = "Try again in ${(remaining + 999) / 1000} s."
                            main.postDelayed(this, minOf(remaining, 250L))
                        }
                    }
                }
                countdown = timer
                timer.run()
            }
            return
        }
        screen("Unlock Private Vault", message ?: "Enter your Nuvia ${if (method == VaultMethod.PATTERN) "pattern" else "PIN"}.") {
            addInput(method, profile.options.hideTrail) { secret ->
                val token = session.token()
                input?.clear()
                progress("Checking credential…")
                request(secret, { verify(secret, token) }) { reply ->
                    when (reply.outcome) {
                        VaultOutcome.ACCEPTED -> if (session.grant(token)) route() else reload()
                        VaultOutcome.WRONG -> showUnlock("That credential didn’t match.")
                        VaultOutcome.WAIT -> showUnlock()
                        else -> reload()
                    }
                }
            }
        }
    }

    private fun chooseMethod() {
        if (profile.method != null && !session.isUnlocked()) return showUnlock()
        confirmation?.fill('\u0000')
        confirmation = null
        screen(if (profile.method == null) "Set up Private Vault" else "Change credential",
            "Choose a PIN or pattern used only in Nuvia. Keep it somewhere safe. There is no reset in this build.") {
            row("6-digit PIN", "Recommended over a 4-digit PIN") { credentialInput(VaultMethod.PIN6) }
            row("4-digit PIN", null) { credentialInput(VaultMethod.PIN4) }
            row("Pattern", "Connect at least four dots") { credentialInput(VaultMethod.PATTERN) }
            row("Cancel", null) { if (target == Target.SETTINGS) showSettings() else finish() }
        }
    }

    private fun credentialInput(method: VaultMethod, message: String? = null) {
        val confirming = confirmation != null
        val title = if (confirming) "Confirm ${method.label}" else "Create ${method.label}"
        screen(title, message ?: if (confirming) "Enter the same credential again." else
            "Choose a credential that is unique to Nuvia.") {
            addInput(method, profile.options.hideTrail) { secret ->
                val first = confirmation
                if (first == null) {
                    confirmation = secret
                    credentialInput(method)
                } else {
                    val match = sameCredential(first, secret)
                    first.fill('\u0000')
                    confirmation = null
                    if (!match) {
                        secret.fill('\u0000')
                        credentialInput(method, "The entries didn’t match. Start again.")
                    } else {
                        val token = session.token()
                        progress("Saving credential…")
                        request(secret, { setCredential(method, secret, token) }) { reply ->
                            if (reply.outcome == VaultOutcome.ACCEPTED && session.grant(token)) route() else reload()
                        }
                    }
                }
            }
            row("Choose another method", null, ::chooseMethod)
        }
    }

    private fun sameCredential(first: CharArray, second: CharArray): Boolean {
        if (first.size != second.size) return false
        var error = 0
        for (index in first.indices) error = error or (first[index].code xor second[index].code)
        return error == 0
    }

    private fun showSettings() {
        val method = profile.method
        if (method != null && !session.isUnlocked()) return showUnlock()
        screen("Privacy & Security", null) {
            section("Private Vault")
            if (method == null) {
                row("Set up Private Vault", "Create your Nuvia PIN or pattern", ::chooseMethod)
            } else {
                row("Open Private Vault", "View your private gallery") {
                    target = Target.SHELL
                    showVault()
                }
                row("Vault entry method", profile.options.entrance.label, ::chooseEntrance)
                row("Change PIN or pattern", method.label, ::chooseMethod)
                row("Automatic locking", profile.options.autoLock.label, ::chooseLock)
                row("Hide pattern trail", if (profile.options.hideTrail) "On" else "Off") {
                    save(profile.options.copy(hideTrail = !profile.options.hideTrail))
                }
                if (Build.VERSION.SDK_INT >= 33) {
                    row("Screenshot protection", if (profile.options.protectScreens) "On" else "Off") {
                        save(profile.options.copy(protectScreens = !profile.options.protectScreens))
                    }
                } else {
                    note("Screenshot protection is on. Vault screenshot preferences are available on Android 13 and later.")
                }
                note("A lost credential or device key has no reset path. Future encrypted media will require an encrypted backup for recovery.")
            }
            section("App Lock")
            note("App Lock is planned for a later stage.")
        }
    }

    private fun chooseEntrance() {
        if (!session.isUnlocked()) return showUnlock()
        screen("Vault entry method", "Privacy & Security settings can also open the vault after authentication.") {
            row("Folder", "Show the Private folder in Albums.") {
                save(profile.options.copy(entrance = VaultEntrance.FOLDER))
            }
            row("Hidden gesture", "Pull down from the top of Photos. This hides the Private folder in Albums.") {
                save(profile.options.copy(entrance = VaultEntrance.HIDDEN))
            }
            row("Both", "Use the Albums folder or pull down from the top of Photos.") {
                save(profile.options.copy(entrance = VaultEntrance.BOTH))
            }
            row("Cancel", null, ::showSettings)
        }
    }

    private fun chooseLock() {
        if (!session.isUnlocked()) return showUnlock()
        screen("Automatic locking", "Choose how long the vault stays unlocked in the background. Locking the device locks the vault immediately.") {
            for (policy in VaultAutoLock.values()) {
                row(policy.label, if (policy == profile.options.autoLock) "Selected" else null) {
                    save(profile.options.copy(autoLock = policy))
                }
            }
            row("Cancel", null, ::showSettings)
        }
    }

    private fun save(options: VaultOptions) {
        val token = session.token()
        progress("Saving settings…")
        request(operation = { this.options(options, token) }) { reply ->
            if (reply.outcome == VaultOutcome.SAVED && session.isUnlocked()) showSettings() else reload()
        }
    }

    private fun showVault() {
        if (!session.isUnlocked()) return showUnlock()
        screen("Private Vault", null,
            secure = profile.options.protectScreens || Build.VERSION.SDK_INT < 33) {
            addView(LinearLayout(this@VaultActivity).apply {
                addView(style.button("Private Photos", !shellAlbums) { shellAlbums = false; showVault() },
                    LinearLayout.LayoutParams(0, -2, 1f).apply { marginEnd = style.dp(8) })
                addView(style.button("Private Albums", shellAlbums) { shellAlbums = true; showVault() },
                    LinearLayout.LayoutParams(0, -2, 1f))
            }, LinearLayout.LayoutParams(-1, -2))
            section(if (shellAlbums) "No private albums yet" else "No private photos yet")
            note("Private-media storage is unavailable in this development build.")
            row("Vault settings", null) {
                target = Target.SETTINGS
                showSettings()
            }
            row("Lock vault", null, ::finish)
        }
    }

    private fun unavailable() =
        screen("Private Vault unavailable", "Nuvia couldn’t open the credential record or device key.") {
            row("Retry", null, ::reload)
            row("Close", null, ::finish)
        }

    private fun progress(message: String = "Opening Private Vault…") = screen("Private Vault", message) {}

    private fun screen(title: String, subtitle: String?, secure: Boolean = true, build: LinearLayout.() -> Unit) {
        input?.clear()
        input = null
        countdown?.let(main::removeCallbacks)
        countdown = null
        // Keep the secure window through authentication and settings; only the empty shell can opt out.
        setSecure(secure || !session.isUnlocked())
        val root = ScrollView(this).apply {
            isFillViewport = true
            setBackgroundColor(style.surface)
            clipToPadding = false
            setOnApplyWindowInsetsListener { view, insets ->
                if (Build.VERSION.SDK_INT >= 30) {
                    val bars = insets.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())
                    view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
                }
                insets
            }
        }
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(style.dp(24), style.dp(22), style.dp(24), style.dp(24))
            addView(style.text(title, 26f, strong = true).apply { isAccessibilityHeading = true })
            if (subtitle != null) note(subtitle)
            build()
        }
        root.addView(content, FrameLayout.LayoutParams(-1, -2, Gravity.TOP or Gravity.CENTER_HORIZONTAL))
        setContentView(root)
        root.requestApplyInsets()
    }

    private fun LinearLayout.section(label: String) {
        addView(style.text(label, 17f, strong = true).apply {
            isAccessibilityHeading = true
            setPadding(0, style.dp(22), 0, style.dp(6))
        })
    }

    private fun LinearLayout.note(text: String) {
        addView(style.text(text, 14f, style.secondary).apply {
            setPadding(0, style.dp(6), 0, style.dp(12))
        })
    }

    private fun LinearLayout.row(title: String, subtitle: String?, click: () -> Unit) {
        val label = if (subtitle == null) title else "$title\n$subtitle"
        addView(style.button(label, click = click).apply {
            gravity = Gravity.CENTER_VERTICAL or Gravity.START
            setPadding(style.dp(14), style.dp(9), style.dp(14), style.dp(9))
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = style.dp(8) })
    }

    private fun LinearLayout.addInput(method: VaultMethod, hideTrail: Boolean, submit: (CharArray) -> Unit) {
        val pad = if (method == VaultMethod.PATTERN) VaultPatternPad(this@VaultActivity, style, hideTrail, submit)
        else VaultPinPad(this@VaultActivity, style, method.digits, submit)
        input = pad as VaultInput
        val width = minOf(style.dp(330), (resources.displayMetrics.widthPixels - style.dp(48)).coerceAtLeast(1))
        addView(pad, LinearLayout.LayoutParams(width, -2).apply {
            gravity = Gravity.CENTER_HORIZONTAL
            topMargin = style.dp(14)
        })
    }

    internal companion object {
        const val EXTRAS_SETTINGS = "showPrivacySettings"
    }
}
