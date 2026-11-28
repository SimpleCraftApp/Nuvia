package com.aylinlabs.nuvia

import android.app.Activity
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView

/** A native window barrier. Protected content is invisible to rendering, input and accessibility. */
internal class AppLockGate(private val activity: Activity, private val reveal: () -> Unit,
                           private val revoke: () -> Unit = {}) {
    private val lock by lazy { AppLock.get(activity) }
    private val style by lazy { VaultStyle(activity) }
    private val handler = Handler(Looper.getMainLooper())
    private val owner = Any()
    private val biometric = BiometricDialog(activity)
    private val recovery = lazy {
        CredentialRecoveryFlow(activity, style, biometric,
            { title, message, content -> show(title) {
                message?.let { addView(style.text(it, 14f, style.secondary)) }
                content()
            } },
            { secret, operation, result -> lock.request(owner, secret, operation = operation, deliver = result) },
            { message -> prompt(message) })
    }
    private val watcher: () -> Unit = { update() }
    private var activityResumed = false
    private var started = false
    private var exposed = false
    private var busy = false
    private var ownsSecureFlag = false
    private var overlay: View? = null
    private var input: VaultInput? = null
    private var retry: Runnable? = null
    private var backCallback: android.window.OnBackInvokedCallback? = null
    val allowed get() = lock.allowed
    val blocking get() = !lock.allowed

    fun create() { if (!lock.allowed) conceal() }

    fun start() {
        started = true
        lock.started()
        if (!lock.allowed) conceal()
    }

    fun resume() {
        activityResumed = true
        lock.refreshScreen()
        lock.subscribe(watcher)
    }

    fun pause() {
        activityResumed = false
        biometric.cancel()
        lock.unsubscribe(watcher)
        lock.abandon(owner)
        clearChallenge()
        if (lock.profile?.options?.protectScreens != false && lock.requiresGate) conceal()
    }

    fun stop() {
        if (started) lock.stopped(activity.isChangingConfigurations)
        started = false
    }

    fun destroy() {
        biometric.cancel()
        lock.unsubscribe(watcher)
        lock.abandon(owner)
        clearChallenge()
        stop()
        removeBack()
    }

    fun consumeBack(): Boolean {
        if (!blocking) return false
        activity.finish()
        return true
    }

    fun contentChanged() {
        if (overlay != null || !lock.allowed) setContentVisible(false)
    }

    private fun update() {
        if (!activityResumed || activity.isFinishing) return
        if (lock.allowed) {
            clearChallenge()
            removeOverlay()
            previewProtection()
            if (!exposed) {
                exposed = true
                reveal()
            }
        } else {
            conceal()
            if (exposed) { exposed = false; revoke() }
            if (!busy) prompt()
        }
    }

    private fun conceal() {
        secure()
        setContentVisible(false)
        if (overlay == null) show("Opening Nuvia…") {}
    }

    private fun setContentVisible(visible: Boolean) {
        activity.findViewById<ViewGroup>(android.R.id.content)?.visibility = if (visible) View.VISIBLE else View.INVISIBLE
    }

    private fun secure() {
        if (activity.window.attributes.flags and WindowManager.LayoutParams.FLAG_SECURE == 0) {
            activity.window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
            ownsSecureFlag = true
        }
    }

    private fun previewProtection() {
        val prevent = lock.profile?.let { it.enabled && it.options.protectScreens } == true
        if (Build.VERSION.SDK_INT >= 33) {
            if (activity !is VaultActivity) activity.setRecentsScreenshotEnabled(!prevent)
        }
        val keepSecure = (Build.VERSION.SDK_INT < 33 && prevent) || activity is AppLockSettingsActivity
        if (keepSecure) secure()
        else if (ownsSecureFlag) {
            activity.window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
            ownsSecureFlag = false
        }
    }

    private fun removeBack() {
        if (Build.VERSION.SDK_INT >= 33) backCallback?.let(activity.onBackInvokedDispatcher::unregisterOnBackInvokedCallback)
        backCallback = null
    }

    private fun removeOverlay() {
        overlay?.let { (it.parent as? ViewGroup)?.removeView(it) }
        overlay = null
        removeBack()
        setContentVisible(true)
    }

    private fun clearChallenge() {
        busy = false
        input?.clear()
        input = null
        if (recovery.isInitialized()) recovery.value.cancel()
        retry?.let(handler::removeCallbacks)
        retry = null
    }

    private fun prompt(message: String? = null, explicitWait: Long? = null) {
        clearChallenge()
        val profile = lock.profile
        val method = profile?.method
        when {
            lock.unavailable -> show("App Lock unavailable") {
                addView(style.text("Nuvia couldn’t open the App Lock credential.", color = style.secondary))
                addView(style.button("Retry") { lock.load() })
                addView(style.button("Recovery options") { showRecoveryGuidance(activity) })
            }
            method == null -> show("Opening Nuvia…") {}
            else -> {
                val wait = explicitWait ?: lock.remainingWait
                show("Unlock Nuvia") {
                    if (wait > 0) {
                        val text = style.text("", color = style.secondary)
                        addView(text)
                        val until = SystemClock.elapsedRealtime() + wait
                        val timer = object : Runnable {
                            override fun run() {
                                val remaining = until - SystemClock.elapsedRealtime()
                                if (remaining <= 0) prompt(explicitWait = 0) else {
                                    text.text = "Try again in ${(remaining+999)/1000} s."
                                    handler.postDelayed(this, minOf(250L, remaining))
                                }
                            }
                        }
                        retry = timer
                        timer.run()
                    } else {
                        addView(style.text(message ?: "Enter your App Lock credential.", color = style.secondary))
                        val control = appCredentialInput(activity,style,method,requireNotNull(profile).options.hideTrail) { secret ->
                            if (busy || !activityResumed) { secret.fill('\u0000'); return@appCredentialInput }
                            input?.clear()
                            busy = true
                            show("Checking credential…") {}
                            lock.request(owner,secret,authorizeApp=true,operation={ token -> verify(secret,token) }) { reply ->
                                busy = false
                                when (reply.outcome) {
                                    VaultOutcome.WRONG -> prompt("That credential didn’t match.", reply.profile.waitMillis)
                                    VaultOutcome.WAIT -> prompt(explicitWait = reply.profile.waitMillis)
                                    else -> update()
                                }
                            }
                        }
                        input = control as VaultInput
                        addView(control)
                        if (profile.biometrics) addView(style.button("Use biometrics") { unlockBiometric() })
                        addView(style.button(if (method == VaultMethod.PATTERN) "Forgot pattern?" else "Forgot PIN?") {
                            if (!busy && activityResumed) {
                                busy = true
                                input?.clear()
                                input = null
                                recovery.value.start(profile, SecurityDomain.APP_LOCK)
                            }
                        })
                    }
                }
            }
        }
    }

    private fun unlockBiometric() {
        if (busy || !activityResumed) return
        busy = true
        input?.clear()
        show("Unlock Nuvia") {}
        lock.request(owner, operation = { beginBiometric(false, it) }) { reply ->
            val challenge = reply.challenge
            biometric.show(challenge, "Unlock Nuvia") { cipher, message ->
                if (!activityResumed) return@show
                if (cipher == null || challenge == null) {
                    prompt(message ?: "Use your App Lock credential.")
                } else lock.request(owner, authorizeApp = true, operation = { finishBiometric(challenge, cipher, it) }) {
                    busy = false
                    if (lock.allowed) update() else prompt("Use your App Lock credential.")
                }
            }
        }
    }

    private fun show(title: String, build: LinearLayout.() -> Unit) {
        val decor = activity.window.decorView as ViewGroup
        overlay?.let(decor::removeView)
        val scroll = ScrollView(activity).apply {
            importantForContentCapture = View.IMPORTANT_FOR_CONTENT_CAPTURE_NO_EXCLUDE_DESCENDANTS
            importantForAutofill = View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS
            setBackgroundColor(style.surface)
            isFillViewport = true
            isClickable = true
            isFocusable = true
            setOnApplyWindowInsetsListener { view, insets ->
                if (Build.VERSION.SDK_INT >= 30) {
                    val bars = insets.getInsets(android.view.WindowInsets.Type.systemBars() or android.view.WindowInsets.Type.displayCutout())
                    view.setPadding(bars.left,bars.top,bars.right,bars.bottom)
                }
                insets
            }
        }
        val column = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(style.dp(26),style.dp(28),style.dp(26),style.dp(28))
            addView(style.text(title,28f,strong=true).apply {
                isAccessibilityHeading = true
                letterSpacing = -.025f
                setPadding(0, 0, 0, style.dp(8))
            })
            build()
        }
        val centered = FrameLayout(activity)
        centered.addView(column,FrameLayout.LayoutParams(
            minOf(style.dp(396),activity.resources.displayMetrics.widthPixels),-2,Gravity.CENTER))
        scroll.addView(centered,ViewGroup.LayoutParams(-1,-1))
        decor.addView(scroll,ViewGroup.LayoutParams(-1,-1))
        overlay = scroll
        scroll.requestApplyInsets()
        if (Build.VERSION.SDK_INT >= 33 && backCallback == null) {
            val callback = android.window.OnBackInvokedCallback { activity.finish() }
            activity.onBackInvokedDispatcher.registerOnBackInvokedCallback(
                android.window.OnBackInvokedDispatcher.PRIORITY_OVERLAY,callback)
            backCallback = callback
        }
    }
}

internal fun appCredentialInput(activity: Activity, style: VaultStyle, method: VaultMethod,
                                hideTrail: Boolean, submit: (CharArray) -> Unit): View =
    if (method == VaultMethod.PATTERN) VaultPatternPad(activity,style,hideTrail,submit)
    else VaultPinPad(activity,style,method.digits,submit)
