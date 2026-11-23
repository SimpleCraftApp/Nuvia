package com.aylinlabs.nuvia

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.provider.Settings
import io.flutter.plugin.common.BinaryMessenger
import io.flutter.plugin.common.EventChannel
import io.flutter.plugin.common.MethodCall
import io.flutter.plugin.common.MethodChannel
import java.util.concurrent.Executors
import java.util.concurrent.RejectedExecutionException

internal class GalleryBridge(private val activity: Activity, messenger: BinaryMessenger) {
    private val main = Handler(Looper.getMainLooper())
    private val resolver = activity.contentResolver
    private val repository = MediaRepository(resolver, FavoriteStore.get(activity))
    private val access = MediaAccess(activity)
    private val thumbnails = ThumbnailLoader(resolver, main)
    private val queries = GalleryQueries(main)
    private val albums = AlbumCatalog(queries, main, repository::albums)
    private val actionWorker = Executors.newSingleThreadExecutor()
    private val management = MediaManagement(activity, repository, access, actionWorker, main, ::invalidate)
    private val changes = MediaChanges(resolver, main, ::invalidate)
    private val methods = MethodChannel(messenger, "com.aylinlabs.nuvia/gallery")
    private val events = EventChannel(messenger, "com.aylinlabs.nuvia/gallery_changes")
    private var sink: EventChannel.EventSink? = null
    private var permissionReply: MethodChannel.Result? = null

    init {
        methods.setMethodCallHandler(::handle)
        events.setStreamHandler(object : EventChannel.StreamHandler {
            override fun onListen(arguments: Any?, eventSink: EventChannel.EventSink?) { sink = eventSink }
            override fun onCancel(arguments: Any?) { sink = null }
        })
    }

    fun start() {
        management.visible = true
        if (access.kinds().isNotEmpty()) changes.start()
    }

    fun stop() {
        management.stop()
        changes.stop()
        thumbnails.clear()
        albums.invalidate()
        queries.cancelAll()
    }

    fun close() {
        stop()
        management.close()
        methods.setMethodCallHandler(null)
        events.setStreamHandler(null)
        sink = null
        permissionReply?.success(access.status())
        permissionReply = null
        thumbnails.close()
        queries.close()
        actionWorker.shutdownNow()
    }

    fun trim() = thumbnails.trim()

    private fun invalidate() {
        thumbnails.clear()
        if (access.status()["mode"] == LibraryAccess.FULL.wire) albums.invalidateContents() else albums.invalidate()
        queries.cancelAll { it > 0 }
        sink?.success(true)
    }

    fun permissionsResult(requestCode: Int) {
        if (requestCode != REQUEST_ACCESS) return
        if (access.kinds().isNotEmpty()) start()
        permissionReply?.success(access.status())
        permissionReply = null
    }

    fun activityResult(requestCode: Int, resultCode: Int) =
        management.activityResult(requestCode, resultCode)

