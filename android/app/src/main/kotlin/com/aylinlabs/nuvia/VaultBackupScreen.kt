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

internal enum class BackupAction(val title: String) {
    CREATE("Create encrypted backup"), VERIFY("Verify encrypted backup"), RESTORE("Restore encrypted backup")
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
        catch (_: Exception) { picking = null; host.backupHome("The document picker is unavailable.") }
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
        host.backupPage("Encrypted Backup", "Checking backup history…") {}
        worker.execute {
            val result = runCatching { service.storage.catalog(access) { it.backupStatus() } }
            host.runOnUiThread {
                if (!service.session.authorized(access.epoch) || host.isFinishing) return@runOnUiThread
                val status = result.getOrNull()
                host.backupPage("Encrypted Backup", message) {
                    addView(style.groupHeading("Backup status"))
                    val label = when {
                        status == null -> "Backup history unavailable"
                        status.first == 0L -> "No verified backup yet"
                        else -> "Created and verified"
                    }
                    val description = status?.takeIf { it.first != 0L }?.let {
                        date(it.first) + "\n" + (if (it.second) "Vault changed since this backup." else "No vault changes recorded.")
                    }
                    addView(style.infoPanel(label, description ?: "After creation, Nuvia rereads and verifies the new file."))
                    addView(style.groupHeading("Backup & transfer"))
                    addView(style.setting("Create encrypted backup", "Protect a new file with a passphrase", VaultGlyph.UPLOAD) {
                        host.freshVault { pick(BackupAction.CREATE) }
                    })
                    addView(style.setting("Recovery key", "Generate a key for a new encrypted backup", VaultGlyph.KEY, ::keyOverview))
                    addView(style.setting("Verify backup", "Check a saved backup and its contents", VaultGlyph.CHECK) {
                        host.freshVault { pick(BackupAction.VERIFY) }
                    })
                    addView(style.setting("Restore encrypted backup", "Recover into an initialized, empty vault", VaultGlyph.DOWNLOAD) {
                        host.freshVault { pick(BackupAction.RESTORE) }
                    })
                    addView(style.setting("Transfer to another device", null, VaultGlyph.ARROW, ::transfer))
                    addView(style.groupHeading("Important information"))
                    addView(style.infoPanel("Keep the file and its key separate",
                        "Store the encrypted backup and its key or passphrase outside Nuvia, in separate secure places. Never share the recovery key. Nuvia cannot retrieve a lost key. A key needs its corresponding backup, and a backup contains only the media included when it was created. Without access to the live vault or a recoverable backup, private media can be permanently inaccessible."))
                }
            }
        }
    }

    private fun transfer() = host.backupPage("Transfer to another device",
        "Copy the encrypted file to the new device. Set up an empty Private Vault there and restore it with its recovery key or passphrase. The new vault has its own credential.") {
        addView(style.button(host.getString(R.string.copy_create_encrypted_backup), true) { host.freshVault { pick(BackupAction.CREATE) } })
        addView(style.button(host.getString(R.string.copy_back_to_encrypted_backup)) { status() })
    }

    private fun keyOverview() = host.backupPage("Recovery key",
        "Generate a one-time key for a new encrypted backup. Save it separately from that file. The key restores that backup on another device and cannot open your live vault.") {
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
        host.backupPage("Save your recovery key",
            "This key protects this new backup. Save it outside Nuvia before continuing. Your clipboard may be accessible to other apps.") {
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
                    keyReveal?.text = "Hide key"
                } else hideKey()
            }
            keyReveal = reveal
            addView(reveal)
            addView(style.button(host.getString(R.string.copy_copy_recovery_key)) {
                if (!authorized()) return@button
                runCatching { SensitiveRecoveryClipboard.copy(host, secret) }.onFailure {
                    android.widget.Toast.makeText(host, "Couldn’t copy the key. Save it manually.", android.widget.Toast.LENGTH_SHORT).show()
                }
            })
            val saved = CheckBox(host).apply { text = "I saved the key outside Nuvia"; setTextColor(style.ink) }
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
                    status("The recovery session expired. Choose a new backup destination.")
                } else resumeKeyPage(pending, access)
            }
        }
    }

    private fun resumeKeyPage(pending: PendingKey, access: VaultSession.StorageAccess) {
        val reauthorizeAt = SystemClock.elapsedRealtime() + 120_000L
        host.backupPage("Resume keyed backup",
            "Enter the key you just saved. Nuvia cleared the displayed key when you left this screen.") {
            val field = secretField("Saved recovery key").also { addView(it) }
            fields = listOf(field)
            val saved = CheckBox(host).apply { text = "I saved the key outside Nuvia"; setTextColor(style.ink) }
            addView(saved)
            val create = style.button(host.getString(R.string.copy_create_encrypted_backup), true) {
                val now = SystemClock.elapsedRealtime()
                if (pendingKey !== pending || !saved.isChecked || !host.hasWindowFocus() ||
                    !service.session.authorized(access.epoch)) return@button
                if (now >= pending.expires) {
                    clearFields()
                    status("The recovery session expired. Choose a new backup destination.")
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
                    field.error = "Enter the recovery key generated for this backup."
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
        keyReveal?.text = "Reveal key"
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
        host.backupPage(selection.action.title, "Reading backup format…") {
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
                if (unlock == null) status("This backup format is unavailable or unsupported.")
                else passphrase(selection.action, selection.uri, access, unlock)
            }
        }
    }

    private fun passphrase(action: BackupAction, uri: Uri, access: VaultSession.StorageAccess,
                           unlock: BackupUnlock = BackupUnlock.PASSPHRASE) {
        val create = action == BackupAction.CREATE
        val deadline = SystemClock.elapsedRealtime() + 120_000L
        host.backupPage(action.title, if (create)
            "Use at least 14 non-space characters with at least four distinct characters. Choose several unrelated words and keep the passphrase somewhere safe. Losing it can permanently prevent recovery. An interrupted write may leave a partial document."
            else if (unlock == BackupUnlock.RECOVERY_KEY) "Enter the recovery key saved for this backup."
            else if (action == BackupAction.RESTORE) "Enter the backup passphrase. Restore requires an empty destination vault."
            else "Enter the passphrase to authenticate every item in this file.") {
            val pass = secretField(if (unlock == BackupUnlock.RECOVERY_KEY) "Recovery key" else "Backup passphrase")
                .also { addView(it) }
            val again = if (create) secretField("Confirm passphrase").also { addView(it) } else null
            fields = listOfNotNull(pass, again)
            addView(style.button(action.title) {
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
                    pass.error = if (create) "Check the length and confirmation." else "Enter the backup secret."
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
        host.backupPage(action.title, null) {
            label = style.text(host.getString(R.string.copy_preparing))
            addView(label)
            addView(style.button(host.getString(R.string.action_cancel)) { cancelWork() })
        }
        worker.execute {
            var lastUpdate = 0L
            val progress: (String) -> Unit = { message ->
                val now = SystemClock.elapsedRealtime()
                if (now - lastUpdate >= 200) {
                    lastUpdate = now
                    host.runOnUiThread { if (service.session.authorized(access.epoch) && !cancel.isCanceled) label.text = message }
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
                    BackupAction.CREATE -> "Created and verified"
                    BackupAction.VERIFY -> "Verified"
                    BackupAction.RESTORE -> "Restored and verified"
                }
                "$outcome · format ${m.version} · " + date(m.date) + " · " + m.media + " media · " + m.albums + " albums." +
                    if (m.duplicateMedia > 0) " Matching content under separate media entries: " + m.duplicateMedia + "." else ""
            } catch (e: Exception) {
                when {
                    e is VaultFailure && e.fault == VaultFault.COMMIT_UNCERTAIN ->
                        "Restore may have committed. Reopen the private gallery before retrying."
                    cancel.isCanceled -> "Operation cancelled."
                    e is BackupProblem -> e.message ?: "Operation stopped."
                    e is VaultFailure && e.fault == VaultFault.NO_SPACE -> "There is insufficient storage."
                    action == BackupAction.CREATE -> "Backup could not be verified. The destination may contain an incomplete file."
                    else -> "Couldn’t verify the recovery secret, file integrity or document access. No existing media was replaced."
                } + if (action == BackupAction.CREATE && cancel.isCanceled) " The destination may contain a partial file." else ""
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
            throw BackupProblem("Choose a new empty local document. No backup bytes were written.")
        }
        return ParcelFileDescriptor.AutoCloseOutputStream(descriptor)
    } catch (failure: Exception) {
        descriptor.close()
        if (failure is BackupProblem) throw failure
        throw BackupProblem("The provider could not confirm a new empty file. Choose another local destination.")
    }
}
