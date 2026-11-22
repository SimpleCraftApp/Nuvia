package com.aylinlabs.nuvia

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
import java.util.concurrent.Executors

internal class GalleryBridge(private val activity: Activity, messenger: BinaryMessenger) {
    private val main = Handler(Looper.getMainLooper())
    private val resolver = activity.contentResolver
    private val repository = MediaRepository(resolver, FavoriteStore.get(activity))
    private val access = MediaAccess(activity)
    private val thumbnails = ThumbnailLoader(resolver, main)
    private val workers = Executors.newFixedThreadPool(2)
    private val queries = mutableMapOf<Int, CancellationSignal>()
    private val methods = MethodChannel(messenger, "com.aylinlabs.nuvia/gallery")
    private val events = EventChannel(messenger, "com.aylinlabs.nuvia/gallery_changes")
    private var sink: EventChannel.EventSink? = null
    private var permissionReply: MethodChannel.Result? = null
    private var observing = false
    private val changed = Runnable { invalidate() }
    private val observer = object : ContentObserver(main) {
        override fun onChange(selfChange: Boolean) {
            main.removeCallbacks(changed)
            main.postDelayed(changed, 200)
        }
    }

    init {
        methods.setMethodCallHandler(::handle)
        events.setStreamHandler(object : EventChannel.StreamHandler {
            override fun onListen(arguments: Any?, eventSink: EventChannel.EventSink?) { sink = eventSink }
            override fun onCancel(arguments: Any?) { sink = null }
        })
    }

    fun start() {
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

    fun stop() {
        if (observing) resolver.unregisterContentObserver(observer)
        observing = false
        main.removeCallbacks(changed)
        thumbnails.clear()
        queries.values.forEach { it.cancel() }
    }

    fun close() {
        stop()
        methods.setMethodCallHandler(null)
        events.setStreamHandler(null)
        sink = null
        permissionReply?.success(access.status())
        permissionReply = null
        thumbnails.close()
        workers.shutdownNow()
    }

    fun trim() = thumbnails.trim()

    private fun invalidate() {
        thumbnails.clear()
        queries.values.forEach { it.cancel() }
        sink?.success(true)
    }

    fun permissionsResult(requestCode: Int) {
        if (requestCode != REQUEST_ACCESS) return
        if (access.kinds().isNotEmpty()) start()
        permissionReply?.success(access.status())
        permissionReply = null
    }

    private fun handle(call: MethodCall, result: MethodChannel.Result) {
        when (call.method) {
            "access" -> result.success(access.status())
            "clearThumbnails" -> { thumbnails.clear(); result.success(null) }
            "requestAccess" -> {
                if (permissionReply != null) {
                    result.error("busy", "A permission request is already open", null)
                    return
                }
                permissionReply = result
                thumbnails.clear()
                access.rememberRequest()
                activity.requestPermissions(access.permissions, REQUEST_ACCESS)
            }
            "settings" -> {
                activity.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", activity.packageName, null)))
                result.success(null)
            }
            "page", "window", "albums" -> loadQuery(call, result)
            "cancelQuery" -> {
                call.argument<Int>("request")?.let { queries.remove(it)?.cancel() }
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
        val request = call.argument<Int>("request") ?: return invalid(result)
        val kinds = access.kinds()
        if (kinds.isEmpty()) {
            result.error("access", "Media permission is required", null)
            return
        }
        val signal = CancellationSignal()
        val sort = requestedSort(call)
        val value = call.argument<Any>("orderValue").let { if (it is Number) it.toLong() else it }
        if (!sort.accepts(value)) return invalid(result)
        val after = call.argument<Number>("id")?.let {
            OrderKey(value, it.toLong(), call.argument<Boolean>("video") == true)
        }
        if (call.method == "window" && after == null) return invalid(result)
        val reverse = call.argument<Boolean>("before") == true
        val album = requestedAlbum(call)
        val filter = requestedFilter(call)
        val reconcile = filter.favorites && after == null && access.status()["mode"] == LibraryAccess.FULL.wire
        val limit = (call.argument<Int>("limit") ?: 80).coerceIn(1, 120)
        queries[request] = signal
        workers.execute {
            val response = runCatching {
                if (reconcile) {
                    repository.reconcileFavorites(MediaStore.getExternalVolumeNames(activity), signal)
                }
                when (call.method) {
                    "albums" -> repository.albums(kinds, signal)
                    "window" -> repository.window(kinds, limit, requireNotNull(after), album, signal, sort, filter)
                    else -> repository.page(kinds, limit, after, album, signal, sort, reverse, filter = filter)
                }
            }
            main.post {
                if (queries[request] === signal) queries.remove(request)
                when {
                    signal.isCanceled -> result.error("cancelled", "Query invalidated", null)
                    response.isSuccess -> result.success(response.getOrNull())
                    response.exceptionOrNull() is SecurityException -> result.error("access", "Media permission changed", null)
                    else -> result.error("query", "Could not read media", null)
                }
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
                parts[2] != "media" || parts[3].toLongOrNull() == null) return null
            return when (parts[1]) {
                "images" -> MediaKind.IMAGE
                "video" -> MediaKind.VIDEO
                else -> null
            }
        }
    }
}
