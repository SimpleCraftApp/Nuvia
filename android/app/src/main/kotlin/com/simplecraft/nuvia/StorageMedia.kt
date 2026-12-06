package com.simplecraft.nuvia

import android.app.Activity
import android.content.Context
import android.content.ContentResolver
import android.content.ContentUris
import android.database.Cursor
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import android.os.Environment
import android.os.StatFs
import android.os.SystemClock
import android.provider.MediaStore
import android.provider.MediaStore.MediaColumns as C

internal data class StorageItem(
    val identity: FavoriteIdentity, val name: String, val bytes: Long,
    val modified: Long, val expires: Long?, val folder: String, val duration: Long? = null,
    val width: Int? = null, val height: Int? = null
) {
    val uri: Uri get() = Uri.parse(identity.uri)
    fun wire() = mapOf("uri" to identity.uri, "name" to name, "size" to bytes,
        "expires" to expires, "video" to identity.video, "volume" to identity.volume,
        "folder" to folder, "width" to width, "height" to height, "duration" to duration, "added" to identity.added, "generation" to identity.generation, "modified" to modified)

    companion object {
        fun fromWire(row: Map<*, *>): StorageItem {
            val raw = row["uri"] as String
            val uri = Uri.parse(raw)
            val parts = uri.pathSegments
            require(uri.scheme == "content" && uri.authority == "media" && uri.query == null &&
                uri.fragment == null && parts.size == 4 && parts[0].isNotBlank() &&
                parts[1] in setOf("images", "video") && parts[2] == "media" && parts[3].toLongOrNull() != null)
            fun long(key: String) = (row[key] as? Number)?.toLong()
            return StorageItem(FavoriteIdentity(raw, long("added"), long("generation")), row["name"] as String,
                requireNotNull(long("size")), requireNotNull(long("modified")), long("expires"), row["folder"] as String, long("duration"), long("width")?.toInt(), long("height")?.toInt())
        }
    }
}

/** Only public MediaStore rows. Media size in the dashboard uses the same primary volume as StatFs. */
internal class StorageMedia(private val context: Context, private val allowedKinds: () -> List<MediaKind>) {
    constructor(activity: Activity) : this(activity, MediaAccess(activity)::kinds)

    private val resolver get() = context.contentResolver
    private val columns = (FavoriteIdentity.columns() + arrayOf(MediaStore.Files.FileColumns.MEDIA_TYPE, C.SIZE, C.DISPLAY_NAME, C.DATE_MODIFIED, C.RELATIVE_PATH, C.DURATION, C.WIDTH, C.HEIGHT) +
        if (Build.VERSION.SDK_INT >= 30) arrayOf(C.DATE_EXPIRES, C.IS_TRASHED) else emptyArray()).distinct().toTypedArray()
    private data class Totals(val key: String, val time: Long, val images: Long, val videos: Long)
    @Volatile private var cached: Totals? = null

    fun invalidate() { cached = null }

    private fun types() = allowedKinds().map {
        if (it.video) MediaStore.Files.FileColumns.MEDIA_TYPE_VIDEO else MediaStore.Files.FileColumns.MEDIA_TYPE_IMAGE
    }

    fun stats(signal: CancellationSignal): Map<String, Any> {
        val fs = StatFs(Environment.getExternalStorageDirectory().absolutePath)
        val primary = MediaStore.VOLUME_EXTERNAL_PRIMARY
        val revision = if (Build.VERSION.SDK_INT >= 30) MediaStore.getGeneration(context, primary) else 0
        val key = "${types()}:$revision"
        val now = SystemClock.elapsedRealtime()
        val totals = cached?.takeIf { it.key == key && now - it.time < 120_000 } ?: run {
            var photos = 0L
            var videos = 0L
            rows(primary, false, null, null, arrayOf(MediaStore.Files.FileColumns.MEDIA_TYPE, C.SIZE), signal) { c ->
                while (c.moveToNext()) {
                    signal.throwIfCanceled()
                    val size = c.getLong(1).coerceAtLeast(0)
                    if (c.getInt(0) == MediaStore.Files.FileColumns.MEDIA_TYPE_IMAGE) photos += size else videos += size
                }
            }
            Totals(key, now, photos, videos).also { cached = it }
        }
        return mapOf("total" to fs.totalBytes, "available" to fs.availableBytes,
            "photos" to totals.images, "videos" to totals.videos, "bin" to (Build.VERSION.SDK_INT >= 30))
    }

    fun list(trashed: Boolean, limit: Int, offset: Int, signal: CancellationSignal): List<StorageItem> = buildList {
        val sort = if (trashed) "${C.DATE_EXPIRES} DESC, ${C.VOLUME_NAME} ASC, ${C._ID} ASC" else "${C.SIZE} DESC, ${C.VOLUME_NAME} ASC, ${C._ID} ASC"
        rows(MediaStore.VOLUME_EXTERNAL, trashed, sort, limit to offset, columns, signal,
            if (trashed) null else "${C.SIZE} >= 10485760") { c ->
            while (size < limit && c.moveToNext()) {
                signal.throwIfCanceled()
                add(item(c))
            }
        }
    }

    fun scanBySize(signal: CancellationSignal, visit: (StorageItem) -> Boolean) {
        rows(MediaStore.VOLUME_EXTERNAL, false, "${C.SIZE} DESC, ${C.VOLUME_NAME} ASC, ${C._ID} ASC", null, columns, signal, "${C.SIZE} > 0") { c ->
            while (c.moveToNext()) {
                signal.throwIfCanceled()
                if (!visit(item(c))) break
            }
        }
    }

    fun current(item: StorageItem, trashed: Boolean, signal: CancellationSignal): StorageItem? =
        current(item.identity, trashed, signal)

