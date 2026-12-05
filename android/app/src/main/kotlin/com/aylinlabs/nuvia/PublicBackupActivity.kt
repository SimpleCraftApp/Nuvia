package com.aylinlabs.nuvia

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.os.CancellationSignal
import android.os.OperationCanceledException
import android.os.SystemClock
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import androidx.activity.OnBackPressedCallback
import androidx.fragment.app.FragmentActivity
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit

/** Opens the existing authenticated Vault workflow separately from public backup. */
@Suppress("DEPRECATION")
class PublicBackupActivity : FragmentActivity() {
    private val screen by lazy { PublicBackupScreen(this) }
    private val gate by lazy { AppLockGate(this, ::resumeRoute, ::revoke) }
    private val history by lazy { getSharedPreferences("public_backup_history", MODE_PRIVATE) }
    private val picker = BackupPicker<Request>()
    private var pending: Pair<Request, Uri>? = null
    private var job: Job? = null
    private var inventory: PublicBackupMedia.Inventory? = null
    private var selection = PublicBackupMedia.Selection(true, null, false, false)
    private var result: (() -> Unit)? = null
    private var heldSecret: CharArray? = null
    private var awaitingPermission: PublicBackupMedia.Plan? = null
    private var initial = true
    @Volatile private var resumed = false

    private data class Request(val action: BackupAction, val plan: PublicBackupMedia.Plan? = null)
    private class Job {
        val signal = CancellationSignal()
        @Volatile var cancelled = false
        var lastProgress = 0L
        var stage: PublicBackupOperation.Stage? = null
        fun cancel() {
            if (cancelled) return
            cancelled = true
            Thread({ signal.cancel() }, "Nuvia-backup-cancel").start()
        }
    }

    override fun attachBaseContext(base: Context) = super.attachBaseContext(GalleryPreferences.localized(base))

