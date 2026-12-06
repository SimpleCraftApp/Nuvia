package com.simplecraft.nuvia

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.OpenableColumns
import android.text.InputFilter
import android.text.InputType
import android.text.BidiFormatter
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.CheckBox
import android.widget.EditText
import android.widget.TextView
import android.widget.LinearLayout
import android.widget.ProgressBar
import androidx.core.widget.doAfterTextChanged
import java.io.IOException
import java.text.DateFormat
import java.util.Date
import java.util.concurrent.Executors

internal enum class BackupAction(val title: Int, val submit: Int, val completed: Int) {
    CREATE(R.string.backup_create_vault, R.string.backup_create_vault, R.string.backup_created),
    VERIFY(R.string.backup_verify_vault, R.string.backup_verify_vault, R.string.backup_checked),
    RESTORE(R.string.backup_restore_vault, R.string.backup_restore_vault, R.string.backup_restored_to_vault)
}

internal sealed interface BackupOutcome {
    data class Complete(val media: Int, val albums: Int, val version: Int, val repeated: Int,
                        val name: String? = null, val provider: String? = null) : BackupOutcome
    data class Failed(val message: Int) : BackupOutcome
    data object Cancelled : BackupOutcome
    data object PublicationUncertain : BackupOutcome
}

internal fun backupFailure(action: BackupAction, error: Exception, cancelled: Boolean): BackupOutcome {
    if ((error as? VaultFailure)?.fault == VaultFault.COMMIT_UNCERTAIN) return BackupOutcome.PublicationUncertain
    if (cancelled || (error as? VaultFailure)?.fault == VaultFault.CANCELLED) return BackupOutcome.Cancelled
    return BackupOutcome.Failed(when {
        error is BackupProblem -> error.messageResource
        (error as? VaultFailure)?.fault == VaultFault.NO_SPACE -> R.string.text_there_is_insufficient_storage
        (error as? VaultFailure)?.fault == VaultFault.BUSY -> R.string.text_the_vault_is_busy_try_again
        action == BackupAction.CREATE -> R.string.text_backup_could_not_be_verified_the_destination_may
        else -> R.string.text_couldn_t_verify_the_recovery_secret_file_integrity
    })
}