    private fun handle(call: MethodCall, result: MethodChannel.Result) {
        when (call.method) {
            "access" -> result.success(access.status())
            "clearThumbnails" -> {
                thumbnails.clear()
                albums.invalidate()
                result.success(null)
            }
            "requestAccess" -> {
                if (permissionReply != null) {
                    result.error("busy", "A permission request is already open", null)
                    return
                }
                permissionReply = result
                thumbnails.clear()
                albums.invalidate()
                queries.cancelAll()
                access.rememberRequest()
                activity.requestPermissions(access.permissions, REQUEST_ACCESS)
            }
            "settings" -> {
                activity.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", activity.packageName, null)))
                result.success(null)
            }
            "page", "window", "albums", "selectionPage" -> loadQuery(call, result)
            "mediaActions" -> result.success(mapOf("trash" to (android.os.Build.VERSION.SDK_INT >= 30)))
            "manageMedia" -> manageMedia(call, result)
            "cancelMediaAction" -> result.success(call.argument<Int>("request")?.let(management::cancel) == true)
            "cancelQuery" -> {
                call.argument<Int>("request")?.takeIf { it > 0 }?.let {
                    albums.cancel(it)
                    queries.cancel(it)
                }
                result.success(null)
            }
            "thumbnail", "open" -> {
                val uri = call.argument<String>("uri")?.let(Uri::parse)
                val kind = uri?.let(::mediaKind)
                if (uri == null || kind == null || kind !in access.kinds()) {
                    result.error("unavailable", "Media is no longer accessible", null)
                    return
                }
                if (call.method == "thumbnail") {
                    val request = call.argument<Int>("request") ?: return invalid(result)
                    val edge = (call.argument<Int>("edge") ?: 192).coerceIn(96, 384)
                    val modified = call.argument<Number>("modified")?.toLong() ?: 0
                    thumbnails.load(request, ThumbnailLoader.Key(uri, modified, edge), result)
                } else {
                    val sort = requestedSort(call)
                    val item = ViewerMedia.parse(uri.toString(), call.argument<Any>("orderValue"), sort)
                        ?: return invalid(result)
                    activity.startActivity(ViewerLaunch(sort, requestedAlbum(call), item, requestedFilter(call)).intent(activity))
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
        val request = call.argument<Int>("request")?.takeIf { it > 0 } ?: return invalid(result)
        val kinds = access.kinds()
        if (kinds.isEmpty()) {
            result.error("access", "Media permission is required", null)
            return
        }
        if (call.method == "albums") {
            albums.load(request, kinds) { respond(result, it) }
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
        val reconcile = !selecting && filter.favorites && after == null && access.status()["mode"] == LibraryAccess.FULL.wire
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
        queries.submit(request, { signal ->
            if (reconcile) repository.reconcileFavorites(MediaStore.getExternalVolumeNames(activity), signal)
            when (call.method) {
                "window" -> repository.window(kinds, limit, requireNotNull(after), album, signal, sort, filter)
                else -> repository.page(kinds, limit, after, album, signal, sort, reverse,
                    filter = filter, identitiesOnly = selecting, section = section)
            }
        }) { respond(result, it) }
    }

    private fun respond(result: MethodChannel.Result, response: Result<Any?>?) {
        val failure = response?.exceptionOrNull()
        when {
            response == null -> result.error("cancelled", "Query invalidated", null)
            response.isSuccess -> result.success(response.getOrNull())
            failure is SecurityException -> result.error("access", "Media permission changed", null)
            failure is RejectedExecutionException -> result.error("busy", "Media query queue is full. Try again.", null)
            else -> result.error("query", "Could not read media", null)
        }
    }

    private fun manageMedia(call: MethodCall, result: MethodChannel.Result) {
        val request = call.argument<Int>("request") ?: return invalid(result)
        val action = MediaAction.values().firstOrNull { it.name == call.argument<String>("action") } ?: return invalid(result)
        val rows = call.argument<List<Map<String, Any?>>>("items") ?: return invalid(result)
        if (rows.isEmpty() || rows.size > action.maxItems) return invalid(result)
        val items = rows.map { row ->
            val uri = (row["uri"] as? String)?.let(Uri::parse) ?: return invalid(result)
            if (mediaKind(uri) == null) return invalid(result)
            FavoriteIdentity(uri.toString(), (row["added"] as? Number)?.toLong(), (row["generation"] as? Number)?.toLong())
        }
        if (items.distinctBy { it.uri }.size != items.size) return invalid(result)
        management.run(request, action, items, result)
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
        private val volumeName = Regex("[a-zA-Z0-9_-]{1,80}")
        fun mediaKind(uri: Uri): MediaKind? {
            val parts = uri.pathSegments
            if (uri.scheme != "content" || uri.authority != "media" || parts.size != 4 ||
                parts[2] != "media" || !volumeName.matches(parts[0])) return null
            val id = parts[3].toLongOrNull()?.takeIf { it > 0 } ?: return null
            val kind = when (parts[1]) {
                "images" -> MediaKind.IMAGE
                "video" -> MediaKind.VIDEO
                else -> return null
            }
            return kind.takeIf { android.content.ContentUris.withAppendedId(it.collection(parts[0]), id) == uri }
        }
    }
}
