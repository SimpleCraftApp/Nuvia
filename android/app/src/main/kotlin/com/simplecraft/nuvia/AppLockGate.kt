package com.simplecraft.nuvia

import android.app.Activity
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.LinearLayout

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

    fun localeChanged() {
        if (activityResumed && blocking && !busy) update()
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
        if (overlay == null) show(activity.getString(R.string.copy_opening_nuvia)) {}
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
            lock.unavailable -> show(activity.getString(R.string.copy_app_lock_unavailable)) {
                addView(style.text(activity.getString(R.string.copy_nuvia_couldn_t_open_the_app_lock_credential), color = style.secondary))
                addView(style.button(activity.getString(R.string.copy_retry)) { lock.load() })
                addView(style.button(activity.getString(R.string.recovery_options)) { showRecoveryGuidance(activity) })
            }
            method == null -> show(activity.getString(R.string.copy_opening_nuvia)) {}
            else -> {
                val wait = explicitWait ?: lock.remainingWait
                val pattern = method == VaultMethod.PATTERN
                if (wait > 0) {
                    val surface = credential(activity.getString(R.string.copy_try_again_shortly), activity.getString(R.string.retry_instructions))
                    retry = surface.retryTimer(wait, handler) { prompt(explicitWait = 0) }.also { it.run() }
                } else {
                    val surface = credential(activity.getString(R.string.unlock_nuvia),
                        if (pattern) activity.getString(R.string.enrolled_pattern_instructions) else activity.getString(R.string.app_lock_pin_instructions, method.digits), orbit = true)
                    surface.message(message, error = message != null)
                    val control = appCredentialInput(activity, style, method, requireNotNull(profile).options.hideTrail, orbit = true) { secret ->
                        if (busy || !activityResumed) { secret.fill('\u0000'); return@appCredentialInput }
                        input?.clear()
                        busy = true
                        surface.checking(true)
                        lock.request(owner, secret, authorizeApp = true, operation = { token -> verify(secret, token) }) { reply ->
                            busy = false
                            when (reply.outcome) {
                                VaultOutcome.WRONG -> if (reply.profile.waitMillis > 0) {
                                    prompt(explicitWait = reply.profile.waitMillis)
                                } else {
                                    surface.checking(false)
                                    surface.message(if (pattern) activity.getString(R.string.pattern_mismatch) else activity.getString(R.string.pin_mismatch), error = true)
                                }
                                VaultOutcome.WAIT -> prompt(explicitWait = reply.profile.waitMillis)
                                else -> update()
                            }
                        }
                    }
                    input = control as VaultInput
                    surface.addCredential(control)
                    surface.addFooter(if (profile.biometrics) ({ unlockBiometric(surface) }) else null, {
                        if (!busy && activityResumed) {
                            busy = true
                            input?.clear()
                            input = null
                            recovery.value.start(profile, SecurityDomain.APP_LOCK)
                        }
                    }, pattern)
                }
            }
        }
    }

    private fun unlockBiometric(surface: CredentialSurface) {
        if (busy || !activityResumed) return
        busy = true
        input?.clear()
        surface.checking(true)
        surface.message(activity.getString(R.string.text_waiting_for_fingerprint))
        lock.request(owner, operation = { beginBiometric(false, it) }) { reply ->
            val challenge = reply.challenge
            biometric.show(challenge, activity.getString(R.string.unlock_nuvia)) { cipher, message ->
                if (!activityResumed) return@show
                if (cipher == null || challenge == null) {
                    prompt(message ?: activity.getString(R.string.copy_use_your_app_lock_credential))
                } else lock.request(owner, authorizeApp = true, operation = { finishBiometric(challenge, cipher, it) }) {
                    busy = false
                    if (lock.allowed) update() else prompt(activity.getString(R.string.copy_use_your_app_lock_credential))
                }
            }
        }
    }

    private fun credential(title: String, instructions: String? = null, orbit: Boolean = false): CredentialSurface {
        val view = CredentialSurface(activity, style, SecurityDomain.APP_LOCK, title, instructions, orbit = orbit)
        install(view)
        return view
    }

    private fun show(title: String, build: LinearLayout.() -> Unit) {
        credential(title).actions.build()
    }

    private fun install(view: View) {
        val decor = activity.window.decorView as ViewGroup
        overlay?.let(decor::removeView)
        view.isClickable = true
        view.isFocusable = true
        val frame = AdaptiveWindowFrame(activity).apply {
            isClickable = true
            addView(view, ViewGroup.LayoutParams(-1, -1))
        }
        decor.addView(frame, ViewGroup.LayoutParams(-1, -1))
        overlay = frame
        view.requestApplyInsets()
        if (Build.VERSION.SDK_INT >= 33 && backCallback == null) {
            val callback = android.window.OnBackInvokedCallback { activity.finish() }
            activity.onBackInvokedDispatcher.registerOnBackInvokedCallback(
                android.window.OnBackInvokedDispatcher.PRIORITY_OVERLAY, callback)
            backCallback = callback
        }
    }
}

internal fun appCredentialInput(activity: Activity, style: VaultStyle, method: VaultMethod,
                                hideTrail: Boolean, orbit: Boolean = false, submit: (CharArray) -> Unit): View =
    if (method == VaultMethod.PATTERN) VaultPatternPad(activity,style,hideTrail,orbit,onSubmit = submit)
    else VaultPinPad(activity,style,method.digits,orbit,onSubmit = submit)
