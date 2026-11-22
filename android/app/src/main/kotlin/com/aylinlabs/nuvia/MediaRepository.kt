package com.aylinlabs.nuvia

import android.content.ContentResolver
import android.content.ContentUris
import android.database.Cursor
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import android.provider.MediaStore
import android.provider.MediaStore.MediaColumns as C

internal enum class MediaKind(val video: Boolean) {
    IMAGE(false), VIDEO(true);

    fun collection(volume: String): Uri = if (video) {
        MediaStore.Video.Media.getContentUri(volume)
    } else {
        MediaStore.Images.Media.getContentUri(volume)
    }
}

internal data class MediaKey(val added: Long?, val id: Long, val video: Boolean) {
    fun continuation(kind: MediaKind): String = if (!kind.video && video) "<=" else "<"

    companion object {
        val newestFirst = compareByDescending<MediaKey> { it.added }
            .thenByDescending { it.id }
            .thenByDescending { it.video }
    }
}

internal data class AlbumKey(val volume: String, val bucket: String?)

internal class MediaRepository(private val resolver: ContentResolver) {
    private val baseColumns = arrayOf(C._ID, C.DATE_ADDED, C.VOLUME_NAME, C.BUCKET_ID, C.BUCKET_DISPLAY_NAME)
    private val metadata = arrayOf(
        C.DISPLAY_NAME, C.MIME_TYPE, C.DATE_TAKEN, C.DATE_MODIFIED, C.WIDTH, C.HEIGHT, C.SIZE, C.ORIENTATION
    )

    fun page(
        kinds: List<MediaKind>,
        limit: Int,
        after: OrderKey?,
        album: AlbumKey?,
        signal: CancellationSignal,
        sort: GallerySort,
        reverse: Boolean = false,
        inclusive: Boolean = false
    ): List<Map<String, Any?>> {
        val order = sort.order(reverse)
        val (valued, missing) = sort.parts().partition { it.column != null }
        fun load(parts: List<SortPart>, count: Int): List<Map<String, Any?>> {
            val candidates = kinds.flatMap { kind ->
                val columns = baseColumns + metadata + if (kind.video) arrayOf(C.DURATION) else emptyArray()
                parts.flatMap partQuery@ { part ->
                    val plan = sort.plan(part, after, kind.video, reverse, inclusive)
                        ?: return@partQuery emptyList()
                    query(kind, columns, count, plan, album, signal) { cursor ->
                        buildList {
                            while (size < count && cursor.moveToNext()) {
                                signal.throwIfCanceled()
                                val value = part.column?.let {
                                    if (part.name) cursor.string(it) else cursor.number(it)?.times(part.divisor)
                                }
                                val key = OrderKey(value, cursor.number(C._ID)!!, kind.video)
                                add(key to (cursor.item(kind, cursor.key(kind)) + ("orderValue" to value)))
                            }
                        }
                    }
                }
            }
            return candidates.sortedWith(compareBy(order) { it.first }).take(count).map { it.second }
        }

        val (first, second) = if (reverse) missing to valued else valued to missing
        val rows = load(first, limit)
        return if (rows.size == limit) rows else rows + load(second, limit - rows.size)
    }

    fun window(
        kinds: List<MediaKind>, limit: Int, pivot: OrderKey, album: AlbumKey?,
        signal: CancellationSignal, sort: GallerySort
    ): Map<String, List<Map<String, Any?>>> {
        val previous = page(kinds, limit, pivot, album, signal, sort, reverse = true)
        val following = page(kinds, limit, pivot, album, signal, sort, inclusive = true)
        return mapOf("before" to previous, "after" to following)
    }

