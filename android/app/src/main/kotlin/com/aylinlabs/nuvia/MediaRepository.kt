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
        after: MediaKey?,
        album: AlbumKey?,
        signal: CancellationSignal
    ): List<Map<String, Any?>> {
        val rows = kinds.flatMap { kind ->
            val columns = baseColumns + metadata + if (kind.video) arrayOf(C.DURATION) else emptyArray()
            query(kind, columns, limit, after, album, signal) { cursor ->
                buildList {
                    while (size < limit && cursor.moveToNext()) {
                        signal.throwIfCanceled()
                        val key = cursor.key(kind)
                        add(key to cursor.item(kind, key))
                    }
                }
            }
        }
        return rows.sortedWith(compareBy(MediaKey.newestFirst) { it.first })
            .take(limit).map { it.second }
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
        after: MediaKey?,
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
        if (after != null) {
            val idCondition = "${C._ID} ${after.continuation(kind)} ?"
            if (after.added == null) {
                clauses += "(${C.DATE_ADDED} IS NULL AND $idCondition)"
                values += after.id.toString()
            } else {
                clauses += "(${C.DATE_ADDED} < ? OR (${C.DATE_ADDED} = ? AND $idCondition) OR ${C.DATE_ADDED} IS NULL)"
                values += listOf(after.added.toString(), after.added.toString(), after.id.toString())
            }
        }
        val args = Bundle().apply {
            if (clauses.isNotEmpty()) {
                putString(ContentResolver.QUERY_ARG_SQL_SELECTION, clauses.joinToString(" AND "))
                putStringArray(ContentResolver.QUERY_ARG_SQL_SELECTION_ARGS, values.toTypedArray())
            }
            if (limit != null) {
                putString(ContentResolver.QUERY_ARG_SQL_SORT_ORDER, "${C.DATE_ADDED} DESC, ${C._ID} DESC")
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