internal class VaultBackupScreen(private val host: VaultActivity, private val service: VaultService,
                                 private val style: VaultStyle) {
    private val worker = Executors.newSingleThreadExecutor()
    private var signal: CancellationSignal? = null
    private var doc: BackupDocument? = null
    private data class Selection(val action: BackupAction, val uri: Uri, val newKey: Boolean)
    private val picker = BackupPicker<Pair<BackupAction, Boolean>>()
    private var selected: Selection? = null
    private var deliveredEpoch: Long? = null
    val hasSelection get() = selected != null
    private val main = Handler(Looper.getMainLooper())
    private data class PendingKey(val uri: Uri, val digest: ByteArray, val expires: Long)
    private var pendingKey: PendingKey? = null
    private var key: CharArray? = null
    private var keyText: TextView? = null
    private var keyReveal: android.widget.Button? = null
    private var keyExpiry: Runnable? = null
    private var fields = emptyList<EditText>()
    private var progressUi: ProgressUi? = null
    private data class Result(val action: BackupAction, val outcome: BackupOutcome)
    private var result: Result? = null

    fun pick(action: BackupAction, newKey: Boolean = false) {
        if (hasSelection || signal != null) return
        val request = picker.begin(action to newKey) ?: return
        val create = action == BackupAction.CREATE
        val intent = Intent(if (create) Intent.ACTION_CREATE_DOCUMENT else Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            putExtra(Intent.EXTRA_LOCAL_ONLY, true)
            type = if (create) "application/octet-stream" else "*/*"
            if (create) putExtra(Intent.EXTRA_TITLE, "Nuvia.nvb")
        }
        try { host.startActivityForResult(intent, request) }
        catch (_: Exception) { picker.take(request); host.backupHome(host.getString(R.string.text_the_document_picker_is_unavailable)) }
    }

    private fun openCloud() {
        if (hasSelection || signal != null) return
        if (!service.session.isUnlocked()) {
            host.freshVault(::openCloud)
            return
        }
        host.authorizeBackup { access ->
            if (access == null || !service.session.authorized(access.epoch) || host.isFinishing) return@authorizeBackup
            val request = picker.begin(BackupAction.RESTORE to false) ?: return@authorizeBackup
            try {
                host.startActivityForResult(Intent(host, CloudBackupActivity::class.java)
                    .putExtra(CloudBackupActivity.ARG_KIND, CloudArchiveKind.VAULT.name), request)
            } catch (_: RuntimeException) {
                picker.take(request)
                host.backupHome(host.getString(R.string.cloud_transfer_failed))
            }
        }
    }

    fun result(request: Int, code: Int, data: Intent?): Boolean {
        val action = picker.take(request) ?: return false
        val uri = data?.data
        if (code == Activity.RESULT_OK && uri?.scheme == "content") {
            selected = Selection(action.first, uri, action.second)
        }
        return true
    }

    fun resumeSelected(): Boolean {
        val selection = selected ?: return false
        val epoch = service.session.token()
        if (!service.session.authorized(epoch) || deliveredEpoch == epoch || signal != null) return true
        deliveredEpoch = epoch
        host.authorizeBackup { access ->
            if (selected !== selection || deliveredEpoch != epoch) return@authorizeBackup
            if (access == null) {
                status(host.getString(R.string.text_verify_the_vault_credential_again_to_continue))
                return@authorizeBackup
            }
            if (!service.session.authorized(access.epoch)) return@authorizeBackup
            val pending = pendingKey
            when {
                pending != null -> resumeKeyPage(pending, access)
                selection.newKey -> freshKey(selection.uri, access)
                selection.action == BackupAction.CREATE -> passphrase(selection.action, selection.uri, access)
                else -> identify(selection, access)
            }
        }
        return true
    }

    fun status(message: String? = null) {
        discardOutcome()
        discardSelection()
        val history = LinearLayout(host).apply { orientation = LinearLayout.VERTICAL }
        host.backupPage(host.getString(R.string.backup_vault_title), message) {
            addView(history)
            addView(style.groupHeading(host.getString(R.string.text_backup_transfer)))
            addView(style.setting(host.getString(BackupAction.CREATE.title), host.getString(R.string.text_protect_a_new_file_with_a_passphrase), VaultGlyph.UPLOAD) {
                pick(BackupAction.CREATE)
            })
            addView(style.setting(host.getString(R.string.text_recovery_key), host.getString(R.string.text_generate_a_key_for_a_new_encrypted_backup), VaultGlyph.KEY, ::keyOverview))
            addView(style.setting(host.getString(BackupAction.VERIFY.title), host.getString(R.string.text_check_a_saved_backup_and_its_contents), VaultGlyph.CHECK) {
                pick(BackupAction.VERIFY)
            })
            addView(style.setting(host.getString(BackupAction.RESTORE.title), host.getString(R.string.text_recover_into_an_initialized_empty_vault), VaultGlyph.DOWNLOAD) {
                pick(BackupAction.RESTORE)
            })
            addView(style.setting(host.getString(R.string.text_transfer_to_another_device), null, VaultGlyph.ARROW, ::transfer))
            addView(style.setting(host.getString(R.string.cloud_backup), null, VaultGlyph.ARROW, ::openCloud))
            addView(style.text(host.getString(R.string.backup_privacy_title), 14f, strong = true)
                .apply { setPadding(0, style.dp(12), 0, style.dp(4)) })
            addView(style.text(host.getString(R.string.backup_privacy_body), 13f, style.secondary))
            addView(style.groupHeading(host.getString(R.string.backup_faq_title)))
            addView(faq())
        }
        if (!service.session.isUnlocked()) return
        host.authorizeBackup { access ->
            if (hasSelection) {
                host.resumeBackupContinuation()
                return@authorizeBackup
            }
            if (access == null) return@authorizeBackup
            worker.execute {
                val result = runCatching { service.storage.catalog(access) { it.backupStatus() } }
                main.post {
                    if (!history.isAttachedToWindow || !service.session.authorized(access.epoch) || host.isFinishing) return@post
                    val status = result.getOrNull()
                    history.addView(style.groupHeading(host.getString(R.string.backup_last_created_here)))
                    val label = when {
                        status == null -> R.string.text_backup_history_unavailable
                        status.first == 0L -> R.string.text_no_verified_backup_yet
                        else -> R.string.text_created_and_verified
                    }
                    val description = status?.takeIf { it.first != 0L }?.let {
                        date(it.first) + "\n" + host.getString(if (it.second) R.string.text_vault_changed_since_this_backup
                        else R.string.text_no_vault_changes_recorded)
                    }
                    history.addView(style.infoPanel(host.getString(label), description
                        ?: host.getString(R.string.text_after_creation_nuvia_rereads_and_verifies_the_new)))
                }
            }
        }
    }

    private fun faq() = LinearLayout(host).apply {
        orientation = LinearLayout.VERTICAL
        val entries = listOf(
            R.string.backup_vault_q1 to R.string.backup_faq_a1,
            R.string.backup_vault_q2 to R.string.text_copy_the_encrypted_file_to_the_new_device,
            R.string.backup_faq_q6 to R.string.backup_faq_a6,
            R.string.backup_cloud_q to R.string.backup_privacy_body,
        )
        var collapse: (() -> Unit)? = null
        entries.forEachIndexed { index, (question, explanation) ->
            if (index > 0) addView(View(host).apply { setBackgroundColor(style.outline) }, -1, style.dp(1))
            val answer = style.text(host.getString(explanation), 14f, style.secondary).apply {
                setPaddingRelative(style.dp(12), 0, style.dp(12), style.dp(12))
                visibility = View.GONE
            }
            val chevron = VaultGlyph.CHEVRON.view(host, style.secondary, 18)
            val header = LinearLayout(host).apply {
                gravity = android.view.Gravity.CENTER_VERTICAL
                minimumHeight = style.dp(48)
                isFocusable = true
                background = style.flatRipple(style.surface, 8)
                setPaddingRelative(style.dp(12), style.dp(8), style.dp(12), style.dp(8))
                addView(style.text(host.getString(question), 15f, strong = true), LinearLayout.LayoutParams(0, -2, 1f))
                addView(chevron, LinearLayout.LayoutParams(style.dp(24), style.dp(24)))
                accessibilityDelegate = object : View.AccessibilityDelegate() {
                    override fun onInitializeAccessibilityNodeInfo(host: View, info: android.view.accessibility.AccessibilityNodeInfo) {
                        super.onInitializeAccessibilityNodeInfo(host, info)
                        info.className = android.widget.Button::class.java.name
                        info.addAction(if (answer.visibility == View.VISIBLE)
                            android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction.ACTION_COLLAPSE
                        else android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction.ACTION_EXPAND)
                    }
                    override fun performAccessibilityAction(view: View, action: Int, arguments: android.os.Bundle?): Boolean =
                        when (action) {
                            android.view.accessibility.AccessibilityNodeInfo.ACTION_EXPAND,
                            android.view.accessibility.AccessibilityNodeInfo.ACTION_COLLAPSE -> view.performClick()
                            else -> super.performAccessibilityAction(view, action, arguments)
                        }
                }
                contentDescription = host.getString(question)
            }
            fun point(expanded: Boolean) {
                val rtl = header.layoutDirection == View.LAYOUT_DIRECTION_RTL
                chevron.scaleX = if (rtl) -1f else 1f
                chevron.rotation = if (expanded) (if (rtl) -90f else 90f) else 0f
            }
            header.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> point(answer.visibility == View.VISIBLE) }
            header.setOnClickListener {
                val wasExpanded = answer.visibility == View.VISIBLE
                if (!NuviaVisualTheme.reducedMotion(host) && android.animation.ValueAnimator.areAnimatorsEnabled()) {
                    android.transition.TransitionManager.beginDelayedTransition(this,
                        android.transition.ChangeBounds().apply { duration = 160 })
                }
                collapse?.invoke()
                collapse = null
                if (!wasExpanded) {
                    answer.visibility = View.VISIBLE
                    point(true)
                    collapse = { answer.visibility = View.GONE; point(false) }
                }
            }
            addView(header)
            addView(answer)
        }
    }

    private fun discardSelection() {
        selected = null
        deliveredEpoch = null
        clearFields()
        clearKey()
        clearPendingKey()
    }

    private fun transfer() = host.backupPage(host.getString(R.string.text_transfer_to_another_device),
        host.getString(R.string.text_copy_the_encrypted_file_to_the_new_device)) {
        addView(style.text(host.getString(R.string.backup_faq_a2), 13f, style.secondary))
        addView(style.text(host.getString(R.string.backup_faq_a7), 13f, style.secondary))
        addView(style.button(host.getString(R.string.backup_create_vault), true) { pick(BackupAction.CREATE) })
        addView(style.button(host.getString(R.string.backup_vault_title)) { status() })
    }

    private fun keyOverview() = host.backupPage(host.getString(R.string.text_recovery_key),
        host.getString(R.string.text_generate_a_one_time_key_for_a_new)) {
        addView(style.button(host.getString(R.string.copy_generate_for_a_new_backup), true) { pick(BackupAction.CREATE, newKey = true) })
        addView(style.button(host.getString(R.string.backup_vault_title)) { status() })
    }

    private fun freshKey(uri: Uri, access: VaultSession.StorageAccess) {
        worker.execute {
            val secret = BackupRecoveryKey.generate()
            val digest = requireNotNull(BackupRecoveryKey.fingerprint(secret))
            main.post {
                if (!service.session.authorized(access.epoch) || host.isFinishing) {
                    secret.fill('\u0000')
                    digest.fill(0)
                } else {
                    clearPendingKey()
                    pendingKey = PendingKey(uri, digest, SystemClock.elapsedRealtime() + 10 * 60_000L)
                    keyPage(uri, access, secret)
                }
            }
        }
    }

    private fun keyPage(uri: Uri, access: VaultSession.StorageAccess, secret: CharArray) {
        clearKey()
        key = secret
        val deadline = SystemClock.elapsedRealtime() + 120_000L
        fun authorized() = key === secret && service.session.authorized(access.epoch) &&
            SystemClock.elapsedRealtime() < deadline && host.hasWindowFocus() && !host.isFinishing
        host.backupPage(host.getString(R.string.text_save_your_recovery_key),
            host.getString(R.string.text_this_key_protects_this_new_backup_save_it)) {
            val value = style.text(MASKED_KEY, 16f, strong = true).apply {
                isSaveEnabled = false
                importantForAutofill = View.IMPORTANT_FOR_AUTOFILL_NO
                importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
                setPadding(0, style.dp(10), 0, style.dp(10))
            }
            keyText = value
            addView(value)
            val reveal = style.button(host.getString(R.string.copy_reveal_key)) {
                if (!authorized()) return@button
                if (value.text == MASKED_KEY) {
                    value.text = String(secret)
                    keyReveal?.text = host.getString(R.string.text_hide_key)
                } else hideKey()
            }
            keyReveal = reveal
            addView(reveal)
            addView(style.button(host.getString(R.string.copy_copy_recovery_key)) {
                if (!authorized()) return@button
                runCatching { SensitiveRecoveryClipboard.copy(host, secret) }.onFailure {
                    android.widget.Toast.makeText(host, host.getString(R.string.text_couldn_t_copy_the_key_save_it_manually), android.widget.Toast.LENGTH_SHORT).show()
                }
            })
            val saved = CheckBox(host).apply { setText(R.string.backup_key_saved); setTextColor(style.ink) }
            addView(saved)
            val create = style.button(host.getString(R.string.backup_create_vault), true) {
                if (!authorized() || !saved.isChecked) return@button
                val operatingCopy = secret.copyOf()
                clearKey()
                clearPendingKey()
                execute(BackupAction.CREATE, uri, operatingCopy, access, BackupUnlock.RECOVERY_KEY)
            }.apply { isEnabled = false }
            saved.setOnCheckedChangeListener { _, checked -> create.isEnabled = checked }
            action(create, primary = true)
            action(style.button(host.getString(R.string.action_cancel)) { clearKey(); status() })
        }
        keyExpiry = Runnable {
            if (key === secret) {
                clearKey()
                val pending = pendingKey
                if (pending != null && service.session.authorized(access.epoch) && !host.isFinishing)
                    resumeKeyPage(pending, access)
            }
        }.also { main.postDelayed(it, 120_000L) }
    }

    private fun resumeKeyPage(pending: PendingKey, access: VaultSession.StorageAccess) {
        if (SystemClock.elapsedRealtime() >= pending.expires) {
            status(host.getString(R.string.text_the_recovery_session_expired_choose_a_new_backup))
            return
        }
        host.backupPage(host.getString(R.string.text_resume_keyed_backup),
            host.getString(R.string.text_enter_the_key_you_just_saved_nuvia_cleared)) {
            val field = secretField(host.getString(R.string.text_saved_recovery_key)).also { addView(it) }
            fields = listOf(field)
            val saved = CheckBox(host).apply { setText(R.string.backup_key_saved); setTextColor(style.ink) }
            addView(saved)
            val create = style.button(host.getString(R.string.backup_create_vault), true) {
                val now = SystemClock.elapsedRealtime()
                if (pendingKey !== pending || !saved.isChecked || !host.hasWindowFocus() ||
                    !service.session.authorized(access.epoch)) return@button
                if (now >= pending.expires) {
                    clearFields()
                    status(host.getString(R.string.text_the_recovery_session_expired_choose_a_new_backup))
                    return@button
                }
                val text = CharArray(field.length()).also { field.text.getChars(0, it.size, it, 0) }
                val digest = BackupRecoveryKey.fingerprint(text)
                val matches = digest != null && java.security.MessageDigest.isEqual(digest, pending.digest)
                digest?.fill(0)
                if (!matches) {
                    text.fill('\u0000')
                    field.error = host.getString(R.string.text_enter_the_recovery_key_generated_for_this_backup)
                } else {
                    clearFields()
                    clearPendingKey()
                    execute(BackupAction.CREATE, pending.uri, text, access, BackupUnlock.RECOVERY_KEY)
                }
            }.apply { isEnabled = false }
            saved.setOnCheckedChangeListener { _, checked -> create.isEnabled = checked }
            action(create, primary = true)
            action(style.button(host.getString(R.string.action_cancel)) { clearFields(); status() })
        }
    }

    private fun clearPendingKey() {
        pendingKey?.digest?.fill(0)
        pendingKey = null
    }

    private fun secretField(label: String) = EditText(host).apply {
        hint = label
        setSingleLine()
        inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
        imeOptions = EditorInfo.IME_FLAG_NO_EXTRACT_UI or EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING
        importantForAutofill = View.IMPORTANT_FOR_AUTOFILL_NO
        isSaveEnabled = false
        filters = arrayOf(InputFilter.LengthFilter(256))
    }

    fun hideKey() {
        keyText?.text = MASKED_KEY
        keyReveal?.text = host.getString(R.string.copy_reveal_key)
    }

    private fun clearKey() {
        keyExpiry?.let(main::removeCallbacks)
        keyExpiry = null
        keyText?.text = ""
        keyText = null
        keyReveal = null
        key?.fill('\u0000')
        key = null
    }

    private fun identify(selection: Selection, access: VaultSession.StorageAccess) {
        val cancel = CancellationSignal()
        val document = BackupDocument(host, selection.uri, cancel)
        beginProgress(selection.action, document, cancel, R.string.text_reading_backup_format)
        worker.execute {
            val inspection = runCatching {
                val mode = document.input().use(CloudArchiveKind.VAULT::inspect)
                if (selection.action == BackupAction.RESTORE) {
                    service.storage.portable(access, cancel) { it.requireRestoreDestination() }
                }
                mode
            }
            document.close()
            main.post {
                if (!finishProgress(cancel, access)) return@post
                val unlock = inspection.getOrNull()
                if (cancel.isCanceled) showOutcome(selection.action, BackupOutcome.Cancelled)
                else if (unlock != null) passphrase(selection.action, selection.uri, access, unlock)
                else {
                    val failure = inspection.exceptionOrNull()
                    if (failure is WrongBackupType) {
                        discardSelection()
                        host.backupPage(host.getString(failure.actual.wrongTitle), host.getString(failure.actual.wrongBody)) {
                            action(style.button(host.getString(R.string.backup_choose_another), true) {
                                pick(selection.action)
                            }, primary = true)
                            action(style.button(host.getString(R.string.action_cancel)) { status() })
                        }
                        return@post
                    }
                    showOutcome(selection.action, if (failure is VaultFailure || failure is BackupProblem)
                        backupFailure(selection.action, failure, cancelled = false)
                    else BackupOutcome.Failed(R.string.text_this_backup_format_is_unavailable_or_unsupported))
                }
            }
        }
    }

    private fun passphrase(action: BackupAction, uri: Uri, access: VaultSession.StorageAccess,
                           unlock: BackupUnlock = BackupUnlock.PASSPHRASE) {
        val create = action == BackupAction.CREATE
        host.backupPage(host.getString(action.title), if (create)
            host.getString(R.string.text_use_at_least_14_non_space_characters_with)
            else if (unlock == BackupUnlock.RECOVERY_KEY) host.getString(R.string.text_enter_the_recovery_key_saved_for_this_backup)
            else if (action == BackupAction.RESTORE) host.getString(R.string.text_enter_the_backup_passphrase_restore_requires_an_empty)
            else host.getString(R.string.text_enter_the_passphrase_to_authenticate_every_item_in)) {
            addView(style.text(host.getString(R.string.backup_secret_distinction), 13f, style.secondary).apply {
                setPadding(0, 0, 0, style.dp(12))
            })
            val pass = secretField(if (unlock == BackupUnlock.RECOVERY_KEY) host.getString(R.string.text_recovery_key) else host.getString(R.string.text_backup_passphrase))
                .also { addView(it) }
            if (create) addView(style.text(host.getString(R.string.backup_faq_a8), 13f, style.secondary))
            val again = if (create) secretField(host.getString(R.string.text_confirm_passphrase)).also { addView(it) } else null
            fields = listOfNotNull(pass, again)
            if (action == BackupAction.RESTORE && unlock == BackupUnlock.RECOVERY_KEY) {
                addView(style.text(host.getString(R.string.text_recover_into_an_initialized_empty_vault), 14f, style.secondary))
            }
            val submit = style.button(host.getString(action.submit), emphasized = true) {
                if (!service.session.authorized(access.epoch) || signal != null) return@button
                val secret = CharArray(pass.length()).also { pass.text.getChars(0, it.size, it, 0) }
                val confirm = again?.let { value -> CharArray(value.length()).also { value.text.getChars(0, it.size, it, 0) } }
                val valid = secret.isNotEmpty() && (!create || (PortableBackup.acceptsPassphrase(secret) &&
                    confirm != null && secret.contentEquals(confirm)))
                confirm?.fill('\u0000')
                if (!valid) {
                    secret.fill('\u0000')
                    pass.error = if (create) host.getString(R.string.text_check_the_length_and_confirmation) else host.getString(R.string.text_enter_the_backup_secret)
                } else {
                    clearFields()
                    execute(action, uri, secret, access, unlock)
                }
            }.apply { isEnabled = false }
            fun update() { submit.isEnabled = pass.length() > 0 && (again == null || again.length() > 0) }
            pass.doAfterTextChanged { update() }
            again?.doAfterTextChanged { update() }
            action(submit, primary = true)
            action(style.button(host.getString(R.string.action_cancel)) { clearFields(); host.backupHome(null) })
        }
    }

    private fun execute(action: BackupAction, uri: Uri, secret: CharArray, access: VaultSession.StorageAccess, unlock: BackupUnlock) {
        if (!service.session.authorized(access.epoch) || signal != null) { secret.fill('\u0000'); return }
        discardSelection()
        val cancel = CancellationSignal()
        val document = BackupDocument(host, uri, cancel)
        beginProgress(action, document, cancel, if (action == BackupAction.VERIFY) R.string.backup_checking else R.string.copy_preparing)
        worker.execute {
            var lastUpdate = 0L
            var lastStage = 0
            val progress: (BackupProgress) -> Unit = { message ->
                val now = SystemClock.elapsedRealtime()
                val stageChange = message.resource != lastStage &&
                    (message.resource == R.string.backup_verifying || message.resource == R.string.backup_publishing)
                if (stageChange || now - lastUpdate >= 200) {
                    lastUpdate = now
                    lastStage = message.resource
                    main.post {
                        if (signal === cancel && service.session.authorized(access.epoch) && !cancel.isCanceled) {
                            progressUi?.update(message)
                        }
                    }
                }
            }
            val result = try {
                val name = if (action == BackupAction.CREATE) document.displayName() else null
                val provider = if (name != null) document.providerName() else null
                val manifest = service.storage.portable(access, cancel) { backup ->
                    when (action) {
                        BackupAction.CREATE -> backup.create(secret, document::output, document::input, unlock, progress)
                        BackupAction.VERIFY -> backup.verify(secret, document::input)
                        BackupAction.RESTORE -> backup.restore(secret, document::input, progress)
                    }
                }
                BackupOutcome.Complete(manifest.media, manifest.albums, manifest.version, manifest.duplicateMedia, name, provider)
            } catch (e: Exception) {
                backupFailure(action, e, cancel.isCanceled)
            } finally {
                secret.fill('\u0000')
                document.close()
            }
            main.post { if (finishProgress(cancel, access)) showOutcome(action, result) }
        }
    }

    private inner class ProgressUi(val label: TextView, val bar: ProgressBar, val cancel: View) {
        fun update(message: BackupProgress) {
            label.text = host.getString(message.resource, *message.arguments)
            val total = message.total
            if (total != null && total > 0) {
                bar.isIndeterminate = false
                bar.max = total
                bar.progress = message.completed ?: 0
            } else if (message.resource == R.string.backup_verifying || message.resource == R.string.backup_publishing) {
                bar.isIndeterminate = true
            }
        }
    }

    private fun beginProgress(action: BackupAction, document: BackupDocument, cancel: CancellationSignal, stage: Int) {
        doc = document
        signal = cancel
        host.backupPage(host.getString(action.title), null) {
            val label = style.text(host.getString(stage), 15f, strong = true).apply {
                accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
            }
            addView(label)
            val bar = ProgressBar(host, null, android.R.attr.progressBarStyleHorizontal).apply {
                isIndeterminate = true
                val color = android.content.res.ColorStateList.valueOf(style.accent)
                indeterminateTintList = color
                progressTintList = color
                importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            }
            addView(bar, LinearLayout.LayoutParams(-1, style.dp(12)).apply { topMargin = style.dp(10) })
            val button = style.button(host.getString(R.string.action_cancel)) { cancelOnBack() }
            action(button)
            progressUi = ProgressUi(label, bar, button)
        }
    }

    private fun finishProgress(cancel: CancellationSignal, access: VaultSession.StorageAccess): Boolean {
        if (signal !== cancel) return false
        signal = null
        doc = null
        progressUi = null
        val stillAuthorized = service.session.authorized(access.epoch) && !host.isFinishing
        if (!stillAuthorized && hasSelection) host.resumeBackupContinuation()
        return stillAuthorized
    }

    fun cancelOnBack(): Boolean {
        if (signal == null) return false
        discardSelection()
        progressUi?.let {
            it.label.setText(R.string.backup_cancelling)
            it.bar.isIndeterminate = true
            it.cancel.isEnabled = false
        }
        cancelWork()
        return true
    }

    fun discardOutcome() {
        result = null
    }

    fun resumeOutcome(): Boolean {
        val receipt = result ?: return false
        if (!service.session.isUnlocked()) {
            discardOutcome()
            return false
        }
        renderOutcome(receipt.action, receipt.outcome, animate = false)
        return true
    }

    private fun showOutcome(operation: BackupAction, outcome: BackupOutcome) {
        discardSelection()
        result = Result(operation, outcome)
        renderOutcome(operation, outcome, animate = true)
    }

    private fun renderOutcome(operation: BackupAction, outcome: BackupOutcome, animate: Boolean) {
        val success = outcome as? BackupOutcome.Complete
        val message = when (outcome) {
            is BackupOutcome.Complete -> when (operation) {
                BackupAction.CREATE -> R.string.text_created_and_verified
                BackupAction.VERIFY -> R.string.backup_nothing_restored
                BackupAction.RESTORE -> R.string.backup_items_in_vault
            }
            is BackupOutcome.Failed -> outcome.message
            BackupOutcome.Cancelled -> if (operation == BackupAction.CREATE) R.string.backup_partial_destination
                else R.string.text_operation_cancelled
            BackupOutcome.PublicationUncertain -> R.string.text_restore_may_have_committed_reopen_the_private_gallery
        }
        val title = when (outcome) {
            is BackupOutcome.Complete -> operation.completed
            BackupOutcome.Cancelled -> R.string.text_operation_cancelled
            BackupOutcome.PublicationUncertain -> R.string.backup_restore_uncertain
            is BackupOutcome.Failed -> operation.title
        }
        val openVault = outcome == BackupOutcome.PublicationUncertain ||
            (success != null && operation == BackupAction.RESTORE)
        host.backupPage(host.getString(title), if (title == message) null else host.getString(message)) {
            if (success != null) {
                addView(style.groupHeading(host.getString(R.string.backup_vault_title)))
                val art = when (operation) {
                    BackupAction.CREATE -> VaultCompletionArt.Kind.CREATE
                    BackupAction.RESTORE -> VaultCompletionArt.Kind.RESTORE
                    BackupAction.VERIFY -> null
                }
                if (art != null) {
                    addView(VaultCompletionArt(host, art, animate), LinearLayout.LayoutParams(-1, style.dp(100)))
                    if (animate) NuviaHaptics.perform(host.window.decorView, "confirm")
                }
                addView(style.text(host.getString(R.string.backup_contents, success.media, success.albums), 18f, strong = true).apply {
                    setPadding(0, style.dp(18), 0, style.dp(4))
                })
                success.name?.let { name ->
                    addView(style.text(BidiFormatter.getInstance().unicodeWrap(name), 15f, strong = true))
                }
                success.provider?.let { addView(style.text(it, 14f, style.secondary)) }
                if (operation == BackupAction.CREATE) {
                    addView(LinearLayout(host).apply {
                        background = style.flat(style.raised, 12)
                        setPaddingRelative(style.dp(12), style.dp(10), style.dp(12), style.dp(10))
                        addView(VaultGlyph.SHIELD.view(host, style.accent, 18),
                            LinearLayout.LayoutParams(style.dp(22), style.dp(22)).apply { marginEnd = style.dp(8) })
                        addView(LinearLayout(host).apply {
                            orientation = LinearLayout.VERTICAL
                            addView(style.text(host.getString(R.string.backup_safety_title), 15f, strong = true))
                            addView(style.text(host.getString(R.string.backup_safety_body), 13f, style.secondary))
                        }, LinearLayout.LayoutParams(0, -2, 1f))
                    }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = style.dp(12) })
                }
            }
            if (openVault) action(style.button(host.getString(R.string.text_open_private_vault), true) {
                discardOutcome()
                host.openVaultFromBackup()
            }, primary = true)
            action(style.button(host.getString(R.string.text_done), emphasized = !openVault) { status() }, primary = !openVault)
            if (success != null && operation == BackupAction.VERIFY) {
                val details = LinearLayout(host).apply {
                    orientation = LinearLayout.VERTICAL
                    visibility = View.GONE
                    addView(style.text(host.getString(R.string.backup_format, success.version), 14f, style.secondary))
                    addView(style.text(host.getString(R.string.backup_duplicate_entries, success.repeated), 14f, style.secondary))
                }
                val toggle = style.button(host.getString(R.string.text_details)) {}.apply { setOnClickListener {
                    val expanding = details.visibility != View.VISIBLE
                    details.visibility = if (expanding) View.VISIBLE else View.GONE
                    val label = host.getString(if (expanding) R.string.backup_hide_details else R.string.text_details)
                    text = label
                } }
                action(toggle)
                addView(details)
            }
        }
    }

    private fun LinearLayout.action(button: View, primary: Boolean = false) {
        button.minimumHeight = maxOf(style.dp(48), button.minimumHeight)
        addView(button, LinearLayout.LayoutParams(-1, -2).apply {
            topMargin = style.dp(if (primary) 18 else 10)
        })
    }
    private fun clearFields() { fields.forEach { it.text.clear() }; fields = emptyList() }
    private fun cancelWork() {
        val open = doc ?: return
        // Closing a remote provider or cancelling a Binder operation can block.
        open.cancelAsync()
    }
    fun pause() {
        deliveredEpoch = null
        clearFields()
        clearKey()
        cancelWork()
    }
    fun close() { pause(); discardOutcome(); discardSelection(); worker.shutdown() }

    private fun date(time: Long) = DateFormat.getDateTimeInstance().format(Date(time))
    companion object {
        private const val MASKED_KEY = "•••• •••••••• ••••••••"
    }
}