    fun albums(kinds: List<MediaKind>, signal: CancellationSignal): List<Map<String, Any?>> {
        data class Bucket(val name: String, var count: Int, var newest: MediaKey, var cover: Map<String, Any?>)
        val buckets = mutableMapOf<AlbumKey, Bucket>()
        val columns = baseColumns + arrayOf(C.DISPLAY_NAME, C.MIME_TYPE, C.DATE_MODIFIED)
        for (kind in kinds) {
            query(kind, columns, null, null, null, signal) { cursor ->
                while (cursor.moveToNext()) {
                    signal.throwIfCanceled()
                    val key = cursor.key(kind)
                    val album = AlbumKey(cursor.string(C.VOLUME_NAME) ?: MediaStore.VOLUME_EXTERNAL, cursor.string(C.BUCKET_ID))
                    val existing = buckets[album]
                    if (existing == null) {
                        val name = cursor.string(C.BUCKET_DISPLAY_NAME)?.takeIf { it.isNotBlank() } ?: "Other media"
                        buckets[album] = Bucket(name, 1, key, cursor.item(kind, key))
                    } else {
                        existing.count++
                        if (MediaKey.newestFirst.compare(key, existing.newest) < 0) {
                            existing.newest = key
                            existing.cover = cursor.item(kind, key)
                        }
                    }
                }
            }
        }
        return buckets.entries.sortedWith(compareBy(MediaKey.newestFirst) { it.value.newest }).map { (album, bucket) ->
            mapOf("volume" to album.volume, "bucket" to album.bucket, "name" to bucket.name, "count" to bucket.count, "cover" to bucket.cover)
        }
    }

    private fun <T> query(
        kind: MediaKind,
        columns: Array<String>,
        limit: Int?,
        plan: QueryOrder?,
        album: AlbumKey?,
        signal: CancellationSignal,
        read: (Cursor) -> T
    ): T {
        val clauses = mutableListOf<String>()
        val values = mutableListOf<String>()
        if (album != null) {
            clauses += "${C.VOLUME_NAME} = ?"
            values += album.volume
            if (album.bucket == null) {
                clauses += "${C.BUCKET_ID} IS NULL"
            } else {
                clauses += "${C.BUCKET_ID} = ?"
                values += album.bucket
            }
        }
        if (plan != null) {
            clauses += "(${plan.filter})"
            values += plan.args
        }
        val args = Bundle().apply {
            if (clauses.isNotEmpty()) {
                putString(ContentResolver.QUERY_ARG_SQL_SELECTION, clauses.joinToString(" AND "))
                putStringArray(ContentResolver.QUERY_ARG_SQL_SELECTION_ARGS, values.toTypedArray())
            }
            if (limit != null) {
                putString(ContentResolver.QUERY_ARG_SQL_SORT_ORDER, requireNotNull(plan).order)
                putInt(ContentResolver.QUERY_ARG_LIMIT, limit)
            }
        }
        val collection = kind.collection(MediaStore.VOLUME_EXTERNAL)
        // Android 10's MediaProvider reads the limit from the collection URI.
        val uri = if (limit != null && Build.VERSION.SDK_INT == 29) {
            collection.buildUpon().appendQueryParameter("limit", limit.toString()).build()
        } else collection
        return resolver.query(uri, columns, args, signal)
            ?.use(read) ?: error("Media provider unavailable")
    }

    private fun Cursor.key(kind: MediaKind) = MediaKey(number(C.DATE_ADDED), number(C._ID)!!, kind.video)

    private fun Cursor.item(kind: MediaKind, key: MediaKey): Map<String, Any?> {
        val volume = string(C.VOLUME_NAME) ?: MediaStore.VOLUME_EXTERNAL
        return mapOf(
            "uri" to ContentUris.withAppendedId(kind.collection(volume), key.id).toString(),
            "id" to key.id, "added" to key.added, "video" to kind.video,
            "name" to string(C.DISPLAY_NAME), "mime" to string(C.MIME_TYPE),
            "modified" to number(C.DATE_MODIFIED), "taken" to number(C.DATE_TAKEN),
            "width" to number(C.WIDTH), "height" to number(C.HEIGHT), "size" to number(C.SIZE),
            "duration" to number(C.DURATION), "orientation" to number(C.ORIENTATION),
            "volume" to volume, "bucket" to string(C.BUCKET_ID), "albumName" to string(C.BUCKET_DISPLAY_NAME)
        )
    }

    private fun Cursor.number(column: String): Long? =
        getColumnIndex(column).takeIf { it >= 0 && !isNull(it) }?.let { getLong(it) }

    private fun Cursor.string(column: String): String? =
        getColumnIndex(column).takeIf { it >= 0 && !isNull(it) }?.let { getString(it) }
}
