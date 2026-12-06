package com.simplecraft.nuvia

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import kotlin.math.abs
import kotlin.math.max

internal enum class PageDirection(val dragSign: Float) { PREVIOUS(1f), NEXT(-1f) }

internal data class ViewerMedia(val uri: String, val key: OrderKey) {
    fun bundle() = Bundle().apply {
        putString("uri", uri)
        when (val value = key.value) {
            is Long -> putLong("number", value)
            is String -> putString("text", value)
        }
    }

    companion object {
        fun parse(uri: String, value: Any?, sort: GallerySort): ViewerMedia? {
            val parsed = Uri.parse(uri)
            val kind = GalleryBridge.mediaKind(parsed) ?: return null
            val id = parsed.lastPathSegment?.toLongOrNull() ?: return null
            val normalized = if (value is Number) value.toLong() else value
            if (!sort.accepts(normalized)) return null
            return ViewerMedia(uri, OrderKey(normalized, id, kind.video))
        }

        fun restore(bundle: Bundle?, sort: GallerySort): ViewerMedia? {
            val uri = bundle?.getString("uri") ?: return null
            val value = if (bundle.containsKey("number")) bundle.getLong("number") else bundle.getString("text")
            return parse(uri, value, sort)
        }
    }
}

internal data class ViewerLaunch(
    val sort: GallerySort,
    val album: AlbumKey?,
    val initial: ViewerMedia,
    val filter: MediaFilter = MediaFilter(),
    val bin: List<FavoriteIdentity> = emptyList()
) {
    fun intent(context: Context) = Intent(context, MediaViewerActivity::class.java).apply {
        data = Uri.parse(initial.uri)
        putExtra("viewerSort", sort.name)
        putExtra("viewerVolume", album?.volume)
        putExtra("viewerBucket", album?.bucket)
        putExtra("viewerItem", initial.bundle())
        putExtra("viewerFilter", filter.bundle())
        if (bin.isNotEmpty()) putParcelableArrayListExtra("viewerBin", ArrayList(bin.map { row ->
            Bundle().apply {
                putString("uri", row.uri)
                row.added?.let { putLong("added", it) }
                row.generation?.let { putLong("generation", it) }
            }
        }))
    }

    companion object {
        @Suppress("DEPRECATION")
        fun read(intent: Intent): ViewerLaunch? {
            val sort = GallerySort.values().firstOrNull { it.name == intent.getStringExtra("viewerSort") }
                ?: GallerySort.addedNewest
            val initial = ViewerMedia.restore(intent.getBundleExtra("viewerItem"), sort) ?: return null
            val album = intent.getStringExtra("viewerVolume")?.let { AlbumKey(it, intent.getStringExtra("viewerBucket")) }
            val bin = intent.getParcelableArrayListExtra<Bundle>("viewerBin")?.let { rows ->
                if (rows.size !in 1..80) return null
                rows.map { row ->
                    val uri = row.getString("uri") ?: return null
                    if (GalleryBridge.mediaKind(Uri.parse(uri)) == null) return null
                    FavoriteIdentity(uri, row.getLong("added").takeIf { row.containsKey("added") },
                        row.getLong("generation").takeIf { row.containsKey("generation") })
                }.also { if (it.none { row -> row.uri == initial.uri }) return null }
            }.orEmpty()
            return ViewerLaunch(sort, album, initial, MediaFilter.read(intent.getBundleExtra("viewerFilter")), bin)
        }
    }
}

/** One short-lived cover shared by the gallery and viewer on the main thread. */
internal object ViewerLaunchPreview {
    private const val TOKEN = "viewerPreviewToken"
    private const val MAX_BYTES = 96 * 1024
    private data class Cover(val token: Long, val uri: Uri, val jpeg: ByteArray)

    private val main = Handler(Looper.getMainLooper())
    private val expire = Runnable { cover = null }
    private var cover: Cover? = null
    private var nextToken = 0L

    fun attach(intent: Intent, jpeg: ByteArray) {
        val uri = intent.data ?: return
        if (jpeg.isEmpty() || jpeg.size > MAX_BYTES) return
        val token = ++nextToken
        cover = Cover(token, uri, jpeg)
        intent.putExtra(TOKEN, token)
        main.removeCallbacks(expire)
        main.postDelayed(expire, 3_000)
    }

    fun take(intent: Intent): ByteArray? {
        val token = intent.getLongExtra(TOKEN, 0L)
        intent.removeExtra(TOKEN)
        val match = cover?.takeIf { it.token == token && it.uri == intent.data } ?: return null
        main.removeCallbacks(expire)
        cover = null
        return match.jpeg
    }
}

/** Both lists are closest-first. Replacing a stale query cannot change the current page. */
internal class ViewerNavigation(initial: ViewerMedia) {
    var current = initial
        private set

    private var previous = emptyList<ViewerMedia>()
    private var next = emptyList<ViewerMedia>()

    fun replaceNeighbors(pivot: ViewerMedia, before: List<ViewerMedia>, after: List<ViewerMedia>) {
        if (pivot != current) return
        previous = before.filter { it.uri != pivot.uri }.take(RADIUS)
        next = after.filter { it.uri != pivot.uri }.take(RADIUS)
    }

    fun clearNeighbors() = replaceNeighbors(current, emptyList(), emptyList())

    fun select(target: ViewerMedia) {
        current = target
        clearNeighbors()
    }

    fun neighbor(direction: PageDirection) =
        if (direction == PageDirection.PREVIOUS) previous.firstOrNull() else next.firstOrNull()

    fun move(direction: PageDirection, rememberCurrent: Boolean = true): Boolean {
        val target = neighbor(direction) ?: return false
        val outgoing = if (rememberCurrent) listOf(current) else emptyList()
        if (direction == PageDirection.NEXT) {
            previous = (outgoing + previous).take(RADIUS)
            next = next.drop(1)
        } else {
            next = (outgoing + next).take(RADIUS)
            previous = previous.drop(1)
        }
        current = target
        return true
    }

    companion object { const val RADIUS = 2 }
}

internal data class ViewerSwipe(val zoomed: Boolean, val atLeftEdge: Boolean, val atRightEdge: Boolean) {
    fun direction(dx: Float, dy: Float, slop: Float, pinched: Boolean): PageDirection? {
        if (pinched || abs(dx) < slop || abs(dx) <= abs(dy) * 1.35f) return null
        return when {
            dx < 0 && (!zoomed || atRightEdge) -> PageDirection.NEXT
            dx > 0 && (!zoomed || atLeftEdge) -> PageDirection.PREVIOUS
            else -> null
        }
    }

    fun commits(direction: PageDirection, dx: Float, width: Int, density: Float): Boolean {
        val threshold = if (zoomed) max(width * .24f, 84 * density) else max(width * .14f, 48 * density)
        return dx * direction.dragSign >= threshold
    }
}

internal class ViewerWork {
    private var generation = 0
    private var foreground = false
    fun start() { foreground = true }
    fun newPage(): Int = ++generation
    fun stop() { foreground = false; generation++ }
    fun accepts(token: Int): Boolean = foreground && token == generation
}
