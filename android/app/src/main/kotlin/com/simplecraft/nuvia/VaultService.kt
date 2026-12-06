package com.simplecraft.nuvia

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import io.flutter.plugin.common.BinaryMessenger
import io.flutter.plugin.common.MethodChannel
import java.io.File
import java.security.SecureRandom
import java.util.concurrent.ArrayBlockingQueue
import java.util.concurrent.RejectedExecutionException
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit

internal class VaultService private constructor(context: Context, private val domain: SecurityDomain) {
    val session = VaultSession(domain)
    val storage by lazy {
        check(domain == SecurityDomain.PRIVATE_VAULT)
        VaultStorage(File(context.noBackupFilesDir, VaultRoot.DIRECTORY), session, VaultRoot.ALIAS)
    }
    private val main = Handler(Looper.getMainLooper())
    private val executor = ThreadPoolExecutor(1, 1, 20, TimeUnit.SECONDS, ArrayBlockingQueue(8)).apply {
        allowCoreThreadTimeOut(true)
    }
    private val boot by lazy {
        runCatching { Settings.Global.getInt(context.contentResolver, Settings.Global.BOOT_COUNT, -1) }
            .getOrDefault(-1).takeIf { it >= 0 } ?: (SecureRandom().nextInt(Int.MAX_VALUE) - Int.MAX_VALUE)
    }
    // Construct the credential engine on its existing worker. The main thread
    // still enforces the gate while credential status is pending.
    private val engine by lazy {
        VaultEngine(AndroidVaultRecords(context, domain), { VaultClock(boot, SystemClock.elapsedRealtime()) },
            session, biometrics = BiometricKeys(domain), recoveryBiometrics = BiometricKeys(domain, recovery = true))
    }

    fun dispatch(secret: CharArray? = null, operation: VaultEngine.() -> VaultReply,
                 unlock: VaultUnlockTrace? = null, deliver: (VaultReply) -> Unit) {
        val timing = VaultTiming.start()
        try {
            executor.execute {
                timing?.finish(VaultStage.AUTH_QUEUE, domain)
                unlock?.mark(UnlockStep.VERIFY_STARTED)
                val reply = try {
                    engine.operation()
                } finally {
                    secret?.fill('\u0000')
                    unlock?.mark(UnlockStep.VERIFY_FINISHED)
                }
                val dispatchTiming = VaultTiming.start()
                main.post {
                    dispatchTiming?.finish(VaultStage.AUTH_MAIN_DISPATCH, domain)
                    timing?.finish(VaultStage.AUTH_RESULT, domain)
                    deliver(reply)
                }
            }
        } catch (_: RejectedExecutionException) {
            secret?.fill('\u0000')
            session.lock()
            main.post { deliver(VaultReply(VaultOutcome.UNAVAILABLE, VaultProfile())) }
        }
    }

    companion object {
        private val services = mutableMapOf<SecurityDomain, VaultService>()
        @Synchronized fun get(context: Context, domain: SecurityDomain = SecurityDomain.PRIVATE_VAULT) =
            services.getOrPut(domain) { VaultService(context.applicationContext, domain) }
    }
}

/** The Flutter bridge exposes only the entry presentation and explicit native navigation. */
@Suppress("DEPRECATION")
internal class PrivacyBridge(private val activity: Activity, messenger: BinaryMessenger) {
    private val channel = MethodChannel(messenger, "com.simplecraft.nuvia/privacy")
    private var opening: MethodChannel.Result? = null
    private data class Transfer(val request: Long, val activityRequest: Int, val operation: String,
                                val sources: List<FavoriteIdentity>)
    private var transfer: Transfer? = null
    private var resolvingTransfer = false
    private val reconciliation = lazy { java.util.concurrent.Executors.newSingleThreadExecutor() }
    private var reconciliationSignal: android.os.CancellationSignal? = null
    private var closed = false

