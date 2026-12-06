package com.simplecraft.nuvia

import android.app.Activity
import android.app.RecoverableSecurityException
import android.content.ClipData
import android.content.Intent
import android.content.IntentSender
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.CancellationSignal
import android.os.Handler
import android.provider.MediaStore
import androidx.annotation.RequiresApi
import io.flutter.plugin.common.MethodChannel
import java.util.concurrent.Executor

internal enum class MediaAction(val maxItems: Int) { share(100), trash(2000), delete(2000) }

internal class DirectPhotoShare(val authorized: () -> Boolean, val launch: (Uri) -> Boolean)

internal class MediaManagement(
    private val activity: Activity,
    private val repository: MediaRepository,
    private val access: MediaAccess,
    private val workers: Executor,
    private val main: Handler,
    private val changed: () -> Unit
) {
    private class Operation(
        val request: Int,
        val action: MediaAction,
        val items: List<FavoriteIdentity>,
        val result: MethodChannel.Result,
        val directPhotoShare: DirectPhotoShare?
    ) {
        val signal = CancellationSignal()
        var consent = false
        var verifying = false
        var approved = false
        var available = emptyList<FavoriteIdentity>()
        var index = 0
        var skipped = 0
        var failed = 0
        var kinds = emptyList<MediaKind>()
        var readAccess: MediaReadAccess? = null
        val updated = mutableListOf<String>()
    }

    private val shareCopies by lazy { PublicShareCopies(activity.applicationContext) }
    private val viewerOptions = PublicViewerOptions(activity)

    private var active: Operation? = null
    private var accessOffer: AnchoredViewerMenu? = null
    fun dismissAccessOffer() = accessOffer?.dismiss() == true
    var visible = false

    fun run(request: Int, action: MediaAction, items: List<FavoriteIdentity>, result: MethodChannel.Result,
            anchor: android.view.View? = null, directPhotoShare: DirectPhotoShare? = null) {
        if (active != null) {
            result.error("busy", "A media action is already running", null)
            return
        }
        if (items.isEmpty() || items.size > action.maxItems || (action == MediaAction.trash && Build.VERSION.SDK_INT < 30) ||
            (directPhotoShare != null && (action != MediaAction.share || items.singleOrNull()?.video != false))) {
            result.error("argument", "This media action is unavailable", null)
            return
        }
        val op = Operation(request, action, items, result, directPhotoShare)
        active = op
        op.kinds = access.kinds()
        op.readAccess = access.readAccess()
        work(op, {
            val rows = repository.batchStatus(op.kinds, items, op.signal)
            items.filter { rows[it] == false && (action != MediaAction.share || canRead(it, op.signal)) }
        }) { available ->
            op.available = available
            op.skipped = items.size - op.available.size
            when {
                !canProceed(op) -> finish(op, "cancelled")
                op.available.isEmpty() -> finish(op)
                action == MediaAction.share -> share(op)
                Build.VERSION.SDK_INT >= 30 -> {
                    val offer = MediaManagementAccess.offer(activity, available,
                            authorized = { active === op && canProceed(op) },
                            continueAction = { requestModernConsent(op) },
                            cancelAction = { if (active === op) finish(op, "cancelled") },
                            anchor = anchor, onDismiss = { accessOffer = null })
                    if (offer == null) requestModernConsent(op) else accessOffer = offer
                }
                else -> legacyDelete(op)
            }
        }
    }

    fun cancel(request: Int): Boolean {
        val op = active ?: return false
        if (op.request != request || op.consent || op.verifying) return false
        op.signal.cancel()
        accessOffer?.dismiss(animated = false)
        return true
    }

    fun stop() {
        visible = false
        accessOffer?.dismiss(animated = false)
        active?.let { if (!it.consent && !it.verifying && !it.approved) it.signal.cancel() }
    }

    fun close() {
        visible = false
        accessOffer?.dismiss(animated = false)
        val op = active ?: return
        op.signal.cancel()
        finish(op, "cancelled")
    }

    fun activityResult(request: Int, resultCode: Int) {
        val op = active ?: return
        if (request != CONSENT || !op.consent) return
        op.consent = false
        if (resultCode != Activity.RESULT_OK) {
            finish(op, "cancelled")
        } else if (Build.VERSION.SDK_INT >= 30) {
            verifyModernResult(op)
        } else {
            op.approved = true
            legacyDelete(op, retry = true)
        }
    }

    private fun canProceed(op: Operation): Boolean =
        (visible || op.approved) && !op.signal.isCanceled &&
            op.directPhotoShare?.authorized?.invoke() != false &&
            op.kinds == access.kinds() && op.readAccess == access.readAccess()

    private fun canRead(item: FavoriteIdentity, signal: CancellationSignal): Boolean = try {
        signal.throwIfCanceled()
        activity.contentResolver.openFileDescriptor(Uri.parse(item.uri), "r", signal)?.use { true } == true
    } catch (_: java.io.FileNotFoundException) {
        false
    } catch (_: SecurityException) {
        false
    }

    private fun share(op: Operation) {
        if (!viewerOptions.sanitizeShare) {
            launchShare(op, op.available.map { Uri.parse(it.uri) })
            return
        }

        // Prepare the entire batch before granting any URI. Never fall back to originals.
        workers.execute {
            val prepared = runCatching {
                val files = shareCopies.prepare(op.available, op.signal)
                try {
                    val rows = repository.batchStatus(op.kinds, op.available, op.signal)
                    check(op.available.all { rows[it] == false && canRead(it, op.signal) })
                    files
                } catch (error: Throwable) {
                    files.forEach(shareCopies::discard)
                    throw error
                }
            }
            main.post {
                val files = prepared.getOrNull()
                if (active !== op || !canProceed(op)) {
                    files?.forEach(shareCopies::discard)
                    if (active === op) finish(op, "cancelled")
                } else if (files == null) {
                    finish(op, "sanitizeFailed")
                } else {
                    val launched = runCatching { launchShare(op, files.map(shareCopies::uri)) }.getOrDefault(false)
                    if (!launched) {
                        files.forEach(shareCopies::discard)
                        if (active === op) finish(op, "sanitizeFailed")
                    } else shareCopies.scheduleCleanup()
                }
            }
        }
    }

    private fun launchShare(op: Operation, uris: List<Uri>): Boolean {
        val direct = op.directPhotoShare
        if (direct != null) {
            val launched = runCatching { direct.launch(uris.single()) }.getOrDefault(false)
            finish(op, if (launched) "shared" else "directShareUnavailable")
            return launched
        }
        return try {
            activity.startActivity(Intent.createChooser(mediaShareIntent(uris, op.available.map { it.video }), null))
            finish(op, "shared")
            true
        } catch (_: Exception) {
            op.failed += uris.size
            finish(op)
            false
        }
    }

    @RequiresApi(Build.VERSION_CODES.R)
    private fun requestModernConsent(op: Operation) {
        work(op, {
            val uris = op.available.map { Uri.parse(it.uri) }
            // MediaProvider decides whether the current grants allow a prompt-free request.
            if (op.action == MediaAction.trash) {
                MediaStore.createTrashRequest(activity.contentResolver, uris, true)
            } else {
                MediaStore.createDeleteRequest(activity.contentResolver, uris)
            }
        }) { request ->
            if (canProceed(op)) showConsent(op, request.intentSender) else finish(op, "cancelled")
        }
    }

    private fun showConsent(op: Operation, sender: IntentSender) {
        op.consent = true
        try {
            activity.startIntentSenderForResult(sender, CONSENT, null, 0, 0, 0)
        } catch (_: Exception) {
            op.consent = false
            op.failed += op.available.size - op.index
            finish(op)
        }
    }

    private fun verifyModernResult(op: Operation) {
        op.verifying = true
        work(op, {
            verifyMediaStoreChanges(activity, repository, access, op.readAccess, op.available,
                if (op.action == MediaAction.trash) true else null, op.signal)
        }) { updated ->
            op.updated += updated.map { it.uri }
            op.failed += op.available.size - updated.size
            finish(op, refresh = true)
        }
    }

    private fun legacyDelete(op: Operation, retry: Boolean = false) {
        if (op.index == op.available.size || !canProceed(op)) {
            finish(op, if (op.index == op.available.size) "completed" else "cancelled")
            return
        }
        val item = op.available[op.index]
        val uri = Uri.parse(item.uri)
        work(op, {
            when {
                item != repository.favoriteIdentity(uri, op.signal) -> LegacyResult.Missing
                else -> {
                    op.signal.throwIfCanceled()
                    try {
                        if (activity.contentResolver.delete(uri, null, null) > 0) LegacyResult.Deleted else LegacyResult.Missing
                    } catch (security: RecoverableSecurityException) {
                        if (retry) LegacyResult.Failed else LegacyResult.Consent(security.userAction.actionIntent.intentSender)
                    }
                }
            }
        }, onError = {
            op.failed++
            op.index++
            op.approved = false
            if (visible) legacyDelete(op) else finish(op, "cancelled")
        }) { result ->
            when (result) {
                is LegacyResult.Consent -> if (visible) showConsent(op, result.sender) else finish(op, "cancelled")
                else -> {
                    when (result) {
                        LegacyResult.Deleted -> op.updated += item.uri
                        LegacyResult.Missing -> op.skipped++
                        else -> op.failed++
                    }
                    op.index++
                    op.approved = false
                    legacyDelete(op)
                }
            }
        }
    }

    private sealed interface LegacyResult {
        object Deleted : LegacyResult
        object Missing : LegacyResult
        object Failed : LegacyResult
        data class Consent(val sender: IntentSender) : LegacyResult
    }

    private fun <T> work(
        op: Operation, run: () -> T,
        onError: () -> Unit = {
            op.failed += op.items.size - op.skipped - op.updated.size
            finish(op, refresh = op.verifying)
        },
        done: (T) -> Unit
    ) {
        workers.execute {
            val response = runCatching(run)
            main.post {
                if (active === op) {
                    if (op.signal.isCanceled && response.isFailure) finish(op, "cancelled")
                    else response.fold(done) { onError() }
                }
            }
        }
    }

    private fun finish(op: Operation, status: String = "completed", refresh: Boolean = false) {
        active = null
        if (refresh || op.updated.isNotEmpty()) changed()
        op.result.success(mapOf("status" to status, "changed" to op.updated,
            "skipped" to op.skipped, "failed" to op.failed,
            "shared" to if (status == "shared") op.available.size else 0))
    }

    companion object {
        private const val CONSENT = 732
    }
}

