package com.simplecraft.nuvia

import android.content.ContentResolver
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import android.os.Environment
import android.os.ParcelFileDescriptor
import android.os.StatFs
import android.provider.DocumentsContract
import android.provider.MediaStore
import android.provider.MediaStore.MediaColumns as C
import android.system.Os
import android.system.OsConstants
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.security.MessageDigest
import java.util.UUID

/** MediaStore boundary. No media decode, private media or absolute media paths. */
internal class PublicBackupMedia(private val context: Context, private val signal: CancellationSignal) {
    private val resolver = context.contentResolver
    private val favorites = FavoriteStore.get(context)
    private val journal = context.getSharedPreferences(JOURNAL, Context.MODE_PRIVATE)
    private val buffer = ByteArray(PublicBackupArchive.BUFFER)
    private val live = "${C.IS_PENDING}=0" + if (Build.VERSION.SDK_INT >= 30) " AND ${C.IS_TRASHED}=0" else ""
    private val ownedPending = "${C.IS_PENDING}=1 AND ${C.OWNER_PACKAGE_NAME}=? AND ${C.DISPLAY_NAME} LIKE ?"
    private val columns = arrayOf(C._ID, C.VOLUME_NAME, C.DISPLAY_NAME, C.RELATIVE_PATH, C.MIME_TYPE,
        C.SIZE, "datetaken", C.DATE_MODIFIED, C.DATE_ADDED) + if (Build.VERSION.SDK_INT >= 30)
        arrayOf(C.GENERATION_ADDED, C.GENERATION_MODIFIED) else emptyArray()

    data class Row(val uri: Uri, val identity: FavoriteIdentity, val name: String,
                   val folder: String, val mime: String, val size: Long, val taken: Long,
                   val modified: Long, val generation: Long?) {
        val album get() = Album(identity.volume, folder)
        fun item(media: Boolean, favorite: Boolean) =
            PublicBackupArchive.Item(name, folder, mime, taken, size, media, favorite)
    }

    data class Album(val volume: String, val path: String) {
        val title get() = path.trimEnd('/').substringAfterLast('/')
    }

    data class Inventory(val rows: List<Row>, val albums: List<Album>, val unsupported: Int)
    data class Selection(val media: Boolean, val albums: Set<Album>?, val favorites: Boolean, val preferences: Boolean)
    data class Plan(val manifest: PublicBackupArchive.Manifest, val rows: List<Row>)
    data class Match(val identity: FavoriteIdentity?, val ambiguous: Boolean, val row: Row? = null)

    fun inventory(check: () -> Unit): Inventory {
        val rows = ArrayList<Row>()
        var unsupported = 0
        for (video in listOf(false, true)) {
            val source = collection(MediaStore.VOLUME_EXTERNAL, video)
            resolver.query(source, columns, live, null, null, signal)?.use { cursor ->
                while (cursor.moveToNext()) {
                    check()
                    if (rows.size >= PublicBackupArchive.MAX_ROWS) throw BackupLimit()
                    val row = cursor.row(video)
                    if (row == null) unsupported++ else rows.add(row)
                }
            } ?: throw IOException("Media inventory unavailable")
        }
        val albums = rows.mapTo(linkedSetOf(), Row::album)
        val volumes = MediaStore.getExternalVolumeNames(context)
        val folders = context.getSharedPreferences("public_album_folders", Context.MODE_PRIVATE)
        for ((key, value) in folders.all) {
            check()
            val volume = key.substringBefore(':')
            val path = key.substringAfter(':')
            if (volume !in volumes || !PublicBackupArchive.folderValid(path) || value !is String) continue
            val exists = runCatching {
                resolver.query(Uri.parse(value), arrayOf(DocumentsContract.Document.COLUMN_MIME_TYPE),
                    null, null, null, signal)?.use {
                    it.moveToFirst() && it.getString(0) == DocumentsContract.Document.MIME_TYPE_DIR
                } == true
            }.getOrDefault(false)
            if (exists) albums.add(Album(volume, path))
        }
        if (albums.size > PublicBackupArchive.MAX_ALBUMS) throw BackupLimit()
        return Inventory(rows, albums.sortedBy { it.path.lowercase(java.util.Locale.ROOT) }, unsupported)
    }