    init {
        channel.setMethodCallHandler { call, result ->
            if (call.method != "entryMode" && !AppLock.get(activity).allowed) {
                result.success(null)
                return@setMethodCallHandler
            }
            when (call.method) {
                "appLockSettings" -> {
                    if (activity.hasWindowFocus() && !activity.isFinishing) {
                        activity.startActivity(Intent(activity,AppLockSettingsActivity::class.java))
                    }
                    result.success(null)
                }
                "vault", "vaultMove" -> {
                    val args = call.arguments as? Map<*, *>
                    val request = (args?.get("request") as? Number)?.toLong()
                    val rows = (args?.get("sources") as? List<*>)?.filterIsInstance<Map<*, *>>().orEmpty()
                    val activityRequest = transferRequests.getAndIncrement()
                    if (opening != null || request == null || rows.size !in 1..100 ||
                        activityRequest > 0xffff || !activity.hasWindowFocus()) result.success(null)
                    else {
                        val uris = rows.map { it["uri"] as? String ?: "" }
                        if (uris.distinct().size != uris.size || uris.any { !isPublicMediaUri(it) }) result.success(null)
                        else {
                            opening = result
                            val pending = Transfer(request, activityRequest, call.method, rows.mapIndexed { index, row ->
                                FavoriteIdentity(uris[index], (row["added"] as? Number)?.toLong(),
                                    (row["generation"] as? Number)?.toLong())
                            })
                            transfer = pending
                            try { activity.startActivityForResult(Intent(activity,VaultActivity::class.java)
                                .putExtra(VaultTransferReceipt.REQUEST, request)
                                .putStringArrayListExtra("vaultSources", ArrayList(uris))
                                .putExtra("vaultMoveRequested", call.method == "vaultMove")
                                .putExtra("vaultGenerations", rows.map { (it["generation"] as? Number)?.toLong() ?: -1L }.toLongArray())
                                .putExtra("vaultAdded", rows.map { (it["added"] as? Number)?.toLong() ?: -1L }.toLongArray()),activityRequest) }
                            catch (_: RuntimeException) { finishTransfer(pending, "launchFailed", emptyList(), emptyList()) }
                        }
                    }
                }
                "entryMode" -> VaultService.get(activity).dispatch(operation = { status() }) { reply ->
                    if (!closed) {
                        result.success(reply.profile.options.entrance.wire.takeIf {
                            reply.outcome != VaultOutcome.UNAVAILABLE
                        })
                    }
                }
                "openVault", "privacySettings", "vaultBackups", "openHiddenVault" -> {
                    if (opening != null || activity.isFinishing || !activity.hasWindowFocus()) {
                        result.success(null)
                    } else {
                        opening = result
                        val hidden = call.method == "openHiddenVault"
                        if (hidden) {
                            VaultService.get(activity).dispatch(operation = { status() }) { reply ->
                                if (opening === result && !closed && AppLock.get(activity).allowed && activity.hasWindowFocus() &&
                                    reply.profile.options.entrance != VaultEntrance.FOLDER) {
                                    NuviaHaptics.perform(activity.window.decorView)
                                    launch(settings = false)
                                } else if (opening === result) {
                                    activityResult(REQUEST)
                                }
                            }
                        } else {
                            launch(settings = call.method == "privacySettings", backups = call.method == "vaultBackups")
                        }
                    }
                }
                else -> result.notImplemented()
            }
        }
    }

    private fun launch(settings: Boolean, backups: Boolean = false) {
        try {
            activity.startActivityForResult(Intent(activity, VaultActivity::class.java)
                .putExtra(VaultActivity.EXTRAS_SETTINGS, settings)
                .putExtra(VaultActivity.EXTRAS_BACKUPS, backups), REQUEST)
        } catch (_: RuntimeException) {
            activityResult(REQUEST)
        }
    }

    fun activityResult(request: Int, data: Intent? = null) {
        val pending = transfer
        if (pending != null) {
            if (request != pending.activityRequest || resolvingTransfer) return
            val matches = data != null && data.getLongExtra(VaultTransferReceipt.REQUEST, -1) == pending.request &&
                data.getStringExtra(VaultTransferReceipt.OPERATION) == pending.operation
            val status = if (matches) data?.getStringExtra(VaultTransferReceipt.STATUS) ?: "unknown" else "unknown"
            val sources = pending.sources.map { it.uri }.toSet()
            val confirmed = if (matches) data?.getStringArrayListExtra(VaultTransferReceipt.CONFIRMED)
                .orEmpty().filter { it in sources }.distinct() else emptyList()
            if (pending.operation != "vaultMove" || status == "cancelled" ||
                !AppLock.get(activity).allowed || confirmed.size == sources.size) {
                finishTransfer(pending, status, confirmed, emptyList())
            } else {
                resolvingTransfer = true
                val signal = android.os.CancellationSignal()
                reconciliationSignal = signal
                reconciliation.value.execute {
                    val media = StorageMedia(activity)
                    val trashed = pending.sources.filter { identity ->
                        !signal.isCanceled && identity.uri !in confirmed &&
                            runCatching { media.currentBin(identity, signal) != null }.getOrDefault(false)
                    }.map { it.uri }
                    activity.runOnUiThread { finishTransfer(pending, status, confirmed, trashed) }
                }
            }
            return
        }
        if (request != REQUEST) return
        val result = opening
        opening = null
        result?.success(null)
    }

    private fun finishTransfer(pending: Transfer, status: String, confirmed: List<String>, unavailable: List<String>) {
        if (transfer !== pending) return
        transfer = null
        reconciliationSignal = null
        resolvingTransfer = false
        val result = opening
        opening = null
        result?.success(mapOf("request" to pending.request, "operation" to pending.operation,
            "status" to status, "confirmed" to confirmed, "unavailable" to unavailable))
    }

    fun close() {
        closed = true
        reconciliationSignal?.cancel()
        transfer?.let { finishTransfer(it, "unknown", emptyList(), emptyList()) }
        if (reconciliation.isInitialized()) reconciliation.value.shutdown()
        activityResult(REQUEST)
        channel.setMethodCallHandler(null)
    }

    private companion object {
        const val REQUEST = 1849
        val transferRequests = java.util.concurrent.atomic.AtomicInteger(32000)

        fun isPublicMediaUri(value: String): Boolean {
            val uri = android.net.Uri.parse(value)
            val path = uri.pathSegments
            return uri.scheme == "content" && uri.authority == android.provider.MediaStore.AUTHORITY &&
                path.size == 4 && (path[1] == "images" || path[1] == "video") && path[2] == "media" &&
                (path[3].toLongOrNull() ?: 0) > 0
        }
    }
}
