package com.simplecraft.nuvia

import android.Manifest
import android.app.Activity
import android.content.IntentSender
import android.content.pm.PackageManager
import android.os.Build
import android.os.CancellationSignal
import android.os.Handler
import android.os.Looper
import android.os.OperationCanceledException
import android.provider.MediaStore
import androidx.annotation.RequiresApi
import io.flutter.plugin.common.BinaryMessenger
import io.flutter.plugin.common.MethodCall
import io.flutter.plugin.common.MethodChannel
import java.io.File
import java.util.concurrent.Executors

internal class StorageBridge(
    private val activity: Activity, messenger: BinaryMessenger, private val authorized: () -> Boolean,
    private val thumbnails: () -> Int, private val clearThumbnails: () -> Unit,
    private val cachedThumbnail: (android.net.Uri, Long, Int) -> ByteArray?
) {
    private val channel = MethodChannel(messenger, "com.simplecraft.nuvia/storage")
    private val main = Handler(Looper.getMainLooper())
    private val worker = Executors.newSingleThreadExecutor()
    private val mediaResources = lazy { StorageMedia(activity) }
    private val media by mediaResources
    private val access = MediaAccess(activity)
    private val repository by lazy { MediaRepository(activity.contentResolver) }
    private val cache by lazy { RemovableCache(activity.cacheDir) }
    private val detector by lazy {
        DuplicateScan(media::scanBySize, activity.contentResolver, File(activity.cacheDir, "duplicate-review"))
    }
    private val signals = mutableSetOf<CancellationSignal>()
    private var scan: CancellationSignal? = null
    @Volatile private var checked = 0
    private var groups: DuplicateScan.Result? = null

    private fun clearMatches() {
        val previous = groups ?: return
        groups = null
        worker.execute { previous.close() }
    }
    private var permission: MethodChannel.Result? = null
    private var pending: MethodChannel.Result? = null
    private data class MediaRequest(val sender: IntentSender, val items: List<FavoriteIdentity>,
        val access: MediaReadAccess, val targetTrashed: Boolean?)
    private var submitted: MediaRequest? = null
    private var accessOffer: AnchoredViewerMenu? = null
    fun dismissAccessOffer() = accessOffer?.dismiss() == true
    private var closed = false
    private var visible = true

    init { channel.setMethodCallHandler(::handle) }

    fun start() { visible = true }
    fun stop() {
        visible = false
        accessOffer?.dismiss(animated = false)
        signals.forEach { it.cancel() }
        clearMatches()
        if (mediaResources.isInitialized()) media.invalidate()
    }
    fun close() {
        closed = true
        stop()
        channel.setMethodCallHandler(null)
        pending?.error("closed", "Storage tools closed", null)
        pending = null
        submitted = null
        permission?.success(false)
        permission = null
        worker.shutdown()
    }

    private fun allowed() = !closed && visible && authorized()
    private fun handle(call: MethodCall, reply: MethodChannel.Result) {
        if (!allowed()) { reply.error("locked", "Unlock Nuvia to view storage.", null); return }
        try {
            when (call.method) {
                "stats" -> work(reply) { media.stats(it) }
                "cache" -> {
                    val ram = thumbnails()
                    work(reply) { mapOf("disk" to removableBytes(), "memory" to ram) }
                }
                "clearCache" -> {
                    clearThumbnails()
                    work(reply) {
                        val before = removableBytes()
                        cache.orphanIndexes().forEach { it.delete() }
                        PublicShareCopies(activity).prune()
                        before - removableBytes()
                    }
                }
                "binSupported" -> reply.success(Build.VERSION.SDK_INT >= 30)
                "list" -> {
                    val bin = call.argument<Boolean>("bin") == true
                    val offset = (call.argument<Int>("offset") ?: 0).coerceAtLeast(0)
                    work(reply) { signal -> media.list(bin, 80, offset, signal).map { it.wire() } }
                }
                "binSelection" -> work(reply) { signal -> media.list(true, 2001, 0, signal).map { it.wire() } }
                "openBinItem" -> openBinItem(call, reply)
                "originalAccess" -> requestOriginal(reply)
                "scan" -> {
                    if (scan != null) { reply.error("busy", "A scan is already running.", null); return }
                    checked = 0
                    clearMatches()
                    val signal = CancellationSignal()
                    scan = signal
                    work(reply, signal, { (result, firstPage) ->
                        groups = result
                        firstPage
                    }, { scan = null }, discarded = { it.first.close() }) {
                        val result = if (call.argument<Boolean>("similar") == true) {
                            detector.similar(activity.contentResolver, it) { n -> checked = n }
                        } else detector.run(it) { n -> checked = n }
                        try { result to result.page(0, it) }
                        catch (failure: Exception) { result.close(); throw failure }
                    }
                }
                "duplicatePage" -> {
                    val result = requireNotNull(groups)
                    val after = requireNotNull(call.argument<Number>("after")).toLong()
                    require(after >= 0)
                    work(reply, CancellationSignal(), { if (groups === result) it else null }, {}) {
                        result.page(after, it)
                    }
                }
                "progress" -> reply.success(checked)
                "cancel" -> { scan?.cancel(); clearMatches(); reply.success(null) }
                "act" -> {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) action(call, reply)
                    else reply.error("invalid", "This storage action is unavailable.", null)
                }
                "mediaManagementAccess" -> reply.success(MediaManagementAccess.status(activity))
                "openMediaManagementSettings" -> reply.success(MediaManagementAccess.openSettings(activity))
                else -> reply.notImplemented()
            }
        } catch (_: Exception) { reply.error("invalid", "This storage action is unavailable.", null) }
    }

    private fun openBinItem(call: MethodCall, reply: MethodChannel.Result) {
        require(Build.VERSION.SDK_INT >= 30)
        val item = StorageItem.fromWire(requireNotNull(call.argument<Map<*, *>>("item")))
        val window = call.argument<List<Map<*, *>>>("window").orEmpty()
        require(window.size in 1..80)
        val identities = window.map(StorageItem::fromWire).map { it.identity }.distinctBy { it.uri }
        require(item.identity in identities)
        val sort = GallerySort.addedNewest
        val viewer = requireNotNull(ViewerMedia.parse(item.identity.uri, item.identity.added ?: 0L, sort))
        work(reply, CancellationSignal(), {
            val intent = ViewerLaunch(sort, null, viewer, bin = identities).intent(activity)
            ViewerOrigin.attach(activity, intent, call.argument<Map<*, *>>("viewerOrigin"))
            val modified = (call.argument<Map<*, *>>("item")?.get("modified") as? Number)?.toLong() ?: 0L
            intent.data?.let { cachedThumbnail(it, modified, 192) }?.let { ViewerLaunchPreview.attach(intent, it) }
            ViewerWindow.open(activity, intent)
            null
        }, {}) { signal -> require(media.currentBin(item.identity, signal) == item) }
    }

    private fun removableBytes() = cache.size(System.currentTimeMillis() - PublicShareCopies.LIFETIME)

    private fun requestOriginal(reply: MethodChannel.Result) {
        if (activity.checkSelfPermission(Manifest.permission.ACCESS_MEDIA_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            reply.success(true)
        } else if (permission != null) reply.error("busy", "A permission dialog is open.", null)
        else {
            permission = reply
            try { activity.requestPermissions(arrayOf(Manifest.permission.ACCESS_MEDIA_LOCATION), ORIGINAL) }
            catch (e: Exception) { permission = null; throw e }
        }
    }

    fun permissionResult(code: Int) {
        if (code != ORIGINAL) return
        permission?.success(activity.checkSelfPermission(Manifest.permission.ACCESS_MEDIA_LOCATION) == PackageManager.PERMISSION_GRANTED)
        permission = null
    }

    private fun <T> work(reply: MethodChannel.Result, task: (CancellationSignal) -> T) =
        work(reply, CancellationSignal(), { it }, {}, task = task)

    private fun <T> work(reply: MethodChannel.Result, signal: CancellationSignal, success: (T) -> Any?,
                         finished: () -> Unit, discarded: (T) -> Unit = {}, task: (CancellationSignal) -> T) {
        signals += signal
        worker.execute {
            val outcome = runCatching { signal.throwIfCanceled(); task(signal) }
            main.post {
                signals.remove(signal)
                finished()
                if (closed || signal.isCanceled || !allowed()) {
                    outcome.onSuccess(discarded)
                    if (!closed) reply.error("cancelled", "Storage request cancelled.", null)
                    return@post
                }
                outcome.fold({ reply.success(success(it)) }, {
                    reply.error(if (it is OperationCanceledException) "cancelled" else "unavailable",
                        "Android could not complete the storage request. Check media access and try again.", null)
                })
            }
        }
    }

    @RequiresApi(Build.VERSION_CODES.R)
    private fun action(call: MethodCall, reply: MethodChannel.Result) {
        if (pending != null) { reply.error("busy", "A system confirmation is open.", null); return }
        val action = call.argument<String>("action")
        require(action in setOf("trash", "duplicates", "restore", "delete", "empty"))
        val rows = call.argument<List<Map<*, *>>>("items").orEmpty()
        require(rows.size <= 2000)
        val selected = rows.map(StorageItem::fromWire).distinctBy { it.identity.uri }
        require(action == "empty" || selected.isNotEmpty())
        val verifiedGroups = groups
        val readAccess = access.readAccess()
        val signal = CancellationSignal()
        signals += signal
        pending = reply
        worker.execute {
            val outcome = runCatching {
                val trashed = action in setOf("restore", "delete", "empty")
                val items = if (action == "empty") media.list(true, 2000, 0, signal) else selected
                require(items.isNotEmpty())
                items.forEach { item ->
                    signal.throwIfCanceled()
                    require(media.current(item, trashed, signal) == item)
                    if (action == "duplicates") {
                        val keeper = verifiedGroups?.keeper(item) ?: error("Scan expired")
                        require(selected.none { it.identity.uri == keeper.identity.uri })
                        require(media.current(keeper, false, signal) == keeper)
                        if (verifiedGroups.similar) {
                            require(call.argument<Boolean>("similar") == true)
                            require(PhotoSignature.compatible(keeper, item))
                            val original = PhotoSignature.read(activity.contentResolver, keeper, signal)
                            val candidate = PhotoSignature.read(activity.contentResolver, item, signal)
                            require(candidate.orientations().any { it.resembles(original) })
                        } else require(detector.same(keeper, item, signal))
                        require(media.current(keeper, false, signal) == keeper && media.current(item, false, signal) == item)
                    }
                }
                val uris = items.map(StorageItem::uri)
                val request = when (action) {
                    "delete", "empty" -> MediaStore.createDeleteRequest(activity.contentResolver, uris)
                    else -> MediaStore.createTrashRequest(activity.contentResolver, uris, action != "restore")
                }
                val targetTrashed = when (action) { "delete", "empty" -> null; "restore" -> false; else -> true }
                MediaRequest(request.intentSender, items.map(StorageItem::identity), readAccess, targetTrashed)
            }
            main.post {
                signals.remove(signal)
                if (closed || pending !== reply) return@post
                if (signal.isCanceled || !allowed() || outcome.isFailure || readAccess != access.readAccess() ||
                    (action == "duplicates" && groups !== verifiedGroups)) {
                    pending = null
                    reply.error("changed", "Media changed or is inaccessible. Refresh and review again.", null)
                } else {
                    val request = outcome.getOrThrow()
                    val offer = if (action == "restore") null else MediaManagementAccess.offer(activity, request.items,
                            authorized = { pending === reply && allowed() && readAccess == access.readAccess() },
                            continueAction = { pending = null; action(call, reply) },
                            cancelAction = { if (pending === reply) { pending = null; reply.success(false) } },
                            onDismiss = { accessOffer = null })
                    if (offer == null) showConsent(request, reply) else accessOffer = offer
                }
            }
        }
    }

    private fun showConsent(request: MediaRequest, reply: MethodChannel.Result) {
        submitted = request
        try { activity.startIntentSenderForResult(request.sender, CONSENT, null, 0, 0, 0) }
        catch (_: Exception) {
            submitted = null
            pending = null
            reply.error("unavailable", "Android could not open its confirmation.", null)
        }
    }

    fun activityResult(code: Int, result: Int) {
        if (code != CONSENT) return
        val request = submitted ?: return
        val reply = pending ?: return
        submitted = null
        media.invalidate()
        if (result != Activity.RESULT_OK) {
            pending = null
            reply.success(false)
            return
        }
        worker.execute {
            val verified = runCatching {
                verifyMediaStoreChanges(activity, repository, access, request.access, request.items,
                    request.targetTrashed, CancellationSignal()).size == request.items.size
            }.getOrDefault(false)
            main.post {
                if (closed || pending !== reply) return@post
                pending = null
                if (verified) reply.success(true)
                else reply.error("incomplete", "Android could not verify every change.", null)
            }
        }
    }

    companion object {
        private const val ORIGINAL = 812
        private const val CONSENT = 813
    }
}