    fun currentBin(identity: FavoriteIdentity, signal: CancellationSignal): StorageItem? =
        current(identity, true, signal)?.takeIf { it.identity == identity }

    private fun current(identity: FavoriteIdentity, trashed: Boolean, signal: CancellationSignal): StorageItem? {
        if (!allowedKinds().any { it.video == identity.video } || (trashed && Build.VERSION.SDK_INT < 30)) return null
        val uri = Uri.parse(identity.uri)
        val args = Bundle().apply {
            if (Build.VERSION.SDK_INT >= 30) {
                putInt(MediaStore.QUERY_ARG_MATCH_PENDING, MediaStore.MATCH_EXCLUDE)
                putInt(MediaStore.QUERY_ARG_MATCH_TRASHED, if (trashed) MediaStore.MATCH_ONLY else MediaStore.MATCH_EXCLUDE)
            }
        }
        return resolver.query(uri, columns.filter { it != MediaStore.Files.FileColumns.MEDIA_TYPE && (identity.video || it != C.DURATION) }.toTypedArray(), args, signal)?.use { c ->
            if (!c.moveToFirst()) return@use null
            if (Build.VERSION.SDK_INT >= 30 && (c.getInt(c.getColumnIndexOrThrow(C.IS_TRASHED)) != 0) != trashed) return@use null
            StorageItem(FavoriteIdentity.read(identity.uri, c), c.getString(c.getColumnIndexOrThrow(C.DISPLAY_NAME)) ?: "",
                c.getLong(c.getColumnIndexOrThrow(C.SIZE)), c.getLong(c.getColumnIndexOrThrow(C.DATE_MODIFIED)),
                c.getColumnIndex(C.DATE_EXPIRES).takeIf { it >= 0 && !c.isNull(it) }?.let(c::getLong), c.getString(c.getColumnIndexOrThrow(C.RELATIVE_PATH)) ?: "", c.duration().takeIf { identity.video }, c.dimension(C.WIDTH), c.dimension(C.HEIGHT))
        }
    }

    private fun Cursor.dimension(column: String): Int? =
        getColumnIndex(column).takeIf { it >= 0 && !isNull(it) }?.let(::getInt)?.takeIf { it > 0 }

    private fun Cursor.duration(): Long? =
        getColumnIndex(C.DURATION).takeIf { it >= 0 && !isNull(it) }?.let(::getLong)?.takeIf { it > 0 }

    private fun item(c: Cursor): StorageItem {
        val video = c.getInt(c.getColumnIndexOrThrow(MediaStore.Files.FileColumns.MEDIA_TYPE)) == MediaStore.Files.FileColumns.MEDIA_TYPE_VIDEO
        val kind = if (video) MediaKind.VIDEO else MediaKind.IMAGE
        val volume = c.getString(c.getColumnIndexOrThrow(C.VOLUME_NAME))
        val uri = ContentUris.withAppendedId(kind.collection(volume), c.getLong(c.getColumnIndexOrThrow(C._ID)))
        return StorageItem(FavoriteIdentity.read(uri.toString(), c), c.getString(c.getColumnIndexOrThrow(C.DISPLAY_NAME)) ?: "",
            c.getLong(c.getColumnIndexOrThrow(C.SIZE)), c.getLong(c.getColumnIndexOrThrow(C.DATE_MODIFIED)),
            c.getColumnIndex(C.DATE_EXPIRES).takeIf { it >= 0 && !c.isNull(it) }?.let(c::getLong), c.getString(c.getColumnIndexOrThrow(C.RELATIVE_PATH)) ?: "", c.duration().takeIf { video }, c.dimension(C.WIDTH), c.dimension(C.HEIGHT))
    }

    private fun rows(volume: String, trashed: Boolean, sort: String?, page: Pair<Int,Int>?,
                     projection: Array<String>, signal: CancellationSignal, condition: String? = null, visit: (Cursor) -> Unit) {
        val allowed = types()
        if (allowed.isEmpty()) return
        require(!trashed || Build.VERSION.SDK_INT >= 30)
        val args = Bundle().apply {
            val terms = listOfNotNull("${MediaStore.Files.FileColumns.MEDIA_TYPE} IN (${allowed.joinToString { "?" }})", "${C.IS_PENDING} = 0", condition)
            putString(ContentResolver.QUERY_ARG_SQL_SELECTION, terms.joinToString(" AND "))
            putStringArray(ContentResolver.QUERY_ARG_SQL_SELECTION_ARGS, allowed.map { it.toString() }.toTypedArray())
            if (sort != null) putString(ContentResolver.QUERY_ARG_SQL_SORT_ORDER, sort)
            if (page != null && Build.VERSION.SDK_INT >= 30) {
                putInt(ContentResolver.QUERY_ARG_LIMIT, page.first)
                putInt(ContentResolver.QUERY_ARG_OFFSET, page.second)
            }
            if (Build.VERSION.SDK_INT >= 30) {
                putInt(MediaStore.QUERY_ARG_MATCH_PENDING, MediaStore.MATCH_EXCLUDE)
                putInt(MediaStore.QUERY_ARG_MATCH_TRASHED, if (trashed) MediaStore.MATCH_ONLY else MediaStore.MATCH_EXCLUDE)
            }
        }
        val cursor = resolver.query(MediaStore.Files.getContentUri(volume), projection, args, signal)
            ?: error("Android storage is unavailable")
        cursor.use {
            // Android 10 providers may ignore structured LIMIT/OFFSET arguments.
            if (page != null && Build.VERSION.SDK_INT < 30 && page.second > 0) {
                it.moveToPosition(page.second - 1)
            }
            visit(it)
        }
    }
}

