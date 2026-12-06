package com.simplecraft.nuvia

import android.app.Activity
import android.app.KeyguardManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.PowerManager
import android.os.SystemClock

/** Process-local authority. The credential worker has its own short-lived challenge session. */
internal class AppLockState {
    var profile: VaultProfile? = null
        private set
    private var unlocked = false
    private var backgroundAt: Long? = null

    val requiresGate get() = profile?.enabled != false
    val allows get() = !requiresGate || (profile != null && unlocked)

    fun update(profile: VaultProfile?, authorize: Boolean = false) {
        this.profile = profile
        if (profile?.enabled != true) lock()
        else if (authorize) unlocked = true
    }

    fun background(now: Long) {
        backgroundAt = now
        if (profile?.options?.autoLock == VaultAutoLock.IMMEDIATE) lock()
    }

    fun foreground(now: Long) {
        val timeout = profile?.options?.autoLock?.millis ?: 0L
        if (backgroundAt?.let { now - it >= timeout } == true) lock()
        backgroundAt = null
    }

    fun lock() { unlocked = false }
}

/** Accessed on the main thread. Only resumed Activities subscribe. */
internal class AppLock private constructor(private val context: Context) {
    private val authority = AppLockState()
    private val service = VaultService.get(context, SecurityDomain.APP_LOCK)
    private val subscribers = linkedSetOf<() -> Unit>()
    private var visible = 0
    private var owner: Any? = null
    private var loading = false
    private var screenLocked = false
    private var retryUntil = 0L
    val remainingWait get() = (retryUntil - SystemClock.elapsedRealtime()).coerceAtLeast(0)
    var unavailable = false
        private set
    val profile get() = authority.profile
    val allowed get() = authority.allows && (!authority.requiresGate || (visible > 0 && !screenLocked))
    val requiresGate get() = authority.requiresGate

    init {
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_USER_PRESENT)
        }
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                if (intent.action == Intent.ACTION_SCREEN_OFF) {
                    screenLocked = true
                    authority.lock()
                    invalidateOwner()
                } else updateScreen()
                notifyScreens()
            }
        }
        if (Build.VERSION.SDK_INT >= 33) context.registerReceiver(receiver,filter,Context.RECEIVER_NOT_EXPORTED)
        else context.registerReceiver(receiver,filter)
        load()
    }

    fun started() {
        if (visible++ == 0) authority.foreground(SystemClock.elapsedRealtime())
        updateScreen()
    }

    fun stopped(recreating: Boolean) {
        check(visible > 0)
        if (--visible != 0) return
        authority.background(SystemClock.elapsedRealtime())
        if (recreating) authority.lock()
        invalidateOwner()
    }

    fun subscribe(watcher: () -> Unit) { subscribers.add(watcher); watcher() }
    fun unsubscribe(watcher: () -> Unit) { subscribers.remove(watcher) }
    private fun notifyScreens() { subscribers.toList().forEach { it() } }

    fun refreshScreen() {
        updateScreen()
        authority.foreground(SystemClock.elapsedRealtime())
    }

    private fun updateScreen() {
        screenLocked = !context.getSystemService(PowerManager::class.java).isInteractive ||
            context.getSystemService(KeyguardManager::class.java).isDeviceLocked
        if (screenLocked) {
            authority.lock()
            invalidateOwner()
        }
    }

    private fun invalidateOwner() {
        owner = null
        service.session.pause()
        service.session.lock()
    }

    fun abandon(requester: Any) { if (owner === requester) invalidateOwner() }

    fun load() {
        if (loading) return
        loading = true
        service.dispatch(operation = { status() }) { reply ->
            loading = false
            unavailable = reply.outcome == VaultOutcome.UNAVAILABLE
            retryUntil = SystemClock.elapsedRealtime() + reply.profile.waitMillis
            authority.update(reply.profile.takeUnless { unavailable })
            notifyScreens()
        }
    }

    /** A verification result is actionable only for the current Activity challenge. */
    fun request(requester: Any, secret: CharArray? = null, authorizeApp: Boolean = false,
                operation: VaultEngine.(Long) -> VaultReply, deliver: (VaultReply) -> Unit) {
        if (screenLocked) {
            secret?.fill('\u0000')
            deliver(VaultReply(VaultOutcome.LOCKED, profile ?: VaultProfile()))
            return
        }
        if (owner !== requester) {
            invalidateOwner()
            owner = requester
            service.session.resume(SystemClock.elapsedRealtime(),false)
        }
        val token = service.session.token()
        service.dispatch(secret, { operation(token) }) { reply ->
            val current = owner === requester && service.session.accepts(token) && !screenLocked
            if (reply.outcome == VaultOutcome.UNAVAILABLE) {
                unavailable = true
                authority.update(null)
                invalidateOwner()
                notifyScreens()
                if (current) deliver(reply)
                return@dispatch
            }
            if (current && reply.outcome == VaultOutcome.ACCEPTED) service.session.grant(token)
            // A disk commit can finish after pause. Honor its policy without granting a stale session.
            if (reply.outcome in setOf(VaultOutcome.ACCEPTED,VaultOutcome.SAVED,VaultOutcome.WRONG,VaultOutcome.WAIT)) {
                retryUntil = SystemClock.elapsedRealtime() + reply.profile.waitMillis
                authority.update(reply.profile, authorizeApp && current && reply.outcome in setOf(VaultOutcome.ACCEPTED, VaultOutcome.SAVED))
            }
            notifyScreens()
            if (current) deliver(reply)
        }
    }

    companion object {
        private var instance: AppLock? = null
        fun get(activity: Activity) = instance ?: AppLock(activity.applicationContext).also { instance = it }
    }
}
