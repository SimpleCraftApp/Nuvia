package com.simplecraft.nuvia

import android.net.Uri
import android.os.Build
import android.os.CancellationSignal
import android.os.SystemClock
import android.view.View
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.annotation.RequiresApi
import java.util.UUID
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicInteger

/** Activity-owned move state. Picker consent and storage access remain separate. */
internal class VaultMoveFlow(private val host: VaultActivity, private val service: VaultService,
                             private val style: VaultStyle) {
    private enum class Phase { PREPARING, READY, CONSENT, GRANTED, TRASHING, RESULT }
    private class Item(val uri: String) {
        var copy = VaultMoveCopy.UNPROCESSED
        var original = VaultMoveOriginal.RETAINED
        var ticket: VaultMoveTicket? = null
    }
    private class Operation(val items: List<Item>, val receipt: VaultTransferReceipt?) {
        var phase = Phase.PREPARING
        var request = 0
        var cancel = CancellationSignal()
        @Volatile var stopRequested = false
        var failure: VaultFault? = null
        var declined = false
        var cancelled = false
        var lastProgress = 0L
    }

    private val worker = Executors.newSingleThreadExecutor()
    private val mover = VaultMove(host, service)
    private val receipts = linkedMapOf<Pair<Uri, UUID?>, VaultMoveTicket>()
    private var operation: Operation? = null
    private var label: TextView? = null
    private var cancelButton: View? = null
    private var resultView: View? = null
    private var closed = false

    fun start(sources: List<String>, album: UUID?, expected: Map<String, Pair<Long?, Long?>>,
              receipt: VaultTransferReceipt?) {
        if (operation != null || sources.size !in 1..100) return
        val access = host.moveAccess() ?: return
        val op = Operation(sources.distinct().map(::Item), receipt)
        operation = op
        receipt?.started(true)
        displayProgress(op, R.string.text_preparing_vault_move)
        worker.execute {
            for ((index, item) in op.items.withIndex()) {
                if (op.stopRequested) break
                publishProgress(op, R.string.vault_move_encrypting, index + 1, op.items.size)
                try {
                    val stamp = expected[item.uri]
                    var lastUpdate = 0L
                    item.ticket = mover.prepare(access, Uri.parse(item.uri), album, op.cancel, stamp?.first, stamp?.second,
                        prior = { receipts[it to album] },
                        published = { ticket ->
                            item.copy = VaultMoveCopy.CONFIRMED
                            receipts[ticket.uri to album] = ticket
                            if (receipts.size > 100) receipts.remove(receipts.keys.first())
                        }) { written, total ->
                        val now = SystemClock.elapsedRealtime()
                        if (written == total || now - lastUpdate >= 250) {
                            lastUpdate = now
                            publishProgress(op, if (written == total) R.string.vault_move_verifying
                            else R.string.vault_move_encrypting, index + 1, op.items.size)
                        }
                    }
                } catch (error: Exception) {
                    val fault = (error as? VaultFailure)?.fault
                    if (fault == VaultFault.COMMIT_UNCERTAIN && item.copy != VaultMoveCopy.CONFIRMED)
                        item.copy = VaultMoveCopy.UNCERTAIN
                    else if (item.copy != VaultMoveCopy.CONFIRMED) item.copy = VaultMoveCopy.FAILED
                    if (op.failure == null) op.failure = fault ?: VaultFault.IO
                    if (op.stopRequested || fault == VaultFault.LOCKED || fault == VaultFault.NO_SPACE) break
                }
            }
            host.runOnUiThread {
                if (!current(op)) return@runOnUiThread
                if (op.stopRequested) op.cancelled = true
                op.phase = if (!op.cancelled && op.items.all { it.ticket != null }) Phase.READY else Phase.RESULT
                resume()
            }
        }
    }

    /** Called after ordinary Vault routing or when the consent window returns focus. */
    fun resume(): Boolean {
        val op = operation ?: return false
        val access = host.moveAccess() ?: return false
        when (op.phase) {
            Phase.READY -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    displayProgress(op, R.string.text_verified_original_awaiting_android_consent)
                    if (host.hasWindowFocus()) requestConsent(op)
                } else {
                    op.failure = VaultFault.ACCESS_DENIED
                    op.phase = Phase.RESULT
                    showResult(op)
                }
            }
            Phase.CONSENT -> displayProgress(op, R.string.text_verified_original_awaiting_android_consent)
            Phase.GRANTED -> if (host.hasWindowFocus()) trash(op, access)
                else displayProgress(op, R.string.text_finishing_vault_move)
            Phase.RESULT -> showResult(op)
            Phase.PREPARING, Phase.TRASHING -> if (label?.isAttachedToWindow != true) {
                displayProgress(op, if (op.stopRequested) R.string.backup_cancelling
                else if (op.phase == Phase.PREPARING) R.string.text_preparing_vault_move else R.string.text_finishing_vault_move)
            }
        }
        return true
    }

    @RequiresApi(Build.VERSION_CODES.R)
    private fun requestConsent(op: Operation) {
        val uris = op.items.map { requireNotNull(it.ticket).uri }.distinct()
        op.request = nextRequest.getAndIncrement()
        op.phase = Phase.CONSENT
        try {
            val request = android.provider.MediaStore.createWriteRequest(host.contentResolver, uris)
            host.startIntentSenderForResult(request.intentSender, op.request, null, 0, 0, 0)
        } catch (_: Exception) {
            op.failure = VaultFault.ACCESS_DENIED
            op.phase = Phase.RESULT
            resume()
        }
    }

    fun result(request: Int, granted: Boolean): Boolean {
        val op = operation ?: return false
        if (op.phase != Phase.CONSENT || op.request != request) return false
        op.declined = !granted
        if (!granted) op.receipt?.settled(true, "declined")
        op.phase = if (granted) Phase.GRANTED else Phase.RESULT
        resume()
        return true
    }

    private fun trash(op: Operation, access: VaultSession.StorageAccess) {
        op.phase = Phase.TRASHING
        op.cancel = CancellationSignal()
        op.lastProgress = 0L
        displayProgress(op, R.string.text_finishing_vault_move)
        worker.execute {
            for ((index, item) in op.items.withIndex()) {
                if (op.stopRequested) break
                val ticket = requireNotNull(item.ticket)
                val prior = op.items.take(index).firstOrNull { it.ticket?.uri == ticket.uri }
                if (prior != null) {
                    item.original = prior.original
                    if (item.original == VaultMoveOriginal.TRASHED) op.receipt?.confirmed(true, item.uri)
                    continue
                }
                publishProgress(op, R.string.vault_move_verifying, index + 1, op.items.size)
                try {
                    mover.removeFromGallery(access, ticket, op.cancel,
                        moved = { op.receipt?.confirmed(true, item.uri) }) {
                        publishProgress(op, R.string.vault_move_trashing, index + 1, op.items.size)
                    }
                    item.original = VaultMoveOriginal.TRASHED
                    receipts.entries.removeAll { it.value.uri == ticket.uri }
                } catch (error: Exception) {
                    val fault = (error as? VaultFailure)?.fault
                    if (fault == VaultFault.COMMIT_UNCERTAIN) {
                        item.original = VaultMoveOriginal.UNCERTAIN
                        op.receipt?.markUncertain(true)
                    }
                    if (op.failure == null) op.failure = fault ?: VaultFault.IO
                    if (op.stopRequested || fault == VaultFault.LOCKED) break
                }
            }
            host.runOnUiThread {
                if (!current(op)) return@runOnUiThread
                op.cancelled = op.stopRequested
                op.phase = Phase.RESULT
                resume()
            }
        }
    }

    private fun current(op: Operation) = !closed && operation === op && !host.isFinishing

    private fun publishProgress(op: Operation, text: Int, index: Int, count: Int) {
        val now = SystemClock.elapsedRealtime()
        if (now - op.lastProgress < 160) return
        op.lastProgress = now
        val phase = op.phase
        host.runOnUiThread {
            if (current(op) && op.phase == phase && !op.stopRequested && host.moveAccess() != null)
                label?.text = host.getString(text, index, count)
        }
    }

    private fun displayProgress(op: Operation, text: Int) {
        if (label?.isAttachedToWindow == true) {
            label?.setText(text)
            return
        }
        host.movePage(R.string.copy_move_to_private_vault) {
            label = style.text(host.getString(text), strong = true).apply {
                accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
            }.also(::addView)
            addView(ProgressBar(host, null, android.R.attr.progressBarStyleHorizontal).apply {
                isIndeterminate = true
                indeterminateTintList = android.content.res.ColorStateList.valueOf(style.accent)
                importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            })
            cancelButton = style.button(host.getString(R.string.action_cancel)) { cancel() }.apply {
                isEnabled = !op.stopRequested
            }.also { addView(it, LinearLayout.LayoutParams(-1, -2).apply { topMargin = style.dp(12) }) }
        }
    }

    private fun showResult(op: Operation) {
        if (resultView?.isAttachedToWindow == true) return
        val outcomes = op.items.distinctBy { it.ticket?.uri?.toString() ?: it.uri }
        val summary = VaultMoveSummary(outcomes.map { VaultMoveOutcome(it.copy, it.original) })
        op.receipt?.settled(true, when {
            summary.complete -> "complete"
            op.declined -> "declined"
            op.cancelled -> "cancelled"
            else -> "partial"
        })
        if (summary.complete) {
            operation = null
            host.completeMove(host.getString(R.string.vault_move_success, summary.moved))
            return
        }
        host.movePage(R.string.copy_move_to_private_vault) {
            resultView = this
            val message = when {
                op.cancelled -> R.string.text_operation_cancelled
                op.declined -> R.string.vault_move_declined
                op.failure == VaultFault.NO_SPACE -> R.string.text_not_enough_storage_free_space_and_retry
                summary.uncertain > 0 -> R.string.text_the_change_may_have_completed_reopen_the_private
                else -> R.string.text_operation_could_not_finish_check_access_and_available
            }
            addView(style.text(host.getString(message), strong = true))
            addView(style.text(host.getString(R.string.vault_move_summary, summary.copies, summary.moved,
                summary.retained, summary.unprocessed, summary.uncertain)).apply {
                setPadding(0, style.dp(12), 0, style.dp(12))
            })
            addView(style.button(host.getString(R.string.text_done), true) {
                operation = null
                host.completeMove(null)
            })
        }
    }

    fun cancel(): Boolean {
        val op = operation ?: return false
        when (op.phase) {
            Phase.PREPARING, Phase.TRASHING -> {
                label?.setText(R.string.backup_cancelling)
                cancelButton?.isEnabled = false
                requestStop(op)
            }
            Phase.READY, Phase.CONSENT, Phase.GRANTED -> {
                op.cancelled = true
                op.phase = Phase.RESULT
                resume()
            }
            Phase.RESULT -> {
                operation = null
                host.completeMove(null)
            }
        }
        return true
    }

    fun pause(screenLocked: Boolean = false) {
        label = null
        cancelButton = null
        resultView = null
        val op = operation ?: return
        if (op.phase == Phase.PREPARING || op.phase == Phase.TRASHING) requestStop(op)
        else if (screenLocked && op.phase != Phase.RESULT) {
            op.cancelled = true
            op.phase = Phase.RESULT
        }
    }

    private fun requestStop(op: Operation) {
        if (op.stopRequested) return
        op.stopRequested = true
        val signal = op.cancel
        Thread({ signal.cancel() }, "Nuvia-vault-move-cancel").start()
    }

    fun close() {
        closed = true
        pause(screenLocked = true)
        operation = null
        worker.shutdown()
    }

    private companion object {
        val nextRequest = AtomicInteger(40000)
    }
}
