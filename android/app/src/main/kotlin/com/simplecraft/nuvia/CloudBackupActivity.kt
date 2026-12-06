package com.simplecraft.nuvia

import android.app.Activity
import android.content.Context
import android.content.BroadcastReceiver
import android.content.IntentFilter
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.CancellationSignal
import android.os.OperationCanceledException
import android.os.ParcelFileDescriptor
import android.os.SystemClock
import android.os.StatFs
import android.provider.OpenableColumns
import android.text.BidiFormatter
import android.text.InputFilter
import android.text.InputType
import android.text.format.Formatter
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.fragment.app.FragmentActivity
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.AuthorizationResult
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.security.DigestInputStream
import java.security.MessageDigest
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit

/** Cloud receives encrypted portable files only. It cannot open a live Vault or Gallery source. */
@Suppress("DEPRECATION")
class CloudBackupActivity : FragmentActivity() {
    private enum class Provider(val nameResource: Int) {
        GOOGLE(R.string.cloud_google), MICROSOFT(R.string.cloud_microsoft)
    }

    private enum class Picker { UPLOAD, SAVE, GOOGLE }
    private data class Account(val provider: Provider, val token: String)
    private class Job {
        val signal = CancellationSignal()
        @Volatile var cancelled = false
        @Volatile var descriptor: ParcelFileDescriptor? = null
        var updateAt = 0L
        fun stop() {
            if (cancelled) return
            cancelled = true
            Thread({
                signal.cancel()
                runCatching { descriptor?.close() }
            }, "Nuvia-cloud-cancel").start()
        }
    }

