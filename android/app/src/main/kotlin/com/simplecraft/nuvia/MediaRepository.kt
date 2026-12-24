package com.simplecraft.nuvia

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

internal class MediaRepository(
    private val resolver: ContentResolver,
    private val favorites: FavoriteStore? = null
) {
    private val baseColumns = arrayOf(C._ID, C.DATE_ADDED, C.VOLUME_NAME, C.BUCKET_ID, C.BUCKET_DISPLAY_NAME)
    private val identityColumns = FavoriteIdentity.columns()
    private val metadata = arrayOf(
        C.DISPLAY_NAME, C.MIME_TYPE, C.DATE_TAKEN, C.DATE_MODIFIED, C.WIDTH, C.HEIGHT, C.SIZE, C.ORIENTATION
    ) + thumbnailRevisionColumns()

    private fun thumbnailRevisionColumns() =
        if (Build.VERSION.SDK_INT >= 30) arrayOf(C.GENERATION_MODIFIED) else emptyArray<String>()

    fun page(
        kinds: List<MediaKind>,
        limit: Int,
        after: OrderKey?,
        album: AlbumKey?,
        signal: CancellationSignal,
        sort: GallerySort,
        reverse: Boolean = false,
        inclusive: Boolean = false,
        filter: MediaFilter = MediaFilter(),
        identitiesOnly: Boolean = false,
        section: Selection? = null
    ): List<Map<String, Any?>> {
        val allowed = kinds.filter(filter.type::allows)
        if (!filter.favorites) {
            return orderedPage(allowed, limit, after, album, signal, sort, reverse, inclusive, filter, identitiesOnly, section)
        }

        val comparator = sort.order(reverse)
        var result = emptyList<Map<String, Any?>>()
        favorites?.forEachBatch { entries ->
            signal.throwIfCanceled()
            val batch = orderedPage(allowed, limit, after, album, signal, sort, reverse, inclusive, filter, identitiesOnly, section, entries)
            result = (result + batch).sortedWith(compareBy(comparator) {
                OrderKey(it["orderValue"], it.getValue("id") as Long, it.getValue("video") as Boolean)
            }).take(limit)
        }
        return result
    }

    private fun orderedPage(
        kinds: List<MediaKind>, limit: Int, after: OrderKey?, album: AlbumKey?,
        signal: CancellationSignal, sort: GallerySort, reverse: Boolean, inclusive: Boolean,
        filter: MediaFilter, identitiesOnly: Boolean, section: Selection?,
        favoriteBatch: List<FavoriteIdentity>? = null
    ): List<Map<String, Any?>> {
        val order = sort.order(reverse)
        val (valued, missing) = sort.parts().partition { it.column != null }
        fun load(parts: List<SortPart>, count: Int): List<Map<String, Any?>> {
            val candidates = kinds.flatMap kindQuery@ { kind ->
                val entries = favoriteBatch?.filter { it.video == kind.video }
                if (entries?.isEmpty() == true) return@kindQuery emptyList()
                val restrictions = filter.selection(kind.video) + listOfNotNull(section, entries?.let(::favoriteSelection))
                val columns = if (identitiesOnly) identityColumns else
                    (baseColumns + identityColumns + metadata + if (kind.video) arrayOf(C.DURATION) else emptyArray()).distinct().toTypedArray()
                parts.flatMap partQuery@ { part ->
                    val plan = sort.plan(part, after, kind.video, reverse, inclusive)
                        ?: return@partQuery emptyList()
                    query(kind, columns, count, plan, album, signal, restrictions) { cursor ->
                        buildList {
                            while (size < count && cursor.moveToNext()) {
                                signal.throwIfCanceled()
                                val value = part.column?.let {
                                    if (part.name) cursor.string(it) else cursor.number(it)?.times(part.divisor)
                                }
                                val key = OrderKey(value, cursor.number(C._ID)!!, kind.video)
                                val item = if (identitiesOnly) cursor.identityItem(kind) else cursor.item(kind, cursor.key(kind))
                                add(key to (item + ("orderValue" to value)))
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
        signal: CancellationSignal, sort: GallerySort, filter: MediaFilter = MediaFilter()
    ): Map<String, List<Map<String, Any?>>> {
        val previous = page(kinds, limit, pivot, album, signal, sort, reverse = true, filter = filter)
        val following = page(kinds, limit, pivot, album, signal, sort, inclusive = true, filter = filter)
        return mapOf("before" to previous, "after" to following)
    }

    fun albums(kinds: List<MediaKind>, signal: CancellationSignal, unnamedAlbum: String): List<Map<String, Any?>> {
        data class Bucket(val name: String, var path: String?, var count: Int, var newest: MediaKey, var cover: Map<String, Any?>)
        val buckets = mutableMapOf<AlbumKey, Bucket>()
        val columns = baseColumns + arrayOf(C.DISPLAY_NAME, C.MIME_TYPE, C.DATE_MODIFIED, C.RELATIVE_PATH, C.SIZE) + thumbnailRevisionColumns()
        for (kind in kinds) {
            query(kind, columns, null, null, null, signal) { cursor ->
                val volumeColumn = cursor.getColumnIndex(C.VOLUME_NAME)
                val bucketColumn = cursor.getColumnIndex(C.BUCKET_ID)
                val pathColumn = cursor.getColumnIndex(C.RELATIVE_PATH)
                val addedColumn = cursor.getColumnIndexOrThrow(C.DATE_ADDED)
                val idColumn = cursor.getColumnIndexOrThrow(C._ID)
                while (cursor.moveToNext()) {
                    signal.throwIfCanceled()
                    val key = MediaKey(if (cursor.isNull(addedColumn)) null else cursor.getLong(addedColumn),
                        cursor.getLong(idColumn), kind.video)
                    val album = AlbumKey(
                        cursor.string(volumeColumn) ?: MediaStore.VOLUME_EXTERNAL, cursor.string(bucketColumn))
                    val path = cursor.string(pathColumn)
                    val existing = buckets[album]
                    if (existing == null) {
                        val name = cursor.string(C.BUCKET_DISPLAY_NAME)?.takeIf { it.isNotBlank() } ?: unnamedAlbum
                        buckets[album] = Bucket(name, path, 1, key, cursor.item(kind, key))
                    } else {
                        if (existing.path != path) existing.path = null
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
            mapOf("volume" to album.volume, "bucket" to album.bucket, "name" to bucket.name, "count" to bucket.count, "cover" to bucket.cover,
                "path" to bucket.path?.takeIf(PublicAlbums::eligible))
        }
    }

    private fun <T> query(
        kind: MediaKind,
        columns: Array<String>,
        limit: Int?,
        plan: QueryOrder?,
        album: AlbumKey?,
        signal: CancellationSignal,
        restrictions: List<Selection> = emptyList(),
        includeTrashed: Boolean = false,
        read: (Cursor) -> T
    ): T {
        val clauses = mutableListOf<String>()
        val values = mutableListOf<String>()
        if (album != null) {
            clauses += "${C.VOLUME_NAME} = ?"
            values += album.volume
            if (album.bucket == null) {
                clauses += "${C.BUCKET_ID} IS NULL"
            } else if (album.bucket.startsWith("path:")) {
                clauses += "${C.RELATIVE_PATH} = ?"
                values += album.bucket.removePrefix("path:")
            } else {
                clauses += "${C.BUCKET_ID} = ?"
                values += album.bucket
            }
        }
        if (plan != null) {
            clauses += "(${plan.filter})"
            values += plan.args
        }
        for (restriction in restrictions) {
            clauses += "(${restriction.sql})"
            values += restriction.args
        }
        val args = Bundle().apply {
            if (includeTrashed && Build.VERSION.SDK_INT >= 30) {
                putInt(MediaStore.QUERY_ARG_MATCH_TRASHED, MediaStore.MATCH_INCLUDE)
            }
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

    fun favoriteIdentity(uri: Uri, signal: CancellationSignal): FavoriteIdentity? =
        viewerIdentity(uri, signal, withName = false)?.first

    fun viewerIdentity(uri: Uri, signal: CancellationSignal, withName: Boolean): Pair<FavoriteIdentity, String?>? {
        val identity = FavoriteIdentity.columns()
        val columns = if (withName) identity + C.DISPLAY_NAME else identity
        return resolver.query(uri, columns, Bundle(), signal)?.use {
            if (!it.moveToFirst()) null
            else FavoriteIdentity.read(uri.toString(), it) to if (withName) it.string(C.DISPLAY_NAME) else null
        }
    }

    fun reconcileFavorites(mounted: Set<String>, signal: CancellationSignal) {
        val store = favorites ?: return
        store.forEachBatch { batch ->
            signal.throwIfCanceled()
            for (kind in MediaKind.values()) {
                val eligible = batch.filter { it.video == kind.video && it.volume in mounted }
                if (eligible.isEmpty()) continue
                val present = query(
                    kind, FavoriteIdentity.columns(), null, null, null, signal, listOf(favoriteSelection(eligible))
                ) { cursor ->
                    val index = cursor.getColumnIndexOrThrow(C._ID)
                    val volume = cursor.getColumnIndexOrThrow(C.VOLUME_NAME)
                    buildSet {
                        while (cursor.moveToNext()) {
                            val uri = ContentUris.withAppendedId(kind.collection(cursor.getString(volume)), cursor.getLong(index))
                            add(FavoriteIdentity.read(uri.toString(), cursor))
                        }
                    }
                }
                signal.throwIfCanceled()
                (eligible - present).forEach(store::forget)
            }
        }
    }

    /** Resolve exact creation identities through the currently authorized MediaStore collections. */
    fun batchStatus(
        kinds: List<MediaKind>, identities: List<FavoriteIdentity>, signal: CancellationSignal,
        includeTrashed: Boolean = false
    ): Map<FavoriteIdentity, Boolean> = buildMap {
        val columns = if (includeTrashed && Build.VERSION.SDK_INT >= 30) {
            identityColumns + C.IS_TRASHED
        } else identityColumns
        for (kind in kinds) {
            identities.filter { it.video == kind.video }.chunked(64).forEach { batch ->
                query(kind, columns, null, null, null, signal, listOf(favoriteSelection(batch)), includeTrashed) { cursor ->
                    while (cursor.moveToNext()) {
                        signal.throwIfCanceled()
                        val identity = cursor.identity(kind)
                        put(identity, cursor.number(C.IS_TRASHED) == 1L)
                    }
                }
            }
        }
    }

    private fun favoriteSelection(entries: List<FavoriteIdentity>): Selection {
        val args = mutableListOf<String>()
        fun match(column: String, value: Long?): String {
            if (value == null) return "$column IS NULL"
            args += value.toString()
            return "$column = ?"
        }
        val clauses = entries.map { item ->
            args += listOf(item.volume, item.id.toString())
            val added = match(C.DATE_ADDED, item.added)
            val generation = if (Build.VERSION.SDK_INT >= 30) " AND ${match(C.GENERATION_ADDED, item.generation)}" else ""
            "(${C.VOLUME_NAME} = ? AND ${C._ID} = ? AND $added$generation)"
        }
        return Selection(clauses.joinToString(" OR ", "(", ")"), args)
    }

    private fun Cursor.identity(kind: MediaKind): FavoriteIdentity {
        val volume = string(C.VOLUME_NAME) ?: MediaStore.VOLUME_EXTERNAL
        val uri = ContentUris.withAppendedId(kind.collection(volume), number(C._ID)!!)
        return FavoriteIdentity.read(uri.toString(), this)
    }

    private fun Cursor.identityItem(kind: MediaKind): Map<String, Any?> {
        val item = identity(kind)
        return mapOf("uri" to item.uri, "added" to item.added, "generation" to item.generation,
            "id" to number(C._ID), "video" to kind.video)
    }

    private fun Cursor.key(kind: MediaKind) = MediaKey(number(C.DATE_ADDED), number(C._ID)!!, kind.video)

    private fun Cursor.item(kind: MediaKind, key: MediaKey): Map<String, Any?> {
        val volume = string(C.VOLUME_NAME) ?: MediaStore.VOLUME_EXTERNAL
        return mapOf(
            "uri" to ContentUris.withAppendedId(kind.collection(volume), key.id).toString(),
            "id" to key.id, "added" to key.added, "video" to kind.video,
            "generation" to number(C.GENERATION_ADDED), "generationModified" to number(C.GENERATION_MODIFIED),
            "name" to string(C.DISPLAY_NAME), "mime" to string(C.MIME_TYPE),
            "modified" to number(C.DATE_MODIFIED), "taken" to number(C.DATE_TAKEN),
            "width" to number(C.WIDTH), "height" to number(C.HEIGHT), "size" to number(C.SIZE),
            "duration" to number(C.DURATION), "orientation" to number(C.ORIENTATION),
            "volume" to volume, "bucket" to string(C.BUCKET_ID), "albumName" to string(C.BUCKET_DISPLAY_NAME)
        )
    }

    private fun Cursor.number(column: String): Long? =
        getColumnIndex(column).takeIf { it >= 0 && !isNull(it) }?.let { getLong(it) }

    private fun Cursor.string(column: String): String? = string(getColumnIndex(column))

    private fun Cursor.string(index: Int): String? =
        if (index >= 0 && !isNull(index)) getString(index) else null
}
