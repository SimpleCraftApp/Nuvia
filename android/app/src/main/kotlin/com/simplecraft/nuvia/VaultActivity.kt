package com.simplecraft.nuvia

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
import android.view.contentcapture.ContentCaptureManager
import android.widget.FrameLayout
import android.widget.LinearLayout

class VaultActivity : androidx.fragment.app.FragmentActivity() {
    override fun attachBaseContext(base: android.content.Context) = super.attachBaseContext(GalleryPreferences.localized(base))

    private enum class Target { SHELL, SETTINGS, BACKUPS }

    private var appAuthorized = false
    private val appGate by lazy { AppLockGate(this, ::resumeVault, ::revokeVault) }
    private val service by lazy { VaultService.get(this) }
    private val session get() = service.session
    private val style by lazy { VaultStyle(this) }
    private val main = Handler(Looper.getMainLooper())
    private lateinit var target: Target
    private var profile = VaultProfile()
    private var input: VaultInput? = null
    private var confirmation: CharArray? = null
    private val backup by lazy { VaultBackupScreen(this, service, style) }
    private val biometric = BiometricDialog(this)
    private val biometricFlow by lazy {
        CombinedBiometricFlow(this, biometric, { active && session.isUnlocked() },
            { operation, done -> request(operation = { operation(session.token()) }, accept = done) },
            ::showSettings)
    }
    private val recovery = lazy {
        CredentialRecoveryFlow(this, style, biometric, { title, note, content -> credential(title, note).actions.content() },
            { secret, operation, result ->
                val token = session.token()
                request(secret, { operation(token) }, accept = result)
            },
            { message -> showUnlock(message) })
    }
    private var viewEpoch = 0
    private var active = false
    private var busy = false
    private var gallery: PrivateGallery? = null
    private var picked = emptyList<String>()
    private var pickedAlbum: java.util.UUID? = null
    private var pickerOutstanding = false
    private var moveRequested = false
    private var transferReceipt: VaultTransferReceipt? = null
    private var transferPresented = false
    private val moveFlow by lazy { VaultMoveFlow(this, service, style) }
    private var expected = emptyMap<String, Pair<Long?,Long?>>()
    private fun clearGallery() {
        gallery?.close()
        gallery = null
    }
    private var countdown: Runnable? = null
    private val screen = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action != Intent.ACTION_SCREEN_OFF) return
            setSecure(true)
            moveFlow.pause(screenLocked = true)
            session.pause()
            session.lock()
            clearGallery()
            backup.discardOutcome()
            abandonInput()
            if (active) progress()
        }
    }

    @Suppress("DEPRECATION")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.observeViewerKeys { event ->
            if (active && appAuthorized) gallery?.onViewerKey(event)
        }
        volumeControlStream = android.media.AudioManager.STREAM_MUSIC
        getSystemService(ContentCaptureManager::class.java)?.setContentCaptureEnabled(false)
        window.decorView.importantForAutofill = View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS
        session.lock()
        if (savedInstanceState == null) {
            moveRequested = intent.getBooleanExtra("vaultMoveRequested", false)
            picked = intent.getStringArrayListExtra("vaultSources").orEmpty().take(100)
            val request = intent.getLongExtra(VaultTransferReceipt.REQUEST, -1)
            if (request >= 0 && picked.isNotEmpty()) transferReceipt = VaultTransferReceipt(request, moveRequested, picked)
            val gen = intent.getLongArrayExtra("vaultGenerations")
            val added = intent.getLongArrayExtra("vaultAdded")
            expected = picked.mapIndexed { index, uri -> uri to (gen?.getOrNull(index)?.takeIf { it >= 0 } to added?.getOrNull(index)?.takeIf { it >= 0 }) }.toMap()
        }
        target = when {
            intent.getBooleanExtra(EXTRAS_BACKUPS, false) -> Target.BACKUPS
            intent.getBooleanExtra(EXTRAS_SETTINGS, false) -> Target.SETTINGS
            else -> Target.SHELL
        }
        setSecure(true)
        if (Build.VERSION.SDK_INT >= 33) setRecentsScreenshotEnabled(false)
        if (NuviaVisualTheme.reducedMotion(this)) window.setWindowAnimations(0)
        style.applySystemBars(window)
        onBackPressedDispatcher.addCallback(this, object : androidx.activity.OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (!appGate.consumeBack() && !biometricFlow.dismiss() && !backup.cancelOnBack() &&
                    !cancelMove() && gallery?.back() != true
                ) finish()
            }
        })
        val filter = IntentFilter(Intent.ACTION_SCREEN_OFF)
        if (Build.VERSION.SDK_INT >= 33) registerReceiver(screen, filter, Context.RECEIVER_NOT_EXPORTED)
        else registerReceiver(screen, filter)
        progress()
        appGate.create()
    }

    override fun onStart() {
        super.onStart()
        appGate.start()
    }

    @Suppress("DEPRECATION")
    override fun onResume() {
        super.onResume()
        appGate.resume()
        if (appGate.allowed && !appAuthorized) resumeVault()
    }

    @Suppress("DEPRECATION")
    private fun resumeVault() {
        if (!appGate.allowed) return
        appAuthorized = true
        active = true
        val locked = getSystemService(KeyguardManager::class.java).isDeviceLocked ||
            !getSystemService(PowerManager::class.java).isInteractive
        session.resume(SystemClock.elapsedRealtime(), locked)
        if (!session.isUnlocked()) backup.discardOutcome()
        style.applySystemBars(window)
        if (!locked) reload()
    }

    private fun revokeVault() {
        setSecure(true)
        appAuthorized = false
        active = false
        session.lock()
        moveFlow.pause()
        clearGallery()
        backup.discardOutcome()
        abandonInput()
        progress()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (!hasFocus) backup.hideKey()
        else {
            appGate.windowFocused()
            applyScreenProtection()
            if (!busy) moveFlow.resume()
        }
    }

    override fun onPause() {
        setSecure(true)
        appAuthorized = false
        active = false
        session.pause()
        moveFlow.pause()
        clearGallery()
        progress()
        abandonInput()
        appGate.pause()
        super.onPause()
    }

    override fun onStop() {
        session.background(SystemClock.elapsedRealtime(), profile.options.autoLock)
        if (profile.options.autoLock == VaultAutoLock.IMMEDIATE) backup.discardOutcome()
        appGate.stop()
        super.onStop()
    }

    override fun finish() {
        setSecure(true)
        session.lock()
        moveFlow.pause(screenLocked = true)
        backup.discardOutcome()
        abandonInput()
        transferReceipt?.let { setResult(RESULT_OK, it.snapshot()) }
        super.finish()
    }

    override fun onDestroy() {
        setSecure(true)
        clearGallery()
        session.lock()
        backup.close()
        moveFlow.close()
        appGate.destroy()
        unregisterReceiver(screen)
        abandonInput()
        super.onDestroy()
    }

    private fun abandonInput() {
        backup.pause()
        biometricFlow.clear()
        biometric.cancel()
        if (recovery.isInitialized()) recovery.value.cancel()
        viewEpoch++
        busy = false
        input?.clear()
        input = null
        confirmation?.fill('\u0000')
        confirmation = null
        countdown?.let(main::removeCallbacks)
        countdown = null
    }

    private val capture by lazy { CaptureProtection.of(this) }
    private var secureSurface = true

    internal fun protectVaultMedia() {
        setSecure(profile.options.protectScreens)
    }

    internal fun setSecure(secure: Boolean) {
        secureSurface = secure
        applyScreenProtection()
    }

    private fun applyScreenProtection() {
        capture.require(this, secureSurface || Build.VERSION.SDK_INT < 33 ||
            !active || !appAuthorized || !session.isUnlocked())
    }

    /** Inline panels own protection until their dismissal has completed. */
    internal fun protectPrivatePanel(owner: Any, showing: Boolean) {
        capture.require(owner, showing)
    }

    private fun reload() {
        progress()
        request(operation = { status() }) { route() }
    }

    private fun request(
        secret: CharArray? = null,
        operation: VaultEngine.() -> VaultReply,
        unlock: VaultUnlockTrace? = null,
        receiveUnavailable: Boolean = false,
        accept: (VaultReply) -> Unit
    ) {
        if (!active || busy || isFinishing) {
            secret?.fill('\u0000')
            return
        }
        busy = true
        val epoch = viewEpoch
        val token = session.token()
        service.dispatch(secret, operation, unlock) { reply ->
            unlock?.mark(UnlockStep.CALLBACK)
            if (!active || isFinishing || epoch != viewEpoch) {
                unlock?.mark(UnlockStep.ABANDONED)
                return@dispatch
            }
            busy = false
            if (reply.outcome == VaultOutcome.UNAVAILABLE && !receiveUnavailable) {
                unavailable()
            } else if (session.accepts(token)) {
                profile = reply.profile
                accept(reply)
            }
        }
    }

    private fun route(unlock: VaultUnlockTrace? = null) {
        unlock?.mark(UnlockStep.ROUTE)
        if (target == Target.BACKUPS) {
            if (backup.hasSelection && profile.method == null) chooseMethod()
            else if (backup.hasSelection && !session.isUnlocked()) showUnlock()
            else if (!backup.resumeSelected() && !backup.resumeOutcome()) backup.status()
        } else if (profile.method == null) {
            if (target == Target.SETTINGS) showSettings() else showVaultIntro()
        } else if (!session.isUnlocked()) {
            showUnlock()
        } else if (target == Target.SHELL && moveFlow.resume()) {
            return
        } else if (target == Target.SETTINGS) {
            showSettings()
        } else {
            showVault(unlock)
        }
    }

    private fun credential(title: String, instructions: String? = null, compact: Boolean = false,
                           orbit: Boolean = false, onBack: () -> Unit = ::finish): CredentialSurface {
        input?.clear()
        input = null
        countdown?.let(main::removeCallbacks)
        countdown = null
        setSecure(true)
        return CredentialSurface(this, style, SecurityDomain.PRIVATE_VAULT, title, instructions,
            onBack = onBack, compact = compact, orbit = orbit).also {
            setAdaptiveContentView(it)
            appGate.contentChanged()
            it.requestApplyInsets()
        }
    }

    private fun showUnlock(message: String? = null, fresh: (() -> Unit)? = null) {
        val method = profile.method ?: return route()
        val wait = profile.waitMillis
        if (wait > 0) {
            val surface = credential(getString(R.string.copy_try_again_shortly), getString(R.string.retry_instructions))
            countdown = surface.retryTimer(wait, main) {
                profile = profile.copy(waitMillis = 0)
                showUnlock(fresh = fresh)
            }.also { it.run() }
            return
        }
        val pattern = method == VaultMethod.PATTERN
        val surface = credential(
            if (fresh == null) getString(R.string.unlock_private_vault) else getString(R.string.verify_identity),
            if (pattern) getString(R.string.enrolled_pattern_instructions) else getString(R.string.vault_pin_instructions, method.digits),
            orbit = fresh == null
        )
        surface.message(message, error = message != null)
        val pad = appCredentialInput(this, style, method, profile.options.hideTrail, orbit = fresh == null) { secret ->
            if (!active || busy || isFinishing) {
                secret.fill('\u0000')
                return@appCredentialInput
            }
            val token = session.token()
            val unlock = VaultUnlockTrace.start()
            input?.clear()
            surface.checking(true)
            unlock?.mark(UnlockStep.CHECKING_SHOWN)
            unlock?.committed(surface, UnlockStep.CHECKING_COMMITTED) { active && busy && session.accepts(token) }
            val timing = VaultTiming.start()
            request(secret, { verify(secret, token) }, unlock) { reply ->
                timing?.finish(VaultStage.PIN_RESULT_DELIVERY)
                when (reply.outcome) {
                    VaultOutcome.ACCEPTED -> if (session.grant(token)) {
                        if (fresh == null) route(unlock) else fresh()
                    } else reload()
                    VaultOutcome.WRONG -> if (profile.waitMillis > 0) showUnlock(fresh = fresh) else {
                        surface.checking(false)
                        surface.message(if (pattern) getString(R.string.pattern_mismatch) else getString(R.string.pin_mismatch), error = true)
                    }
                    VaultOutcome.WAIT -> showUnlock(fresh = fresh)
                    else -> reload()
                }
            }
        }
        input = pad as VaultInput
        surface.addCredential(pad)
        surface.addFooter(if (fresh == null && profile.biometrics) ({ vaultBiometric(surface) }) else null, {
            if (!busy && active) {
                biometric.cancel()
                session.lock()
                recovery.value.start(profile, SecurityDomain.PRIVATE_VAULT)
            }
        }, pattern)
    }

    private fun vaultBiometric(surface: CredentialSurface) {
        if (!active || busy) return
        val token = session.token()
        val epoch = viewEpoch
        input?.clear()
        surface.checking(true)
        surface.message(getString(R.string.text_waiting_for_biometrics))
        request(operation = { beginBiometric(false, token) }) { reply ->
            val challenge = reply.challenge
            biometric.show(challenge, getString(R.string.unlock_private_vault)) { cipher, message ->
                if (!active || !session.accepts(token) || epoch != viewEpoch) return@show
                if (cipher == null || challenge == null) showUnlock(message)
                else request(operation = { finishBiometric(challenge, cipher, token) }) { result ->
                    if (result.outcome == VaultOutcome.ACCEPTED && session.grant(token)) route()
                    else showUnlock(getString(R.string.copy_use_your_vault_credential))
                }
            }
        }
    }

    private fun chooseMethod() {
        if (profile.method != null && !session.isUnlocked()) return showUnlock()
        confirmation?.fill('\u0000')
        confirmation = null
        credential(if (profile.method == null) getString(R.string.text_set_up_private_vault) else getString(R.string.text_change_credential),
            getString(R.string.text_choose_how_to_unlock_private_vault), compact = true, orbit = profile.method == null,
            onBack = { if (target == Target.SETTINGS) showSettings() else finish() })
            .addCredentialChoices(style) { method -> if (active && !busy) credentialInput(method) }
    }

    private fun credentialInput(method: VaultMethod, message: String? = null) {
        val creating = profile.method == null && target != Target.BACKUPS
        val confirming = confirmation != null
        val title = if (confirming) getString(R.string.credential_confirm, getString(method.label)) else getString(R.string.credential_create, getString(method.label))
        credential(title, message ?: if (confirming) getString(R.string.text_enter_the_same_credential_again) else
            getString(R.string.text_choose_a_credential_that_is_unique_to_nuvia), orbit = creating).actions.apply {
            addInput(method, profile.options.hideTrail, orbit = creating) { secret ->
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
                        credentialInput(method, getString(R.string.text_the_entries_didn_t_match_start_again))
                    } else {
                        val token = session.token()
                        progress(getString(R.string.copy_saving_credential))
                        request(secret, { setCredential(method, secret, token) }) { reply ->
                            if (reply.outcome == VaultOutcome.ACCEPTED && session.grant(token)) {
                                if (creating && profile.recoveryStatus(this@VaultActivity) == RecoveryStatus.RECOMMENDED) {
                                    showRecoveryRecommendation()
                                } else route()
                            }
                            else showSettings(getString(R.string.text_credential_was_not_changed_verify_the_current_credential))
                        }
                    }
                }
            }
            row(getString(R.string.text_choose_another_method), null, ::chooseMethod)
        }
    }

    private fun sameCredential(first: CharArray, second: CharArray): Boolean {
        if (first.size != second.size) return false
        var error = 0
        for (index in first.indices) error = error or (first[index].code xor second[index].code)
        return error == 0
    }

    private fun showVaultIntro() {
        val surface = credential(getString(R.string.orbit_vault_intro_title),
            getString(R.string.orbit_vault_intro_body), orbit = true,
            onBack = { if (target == Target.SETTINGS) showSettings() else finish() })
        surface.actions.addView(style.button(getString(R.string.text_set_up_private_vault), true, ::chooseMethod))
    }

    private fun showRecoveryRecommendation(acknowledging: Boolean = false) {
        if (!active || !appAuthorized || !session.isUnlocked()) return
        val surface = credential(getString(R.string.orbit_protect_access),
            getString(if (acknowledging) R.string.orbit_recovery_warning else R.string.orbit_recovery_explanation),
            orbit = true, onBack = { if (acknowledging) showRecoveryRecommendation() else showRecoveryRecommendation(true) })
        if (!acknowledging) {
            surface.actions.addView(style.text(getString(R.string.orbit_recovery_warning), 13f, style.secondary).apply {
                gravity = Gravity.CENTER
                setPadding(0, 0, 0, style.dp(12))
            })
            surface.actions.addView(style.button(getString(R.string.orbit_enable_recovery), true, ::openRecoverySettings))
        }
        surface.actions.addView(style.button(getString(R.string.orbit_continue_without_recovery), acknowledging) {
            if (acknowledging) {
                dismissRecoveryBanner()
                target = Target.SHELL
                showVault()
            } else showRecoveryRecommendation(true)
        })
    }

    private fun recoveryPreferences() = getSharedPreferences("nuvia_vault_recommendations", MODE_PRIVATE)

    internal fun canShowRecoveryBanner(): Boolean = active && appAuthorized && session.isUnlocked() &&
        !profile.recovery && !recoveryPreferences().getBoolean("recovery_dismissed", false) &&
        profile.recoveryStatus(this) == RecoveryStatus.RECOMMENDED

    internal fun dismissRecoveryBanner() {
        if (active && appAuthorized && session.isUnlocked()) {
            recoveryPreferences().edit().putBoolean("recovery_dismissed", true).apply()
        }
    }

    internal fun openRecoverySettings() {
        if (!active || !appAuthorized || busy || !session.isUnlocked()) return
        target = Target.SETTINGS
        showSettings(message = null, revealRecovery = true)
    }

    private fun showSettings() = showSettings(null)

    private fun showSettings(message: String?, revealRecovery: Boolean = false) {
        val method = profile.method
        if (method != null && !session.isUnlocked()) return showUnlock()
        screen(getString(R.string.copy_private_vault), message) {
            if (method == null) {
                addView(style.setting(getString(R.string.text_set_up_private_vault), getString(R.string.text_create_your_vault_pin_or_pattern), VaultGlyph.LOCK, ::showVaultIntro))
                return@screen
            }
            addView(style.groupHeading(getString(R.string.vault_access_heading)))
            addView(style.setting(getString(R.string.text_open_private_vault), null, VaultGlyph.PHOTOS) {
                target = Target.SHELL
                showVault()
            })
            addView(style.setting(getString(R.string.text_entrance_method), getString(profile.options.entrance.label), VaultGlyph.VAULT, ::chooseEntrance))
            addView(style.setting(getString(R.string.vault_change_credential_method), getString(R.string.credential_current, getString(method.label)), VaultGlyph.KEY) {
                showUnlock(fresh = ::chooseMethod)
            })
            val recoveryRow = style.settingWithBadge(getString(R.string.copy_biometric_unlock_recovery),
                profile.biometricSummary(this@VaultActivity), VaultGlyph.SHIELD,
                    getString(profile.recoveryStatus(this@VaultActivity).label)) { anchor ->
                biometricFlow.confirm(profile, anchor) { verified -> showUnlock(fresh = verified) }
            }
            addView(recoveryRow)
            if (revealRecovery) recoveryRow.post {
                if (recoveryRow.isAttachedToWindow && active && session.isUnlocked()) {
                    recoveryRow.requestRectangleOnScreen(android.graphics.Rect(0, 0, recoveryRow.width, recoveryRow.height), true)
                }
            }
            addView(style.groupHeading(getString(R.string.vault_protection_heading)))
            addView(style.setting(getString(R.string.copy_automatic_locking), getString(profile.options.autoLock.label), VaultGlyph.CLOCK, ::chooseLock))
            if (method == VaultMethod.PATTERN) addView(style.setting(getString(R.string.copy_pattern_trail),
                if (profile.options.hideTrail) getString(R.string.text_hidden) else getString(R.string.text_visible), VaultGlyph.KEY) {
                save(profile.options.copy(hideTrail = !profile.options.hideTrail))
            })
            if (Build.VERSION.SDK_INT >= 33) {
                addView(style.setting(getString(R.string.text_screenshot_protection), if (profile.options.protectScreens) getString(R.string.text_on) else getString(R.string.text_off), VaultGlyph.SHIELD) {
                    save(profile.options.copy(protectScreens = !profile.options.protectScreens))
                })
                note(getString(R.string.vault_capture_explanation))
            } else note(getString(R.string.text_screenshot_protection_is_on_for_this_android_version))
            addView(style.groupHeading(getString(R.string.copy_important_information)))
            addView(style.infoPanel(getString(R.string.text_keep_your_vault_credential_safe),
                getString(R.string.text_without_previously_enabled_biometric_recovery_a_forgotten_pin)))
        }
    }

    internal fun freshVault(action: () -> Unit) = showUnlock(fresh = action)
    internal fun authorizeBackup(next: (VaultSession.StorageAccess?) -> Unit) {
        val token = session.token()
        request(operation = { authorizeBackup(token) }, receiveUnavailable = true) { reply ->
            next(reply.backupAccess)
        }
    }

    internal fun resumeBackupContinuation() {
        if (active && appAuthorized && !busy && !isFinishing && target == Target.BACKUPS) route()
    }

    internal fun backupHome(message: String?) {
        target = Target.BACKUPS
        backup.status(message)
    }
    internal fun backupPage(title: String, message: String?, content: LinearLayout.() -> Unit) =
        screen(title, message, content)

    internal fun openVaultFromBackup() {
        target = Target.SHELL
        if (active && appAuthorized) route()
    }

    private fun chooseEntrance() {
        if (!session.isUnlocked()) return showUnlock()
        screen(getString(R.string.copy_vault_entry_method), getString(R.string.text_privacy_security_settings_can_also_open_the_vault)) {
            row(getString(R.string.text_folder), getString(R.string.text_show_the_private_folder_in_albums)) {
                save(profile.options.copy(entrance = VaultEntrance.FOLDER))
            }
            row(getString(R.string.text_hidden_gesture), getString(R.string.text_pull_down_from_the_top_of_photos_this)) {
                save(profile.options.copy(entrance = VaultEntrance.HIDDEN))
            }
            row(getString(R.string.text_both), getString(R.string.text_use_the_albums_folder_or_pull_down_from)) {
                save(profile.options.copy(entrance = VaultEntrance.BOTH))
            }
            row(getString(R.string.action_cancel), null, ::showSettings)
        }
    }

    private fun chooseLock() {
        if (!session.isUnlocked()) return showUnlock()
        screen(getString(R.string.copy_automatic_locking), getString(R.string.text_choose_how_long_the_vault_stays_unlocked_in)) {
            for (policy in VaultAutoLock.values()) {
                row(getString(policy.label), if (policy == profile.options.autoLock) getString(R.string.text_selected) else null) {
                    save(profile.options.copy(autoLock = policy))
                }
            }
            row(getString(R.string.action_cancel), null, ::showSettings)
        }
    }

    private fun save(options: VaultOptions) = freshVault { persistOptions(options) }

    private fun persistOptions(options: VaultOptions) {
        val token = session.token()
        progress(getString(R.string.copy_saving_settings))
        request(operation = { this.options(options, token) }) { reply ->
            if (reply.outcome == VaultOutcome.SAVED && session.isUnlocked()) showSettings() else reload()
        }
    }

    private fun showVault(unlock: VaultUnlockTrace? = null, moveMessage: String? = null) {
        if (!session.isUnlocked()) return showUnlock()
        clearGallery()
        setSecure(true)
        val ui = PrivateGallery(this, service, style)
        gallery = ui
        val sources = picked
        val receipt = transferReceipt.takeIf { sources.isNotEmpty() && !transferPresented }
        if (sources.isNotEmpty()) transferPresented = true
        val fingerprints = expected
        val album = pickedAlbum
        picked = emptyList()
        expected = emptyMap()
        val moving = moveRequested
        moveRequested = false
        ui.start(unlock) {
            if (gallery !== ui || !active || !appAuthorized || !appGate.allowed || !session.isUnlocked()) return@start
            protectVaultMedia()
            moveMessage?.let(ui::announceCompletedMove)
            if (sources.isNotEmpty()) {
                if (moving) ui.confirmMove(sources, album, fingerprints, receipt)
                else ui.confirmImport(sources, album, fingerprints, receipt)
            }
        }
    }

    internal fun startMove(sources: List<String>, album: java.util.UUID?, expected: Map<String, Pair<Long?, Long?>>,
                           receipt: VaultTransferReceipt?) {
        if (moveAccess() == null) return
        setSecure(true)
        clearGallery()
        moveFlow.start(sources, album, expected, receipt)
    }

    internal fun moveAccess(): VaultSession.StorageAccess? =
        if (active && appAuthorized && appGate.allowed && !isFinishing && session.isUnlocked())
            runCatching { session.storageAccess() }.getOrNull() else null

    internal fun movePage(title: Int, content: LinearLayout.() -> Unit) =
        screen(getString(title), null, content)

    internal fun completeMove(message: String?) {
        if (moveAccess() == null) return
        showVault(moveMessage = message)
    }

    private fun cancelMove() = moveAccess() != null && moveFlow.cancel()

    internal fun pickMedia(album: java.util.UUID?, move: Boolean = false) {
        pickedAlbum = album
        moveRequested = move
        pickerOutstanding = true
        try { startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE); type = "*/*"
            putExtra(Intent.EXTRA_MIME_TYPES, arrayOf("image/*", "video/*"))
            putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
        }, 7401) } catch (_: android.content.ActivityNotFoundException) {
            pickerOutstanding=false
            android.widget.Toast.makeText(this, getString(R.string.text_no_document_picker_is_available), android.widget.Toast.LENGTH_SHORT).show()
        }
    }

    @Deprecated("Legacy native activity result")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode,resultCode,data)
        if (backup.result(requestCode, resultCode, data)) resumeBackupContinuation()
        if (moveFlow.result(requestCode, resultCode == RESULT_OK)) return
        if (requestCode == 7401 && pickerOutstanding) {
            pickerOutstanding = false
            if (resultCode == RESULT_OK) {
                val clip = data?.clipData
                if (clip != null && clip.itemCount > 100) {
                    android.widget.Toast.makeText(this, getString(R.string.text_choose_at_most_100_items_per_import), android.widget.Toast.LENGTH_SHORT).show()
                } else picked = (if (clip != null) (0 until clip.itemCount).mapNotNull { clip.getItemAt(it).uri }
                    else listOfNotNull(data?.data)).filter { it.scheme == "content" }.distinct().map { it.toString() }
            }
        }
    }

    override fun onTrimMemory(level: Int) { super.onTrimMemory(level); gallery?.trim() }
    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        // Reauthenticate after recreation. Never persist private labels, dialogs, selections or frame state.
        outState.clear()
    }

    private fun unavailable() =
        screen(getString(R.string.copy_private_vault_unavailable), getString(R.string.text_nuvia_couldn_t_open_the_credential_record_or)) {
            row(getString(R.string.copy_retry), null, ::reload)
            row(getString(R.string.recovery_options), null) { showRecoveryGuidance(this@VaultActivity) }
            row(getString(R.string.action_close), null, ::finish)
        }

    private fun progress(message: String = getString(R.string.text_opening_private_vault)) = screen(getString(R.string.copy_private_vault), message) {}

    private fun screen(title: String, subtitle: String?, build: LinearLayout.() -> Unit) {
        input?.clear()
        input = null
        countdown?.let(main::removeCallbacks)
        countdown = null
        setSecure(true)
        val root = ReadableScrollView(this, style.dp(680)).apply {
            isFillViewport = true
            setBackgroundColor(style.surface)
            clipToPadding = false
            applySecurityInsets()
        }
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            val gutter = style.dp(NuviaVisualTheme.GUTTER)
            setPadding(gutter, style.dp(20), gutter, style.dp(20))
            addView(style.text(title, 27f, strong = true).apply {
                isAccessibilityHeading = true
                letterSpacing = -.01f
            })
            if (subtitle != null) note(subtitle)
            build()
        }
        root.addView(content, FrameLayout.LayoutParams(-1, -2, Gravity.TOP or Gravity.CENTER_HORIZONTAL))
        setAdaptiveContentView(root)
        appGate.contentChanged()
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

    private fun LinearLayout.addInput(method: VaultMethod, hideTrail: Boolean, orbit: Boolean = false, submit: (CharArray) -> Unit) {
        val pad = if (method == VaultMethod.PATTERN) VaultPatternPad(this@VaultActivity, style, hideTrail, orbit, autoVerify = false, onSubmit = submit)
        else VaultPinPad(this@VaultActivity, style, method.digits, orbit, autoVerify = false, onSubmit = submit)
        input = pad as VaultInput
        val column = object : FrameLayout(this@VaultActivity) {
            override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
                pad.layoutParams.width = minOf(style.dp(330), MeasureSpec.getSize(widthMeasureSpec))
                super.onMeasure(widthMeasureSpec, heightMeasureSpec)
            }
        }.apply {
            addView(pad, FrameLayout.LayoutParams(-1, -2, Gravity.CENTER_HORIZONTAL))
        }
        addView(column, LinearLayout.LayoutParams(-1, -2).apply {
            topMargin = style.dp(14)
        })
    }

    internal companion object {
        const val EXTRAS_BACKUPS = "showVaultBackups"
        const val EXTRAS_SETTINGS = "showPrivacySettings"
    }
}
