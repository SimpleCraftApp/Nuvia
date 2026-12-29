package com.simplecraft.nuvia

import android.app.Activity
import android.content.Intent
import android.database.ContentObserver
import android.net.Uri
import android.os.CancellationSignal
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.provider.Settings
import io.flutter.plugin.common.BinaryMessenger
import io.flutter.plugin.common.EventChannel
import io.flutter.plugin.common.MethodCall
import io.flutter.plugin.common.MethodChannel

internal class GalleryBridge(private val activity: Activity, messenger: BinaryMessenger,
                             private val authorized: () -> Boolean = { true }) {
    private val main = Handler(Looper.getMainLooper())
    private val resolver = activity.contentResolver
    private val favorites = FavoriteStore.get(activity)
    private val repository = MediaRepository(resolver, favorites)
    private val access = MediaAccess(activity)
    private val thumbnails = ThumbnailLoader(resolver, main,
        activity.getSystemService(android.app.ActivityManager::class.java).isLowRamDevice)
    private val viewerOptions = PublicViewerOptions(activity)
    private val reads = GalleryReads(main)
    // Each mutation coordinator admits one operation. Consent does not occupy a worker thread.
    private val operations = java.util.concurrent.ThreadPoolExecutor(1, 1, 20L,
        java.util.concurrent.TimeUnit.SECONDS, java.util.concurrent.LinkedBlockingQueue()).apply {
        allowCoreThreadTimeOut(true)
    }
    private val management = MediaManagement(activity, repository, access, operations, main, ::invalidate)
    private val publicAlbums = PublicAlbums(activity, operations, main, authorized, ::recordChanges)
    private class FavoriteUpdate(val request: Int, val result: MethodChannel.Result) {
        val signal = CancellationSignal()
    }
    private var favoriteUpdate: FavoriteUpdate? = null
    private data class AlbumScan(
        val scope: MediaReadAccess, val revision: Int, val cacheGeneration: Int, val otherLabel: String, val hideVideos: Boolean,
    )
    private val methods = MethodChannel(messenger, "com.simplecraft.nuvia/gallery")
    private val events = EventChannel(messenger, "com.simplecraft.nuvia/gallery_changes")
    private var sink: EventChannel.EventSink? = null
    private var pendingAccess: MethodChannel.Result? = null
    private var permissionReply: MethodChannel.Result? = null
    private var observing = false
    private var foreground = false
    private var dirtyWhileStopped = false
    private val thumbnailChanges = ThumbnailChanges<ThumbnailMediaIdentity>()
    private var exposedAccess = false
    private var sharePruneScheduled = false
    private var sharePruned = false
    private val pruneShares = Runnable {
        sharePruneScheduled = false
        if (foreground && authorized() && !sharePruned) {
            sharePruned = true
            val context = activity.applicationContext
            operations.execute { PublicShareCopies(context).prune() }
        }
    }
    private var mediaRevision = 0
    private var albumCacheGeneration = 0
    private var albumSnapshot: Pair<AlbumScan, List<*>>? = null
    private val changed = Runnable {
        thumbnailChanges.take()
        libraryChanged()
    }
    private val observer = object : ContentObserver(main) {
        override fun onChange(selfChange: Boolean, uri: Uri?) {
            recordChanges(listOf(uri))
        }
    }

    init {
        methods.setMethodCallHandler(::handle)
        events.setStreamHandler(object : EventChannel.StreamHandler {
            override fun onListen(arguments: Any?, eventSink: EventChannel.EventSink?) { sink = eventSink }
            override fun onCancel(arguments: Any?) { sink = null }
        })
    }

    fun unlock() {
        start()
        val refresh = exposedAccess
        pendingAccess?.let {
            exposedAccess = true
            it.success(access.status())
        }
        pendingAccess = null
        if (refresh) libraryChanged()
    }

    fun dismissAccessOffer() = management.dismissAccessOffer()

    fun start() {
        if (!authorized()) return
        management.visible = true
        if (!foreground) thumbnails.invalidateRows(thumbnailChanges.take())
        foreground = true
        thumbnails.setForeground(true)
        if (!sharePruned && !sharePruneScheduled) {
            sharePruneScheduled = true
            main.postDelayed(pruneShares, 2000L)
        }
        if (dirtyWhileStopped) {
            dirtyWhileStopped = false
            main.post { if (foreground && authorized()) sink?.success(true) }
        }
        if (observing) return
        try {
            for (kind in MediaKind.values()) {
                resolver.registerContentObserver(kind.collection(MediaStore.VOLUME_EXTERNAL), true, observer)
            }
            resolver.registerContentObserver(MediaStore.Files.getContentUri(MediaStore.VOLUME_EXTERNAL), true, observer)
            observing = true
        } catch (_: SecurityException) {
            resolver.unregisterContentObserver(observer)
        }
    }

    fun suspend() {
        if (!authorized() || access.status()["mode"] != LibraryAccess.FULL.wire) {
            stop()
            return
        }
        foreground = false
        thumbnails.setForeground(false)
        thumbnails.cancelPending()
        reads.cancelAll()
        cancelMaintenance()
        if (main.hasCallbacks(changed)) {
            main.removeCallbacks(changed)
            dirtyWhileStopped = true
        }
        management.stop()
        // Keep the bounded cache and observer for a same-process public viewer return.
        // The observer only records changes while the Flutter activity is stopped.
    }

    private fun cancelMaintenance() {
        main.removeCallbacks(pruneShares)
        sharePruneScheduled = false
    }

    fun stop() {
        foreground = false
        cancelMaintenance()
        thumbnails.setForeground(false)
        thumbnailChanges.take()
        dirtyWhileStopped = false
        management.stop()
        if (observing) resolver.unregisterContentObserver(observer)
        observing = false
        main.removeCallbacks(changed)
        mediaRevision++
        albumSnapshot = null
        thumbnails.clear()
        reads.cancelAll()
        favoriteUpdate?.signal?.cancel()
    }

    fun close() {
        stop()
        publicAlbums.close()
        management.close()
        methods.setMethodCallHandler(null)
        events.setStreamHandler(null)
        sink = null
        permissionReply?.success(access.status())
        permissionReply = null
        pendingAccess?.error("closed","Gallery closed",null)
        pendingAccess = null
        thumbnails.close()
        reads.close()
        favoriteUpdate?.let {
            favoriteUpdate = null
            it.result.error("cancelled", "Gallery closed", null)
        }
        // Let already-dispatched operations complete their cleanup after cancellation.
        operations.shutdown()
    }

    fun trim() {
        // A trim discards the cached copy without invalidating a caller's active read.
        albumCacheGeneration++
        albumSnapshot = null
        thumbnails.trim()
    }

    fun trimForBackground() = thumbnails.trimForBackground()

    fun thumbnailBytes() = thumbnails.cachedBytes()
    fun cachedThumbnail(uri: android.net.Uri, modified: Long, edge: Int) =
        thumbnails.cached(ThumbnailLoader.Key(uri, modified, edge))

    private fun invalidate() {
        mediaRevision++
        albumSnapshot = null
        thumbnails.clear()
        libraryChanged()
    }

    private fun recordChanges(uris: Collection<Uri?>) {
        val newChanges = thumbnailChanges.add(uris.map { uri ->
            uri?.let { ThumbnailMediaIdentity.fromPath(it.authority, it.pathSegments) }
        })
        mediaRevision++
        albumSnapshot = null
        if (foreground) {
            thumbnails.invalidateRows(newChanges)
            if (!main.hasCallbacks(changed)) main.postDelayed(changed, 200)
        } else dirtyWhileStopped = true
    }

    fun backupRestored() {
        mediaRevision++
        albumSnapshot = null
        libraryChanged()
    }

    private fun libraryChanged() {
        reads.cancelAll()
        if (!authorized()) return
        if (foreground) sink?.success(true) else dirtyWhileStopped = true
    }

    fun permissionsResult(requestCode: Int) {
        if (requestCode != REQUEST_ACCESS) return
        if (access.kinds().isNotEmpty()) start()
        permissionReply?.success(access.status())
        permissionReply = null
    }

    fun activityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        publicAlbums.activityResult(requestCode, resultCode, data)
        management.activityResult(requestCode, resultCode)
    }

    private fun cancelQuery(request: Int) {
        reads.cancel(request)
        favoriteUpdate?.takeIf { it.request == request }?.signal?.cancel()
    }

    private fun handle(call: MethodCall, result: MethodChannel.Result) {
        if (!authorized()) {
            if (call.method == "access") {
                pendingAccess?.error("locked","Nuvia is locked",null)
                pendingAccess = result
            } else result.error("locked","Nuvia is locked",null)
            return
        }
        handleAuthorized(call,object : MethodChannel.Result {
            override fun success(value: Any?) {
                if (authorized()) result.success(value) else result.error("locked","Nuvia is locked",null)
            }
            override fun error(code: String, message: String?, details: Any?) {
                if (authorized()) result.error(code,message,details) else result.error("locked","Nuvia is locked",null)
            }
            override fun notImplemented() = result.notImplemented()
        })
    }

    private fun handleAuthorized(call: MethodCall, result: MethodChannel.Result) {
        when (call.method) {
            "setBatchFavorites" -> batchFavorites(call, result)
            "viewerOptions" -> result.success(viewerOptions.values())
            "setViewerOption" -> {
                if (viewerOptions.set(call.argument("key"), call.argument<Any>("value"))) result.success(viewerOptions.values())
                else invalid(result)
            }
            "access" -> { exposedAccess = true; result.success(access.status()) }
            "clearThumbnails" -> {
                reads.cancelAll()
                mediaRevision++
                albumSnapshot = null
                thumbnails.clear()
                result.success(null)
            }
            "requestAccess" -> {
                if (permissionReply != null) {
                    result.error("busy", "A permission request is already open", null)
                    return
                }
                reads.cancelAll()
                permissionReply = result
                mediaRevision++
                albumSnapshot = null
                thumbnails.clear()
                access.rememberRequest()
                activity.requestPermissions(access.permissions, REQUEST_ACCESS)
            }
            "settings" -> {
                activity.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", activity.packageName, null)))
                result.success(null)
            }
            "page", "window", "albums", "selectionPage" -> loadQuery(call, result)
            "createAlbum", "renameAlbum", "moveAlbumMedia", "copyAlbumMedia",
            "albumProgress", "cancelAlbum" -> publicAlbums.handle(call, result)
            "mediaActions" -> result.success(mapOf("trash" to (android.os.Build.VERSION.SDK_INT >= 30)))
            "manageMedia" -> manageMedia(call, result)
            "cancelMediaAction" -> result.success(call.argument<Int>("request")?.let(management::cancel) == true)
            "cancelQuery" -> {
                call.argument<Int>("request")?.let(::cancelQuery)
                result.success(null)
            }
            "thumbnail", "open" -> {
                if (!foreground || permissionReply != null) {
                    result.error("unavailable", "Gallery is not available", null)
                    return
                }
                val uri = call.argument<String>("uri")?.let(Uri::parse)
                val kind = uri?.let(::mediaKind)
                val scope = access.readAccess()
                if (uri == null || kind == null || !(scope.selected || scope.covers(kind.video))) {
                    result.error("unavailable", "Media is no longer accessible", null)
                    return
                }
                if (call.method == "thumbnail") {
                    val request = call.argument<Int>("request") ?: return invalid(result)
                    val edge = (call.argument<Int>("edge") ?: 192).coerceIn(96, 384)
                    val modified = call.argument<Number>("modified")?.toLong() ?: 0
                    val generation = call.argument<Number>("generationModified")?.toLong() ?: 0
                    val priority = ThumbnailPriority.fromWire(call.argument<Int>("priority"))
                    val size = call.argument<Number>("size")?.toLong()
                    val webp = call.argument<String>("mime") == "image/webp"
                    val probe = !kind.video && (webp || size == null || size > VaultImageInput.MAX_WEBP_THUMBNAIL_BYTES)
                    val expensive = probe && (size == null || size > VaultImageInput.MAX_WEBP_THUMBNAIL_BYTES)
                    val scopedReply = object : MethodChannel.Result by result {
                        override fun success(value: Any?) {
                            result.success(value.takeIf { foreground && scope == access.readAccess() })
                        }
                    }
                    thumbnails.load(request, ThumbnailLoader.Key(uri, modified, edge, generation), priority,
                        kind.video, scopedReply, probe, expensive)
                } else {
                    val sort = requestedSort(call)
                    val item = ViewerMedia.parse(uri.toString(), call.argument<Any>("orderValue"), sort)
                        ?: return invalid(result)
                    val intent = ViewerLaunch(sort, requestedAlbum(call), item, requestedFilter(call)).intent(activity)
                    ViewerOrigin.attach(activity, intent, call.argument<Map<*, *>>("viewerOrigin"))
                    val edge = call.argument<Int>("thumbnailEdge")
                    val modified = call.argument<Number>("modified")?.toLong()
                    if (edge != null && modified != null) {
                        val generation = call.argument<Number>("generationModified")?.toLong() ?: 0
                        val key = ThumbnailLoader.Key(uri, modified, edge.coerceIn(96, 384), generation)
                        thumbnails.cached(key)?.let { ViewerLaunchPreview.attach(intent, it) }
                    }
                    ViewerWindow.open(activity, intent)
                    result.success(null)
                }
            }
            "cancelThumbnail" -> {
                call.argument<Int>("request")?.let(thumbnails::cancel)
                result.success(null)
            }
            else -> result.notImplemented()
        }
    }

    private fun loadQuery(call: MethodCall, result: MethodChannel.Result) {
        if (!foreground || permissionReply != null) {
            result.error("cancelled", "Gallery read suspended", null)
            return
        }
        val request = call.argument<Int>("request") ?: return invalid(result)
        if (reads.contains(request) || favoriteUpdate?.request == request) return invalid(result)
        val scope = access.readAccess()
        val kinds = MediaKind.entries.filter { scope.selected || scope.covers(it.video) }
        if (kinds.isEmpty()) {
            result.error("access", "Media permission is required", null)
            return
        }
        val fullAccess = scope.images && scope.videos
        val hideVideos = call.argument<Boolean>("hideVideos") == true
        val albumScan = if (call.method == "albums")
            AlbumScan(scope, mediaRevision, albumCacheGeneration, activity.getString(R.string.other_media_album), hideVideos)
        else null
        val cacheKey = albumScan?.takeIf { observing && fullAccess }
        if (cacheKey != null) albumSnapshot?.takeIf { it.first == cacheKey }?.let {
            result.success(it.second)
            return
        }
        val selecting = call.method == "selectionPage"
        val sort = if (selecting) GallerySort.addedNewest else requestedSort(call)
        val value = call.argument<Any>("orderValue").let { if (it is Number) it.toLong() else it }
        if (!sort.accepts(value)) return invalid(result)
        val after = call.argument<Number>("id")?.let {
            OrderKey(value, it.toLong(), call.argument<Boolean>("video") == true)
        }
        if (call.method == "window" && after == null) return invalid(result)
        val reverse = call.argument<Boolean>("before") == true
        val album = requestedAlbum(call)
        val filter = requestedFilter(call)
        val reconcile = !selecting && filter.favorites && after == null && fullAccess
        val limit = if (selecting) 800 else (call.argument<Int>("limit") ?: 80).coerceIn(1, 120)
        val section = if (selecting && call.argument<Boolean>("section") == true) {
            val from = call.argument<Number>("sectionFrom")?.toLong()
            val until = call.argument<Number>("sectionUntil")?.toLong()
            if ((from == null) != (until == null) || (from != null &&
                (until == null || from !in -86400000L..253402300800000L || until !in from..253433836800000L))) {
                return invalid(result)
            }
            SelectionDates(call.argument<Boolean>("sectionCapture") == true, from, until).selection()
        } else null
        reads.submit(request, albumScan, read = { signal ->
            if (reconcile) repository.reconcileFavorites(MediaStore.getExternalVolumeNames(activity), signal)
            when (call.method) {
                "albums" -> repository.albums(if (hideVideos) kinds.filterNot { it.video } else kinds, signal, requireNotNull(albumScan).otherLabel)
                    .let { publicAlbums.includeEmpty(it, signal) }
                "window" -> repository.window(kinds, limit,
                    requireNotNull(after), album, signal, sort, filter).mapValues { (_, rows) ->
                    markFavorites(rows, filter.favorites)
                }
                else -> repository.page(kinds, limit, after, album, signal, sort, reverse,
                    filter = filter, identitiesOnly = selecting, section = section).let {
                    if (selecting) it else markFavorites(it, filter.favorites)
                }
            }
        }) { response ->
            val failure = response?.exceptionOrNull()
            when {
                !foreground || !authorized() || response == null -> result.error("cancelled", "Query invalidated", null)
                scope != access.readAccess() || failure is SecurityException ->
                    result.error("access", "Media permission changed", null)
                albumScan != null && albumScan.revision != mediaRevision ->
                    result.error("cancelled", "Album catalog changed", null)
                failure is java.util.concurrent.RejectedExecutionException ->
                    result.error("busy", "Too many gallery reads", null)
                response.isSuccess -> {
                    val value = response.getOrNull()
                    if (cacheKey != null && cacheKey.cacheGeneration == albumCacheGeneration &&
                        value is List<*> && value.size <= 1024) {
                        albumSnapshot = cacheKey to value
                    }
                    result.success(value)
                }
                else -> result.error("query", "Could not read media", null)
            }
        }
    }

    private fun markFavorites(rows: List<Map<String, Any?>>, all: Boolean): List<Map<String, Any?>> {
        if (all) return rows.map { it + ("favorite" to true) }
        val identities = rows.map { FavoriteIdentity(it.getValue("uri") as String,
            it["added"] as? Long, it["generation"] as? Long) }
        val marked = favorites.matching(identities)
        return rows.zip(identities).map { (row, identity) ->
            if (identity in marked) row + ("favorite" to true) else row
        }
    }

    private fun manageMedia(call: MethodCall, result: MethodChannel.Result) {
        val request = call.argument<Int>("request") ?: return invalid(result)
        val action = MediaAction.values().firstOrNull { it.name == call.argument<String>("action") } ?: return invalid(result)
        val rows = call.argument<List<Map<String, Any?>>>("items") ?: return invalid(result)
        if (rows.isEmpty() || rows.size > action.maxItems) return invalid(result)
        val items = selectionIdentities(rows) ?: return invalid(result)
        management.run(request, action, items, result)
    }

    private fun selectionIdentities(rows: List<Map<String, Any?>>): List<FavoriteIdentity>? {
        val items = rows.map { row ->
            val uri = (row["uri"] as? String)?.let(Uri::parse) ?: return null
            mediaKind(uri) ?: return null
            FavoriteIdentity(uri.toString(), (row["added"] as? Number)?.toLong(), (row["generation"] as? Number)?.toLong())
        }
        return items.takeIf { it.distinctBy(FavoriteIdentity::uri).size == it.size }
    }

    private fun batchFavorites(call: MethodCall, result: MethodChannel.Result) {
        val request = call.argument<Int>("request") ?: return invalid(result)
        val marked = call.argument<Boolean>("favorite") ?: return invalid(result)
        val rows = call.argument<List<Map<String, Any?>>>("items") ?: return invalid(result)
        if (rows.isEmpty() || rows.size > 2000 || reads.contains(request)) return invalid(result)
        val items = selectionIdentities(rows) ?: return invalid(result)
        val scope = access.readAccess()
        val allowedKinds = MediaKind.entries.filter { scope.selected || scope.covers(it.video) }
        if (favoriteUpdate != null) return result.error("busy", "Favorites update in progress", null)
        val update = FavoriteUpdate(request, result)
        favoriteUpdate = update
        val signal = update.signal
        operations.execute {
            val outcome = runCatching {
                val verified = items.filter { identity ->
                    signal.throwIfCanceled()
                    if (allowedKinds.none { it.video == identity.video }) false
                    else try {
                        repository.favoriteIdentity(Uri.parse(identity.uri), signal) == identity
                    } catch (_: SecurityException) { false }
                }
                check(scope == access.readAccess())
                val changed = favorites.setBatch(verified, marked, signal)
                mapOf("changed" to changed, "available" to verified.map { it.uri })
            }
            main.post {
                if (favoriteUpdate !== update) return@post
                favoriteUpdate = null
                outcome.fold(onSuccess = { counts ->
                    result.success(counts)
                    if (counts["changed"] != 0) libraryChanged()
                }, onFailure = { result.error("favorites", "Could not update Favorites", null) })
            }
        }
    }

    private fun requestedSort(call: MethodCall): GallerySort =
        GallerySort.values().firstOrNull { it.name == call.argument<String>("sort") }
            ?: GallerySort.addedNewest

    private fun requestedAlbum(call: MethodCall): AlbumKey? =
        call.argument<String>("volume")?.let { AlbumKey(it, call.argument<String>("bucket")) }

    private fun requestedFilter(call: MethodCall) = MediaFilter.fromWire(
        call.argument<String>("search"), call.argument<String>("type"),
        call.argument<Number>("from")?.toLong(), call.argument<Number>("until")?.toLong(),
        call.argument<Boolean>("favorites") == true
    )

    private fun invalid(result: MethodChannel.Result) = result.error("argument", "Invalid request", null)

    companion object {
        private const val REQUEST_ACCESS = 731
        fun mediaKind(uri: Uri): MediaKind? {
            val parts = uri.pathSegments
            if (uri.scheme != "content" || uri.authority != "media" || parts.size != 4 ||
                parts[2] != "media" || !parts[0].matches(volumeName)) return null
            val id = parts[3].toLongOrNull()?.takeIf { it > 0 } ?: return null
            val kind = when (parts[1]) {
                "images" -> MediaKind.IMAGE
                "video" -> MediaKind.VIDEO
                else -> return null
            }
            return kind.takeIf { android.content.ContentUris.withAppendedId(it.collection(parts[0]), id) == uri }
        }

        private val volumeName = Regex("[a-zA-Z0-9_-]{1,80}")
    }
}
