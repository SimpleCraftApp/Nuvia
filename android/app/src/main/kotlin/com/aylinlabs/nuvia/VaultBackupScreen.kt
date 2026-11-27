package com.aylinlabs.nuvia

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.os.SystemClock
import android.text.InputFilter
import android.text.InputType
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.EditText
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
    private var picking: BackupAction? = null
    private var selected: Pair<BackupAction, Uri>? = null
    private var fields = emptyList<EditText>()

    fun pick(action: BackupAction) {
        picking = action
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
        if (code == Activity.RESULT_OK && action != null && uri?.scheme == "content") selected = action to uri
    }

    fun resumeSelected(): Boolean {
        val selection = selected ?: return false
        selected = null
        host.freshVault { host.authorizeBackup { access -> passphrase(selection.first, selection.second, access) } }
        return true
    }

    fun status() {
        val access = service.session.storageAccess()
        host.backupPage("Encrypted Backup & Recovery", "Checking backup history…") {}
        worker.execute {
            val result = runCatching { service.storage.catalog(access) { it.backupStatus() } }
            host.runOnUiThread {
                if (!service.session.authorized(access.epoch) || host.isFinishing) return@runOnUiThread
                val status = result.getOrNull()
                host.backupPage("Encrypted Backup & Recovery", when {
                    status == null -> "Backup history is unavailable."
                    status.first == 0L -> "No verified backup has been created on this device."
                    else -> "Last created and verified: " + date(status.first) + ". " +
                        (if (status.second) "The vault has changed since then." else "No subsequent catalog changes recorded.") +
                        " Verify the file again to check it is still readable."
                }) {
                    for (a in BackupAction.values()) addView(style.button(a.title) { host.freshVault { pick(a) } })
                    addView(style.text("For a transfer, copy the encrypted file to your other device, set up an empty Private Vault there and restore with the backup passphrase. Keep a separate copy. A provider may leave a partial file after interruption.", color = style.secondary))
                    addView(style.text("A backup recovers its contents. It cannot unlock App Lock or a live vault with a lost PIN, pattern or device key. Losing the backup passphrase can make that backup permanently unreadable. Uninstalling can destroy local keys.", color = style.secondary))
                    addView(style.button("Back to privacy settings") { host.backupHome(null) })
                }
            }
        }
    }

    private fun passphrase(action: BackupAction, uri: Uri, access: VaultSession.StorageAccess) {
        val create = action == BackupAction.CREATE
        val deadline = SystemClock.elapsedRealtime() + 120_000L
        host.backupPage(action.title, if (create)
            "Use at least 14 non-space characters with at least four distinct characters. Choose several unrelated words and keep the passphrase somewhere safe. Losing it can permanently prevent recovery. An interrupted write may leave a partial document."
            else if (action == BackupAction.RESTORE) "Use the backup passphrase. Restore requires an empty destination vault."
            else "Enter the passphrase to authenticate every item in this file.") {
            fun field(label: String) = EditText(host).apply {
                hint = label
                setSingleLine()
                inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
                imeOptions = EditorInfo.IME_FLAG_NO_EXTRACT_UI or EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING
                importantForAutofill = View.IMPORTANT_FOR_AUTOFILL_NO
                isSaveEnabled = false
                filters = arrayOf(InputFilter.LengthFilter(256))
            }.also { addView(it) }
            val pass = field("Recovery passphrase")
            val again = if (create) field("Confirm passphrase") else null
            fields = listOfNotNull(pass, again)
            addView(style.button(action.title) {
                if (SystemClock.elapsedRealtime() >= deadline) {
                    clearFields()
                    host.freshVault { host.authorizeBackup { renewed -> passphrase(action, uri, renewed) } }
                    return@button
                }
                val secret = CharArray(pass.length()).also { pass.text.getChars(0, it.size, it, 0) }
                val confirm = again?.let { value -> CharArray(value.length()).also { value.text.getChars(0, it.size, it, 0) } }
                val valid = secret.isNotEmpty() && (!create || (PortableBackup.acceptsPassphrase(secret) &&
                    confirm != null && secret.contentEquals(confirm)))
                confirm?.fill('\u0000')
                if (!valid) {
                    secret.fill('\u0000')
                    pass.error = "Check the length and confirmation."
                } else {
                    clearFields()
                    execute(action, uri, secret, access)
                }
            })
            addView(style.button("Cancel") { clearFields(); host.backupHome(null) })
        }
    }

    private fun execute(action: BackupAction, uri: Uri, secret: CharArray, access: VaultSession.StorageAccess) {
        if (!service.session.authorized(access.epoch)) { secret.fill('\u0000'); return }
        val cancel = CancellationSignal()
        val document = BackupDocument(host, uri, cancel)
        doc = document
        signal = cancel
        lateinit var label: android.widget.TextView
        host.backupPage(action.title, null) {
            label = style.text("Preparing…")
            addView(label)
            addView(style.button("Cancel") { cancelWork() })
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
                        BackupAction.CREATE -> backup.create(secret, document::output, document::input, progress)
                        BackupAction.VERIFY -> backup.verify(secret, document::input)
                        BackupAction.RESTORE -> backup.restore(secret, document::input, progress)
                    }
                }
                val outcome = when (action) {
                    BackupAction.CREATE -> "Created and verified"
                    BackupAction.VERIFY -> "Verified"
                    BackupAction.RESTORE -> "Restored and verified"
                }
                "$outcome · format 1 · " + date(m.date) + " · " + m.media + " media · " + m.albums + " albums." +
                    if (m.duplicateMedia > 0) " Matching content under separate media entries: " + m.duplicateMedia + "." else ""
            } catch (e: Exception) {
                when {
                    e is VaultFailure && e.fault == VaultFault.COMMIT_UNCERTAIN ->
                        "Restore may have committed. Reopen the private gallery before retrying."
                    cancel.isCanceled -> "Operation cancelled."
                    e is BackupProblem -> e.message ?: "Operation stopped."
                    e is VaultFailure && e.fault == VaultFault.NO_SPACE -> "There is insufficient storage."
                    action == BackupAction.CREATE -> "Backup could not be verified. The destination may contain an incomplete file."
                    else -> "Couldn’t verify the passphrase, file integrity or document access. No existing media was replaced."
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
    fun pause() { clearFields(); cancelWork() }
    fun close() { pause(); worker.shutdown() }

    private fun date(time: Long) = DateFormat.getDateTimeInstance().format(Date(time))
    companion object { const val REQUEST = 7453 }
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