    private val gate by lazy { AppLockGate(this, ::route, ::appLockRevoked) }
    private val style by lazy { VaultStyle(this) }
    private lateinit var kind: CloudArchiveKind
    private var account: Account? = null
    private var attempt: MicrosoftCloudAttempt? = null
    private var picker: Picker? = null
    private val handoff = CloudHandoff()
    private var googleRequest: Int? = null
    private var vaultContinuation: (() -> Unit)? = null
    private var picked: (() -> Unit)? = null
    private var job: Job? = null
    private var action: () -> Unit = ::finish
    private var input: EditText? = null
    @Volatile private var resumed = false
    private var listeningForLock = false
    private val screenLock = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action == Intent.ACTION_SCREEN_OFF) {
                revoke()
                finish()
            }
        }
    }

    override fun attachBaseContext(base: Context) = super.attachBaseContext(GalleryPreferences.localized(base))

    override fun onCreate(saved: Bundle?) {
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        super.onCreate(saved)
        kind = CloudArchiveKind.entries.firstOrNull { it.name == intent.getStringExtra(ARG_KIND) }
            ?: return finish()
        window.decorView.importantForAutofill = View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS
        style.applySystemBars(window)
        if (NuviaVisualTheme.reducedMotion(this)) window.setWindowAnimations(0)
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() { if (!gate.consumeBack()) action() }
        })
        androidx.core.content.ContextCompat.registerReceiver(this, screenLock,
            IntentFilter(Intent.ACTION_SCREEN_OFF), androidx.core.content.ContextCompat.RECEIVER_NOT_EXPORTED)
        listeningForLock = true
        gate.create()
    }

    override fun onStart() { super.onStart(); if (::kind.isInitialized) gate.start() }
    override fun onResume() {
        super.onResume()
        if (!::kind.isInitialized) return
        resumed = true
        gate.resume()
        if (gate.allowed) route()
    }
    override fun onPause() {
        resumed = false
        job?.stop()
        clearInput()
        if (picker == null && attempt == null && vaultContinuation == null) account = null
        if (::kind.isInitialized) gate.pause()
        super.onPause()
    }

    override fun onStop() { if (::kind.isInitialized) gate.stop(); super.onStop() }

    override fun onDestroy() {
        if (listeningForLock) unregisterReceiver(screenLock)
        revoke()
        if (::kind.isInitialized) gate.destroy()
        super.onDestroy()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (resumed && gate.allowed) route()
    }

    private fun route() {
        if (!resumed || !gate.allowed || isFinishing || job != null) return
        if (handoff.expired(SystemClock.elapsedRealtime())) {
            revoke()
            home(R.string.cloud_sign_in_cancelled)
            return
        }
        picked?.let { next ->
            picked = null
            handoff.clear()
            next()
            return
        }
        val pending = attempt
        if (pending != null) {
            val result = MicrosoftCloudCallback.take()
            if (result == null) return
            attempt = null
            handoff.clear()
            result.fold({ code ->
                work(R.string.cloud_connecting, task = { current, _ ->
                    pending.exchange(code, CloudHttp(current.signal))
                }) { token -> connected(Provider.MICROSOFT, token) }
            }, { home(R.string.cloud_sign_in_cancelled) })
        } else if (picker == null && vaultContinuation == null) home()
    }

    private fun appLockRevoked() {
        clearInput()
        if (job != null || !handoff.active(SystemClock.elapsedRealtime())) revoke()
    }

    private fun revoke() {
        handoff.clear()
        job?.stop()
        account = null
        attempt = null
        MicrosoftCloudCallback.clear()
        picker = null
        googleRequest = null
        picked = null
        selectedRemote = null
        vaultContinuation = null
        clearInput()
    }

    private fun home(message: Int? = null): Unit = page(
        if (kind == CloudArchiveKind.VAULT) R.string.backup_vault_cloud else R.string.backup_gallery_cloud, ::finish) {
        if (message != null) note(message)
        addView(style.groupHeading(getString(
            kind.backupTitle)))
        note(R.string.cloud_archive_only)
        val current = account
        if (current == null) {
            for (provider in Provider.entries) {
                val unavailable = when (provider) {
                    Provider.GOOGLE -> if (!BuildConfig.GOOGLE_DRIVE_CONFIGURED) R.string.backup_google_unavailable
                        else if (com.google.android.gms.common.GoogleApiAvailability.getInstance()
                            .isGooglePlayServicesAvailable(this@CloudBackupActivity) != com.google.android.gms.common.ConnectionResult.SUCCESS)
                            R.string.backup_play_unavailable else null
                    Provider.MICROSOFT -> if (BuildConfig.ONEDRIVE_CLIENT_ID.isBlank()) R.string.cloud_onedrive_setup else null
                }
                addView(style.setting(getString(provider.nameResource), unavailable?.let(::getString), VaultGlyph.LOCK) {
                    if (unavailable != null) { home(unavailable); return@setting }
                    when (provider) {
                        Provider.GOOGLE -> connectGoogle()
                        Provider.MICROSOFT -> connectMicrosoft()
                    }
                })
            }
        } else {
            addView(style.groupHeading(getString(current.provider.nameResource)))
            button(R.string.cloud_upload, true, ::chooseUpload)
            button(R.string.cloud_restore, false, ::list)
            button(R.string.cloud_disconnect, false) { account = null; home() }
        }
    }

    private fun connectGoogle() {
        if (picker != null) return
        val requestCode = nextGoogle.getAndIncrement()
        if (requestCode > 0xffff) return home(R.string.cloud_sign_in_failed)
        googleRequest = requestCode
        val client = Identity.getAuthorizationClient(this)
        picker = Picker.GOOGLE
        handoff.begin(SystemClock.elapsedRealtime())
        page(R.string.cloud_connecting, ::cancelSignIn) { button(R.string.action_cancel, false, ::cancelSignIn) }
        val request = AuthorizationRequest.builder().setRequestedScopes(listOf(Scope(GOOGLE_SCOPE))).build()
        client.authorize(request).addOnSuccessListener(this) { result ->
            if (picker != Picker.GOOGLE || googleRequest != requestCode) return@addOnSuccessListener
            try {
                if (result.hasResolution()) {
                    startIntentSenderForResult(requireNotNull(result.pendingIntent).intentSender,
                        requestCode, null, 0, 0, 0)
                } else {
                    picker = null
                    googleRequest = null
                    acceptGoogle(result)
                }
            } catch (_: Exception) { cancelSignIn(R.string.cloud_sign_in_failed) }
        }.addOnFailureListener(this) {
            if (picker == Picker.GOOGLE && googleRequest == requestCode) cancelSignIn(R.string.cloud_sign_in_failed)
        }
    }

    private fun acceptGoogle(result: AuthorizationResult) {
        if (handoff.expired(SystemClock.elapsedRealtime())) return cancelSignIn()
        val token = result.accessToken
        if (token == null || GOOGLE_SCOPE !in result.grantedScopes) {
            cancelSignIn(R.string.cloud_sign_in_failed)
        } else connected(Provider.GOOGLE, token)
    }

    private fun connectMicrosoft() {
        val client = BuildConfig.ONEDRIVE_CLIENT_ID
        if (client.isBlank()) return home(R.string.cloud_onedrive_setup)
        try {
            val request = MicrosoftCloudAttempt.start(client, microsoftCloudRedirect(), SystemClock.elapsedRealtime())
            attempt = request
            handoff.begin(SystemClock.elapsedRealtime())
            MicrosoftCloudCallback.register(request)
            page(R.string.cloud_connecting, ::cancelSignIn) { button(R.string.action_cancel, false, ::cancelSignIn) }
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(request.url.toString())).addCategory(Intent.CATEGORY_BROWSABLE))
        } catch (_: Exception) { cancelSignIn(R.string.cloud_sign_in_failed) }
    }

    private fun cancelSignIn() = cancelSignIn(R.string.cloud_sign_in_cancelled)

    private fun cancelSignIn(message: Int) {
        picker = null
        googleRequest = null
        attempt = null
        MicrosoftCloudCallback.clear()
        if (gate.allowed && resumed) home(message) else picked = { home(message) }
    }

    private fun connected(provider: Provider, token: String) {
        if (isFinishing) return
        if (runCatching { validateCloudToken(token) }.isFailure) return cancelSignIn(R.string.cloud_sign_in_failed)
        if (!resumed || !gate.allowed) { picked = { connected(provider, token) }; return }
        handoff.clear()
        account = Account(provider, token)
        home()
    }

    private fun chooseUpload() = openPicker(Picker.UPLOAD, null)
    private var selectedRemote: CloudObject? = null

    private fun openPicker(type: Picker, filename: String?) {
        if (picker != null || job != null) return
        val create = type == Picker.SAVE
        val intent = Intent(if (create) Intent.ACTION_CREATE_DOCUMENT else Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            putExtra(Intent.EXTRA_LOCAL_ONLY, true)
            this.type = if (create) "application/octet-stream" else "*/*"
            if (filename != null) putExtra(Intent.EXTRA_TITLE, filename)
        }
        picker = type
        handoff.begin(SystemClock.elapsedRealtime())
        try { startActivityForResult(intent, FILE_REQUEST) }
        catch (_: RuntimeException) { picker = null; home(R.string.text_the_document_picker_is_unavailable) }
    }

    override fun onActivityResult(code: Int, result: Int, data: Intent?) {
        super.onActivityResult(code, result, data)
        if (code == VAULT_REQUEST) {
            val next = vaultContinuation
            vaultContinuation = null
            picked = if (result == Activity.RESULT_OK && next != null) next else ::homePage
            if (resumed && gate.allowed) route()
            return
        }
        if (code == googleRequest && picker == Picker.GOOGLE) {
            picker = null
            googleRequest = null
            if (result == Activity.RESULT_OK && data != null) {
                try { acceptGoogle(Identity.getAuthorizationClient(this).getAuthorizationResultFromIntent(data)) }
                catch (_: Exception) { cancelSignIn(R.string.cloud_sign_in_failed) }
            } else cancelSignIn()
        }
        if (code != FILE_REQUEST || picker == null) return
        val type = picker
        picker = null
        val uri = data?.data?.takeIf { it.scheme == "content" }
        val remote = selectedRemote
        selectedRemote = null
        picked = when {
            result != Activity.RESULT_OK || uri == null -> ({ home() })
            type == Picker.UPLOAD -> ({ authorizeTransfer { inspect(uri) } })
            type == Picker.SAVE && remote != null -> ({ authorizeTransfer { download(remote, uri) } })
            else -> ({ home(R.string.cloud_transfer_failed) })
        }
        if (resumed && gate.allowed) route()
    }

    private fun authorizeTransfer(next: () -> Unit) {
        if (kind == CloudArchiveKind.GALLERY) {
            next()
            return
        }
        if (account == null || vaultContinuation != null) return homePage()
        vaultContinuation = next
        handoff.begin(SystemClock.elapsedRealtime())
        try {
            startActivityForResult(Intent(this, VaultActivity::class.java)
                .putExtra(VaultActivity.EXTRAS_CLOUD_AUTH, true), VAULT_REQUEST)
        } catch (_: RuntimeException) {
            vaultContinuation = null
            home(R.string.cloud_transfer_failed)
        }
    }

    private fun inspect(uri: Uri) = work(R.string.backup_checking, task = { current, _ ->
        document(uri, current).use(kind::inspect)
    }) { mode ->
        page(R.string.cloud_upload, ::homePage) {
            val label = if (mode == BackupUnlock.PASSPHRASE) R.string.text_backup_passphrase else R.string.text_recovery_key
            val field = EditText(this@CloudBackupActivity).apply {
                hint = getString(label)
                setTextColor(style.ink)
                setHintTextColor(style.secondary)
                typeface = style.text("").typeface
                textSize = 16f * style.factor
                inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
                importantForAutofill = View.IMPORTANT_FOR_AUTOFILL_NO
                isSaveEnabled = false
                minimumHeight = style.touch
                filters = arrayOf(InputFilter.LengthFilter(256))
            }
            input = field
            addView(field)
            button(R.string.cloud_upload, true) {
                val secret = CharArray(field.text.length) { field.text[it] }
                if (secret.isEmpty()) field.error = getString(label) else upload(uri, secret)
            }
            button(R.string.action_cancel, false, ::homePage)
        }
    }

    private fun upload(uri: Uri, secret: CharArray) {
        val current = account
        if (current == null) { secret.fill('\u0000'); return homePage() }
        work(R.string.backup_checking, secret, task = { job, progress ->
            val http = CloudHttp(job.signal)
            scratch { staged ->
                val available = StatFs(staged.parentFile!!.path).availableBytes
                val sourceLength = documentSize(uri, job)
                if (sourceLength != null && sourceLength > available) throw BackupNoSpace()
                val fingerprint = MessageDigest.getInstance("SHA-256")
                try {
                    document(uri, job).use { source ->
                        kind.authenticate(DigestInputStream(source, fingerprint), secret) { check(job) }
                    }
                } catch (failure: Exception) {
                    check(job)
                    if (failure is WrongBackupType) throw failure
                    throw CloudArchiveRejected()
                } finally { secret.fill('\u0000') }
                val hash = document(uri, job).use { source ->
                    staged.outputStream().use { target ->
                        copy(source, target, minOf(available, CloudBackupTransfer.MAX_ARCHIVE), job)
                    }
                }
                if (!MessageDigest.isEqual(fingerprint.digest(), hash)) throw IOException("Archive changed after verification")
                val transfer = CloudBackupTransfer(drive(current, http), { check(job) })
                var verifying = false
                transfer.upload(kind, staged, hash, { done, total ->
                    progress(if (verifying) R.string.backup_verifying else R.string.cloud_uploading, done, total)
                }, {
                    verifying = true
                    progress(R.string.backup_verifying, 0, 0)
                })
            }
        }) { receipt ->
            page(R.string.cloud_uploaded, ::homePage) {
                note(current.provider.nameResource)
                addView(style.text(formatName(receipt.name), 14f, style.secondary))
                button(R.string.text_done, true, ::homePage)
            }
        }
    }

    private fun list() {
        val current = account ?: return homePage()
        work(R.string.cloud_loading, task = { job, _ -> drive(current, CloudHttp(job.signal)).list(kind) }) { files ->
            page(R.string.cloud_restore, ::homePage) {
                if (files.isEmpty()) note(R.string.cloud_empty)
                for (file in files) {
                    val size = Formatter.formatFileSize(this@CloudBackupActivity, file.size)
                    addView(style.setting(formatName(file.name), size, VaultGlyph.DOWNLOAD) {
                        selectedRemote = file
                        openPicker(Picker.SAVE, if (kind == CloudArchiveKind.GALLERY) "Nuvia.npb" else "Nuvia.nvb")
                    })
                }
                button(R.string.action_cancel, false, ::homePage)
            }
        }
    }

    private fun download(item: CloudObject, uri: Uri) {
        val current = account ?: return homePage()
        work(R.string.cloud_downloading, save = true, task = { job, progress ->
            if (!kind.acceptsName(item.name)) throw IOException("Unexpected backup type")
            scratch { staged ->
                if (item.size > StatFs(staged.parentFile!!.path).availableBytes) throw BackupNoSpace()
                val drive = drive(current, CloudHttp(job.signal))
                val refreshed = drive.file(item.id)
                if (refreshed != item) throw IOException("Cloud archive changed after selection")
                val digest = CloudBackupTransfer(drive, { check(job) }).download(item, staged) { done, total ->
                    progress(R.string.cloud_downloading, done, total)
                }
                staged.inputStream().use(kind::inspect)
                progress(R.string.backup_verifying, 0, 0)
                val destination = SafPublicBackupDocument(this, uri, job.signal)
                staged.inputStream().use { source ->
                    destination.write(item.size).use { output ->
                        copy(source, output, item.size, job)
                    }.also { if (!MessageDigest.isEqual(digest, it)) throw IOException("Staged archive changed") }
                }
                val actual = destination.read().use { copy(it, null, item.size, job) }
                if (!MessageDigest.isEqual(digest, actual)) throw IOException("Saved archive checksum mismatch")
            }
        }) {
            setResult(Activity.RESULT_OK, Intent().setData(uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION))
            finish()
        }
    }

    private fun drive(account: Account, http: CloudHttp): CloudDrive = when (account.provider) {
        Provider.GOOGLE -> GoogleBackupDrive(account.token, http)
        Provider.MICROSOFT -> MicrosoftBackupDrive(account.token, http)
    }

    private fun check(current: Job) {
        if (current.cancelled || !resumed || !gate.allowed) throw OperationCanceledException()
        current.signal.throwIfCanceled()
    }

    private fun document(uri: Uri, current: Job): InputStream {
        check(current)
        val fd = contentResolver.openFileDescriptor(uri, "r", current.signal) ?: throw IOException("Document unavailable")
        current.descriptor = fd
        try { check(current) } catch (failure: Exception) { fd.close(); throw failure }
        return ParcelFileDescriptor.AutoCloseInputStream(fd)
    }

    private fun documentSize(uri: Uri, current: Job): Long? =
        contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null, current.signal)?.use {
            if (it.moveToFirst() && !it.isNull(0)) it.getLong(0).takeIf { n -> n >= 0 } else null
        }

    private fun <T> scratch(use: (File) -> T): T {
        val folder = File(cacheDir, "encrypted-cloud-backup")
        if (!folder.isDirectory && !folder.mkdirs()) throw IOException("Encrypted cache unavailable")
        // The worker is serial. At this point any older scratch files are abandoned.
        folder.listFiles()?.filter { it.name.startsWith("nuvia-cloud-") }?.forEach(File::delete)
        val staged = File.createTempFile("nuvia-cloud-", ".archive", folder)
        try { return use(staged) } finally { staged.delete() }
    }

    private fun copy(input: InputStream, output: OutputStream?, limit: Long, job: Job): ByteArray {
        val scratch = ByteArray(CloudBackupTransfer.IO_CHUNK)
        val digest = MessageDigest.getInstance("SHA-256")
        try {
            var copied = 0L
            while (true) {
                check(job)
                val count = input.read(scratch)
                if (count < 0) break
                copied += count
                if (copied > limit) throw BackupNoSpace()
                digest.update(scratch, 0, count)
                output?.write(scratch, 0, count)
            }
            if (output == null && copied != limit) throw IOException("Saved archive length changed")
            return digest.digest()
        } finally { scratch.fill(0) }
    }

    private fun <T> work(
        init: Int, secret: CharArray? = null, save: Boolean = false,
        task: (Job, (Int, Long, Long) -> Unit) -> T, complete: (T) -> Unit,
    ) {
        if (!resumed || !gate.allowed || job != null) { secret?.fill('\u0000'); return }
        handoff.clear()
        val current = Job()
        job = current
        lateinit var label: TextView
        lateinit var detail: TextView
        lateinit var bar: ProgressBar
        val stop = {
            current.stop()
            label.text = getString(R.string.backup_cancelling)
        }
        page(init, stop) {
            label = style.text("", 15f, strong = true).apply {
                accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
            }
            detail = style.text("", 13f, style.secondary)
            bar = ProgressBar(this@CloudBackupActivity, null, android.R.attr.progressBarStyleHorizontal).apply {
                isIndeterminate = true
                max = 1000
            }
            addView(label)
            addView(bar)
            addView(detail)
            button(R.string.action_cancel, false, stop)
        }
        worker.execute {
            val report: (Int, Long, Long) -> Unit = { stage, done, total ->
                val now = SystemClock.elapsedRealtime()
                if (done == total || now - current.updateAt >= 180) {
                    current.updateAt = now
                    runOnUiThread {
                        if (job === current && !current.cancelled && resumed && gate.allowed) {
                            val message = getString(stage)
                            if (label.text != message) label.text = message
                            bar.isIndeterminate = total == 0L
                            if (total > 0) bar.progress = (1000 * done.toDouble() / total).toInt().coerceIn(0, 1000)
                            detail.text = if (total > 0) getString(R.string.cloud_bytes,
                                Formatter.formatShortFileSize(this, done), Formatter.formatShortFileSize(this, total)) else ""
                        }
                    }
                }
            }
            val result = try {
                check(current)
                Result.success(task(current, report))
            } catch (error: Exception) { Result.failure(error) }
            finally { secret?.fill('\u0000') }
            runOnUiThread {
                if (job !== current) return@runOnUiThread
                job = null
                if (!resumed || !gate.allowed || isFinishing || isDestroyed) return@runOnUiThread
                // Cancel can win after the worker returns and before this result is delivered.
                cloudTransferResult(result, current.cancelled).fold(complete, { failure ->
                    if (failure is CloudHttpFailure && (failure.status == 401 || failure.status == 403)) account = null
                    if (failure is WrongBackupType) {
                        page(failure.actual.wrongTitle, ::homePage) {
                            note(failure.actual.wrongBody)
                            button(R.string.backup_choose_another, true) {
                                if (save) list() else chooseUpload()
                            }
                            button(R.string.action_cancel, false, ::homePage)
                        }
                        return@fold
                    }
                    val message = when {
                        failure is BackupNoSpace -> R.string.text_there_is_insufficient_storage
                        save -> R.string.cloud_download_failed
                        failure is CloudTransferCancelled -> R.string.text_operation_cancelled
                        failure is CloudArchiveRejected -> R.string.cloud_archive_rejected
                        init == R.string.cloud_connecting -> R.string.cloud_sign_in_failed
                        else -> R.string.cloud_transfer_failed
                    }
                    home(message)
                })
            }
        }
    }

    private fun clearInput() { input?.text?.clear(); input = null }
    private fun homePage(): Unit = home()

    private fun page(title: Int, back: () -> Unit, content: LinearLayout.() -> Unit) {
        clearInput()
        action = back
        val root = ReadableScrollView(this, style.dp(680)).apply {
            isFillViewport = true
            setBackgroundColor(style.surface)
            applySecurityInsets()
        }
        val column = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            val inset = style.dp(NuviaVisualTheme.GUTTER)
            setPadding(inset, style.dp(12), inset, style.dp(20))
            addView(VaultGlyph.BACK.view(this@CloudBackupActivity, style.ink, 22).apply {
                contentDescription = getString(R.string.public_backup_back)
                isFocusable = true
                setOnClickListener { action() }
            }, LinearLayout.LayoutParams(style.touch, style.touch))
            addView(style.text(getString(title), 26f, strong = true).apply { isAccessibilityHeading = true })
            content()
        }
        root.addView(column, FrameLayout.LayoutParams(-1, -2, Gravity.TOP or Gravity.CENTER_HORIZONTAL))
        setAdaptiveContentView(root)
        gate.contentChanged()
        root.requestApplyInsets()
    }

    private fun LinearLayout.note(label: Int) = addView(style.text(getString(label), 14f, style.secondary).apply {
        setPadding(0, style.dp(7), 0, style.dp(12))
    })

    private fun LinearLayout.button(label: Int, primary: Boolean, run: () -> Unit) {
        addView(style.button(getString(label), primary, run),
            LinearLayout.LayoutParams(-1, -2).apply { topMargin = style.dp(8) })
    }

    private fun formatName(raw: String) = BidiFormatter.getInstance().unicodeWrap(raw.take(255).filterNot {
        it.isISOControl() || Character.getType(it) == Character.FORMAT.toInt()
    })

    companion object {
        internal const val ARG_KIND = "backupKind"
        private const val FILE_REQUEST = 645
        private val nextGoogle = java.util.concurrent.atomic.AtomicInteger(980)
        private const val VAULT_REQUEST = 647
        private const val GOOGLE_SCOPE = "https://www.googleapis.com/auth/drive.file"
        private val worker = ThreadPoolExecutor(1, 1, 15, TimeUnit.SECONDS, LinkedBlockingQueue()).apply {
            allowCoreThreadTimeOut(true)
        }
    }
}