    fun plan(inventory: Inventory, selection: Selection, snapshot: Boolean = true): Plan {
        val favoriteIds = if (selection.favorites)
            inventory.rows.chunked(128).flatMapTo(HashSet()) { batch ->
                signal.throwIfCanceled()
                favorites.matching(batch.map(Row::identity))
            }
        else emptySet()
        val rows = mutableListOf<Row>()
        val items = mutableListOf<PublicBackupArchive.Item>()
        for (row in inventory.rows) {
            signal.throwIfCanceled()
            val media = selection.media && (selection.albums == null || row.album in selection.albums)
            val favorite = row.identity in favoriteIds
            if (media || favorite) {
                rows.add(row)
                items.add(row.item(media, favorite))
            }
        }
        val albums = if (selection.media) inventory.albums.filter { selection.albums == null || it in selection.albums }
            .map(Album::path).distinct() else emptyList()
        val scope = (if (selection.media) PublicBackupArchive.MEDIA else 0) or
            (if (selection.favorites) PublicBackupArchive.FAVORITES else 0) or
            (if (selection.preferences) PublicBackupArchive.PREFERENCES else 0)
        val prefs = if (snapshot && selection.preferences) PublicBackupPreferences.capture(context) else emptyMap()
        PublicBackupPreferences.validate(prefs)
        return Plan(PublicBackupArchive.Manifest(UUID.randomUUID(), System.currentTimeMillis(),
            scope, albums, items, prefs).also(PublicBackupArchive::validate), rows)
    }

    fun stillMatches(row: Row) = reload(row.uri, row.identity.video) == row

    fun readOriginal(row: Row, output: OutputStream?, check: () -> Unit, progress: (Long) -> Unit): ByteArray {
        if (reload(row.uri, row.identity.video) != row) throw BackupSourceChanged()
        val descriptor = resolver.openAssetFileDescriptor(MediaStore.setRequireOriginal(row.uri), "r", signal)
            ?: throw IOException("Original media is unavailable")
        val before = stamp(descriptor.fileDescriptor)
        val result = try {
            descriptor.createInputStream().use { input ->
                val digest = transfer(input, output, row.size, check, progress)
                if (before != null && before != stamp(descriptor.fileDescriptor)) {
                    digest.fill(0)
                    throw BackupSourceChanged()
                }
                digest
            }
        } catch (failure: Exception) {
            runCatching { descriptor.close() }
            throw failure
        }
        if (reload(row.uri, row.identity.video) != row) {
            result.fill(0)
            throw BackupSourceChanged()
        }
        return result
    }

    fun requireUnchanged(rows: List<Row>, check: () -> Unit) {
        for (row in rows) {
            check()
            if (reload(row.uri, row.identity.video) != row) throw BackupSourceChanged()
        }
    }

    fun checkRestoreSpace(bytes: Long) {
        val available = runCatching { StatFs(Environment.getExternalStorageDirectory().path).availableBytes }.getOrNull()
        if (available != null && bytes > available) throw BackupNoSpace()
    }

    fun pendingPrefix(): String {
        check(journal.getString("pendingPrefix", null) == null)
        val prefix = "nuvia-backup-${UUID.randomUUID()}-"
        check(journal.edit().putString("pendingPrefix", prefix).commit())
        return prefix
    }

    fun cleanup() {
        val prefix = journal.getString("pendingPrefix", null) ?: return
        require(prefix.matches(Regex("nuvia-backup-[0-9a-f-]{36}-")))
        val args = arrayOf(context.packageName, "$prefix%")
        var clean = true
        for (video in listOf(false, true)) {
            val source = collection(MediaStore.VOLUME_EXTERNAL_PRIMARY, video)
            val fields = arrayOf(C._ID, C.DISPLAY_NAME)
            val cursor = if (Build.VERSION.SDK_INT >= 30) resolver.query(source, fields, Bundle().apply {
                putInt(MediaStore.QUERY_ARG_MATCH_PENDING, MediaStore.MATCH_INCLUDE)
                putString(ContentResolver.QUERY_ARG_SQL_SELECTION, ownedPending)
                putStringArray(ContentResolver.QUERY_ARG_SQL_SELECTION_ARGS, args)
            }, null) else {
                @Suppress("DEPRECATION")
                resolver.query(MediaStore.setIncludePending(source), fields, ownedPending, args, null)
            }
            cursor?.use {
                while (it.moveToNext()) {
                    if (it.getString(1)?.startsWith(prefix) != true) continue
                    val uri = ContentUris.withAppendedId(source, it.getLong(0))
                    if (resolver.delete(uri, ownedPending, args) != 1) clean = false
                }
            } ?: throw IOException("Pending items could not be inspected")
        }
        if (!clean || !journal.edit().remove("pendingPrefix").commit()) throw IOException("Pending cleanup incomplete")
    }

