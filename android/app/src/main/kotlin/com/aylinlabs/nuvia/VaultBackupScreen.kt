package com.aylinlabs.nuvia

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.text.InputFilter
import android.text.InputType
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.CheckBox
import android.widget.EditText
import android.widget.TextView
import android.widget.LinearLayout
import java.io.IOException
import java.text.DateFormat
import java.util.Date
import java.util.concurrent.Executors

internal enum class BackupAction(val title: Int) {
    CREATE(R.string.copy_create_encrypted_backup), VERIFY(R.string.text_verify_encrypted_backup), RESTORE(R.string.text_restore_encrypted_backup)
}

internal class VaultBackupScreen(private val host: VaultActivity, private val service: VaultService,
                                 private val style: VaultStyle) {
    private val worker = Executors.newSingleThreadExecutor()
    private var signal: CancellationSignal? = null
    private var doc: BackupDocument? = null
    private data class Selection(val action: BackupAction, val uri: Uri, val newKey: Boolean)
    private var picking: Pair<BackupAction, Boolean>? = null
    private var selected: Selection? = null
    private val main = Handler(Looper.getMainLooper())
    private data class PendingKey(val uri: Uri, val digest: ByteArray, val expires: Long)
    private var pendingKey: PendingKey? = null
    private var key: CharArray? = null
    private var keyText: TextView? = null
    private var keyReveal: android.widget.Button? = null
    private var keyExpiry: Runnable? = null
    private var fields = emptyList<EditText>()

    fun pick(action: BackupAction, newKey: Boolean = false) {
        picking = action to newKey
        val create = action == BackupAction.CREATE
        val intent = Intent(if (create) Intent.ACTION_CREATE_DOCUMENT else Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            putExtra(Intent.EXTRA_LOCAL_ONLY, true)
            type = if (create) "application/octet-stream" else "*/*"
            if (create) putExtra(Intent.EXTRA_TITLE, "Nuvia.nvb")
        }
        try { host.startActivityForResult(intent, REQUEST) }
        catch (_: Exception) { picking = null; host.backupHome(host.getString(R.string.text_the_document_picker_is_unavailable)) }
    }

    fun result(code: Int, data: Intent?) {
        val action = picking
        picking = null
        val uri = data?.data
        if (code == Activity.RESULT_OK && action != null && uri?.scheme == "content") selected = Selection(action.first, uri, action.second)
    }

    fun resumeSelected(): Boolean {
        val selection = selected
        if (selection == null) {
            val pending = pendingKey ?: return false
            if (SystemClock.elapsedRealtime() >= pending.expires) {
                clearPendingKey()
                return false
            }
            authorizeResume(pending)
            return true
        }
        selected = null
        host.freshVault {
            host.authorizeBackup { access ->
                when {
                    selection.newKey -> freshKey(selection.uri, access)
                    selection.action == BackupAction.CREATE -> passphrase(selection.action, selection.uri, access)
                    else -> identify(selection, access)
                }
            }
        }
        return true
    }

    fun status(message: String? = null) {
        clearKey()
        clearPendingKey()
        val access = service.session.storageAccess()
        host.backupPage(host.getString(R.string.text_encrypted_backup), host.getString(R.string.text_checking_backup_history)) {}
        worker.execute {
            val result = runCatching { service.storage.catalog(access) { it.backupStatus() } }
            host.runOnUiThread {
                if (!service.session.authorized(access.epoch) || host.isFinishing) return@runOnUiThread
                val status = result.getOrNull()
                host.backupPage(host.getString(R.string.text_encrypted_backup), message) {
                    addView(style.groupHeading(host.getString(R.string.text_backup_status)))
                    val label = when {
                        status == null -> host.getString(R.string.text_backup_history_unavailable)
                        status.first == 0L -> host.getString(R.string.text_no_verified_backup_yet)
                        else -> host.getString(R.string.text_created_and_verified)
                    }
                    val description = status?.takeIf { it.first != 0L }?.let {
                        date(it.first) + "\n" + (if (it.second) host.getString(R.string.text_vault_changed_since_this_backup) else host.getString(R.string.text_no_vault_changes_recorded))
                    }
                    addView(style.infoPanel(label, description ?: host.getString(R.string.text_after_creation_nuvia_rereads_and_verifies_the_new)))
                    addView(style.groupHeading(host.getString(R.string.text_backup_transfer)))
                    addView(style.setting(host.getString(R.string.copy_create_encrypted_backup), host.getString(R.string.text_protect_a_new_file_with_a_passphrase), VaultGlyph.UPLOAD) {
                        host.freshVault { pick(BackupAction.CREATE) }
                    })
                    addView(style.setting(host.getString(R.string.text_recovery_key), host.getString(R.string.text_generate_a_key_for_a_new_encrypted_backup), VaultGlyph.KEY, ::keyOverview))
                    addView(style.setting(host.getString(R.string.text_verify_backup), host.getString(R.string.text_check_a_saved_backup_and_its_contents), VaultGlyph.CHECK) {
                        host.freshVault { pick(BackupAction.VERIFY) }
                    })
                    addView(style.setting(host.getString(R.string.text_restore_encrypted_backup), host.getString(R.string.text_recover_into_an_initialized_empty_vault), VaultGlyph.DOWNLOAD) {
                        host.freshVault { pick(BackupAction.RESTORE) }
                    })
                    addView(style.setting(host.getString(R.string.text_transfer_to_another_device), null, VaultGlyph.ARROW, ::transfer))
                    addView(style.groupHeading(host.getString(R.string.copy_important_information)))
                    addView(style.infoPanel(host.getString(R.string.text_keep_the_file_and_its_key_separate),
                        host.getString(R.string.text_store_the_encrypted_backup_and_its_key_or)))
                }
            }
        }
    }

    private fun transfer() = host.backupPage(host.getString(R.string.text_transfer_to_another_device),
        host.getString(R.string.text_copy_the_encrypted_file_to_the_new_device)) {
        addView(style.button(host.getString(R.string.copy_create_encrypted_backup), true) { host.freshVault { pick(BackupAction.CREATE) } })
        addView(style.button(host.getString(R.string.copy_back_to_encrypted_backup)) { status() })
    }

    private fun keyOverview() = host.backupPage(host.getString(R.string.text_recovery_key),
        host.getString(R.string.text_generate_a_one_time_key_for_a_new)) {
        addView(style.button(host.getString(R.string.copy_generate_for_a_new_backup), true) { host.freshVault { pick(BackupAction.CREATE, newKey = true) } })
        addView(style.button(host.getString(R.string.copy_back_to_encrypted_backup)) { status() })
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
            val create = style.button(host.getString(R.string.copy_create_encrypted_backup), true) {
                if (!authorized() || !saved.isChecked) return@button
                val operatingCopy = secret.copyOf()
                clearKey()
                clearPendingKey()
                execute(BackupAction.CREATE, uri, operatingCopy, access, BackupUnlock.RECOVERY_KEY)
            }.apply { isEnabled = false }
            saved.setOnCheckedChangeListener { _, checked -> create.isEnabled = checked }
            addView(create)
            addView(style.button(host.getString(R.string.action_cancel)) { clearKey(); status() })
        }
        keyExpiry = Runnable {
            if (key === secret) {
                clearKey()
                val pending = pendingKey
                if (pending != null && service.session.authorized(access.epoch) && !host.isFinishing)
                    authorizeResume(pending)
            }
        }.also { main.postDelayed(it, 120_000L) }
    }

    private fun authorizeResume(pending: PendingKey) {
        host.freshVault {
            host.authorizeBackup { access ->
                if (pendingKey !== pending || SystemClock.elapsedRealtime() >= pending.expires) {
                    status(host.getString(R.string.text_the_recovery_session_expired_choose_a_new_backup))
                } else resumeKeyPage(pending, access)
            }
        }
    }

    private fun resumeKeyPage(pending: PendingKey, access: VaultSession.StorageAccess) {
        val reauthorizeAt = SystemClock.elapsedRealtime() + 120_000L
        host.backupPage(host.getString(R.string.text_resume_keyed_backup),
            host.getString(R.string.text_enter_the_key_you_just_saved_nuvia_cleared)) {
            val field = secretField(host.getString(R.string.text_saved_recovery_key)).also { addView(it) }
            fields = listOf(field)
            val saved = CheckBox(host).apply { setText(R.string.backup_key_saved); setTextColor(style.ink) }
            addView(saved)
            val create = style.button(host.getString(R.string.copy_create_encrypted_backup), true) {
                val now = SystemClock.elapsedRealtime()
                if (pendingKey !== pending || !saved.isChecked || !host.hasWindowFocus() ||
                    !service.session.authorized(access.epoch)) return@button
                if (now >= pending.expires) {
                    clearFields()
                    status(host.getString(R.string.text_the_recovery_session_expired_choose_a_new_backup))
                    return@button
                }
                if (now >= reauthorizeAt) {
                    clearFields()
                    authorizeResume(pending)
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
            addView(create)
            addView(style.button(host.getString(R.string.action_cancel)) { clearFields(); status() })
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
        doc = document
        signal = cancel
        host.backupPage(host.getString(selection.action.title), host.getString(R.string.text_reading_backup_format)) {
            addView(style.button(host.getString(R.string.action_cancel)) { cancelWork(); status() })
        }
        worker.execute {
            val unlock = try { document.input().use(PortableBackup::inspect) }
                catch (_: Exception) { null } finally { document.close() }
            main.post {
                if (signal !== cancel) return@post
                signal = null
                doc = null
                if (!service.session.authorized(access.epoch) || cancel.isCanceled || host.isFinishing) return@post
                if (unlock == null) status(host.getString(R.string.text_this_backup_format_is_unavailable_or_unsupported))
                else passphrase(selection.action, selection.uri, access, unlock)
            }
        }
    }

    private fun passphrase(action: BackupAction, uri: Uri, access: VaultSession.StorageAccess,
                           unlock: BackupUnlock = BackupUnlock.PASSPHRASE) {
        val create = action == BackupAction.CREATE
        val deadline = SystemClock.elapsedRealtime() + 120_000L
        host.backupPage(host.getString(action.title), if (create)
            host.getString(R.string.text_use_at_least_14_non_space_characters_with)
            else if (unlock == BackupUnlock.RECOVERY_KEY) host.getString(R.string.text_enter_the_recovery_key_saved_for_this_backup)
            else if (action == BackupAction.RESTORE) host.getString(R.string.text_enter_the_backup_passphrase_restore_requires_an_empty)
            else host.getString(R.string.text_enter_the_passphrase_to_authenticate_every_item_in)) {
            val pass = secretField(if (unlock == BackupUnlock.RECOVERY_KEY) host.getString(R.string.text_recovery_key) else host.getString(R.string.text_backup_passphrase))
                .also { addView(it) }
            val again = if (create) secretField(host.getString(R.string.text_confirm_passphrase)).also { addView(it) } else null
            fields = listOfNotNull(pass, again)
            addView(style.button(host.getString(action.title)) {
                if (SystemClock.elapsedRealtime() >= deadline) {
                    clearFields()
                    host.freshVault { host.authorizeBackup { renewed -> passphrase(action, uri, renewed, unlock) } }
                    return@button
                }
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
            })
            addView(style.button(host.getString(R.string.action_cancel)) { clearFields(); host.backupHome(null) })
        }
    }

    private fun execute(action: BackupAction, uri: Uri, secret: CharArray, access: VaultSession.StorageAccess, unlock: BackupUnlock) {
        if (!service.session.authorized(access.epoch)) { secret.fill('\u0000'); return }
        val cancel = CancellationSignal()
        val document = BackupDocument(host, uri, cancel)
        doc = document
        signal = cancel
        lateinit var label: android.widget.TextView
        host.backupPage(host.getString(action.title), null) {
            label = style.text(host.getString(R.string.copy_preparing))
            addView(label)
            addView(style.button(host.getString(R.string.action_cancel)) { cancelWork() })
        }
        worker.execute {
            var lastUpdate = 0L
            val progress: (BackupProgress) -> Unit = { message ->
                val now = SystemClock.elapsedRealtime()
                if (now - lastUpdate >= 200) {
                    lastUpdate = now
                    host.runOnUiThread {
                        if (service.session.authorized(access.epoch) && !cancel.isCanceled) {
                            label.text = host.getString(message.resource, *message.arguments)
                        }
                    }
                }
            }
            val result = try {
                val m = service.storage.portable(access, cancel) { backup ->
                    when (action) {
                        BackupAction.CREATE -> backup.create(secret, document::output, document::input, unlock, progress)
                        BackupAction.VERIFY -> backup.verify(secret, document::input)
                        BackupAction.RESTORE -> backup.restore(secret, document::input, progress)
                    }
                }
                val outcome = when (action) {
                    BackupAction.CREATE -> host.getString(R.string.text_created_and_verified)
                    BackupAction.VERIFY -> host.getString(R.string.text_verified)
                    BackupAction.RESTORE -> host.getString(R.string.text_restored_and_verified)
                }
                host.getString(R.string.backup_result, outcome, m.version, date(m.date), m.media, m.albums) +
                    if (m.duplicateMedia > 0) " " + host.getString(R.string.backup_duplicate_entries, m.duplicateMedia) else ""
            } catch (e: Exception) {
                when {
                    e is VaultFailure && e.fault == VaultFault.COMMIT_UNCERTAIN ->
                        host.getString(R.string.text_restore_may_have_committed_reopen_the_private_gallery)
                    cancel.isCanceled -> host.getString(R.string.text_operation_cancelled)
                    e is BackupProblem -> host.getString(e.messageResource)
                    e is VaultFailure && e.fault == VaultFault.NO_SPACE -> host.getString(R.string.text_there_is_insufficient_storage)
                    action == BackupAction.CREATE -> host.getString(R.string.text_backup_could_not_be_verified_the_destination_may)
                    else -> host.getString(R.string.text_couldn_t_verify_the_recovery_secret_file_integrity)
                } + if (action == BackupAction.CREATE && cancel.isCanceled) " " + host.getString(R.string.backup_partial_destination) else ""
            } finally { secret.fill('\u0000'); document.close() }
            host.runOnUiThread {
                if (signal !== cancel) return@runOnUiThread
                signal = null
                doc = null
                if (service.session.authorized(access.epoch) && !host.isFinishing) host.backupHome(result)
            }
        }
    }

    private fun clearFields() { fields.forEach { it.text.clear() }; fields = emptyList() }
    private fun cancelWork() {
        val open = doc ?: return
        // Closing a remote provider or cancelling a Binder operation can block.
        open.cancelAsync()
    }
    fun pause() { clearFields(); clearKey(); cancelWork() }
    fun close() { pause(); clearPendingKey(); worker.shutdown() }

    private fun date(time: Long) = DateFormat.getDateTimeInstance().format(Date(time))
    companion object {
        const val REQUEST = 7453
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