internal fun verifyMediaStoreChanges(
    context: Context, repository: MediaRepository, access: MediaAccess, originalAccess: MediaReadAccess?,
    items: List<FavoriteIdentity>, targetTrashed: Boolean?, signal: CancellationSignal
): List<FavoriteIdentity> {
    val sameAccessBeforeQuery = originalAccess == access.readAccess()
    val rows = repository.batchStatus(access.kinds(), items, signal, includeTrashed = true)
    if (targetTrashed != null) return items.filter { rows[it] == targetTrashed }
    return confirmedChanges(MediaAction.delete, items, rows, sameAccessBeforeQuery && originalAccess == access.readAccess(),
        MediaStore.getExternalVolumeNames(context))
}

internal fun confirmedChanges(
    action: MediaAction, items: List<FavoriteIdentity>, status: Map<FavoriteIdentity, Boolean>,
    sameAccess: Boolean, mounted: Set<String>
): List<FavoriteIdentity> = items.filter {
    when (action) {
        MediaAction.trash -> status[it] == true
        MediaAction.delete -> sameAccess && it.volume in mounted && it !in status
        MediaAction.share -> false
    }
}

internal fun mediaShareIntent(uris: List<Uri>, video: List<Boolean>): Intent {
    require(uris.isNotEmpty() && uris.size == video.size)
    return Intent(if (uris.size == 1) Intent.ACTION_SEND else Intent.ACTION_SEND_MULTIPLE).apply {
        type = when {
            video.all { it } -> "video/*"
            video.none { it } -> "image/*"
            else -> "*/*"
        }
        if (uris.size == 1) putExtra(Intent.EXTRA_STREAM, uris.single())
        else putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(uris))
        clipData = ClipData.newRawUri("Nuvia media", uris.first()).apply {
            uris.drop(1).forEach { addItem(ClipData.Item(it)) }
        }
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
}