    fun stage(prefix: String, index: Int, item: PublicBackupArchive.Item, input: InputStream,
              check: () -> Unit, progress: (Long) -> Unit): Uri {
        check()
        val extension = item.name.substringAfterLast('.', "").takeIf { it.matches(Regex("[A-Za-z0-9]{1,16}")) }
        val uri = resolver.insert(collection(MediaStore.VOLUME_EXTERNAL_PRIMARY, item.video), ContentValues().apply {
            put(C.DISPLAY_NAME, prefix + index + (extension?.let { ".$it" } ?: ""))
            put(C.RELATIVE_PATH, restoreFolder(item))
            put(C.MIME_TYPE, item.mime)
            if (item.taken > 0) put("datetaken", item.taken)
            put(C.IS_PENDING, 1)
        }) ?: throw IOException("Cannot stage media")
        val descriptor = resolver.openFileDescriptor(uri, "w", signal) ?: throw IOException("Cannot open pending media")
        ParcelFileDescriptor.AutoCloseOutputStream(descriptor).use { out ->
            transfer(input, out, item.size, check, progress).fill(0)
            out.flush()
            descriptor.fileDescriptor.sync()
        }
        return uri
    }

    fun verifyPending(uri: Uri, item: PublicBackupArchive.Item, expected: ByteArray, check: () -> Unit) {
        val descriptor = resolver.openFileDescriptor(uri, "r", signal) ?: throw IOException("Pending media unavailable")
        val digest = ParcelFileDescriptor.AutoCloseInputStream(descriptor).use {
            transfer(it, null, item.size, check) {}
        }
        try {
            if (!MessageDigest.isEqual(expected, digest)) throw IOException("Pending media digest mismatch")
        } finally { digest.fill(0) }
    }

    fun identical(item: PublicBackupArchive.Item, expected: ByteArray, sameName: Boolean, check: () -> Unit): Match {
        val source = collection(MediaStore.VOLUME_EXTERNAL, item.video)
        val where = "$live AND ${C.SIZE}=? AND ${C.MIME_TYPE}=?" +
            if (sameName) " AND ${C.DISPLAY_NAME}=? AND ${C.RELATIVE_PATH}=?" else ""
        val args = mutableListOf(item.size.toString(), item.mime)
        if (sameName) args += listOf(item.name, restoreFolder(item))
        var winner: Row? = null
        var count = 0
        var unreadable = false
        resolver.query(source, columns, where, args.toTypedArray(), null, signal)?.use { cursor ->
            while (cursor.moveToNext()) {
                check()
                if (++count > 64) return Match(null, true)
                val row = cursor.row(item.video) ?: continue
                val digest = try { readOriginal(row, null, check) {} } catch (_: Exception) {
                    check()
                    unreadable = true
                    continue
                }
                val equal = MessageDigest.isEqual(digest, expected)
                digest.fill(0)
                if (equal && winner != null) return Match(null, true)
                if (equal) winner = row
            }
        } ?: return Match(null, true)
        return if (unreadable && !sameName) Match(null, true) else Match(winner?.identity, false, winner)
    }

    fun dropPending(uri: Uri, prefix: String) {
        if (resolver.delete(uri, ownedPending, arrayOf(context.packageName, "$prefix%")) != 1)
            throw IOException("Pending row could not be removed")
    }

    fun publish(uri: Uri, prefix: String, name: String): FavoriteIdentity {
        val values = ContentValues().apply { put(C.DISPLAY_NAME, name); put(C.IS_PENDING, 0) }
        if (resolver.update(uri, values, ownedPending, arrayOf(context.packageName, "$prefix%")) != 1)
            throw IOException("Media publication uncertain")
        return reload(uri, uri.pathSegments[1] == "video")?.identity
            ?: throw IOException("Published item could not be confirmed")
    }