private class BackupDocument(private val host: Activity, private val uri: Uri, private val operation: CancellationSignal) {
    private val signal = CancellationSignal()
    private var active: ParcelFileDescriptor? = null
    private var closing = false
    private fun open(mode: String): ParcelFileDescriptor {
        signal.throwIfCanceled()
        val fd = host.contentResolver.openFileDescriptor(uri, mode, signal) ?: throw IOException()
        synchronized(this) {
            if (closing || signal.isCanceled) { fd.close(); throw IOException() }
            active = fd
        }
        return fd
    }
    fun input() = ParcelFileDescriptor.AutoCloseInputStream(open("r"))
    fun output() = emptyBackupOutput(open("rw"))
    fun displayName(): String? = runCatching {
        host.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null, signal)?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0)?.let(::readableLabel) else null
        }
    }.getOrNull()

    fun providerName(): String? = runCatching {
        val authority = uri.authority ?: return null
        val manager = host.packageManager
        val provider = manager.resolveContentProvider(authority, 0) ?: return null
        provider.loadLabel(manager).toString().takeUnless { it == provider.packageName }?.let(::readableLabel)
    }.getOrNull()

    private fun readableLabel(raw: String): String? = raw.take(255).filterNot {
        Character.isISOControl(it) || Character.getType(it) == Character.FORMAT.toInt()
    }.trim().takeIf { it.isNotEmpty() && "://" !in it && '/' !in it && '\\' !in it }
    @Synchronized fun cancelAsync() {
        if (closing) return
        closing = true
        operation.cancel()
        Thread({ signal.cancel(); close() }, "Nuvia-document-cancel").start()
    }
    fun close() {
        val descriptor = synchronized(this) { active.also { active = null } }
        runCatching { descriptor?.close() }
    }
}

/** Open with rw (never truncate). Decline pipes, nonempty files and unverifiable provider semantics. */
internal fun emptyBackupOutput(descriptor: ParcelFileDescriptor): ParcelFileDescriptor.AutoCloseOutputStream {
    try {
        val fd = descriptor.fileDescriptor
        val stat = android.system.Os.fstat(fd)
        if (!android.system.OsConstants.S_ISREG(stat.st_mode) || stat.st_size != 0L ||
            android.system.Os.pread(fd, ByteArray(1), 0, 1, 0L) != 0 ||
            android.system.Os.lseek(fd, 0L, android.system.OsConstants.SEEK_SET) != 0L) {
            throw BackupProblem(R.string.text_choose_a_new_empty_local_document_no_backup)
        }
        return ParcelFileDescriptor.AutoCloseOutputStream(descriptor)
    } catch (failure: Exception) {
        descriptor.close()
        if (failure is BackupProblem) throw failure
        throw BackupProblem(R.string.text_the_provider_could_not_confirm_a_new_empty)
    }
}