    override fun onCreate(state: Bundle?) {
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        super.onCreate(state)
        window.decorView.importantForAutofill = View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS
        window.decorView.importantForContentCapture = View.IMPORTANT_FOR_CONTENT_CAPTURE_NO_EXCLUDE_DESCENDANTS
        screen.style.applySystemBars(window)
        if (NuviaVisualTheme.reducedMotion(this)) window.setWindowAnimations(0)
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() { if (!gate.consumeBack()) screen.back() }
        })
        gate.create()
    }

    override fun onStart() { super.onStart(); gate.start() }

    override fun onResume() {
        super.onResume()
        resumed = true
        gate.resume()
        if (gate.allowed) resumeRoute()
    }

    override fun onPause() {
        resumed = false
        job?.cancel()
        screen.clearSecrets()
        if (heldSecret != null) initial = true
        clearHeld()
        gate.pause()
        super.onPause()
    }

    override fun onStop() { gate.stop(); super.onStop() }

    override fun onDestroy() {
        revoke()
        gate.destroy()
        super.onDestroy()
    }

    private fun clearHeld() { heldSecret?.fill('\u0000'); heldSecret = null }

    private fun revoke() {
        job?.cancel()
        screen.clearSecrets()
        clearHeld()
        inventory = null
        result = null
        pending = null
        awaitingPermission = null
        initial = true
    }

    internal fun protectContent() = gate.contentChanged()

    private fun resumeRoute() {
        if (!resumed || !gate.allowed || job != null || isFinishing || awaitingPermission != null) return
        val picked = pending
        if (picked != null) {
            pending = null
            initial = false
            val (request, uri) = picked
            if (request.action == BackupAction.CREATE) chooseSecret(requireNotNull(request.plan), uri)
            else inspect(request.action, uri)
        } else if (initial) {
            initial = false
            if (history.getBoolean("restoring", false)) {
                execute(BackupAction.RESTORE, task = { _, media, _ -> media.cleanup() },
                    failure = { home(R.string.backup_restore_uncertain) },
                    success = {
                        val published = history.getInt("published", 0)
                        val uncertain = history.getBoolean("publishing", false)
                        acknowledgeRestore()
                        if (published > 0 || uncertain) setResult(RESULT_OK)
                        screen.restored(PublicBackupOperation.Receipt(published = published, uncertain = uncertain),
                            R.string.public_backup_interrupted, ::homePage)
                    })
            } else home()
        } else {
            val receipt = result ?: return
            result = null
            receipt()
        }
    }

    private fun home(message: Int? = null) {
        clearHeld()
        inventory = null
        screen.home(message, history.getLong("date", 0), history.getString("name", null), ::loadInventory,
            { pick(Request(BackupAction.VERIFY)) }, { pick(Request(BackupAction.RESTORE)) }, ::openCloud)
    }

    private fun openCloud() {
        val code = picker.begin(Request(BackupAction.RESTORE)) ?: return
        try {
            startActivityForResult(Intent(this, CloudBackupActivity::class.java)
                .putExtra(CloudBackupActivity.ARG_KIND, CloudArchiveKind.GALLERY.name), code)
        } catch (_: RuntimeException) {
            picker.take(code)
            home(R.string.cloud_transfer_failed)
        }
    }

    private fun loadInventory() {
        selection = PublicBackupMedia.Selection(true, null, false, false)
        execute(BackupAction.CREATE, task = { _, media, check -> media.inventory(check) },
            success = { inventory = it; scope() })
    }

    private fun scope() {
        val loaded = inventory ?: return loadInventory()
        screen.scope(loaded, selection, { home() }, { selection = it }) {
            execute(BackupAction.CREATE, task = { _, media, _ -> media.plan(loaded, selection) },
                success = ::reviewCreate)
        }
    }

    private fun reviewCreate(plan: PublicBackupMedia.Plan) {
        val needsPermission = plan.manifest.items.isNotEmpty() && !originalAccess()
        screen.reviewCreate(plan.manifest, needsPermission, ::scope) {
            if (needsPermission) {
                awaitingPermission = plan
                requestPermissions(arrayOf(Manifest.permission.ACCESS_MEDIA_LOCATION), ORIGINAL)
            } else pick(Request(BackupAction.CREATE, plan))
        }
    }

    override fun onRequestPermissionsResult(code: Int, permissions: Array<out String>, results: IntArray) {
        super.onRequestPermissionsResult(code, permissions, results)
        if (code != ORIGINAL) return
        val plan = awaitingPermission ?: return
        awaitingPermission = null
        if (gate.allowed && inventory != null) reviewCreate(plan)
    }

    private fun originalAccess() =
        checkSelfPermission(Manifest.permission.ACCESS_MEDIA_LOCATION) == PackageManager.PERMISSION_GRANTED

    private fun pick(request: Request) {
        val code = picker.begin(request) ?: return
        val create = request.action == BackupAction.CREATE
        val intent = Intent(if (create) Intent.ACTION_CREATE_DOCUMENT else Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            putExtra(Intent.EXTRA_LOCAL_ONLY, true)
            type = if (create) "application/octet-stream" else "*/*"
            if (create) putExtra(Intent.EXTRA_TITLE, "Nuvia.npb")
        }
        try { startActivityForResult(intent, code) } catch (_: RuntimeException) {
            picker.take(code)
            home(R.string.text_the_document_picker_is_unavailable)
        }
    }

    override fun onActivityResult(code: Int, outcome: Int, data: Intent?) {
        super.onActivityResult(code, outcome, data)
        val request = picker.take(code) ?: return
        val uri = data?.data?.takeIf { it.scheme == "content" && !it.authority.isNullOrBlank() }
        if (outcome == RESULT_OK && uri != null) pending = request to uri
        if (resumed && gate.allowed) resumeRoute()
    }

    private fun chooseSecret(plan: PublicBackupMedia.Plan, uri: Uri) {
        screen.chooseSecret({ home(R.string.public_backup_empty_document) }) { pass, mode ->
            execute(BackupAction.CREATE, secret = pass,
                task = { signal, _, check ->
                    val doc = SafPublicBackupDocument(this, uri, signal)
                    val manifest = operation(signal, check).create(doc, plan, pass, mode)
                    val names = labels(doc)
                    history.edit().putLong("date", System.currentTimeMillis()).putString("name", names.first).commit()
                    manifest to names
                }, failure = { error ->
                    home(if (error is OperationCanceledException)
                        R.string.text_backup_could_not_be_verified_the_destination_may else errorLabel(BackupAction.CREATE, error))
                }, success = { (manifest, names) -> screen.created(manifest, names, ::homePage) })
        }
    }

    private fun inspect(action: BackupAction, uri: Uri) {
        execute(action, task = { signal, _, _ ->
            SafPublicBackupDocument(this, uri, signal).read().use(CloudArchiveKind.GALLERY::inspect)
        }, failure = {
            if (it is WrongBackupType) screen.wrongType(it.actual, ::homePage) { pick(Request(action)) }
            else home(if (it is IllegalArgumentException) R.string.public_backup_format_hint else errorLabel(action, it))
        }, success = { mode ->
            screen.askSecret(action, mode, ::homePage) { secret ->
                execute(action, secret = secret, retain = action == BackupAction.RESTORE,
                    task = { signal, _, check ->
                        val doc = SafPublicBackupDocument(this, uri, signal)
                        operation(signal, check).verify(doc, secret) to labels(doc)
                    }, success = { (verified, names) ->
                        if (action == BackupAction.RESTORE) {
                            heldSecret = secret
                            screen.restoreReview(verified.manifest, names, ::homePage) { scope ->
                                val pass = heldSecret ?: return@restoreReview homePage()
                                heldSecret = null
                                restore(uri, verified, scope, pass)
                            }
                        } else screen.checked(verified.manifest, ::homePage)
                    })
            }
        })
    }

    private fun restore(uri: Uri, verified: PublicBackupOperation.Verified, scope: Int, pass: CharArray) {
        val counts = PublicBackupOperation.Receipt()
        execute(BackupAction.RESTORE, secret = pass, task = { signal, _, check ->
            check(history.edit().putBoolean("restoring", true).putInt("published", 0)
                .putBoolean("publishing", false).commit())
            operation(signal, check).restore(SafPublicBackupDocument(this, uri, signal), pass, verified, scope, counts) {
                check(history.edit().putInt("published", it.published).putBoolean("publishing", it.uncertain).commit())
            }
        }, failure = {
            if (!PublicBackupMedia.hasPending(this)) acknowledgeRestore()
            val title = if (counts.hasChanges) R.string.public_backup_partial else errorLabel(BackupAction.RESTORE, it)
            if (counts.hasChanges) setResult(RESULT_OK)
            screen.restored(counts, title, ::homePage)
        }, success = {
            acknowledgeRestore()
            if (counts.hasChanges) setResult(RESULT_OK)
            val partial = counts.unmatched > 0 || counts.ambiguous > 0 || counts.emptyAlbums > 0
            screen.restored(counts, if (partial) R.string.public_backup_partial else R.string.text_restored_and_verified, ::homePage)
        })
    }

    private fun acknowledgeRestore() {
        history.edit().remove("restoring").remove("published").remove("publishing").apply()
    }

    private fun homePage() = home()

    private fun operation(signal: CancellationSignal, check: () -> Unit): PublicBackupOperation {
        val current = checkNotNull(job)
        return PublicBackupOperation(this, PublicBackupMedia(this, signal), check) { stage, bytes, total, items, count ->
            val time = SystemClock.elapsedRealtime()
            if (current.stage != stage || time - current.lastProgress >= 180) {
                current.stage = stage
                current.lastProgress = time
                runOnUiThread {
                    if (job === current && !current.cancelled && resumed && gate.allowed)
                        screen.updateProgress(stage, bytes, total, items, count)
                }
            }
        }
    }

    private fun <T> execute(
        action: BackupAction, secret: CharArray? = null, retain: Boolean = false,
        task: (CancellationSignal, PublicBackupMedia, () -> Unit) -> T,
        failure: (Exception) -> Unit = { home(errorLabel(action, it)) },
        success: (T) -> Unit,
    ) {
        if (job != null || !resumed || !gate.allowed) {
            secret?.fill('\u0000')
            return
        }
        val current = Job()
        job = current
        screen.progress(action) { current.cancel() }
        worker.execute {
            val check = {
                if (current.cancelled || !resumed || !gate.allowed) throw OperationCanceledException()
                current.signal.throwIfCanceled()
            }
            val value = try {
                check()
                Result.success(task(current.signal, PublicBackupMedia(this, current.signal), check))
            } catch (error: Exception) { Result.failure(error) }
            if (!retain || value.isFailure) secret?.fill('\u0000')
            runOnUiThread {
                if (job !== current || isDestroyed) {
                    secret?.fill('\u0000')
                    return@runOnUiThread
                }
                job = null
                val deliver = {
                    value.fold(success) { error ->
                        failure(if (current.cancelled && error !is BackupProblem) OperationCanceledException()
                            else error as? Exception ?: IllegalStateException())
                    }
                }
                if (resumed && gate.allowed && !isFinishing && !initial) deliver()
                else {
                    secret?.fill('\u0000')
                    if (retain || !gate.allowed || initial) {
                        initial = true
                        if (resumed && gate.allowed) resumeRoute()
                    } else result = deliver
                }
            }
        }
    }

    private fun labels(doc: SafPublicBackupDocument): Pair<String?, String?> =
        runCatching { doc.filename?.take(255) }.getOrNull() to runCatching { doc.location?.take(255) }.getOrNull()

    private fun errorLabel(action: BackupAction, problem: Exception): Int = when (problem) {
        is OperationCanceledException -> R.string.text_operation_cancelled
        is BackupSourceChanged -> R.string.public_backup_changed
        is BackupLimit -> R.string.public_backup_limit
        is BackupProblem -> problem.messageResource
        is BackupNoSpace -> R.string.text_there_is_insufficient_storage
        is SecurityException -> R.string.public_backup_access_error
        else -> if (action == BackupAction.CREATE) R.string.text_backup_could_not_be_verified_the_destination_may
            else R.string.text_couldn_t_verify_the_recovery_secret_file_integrity
    }

    private companion object {
        const val ORIGINAL = 762
        val worker = ThreadPoolExecutor(1, 1, 15, TimeUnit.SECONDS, LinkedBlockingQueue()).apply {
            allowCoreThreadTimeOut(true)
        }
    }
}