    fun uniqueName(item: PublicBackupArchive.Item, check: () -> Unit): String {
        val source = collection(MediaStore.VOLUME_EXTERNAL_PRIMARY, item.video)
        for (index in 0..999) {
            check()
            val name = if (index == 0) item.name else suffixed(item.name, index)
            val present = resolver.query(source, arrayOf(C._ID), "${C.RELATIVE_PATH}=? AND ${C.DISPLAY_NAME}=?",
                arrayOf(restoreFolder(item), name), null, signal)?.use { it.moveToFirst() } ?: true
            if (!present) return name
        }
        throw IOException("Could not choose a unique filename")
    }

    fun restoreFavorite(identity: FavoriteIdentity, expected: Row?): Boolean {
        val row = reload(Uri.parse(identity.uri), identity.video) ?: return false
        if (row.identity != identity || (expected != null && row != expected)) return false
        favorites.set(identity, true)
        return favorites.contains(identity)
    }

    fun transfer(input: InputStream, out: OutputStream?, length: Long, check: () -> Unit,
                 progress: (Long) -> Unit): ByteArray {
        val digest = MessageDigest.getInstance("SHA-256")
        var count = 0L
        try {
            while (count < length) {
                check()
                val n = input.read(buffer, 0, minOf(length - count, buffer.size.toLong()).toInt())
                if (n <= 0) throw BackupSourceChanged()
                out?.write(buffer, 0, n)
                digest.update(buffer, 0, n)
                count += n
                progress(n.toLong())
            }
            if (input.read() != -1) throw BackupSourceChanged()
            return digest.digest()
        } finally { buffer.fill(0) }
    }

    private data class Stamp(val device: Long, val inode: Long, val size: Long, val second: Long, val nanos: Long)

    private fun stamp(fd: java.io.FileDescriptor): Stamp? = runCatching {
        val stat = Os.fstat(fd)
        if (OsConstants.S_ISREG(stat.st_mode)) Stamp(stat.st_dev, stat.st_ino, stat.st_size,
            stat.st_mtim.tv_sec, stat.st_mtim.tv_nsec) else null
    }.getOrNull()

    private fun reload(uri: Uri, video: Boolean): Row? =
        resolver.query(uri, columns, live, null, null, signal)?.use {
            if (it.moveToFirst()) it.row(video) else null
        }

    private fun Cursor.row(video: Boolean): Row? {
        val volume = getString(1) ?: return null
        val uri = ContentUris.withAppendedId(collection(volume, video), getLong(0))
        val name = getString(2) ?: return null
        val folder = getString(3) ?: return null
        val mime = getString(4) ?: return null
        val size = getLong(5)
        if (!PublicBackupArchive.nameValid(name) || !PublicBackupArchive.folderValid(folder) ||
            size <= 0 || !mime.startsWith(if (video) "video/" else "image/")) return null
        return Row(uri, FavoriteIdentity.read(uri.toString(), this), name, folder, mime, size, getLong(6).coerceAtLeast(0),
            getLong(7), if (Build.VERSION.SDK_INT >= 30) getLong(10) else null)
    }

    private fun collection(volume: String, video: Boolean): Uri =
        if (video) MediaStore.Video.Media.getContentUri(volume) else MediaStore.Images.Media.getContentUri(volume)

    companion object {
        private const val JOURNAL = "public_backup_restore"

        fun hasPending(context: Context) = context.getSharedPreferences(JOURNAL, Context.MODE_PRIVATE)
            .contains("pendingPrefix")

        fun restoreFolder(item: PublicBackupArchive.Item): String {
            val root = item.folder.substringBefore('/')
            if (root == "DCIM" || (item.video && root == "Movies") || (!item.video && root == "Pictures"))
                return item.folder
            return (if (item.video) "Movies/" else "Pictures/") + item.folder
        }

        fun suffixed(name: String, index: Int): String {
            val dot = name.lastIndexOf('.').takeIf { it > 0 && name.length - it <= 17 } ?: name.length
            val suffix = " ($index)" + name.substring(dot)
            var end = dot
            while (end > 0 && (name.substring(0, end) + suffix).toByteArray(Charsets.UTF_8).size > 255) {
                end = Character.offsetByCodePoints(name, end, -1)
            }
            return name.substring(0, end) + suffix
        }
    }
}

internal class BackupSourceChanged : IOException()
internal class BackupNoSpace : IOException()
internal class BackupLimit : IOException()
