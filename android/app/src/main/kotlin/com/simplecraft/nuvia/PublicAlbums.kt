package com.simplecraft.nuvia

import android.app.Activity
import android.content.ContentValues
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.CancellationSignal
import android.os.Handler
import android.provider.DocumentsContract as D
import android.provider.MediaStore
import android.provider.MediaStore.MediaColumns as C
import io.flutter.plugin.common.MethodCall
import io.flutter.plugin.common.MethodChannel
import java.io.InputStream
import java.security.MessageDigest
import java.util.concurrent.Executor

/** Coordinates a single user-initiated operation, including Android's consent screens. */
@Suppress("DEPRECATION")
internal class PublicAlbums(
    private val host: Activity, private val worker: Executor, private val main: Handler,
    private val authorized: () -> Boolean, private val changed: (Collection<Uri?>) -> Unit,
) {
    private val resolver = host.contentResolver
    private val folders = host.getSharedPreferences("public_album_folders", Activity.MODE_PRIVATE)
    private data class Job(val reply: MethodChannel.Result, val request: Int, val signal: CancellationSignal = CancellationSignal())
    private var pending: Job? = null
    private var continuation: ((Intent?) -> Unit)? = null
    private var progress = 0
    private var total = 0
    private data class Source(val uri: Uri, val added: Long?, val generation: Long?)
    private data class Row(val name: String, val path: String, val mime: String, val date: Long?,
                           val size: Long, val modified: Long)

    fun handle(call: MethodCall, reply: MethodChannel.Result) {
        val request = call.argument<Int>("request") ?: return reply.error("invalid", null, null)
        if (call.method == "albumProgress" || call.method == "cancelAlbum") {
            if (pending?.request != request) return reply.success(null)
            if (call.method == "cancelAlbum") pending?.signal?.cancel()
            return reply.success(listOf(progress, total))
        }
        if (pending != null) return reply.error("busy", null, null)
        val job = Job(reply, request)
        pending = job
        progress = 0
        total = 0
        val name = call.argument<String>("name")?.trim()
        val volume = call.argument<String>("volume")
        val path = call.argument<String>("path")
        if (call.method == "createAlbum" || call.method == "renameAlbum") {
            if (name == null || !validName(name)) return finish(job, "invalid")
            if (call.method == "renameAlbum" && (volume == null || !eligible(path))) return finish(job, "unsupported")
            continuation = { data -> run(job) {
                changeFolder(data ?: error("tree"), name, volume, path, job.signal,
                    call.method == "renameAlbum")
                finishOnMain(job, "complete", true)
            } }
            try {
                host.startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT_TREE).addFlags(
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION or
                        Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION), FOLDER_REQUEST)
            } catch (_: RuntimeException) { finish(job, "unsupported") }
            return
        }
        val move = call.method == "moveAlbumMedia"
        val rows = call.argument<List<Map<String, Any?>>>("items").orEmpty()
        val sources = rows.mapNotNull { item ->
            val uri = Uri.parse(item["uri"] as? String ?: return@mapNotNull null)
            val p = uri.pathSegments
            if (uri.scheme != "content" || uri.authority != MediaStore.AUTHORITY || uri.query != null ||
                uri.fragment != null || p.size != 4 || p[0] == "external" || p[1] !in setOf("images", "video") ||
                p[2] != "media" || (p[3].toLongOrNull() ?: 0) <= 0) return@mapNotNull null
            Source(uri, (item["added"] as? Number)?.toLong(), (item["generation"] as? Number)?.toLong())
        }.distinctBy { it.uri }
        if (volume == null || !eligible(path) || sources.size != rows.size || sources.size !in 1..100) {
            return finish(job, "invalid")
        }
        val destination = requireNotNull(path)
        total = sources.size
        val work = { transfer(job, sources, volume, destination, move) }
        if (!move) return work()
        if (Build.VERSION.SDK_INT < 30) return finish(job, "unsupported")
        val candidates = sources.filter { it.uri.pathSegments[0] == volume }
        if (candidates.isEmpty()) return finish(job, "unsupported")
        continuation = { work() }
        try {
            val approval = MediaStore.createWriteRequest(resolver, candidates.map { it.uri })
            host.startIntentSenderForResult(approval.intentSender, MOVE_REQUEST, null, 0, 0, 0)
        } catch (_: Exception) { finish(job, "unsupported") }
    }

    fun activityResult(request: Int, result: Int, data: Intent?) {
        if (request != FOLDER_REQUEST && request != MOVE_REQUEST) return
        val job = pending ?: return
        val next = continuation ?: return
        continuation = null
        if (result != Activity.RESULT_OK || !authorized() || job.signal.isCanceled) finish(job, "cancelled")
        else next(data)
    }

    fun close() {
        val job = pending ?: return
        job.signal.cancel()
        finish(job, "cancelled")
    }

    private fun run(job: Job, action: () -> Unit) {
        worker.execute {
            try {
                job.signal.throwIfCanceled()
                check(authorized())
                action()
            } catch (_: FolderConflict) {
                finishOnMain(job, "conflict", false)
            } catch (_: Uncertain) {
                finishOnMain(job, "unknown", true)
            } catch (_: Exception) {
                finishOnMain(job, if (job.signal.isCanceled) "cancelled" else "failed", false)
            }
        }
    }

    private fun finishOnMain(job: Job, status: String, refresh: Boolean) {
        main.post { finish(job, status, refresh = refresh) }
    }

    private fun finish(job: Job, status: String, confirmed: List<String> = emptyList(),
                       skipped: Int = 0, failed: Int = 0, uncertain: Int = 0, refresh: Boolean = false) {
        if (pending !== job) return
        pending = null
        continuation = null
        job.reply.success(mapOf("status" to status, "confirmed" to confirmed, "skipped" to skipped,
            "failed" to failed, "uncertain" to uncertain,
            "unprocessed" to (total - confirmed.size - skipped - failed - uncertain)))
        if (refresh) changed(if (status == "unknown") listOf(null) else emptyList())
    }

    private class FolderConflict : Exception()
    private class Uncertain : Exception()

    private fun changeFolder(data: Intent, name: String, volume: String?, path: String?,
                             signal: CancellationSignal, rename: Boolean) {
        val tree = data.data ?: error("tree")
        require(tree.authority == "com.android.externalstorage.documents" && D.isTreeUri(tree))
        val parentId = D.getTreeDocumentId(tree)
        val parts = parentId.split(':', limit = 2)
        require(parts.size == 2)
        val parentPath = parts[1].trimEnd('/') + "/"
        val target = parentPath + name + "/"
        require(eligible(target))
        val storage = if (parts[0] == "primary") MediaStore.VOLUME_EXTERNAL_PRIMARY else parts[0].lowercase(java.util.Locale.ROOT)
        val old = if (rename) requireNotNull(path).trimEnd('/') else null
        if (old != null) require(storage == volume && old.substringBeforeLast('/', "") + "/" == parentPath)
        require(storage in MediaStore.getExternalVolumeNames(host))
        val parent = D.buildDocumentUriUsingTree(tree, parentId)
        val children = D.buildChildDocumentsUriUsingTree(tree, parentId)
        val cols = arrayOf(D.Document.COLUMN_DISPLAY_NAME, D.Document.COLUMN_DOCUMENT_ID, D.Document.COLUMN_MIME_TYPE)
        val entries = resolver.query(children, cols, null, null, null, signal)?.use { cursor ->
            buildList<Triple<String, String, String>> {
                while (cursor.moveToNext()) add(Triple(cursor.getString(0), cursor.getString(1), cursor.getString(2)))
            }
        } ?: error("listing")
        if (entries.any { it.first.equals(name, ignoreCase = true) }) throw FolderConflict()
        val flags = data.flags and (Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
        require(flags and Intent.FLAG_GRANT_WRITE_URI_PERMISSION != 0)
        resolver.takePersistableUriPermission(tree, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        signal.throwIfCanceled()
        check(authorized())
        val result = if (old == null) D.createDocument(resolver, parent, D.Document.MIME_TYPE_DIR, name) else {
            val item = entries.singleOrNull { it.first == old.substringAfterLast('/') &&
                it.third == D.Document.MIME_TYPE_DIR && it.second == "${parts[0]}:$old" } ?: error("source")
            D.renameDocument(resolver, D.buildDocumentUriUsingTree(tree, item.second), name)
        } ?: error("folder")
        val documentId = D.getDocumentId(result)
        if (documentId != "${parts[0]}:${target.trimEnd('/')}") throw Uncertain()
        if (!folders.edit().apply {
            if (old != null) remove("$storage:$old/")
            putString("$storage:$target", result.toString())
        }.commit()) throw Uncertain()
    }

    fun includeEmpty(rows: List<Map<String, Any?>>, signal: CancellationSignal): List<Map<String, Any?>> {
        val saved = folders.all
        if (saved.isEmpty()) return rows
        val existing = rows.map { "${it["volume"]}:${it["path"]}" }.toSet()
        val volumes by lazy { MediaStore.getExternalVolumeNames(host) }
        return rows + saved.mapNotNull { (key, value) ->
            signal.throwIfCanceled()
            if (key in existing) return@mapNotNull null
            val path = key.substringAfter(':')
            val volume = key.substringBefore(':')
            if (!eligible(path) || volume !in volumes) return@mapNotNull null
            val real = runCatching {
                resolver.query(Uri.parse(value as String), arrayOf(D.Document.COLUMN_MIME_TYPE), null, null, null, signal)
                    ?.use { it.moveToFirst() && it.getString(0) == D.Document.MIME_TYPE_DIR } == true
            }.getOrDefault(false)
            signal.throwIfCanceled()
            if (!real) null else mapOf("volume" to volume, "path" to path, "bucket" to "path:$path",
                "name" to path.trimEnd('/').substringAfterLast('/'), "count" to 0, "cover" to null)
        }
    }

    private fun transfer(job: Job, sources: List<Source>, volume: String, path: String, move: Boolean) = run(job) {
        val done = mutableListOf<String>()
        val changedRows = linkedSetOf<Uri?>()
        var skipped = 0
        var failed = 0
        var uncertain = 0
        for ((index, source) in sources.withIndex()) {
            if (job.signal.isCanceled || !authorized()) break
            main.post { if (pending === job) progress = index + 1 }
            try {
                val row = read(source, job.signal)
                if ((move && source.uri.pathSegments[0] != volume) ||
                    (source.uri.pathSegments[0] == volume && row.path == path)) {
                    skipped++
                    continue
                }
                require(volume in MediaStore.getExternalVolumeNames(host))
                if (move) {
                    job.signal.throwIfCanceled()
                    check(authorized())
                    val values = ContentValues().apply { put(C.RELATIVE_PATH, path) }
                    val result = try {
                        resolver.update(source.uri, values, VaultMoveStamp.MATCH, arrayOf(
                            source.generation.toString(), row.modified.toString(),
                            source.added.toString(), row.size.toString()))
                    } catch (error: SecurityException) { throw error }
                      catch (_: Exception) { throw Uncertain() }
                    if (result == 0) error("source changed")
                    if (result != 1 || runCatching { read(source, CancellationSignal()).path }.getOrNull() != path)
                        throw Uncertain()
                    changedRows.add(source.uri)
                } else changedRows.add(copy(job, source, row, volume, path))
                done.add(source.uri.toString())
            } catch (_: Uncertain) {
                uncertain++
                changedRows.add(if (move) source.uri else null)
            } catch (_: Exception) {
                if (job.signal.isCanceled) break
                failed++
            }
        }
        main.post {
            if (pending === job) {
                finish(job, if (job.signal.isCanceled) "cancelled" else "transfer", done, skipped, failed, uncertain)
                if (changedRows.isNotEmpty()) changed(changedRows)
            }
        }
    }

    private fun read(source: Source, signal: CancellationSignal): Row {
        val cols = arrayOf(C.DISPLAY_NAME, C.RELATIVE_PATH, C.MIME_TYPE, "datetaken", C.SIZE, C.DATE_ADDED,
            if (Build.VERSION.SDK_INT >= 30) C.GENERATION_ADDED else C.DATE_ADDED,
            if (Build.VERSION.SDK_INT >= 30) C.GENERATION_MODIFIED else C.DATE_MODIFIED)
        return resolver.query(source.uri, cols, null, null, null, signal)?.use {
            check(it.moveToFirst() && source.added != null && it.getLong(5) == source.added &&
                (Build.VERSION.SDK_INT < 30 || (source.generation != null && it.getLong(6) == source.generation)))
            Row(it.getString(0), it.getString(1).orEmpty(), it.getString(2),
                if (it.isNull(3)) null else it.getLong(3), it.getLong(4), it.getLong(7))
        } ?: error("source")
    }

    private fun copy(job: Job, source: Source, row: Row, volume: String, path: String): Uri {
        val kind = if (source.uri.pathSegments[1] == "video") MediaKind.VIDEO else MediaKind.IMAGE
        val values = ContentValues().apply {
            put(C.DISPLAY_NAME, row.name)
            put(C.RELATIVE_PATH, path)
            put(C.MIME_TYPE, row.mime)
            row.date?.let { put("datetaken", it) }
            put(C.IS_PENDING, 1)
        }
        val output = resolver.insert(kind.collection(volume), values) ?: error("insert")
        var publicationStarted = false
        try {
            val original = MediaStore.setRequireOriginal(source.uri)
            val buffer = ByteArray(256 * 1024)
            val digest = resolver.openFileDescriptor(original, "r", job.signal)?.let { descriptor ->
                android.os.ParcelFileDescriptor.AutoCloseInputStream(descriptor).use { from ->
                    val before = android.system.Os.fstat(from.fd)
                    check(android.system.OsConstants.S_ISREG(before.st_mode) && before.st_size == row.size)
                    val streamed = resolver.openOutputStream(output, "w")?.use { to ->
                        hash(from, buffer, job, { size -> to.write(buffer, 0, size) })
                    } ?: error("output")
                    val after = android.system.Os.fstat(from.fd)
                    check(after.st_size == before.st_size && after.st_mtim == before.st_mtim &&
                        after.st_ctim == before.st_ctim)
                    streamed
                }
            } ?: error("input")
            val readBack = resolver.openInputStream(output)?.use { hash(it, buffer, job) } ?: error("verification")
            check(digest.first == row.size && digest.first == readBack.first &&
                MessageDigest.isEqual(digest.second, readBack.second) && read(source, job.signal) == row)
            check(resolver.query(output, arrayOf(C.RELATIVE_PATH, C.IS_PENDING), null, null, null,
                job.signal)?.use { it.moveToFirst() && it.getString(0) == path && it.getInt(1) == 1 } == true)
            job.signal.throwIfCanceled()
            check(authorized())
            publicationStarted = true
            check(resolver.update(output, ContentValues().apply { put(C.IS_PENDING, 0) }, null, null) == 1)
            return output
        } catch (error: Exception) {
            if (publicationStarted) throw Uncertain()
            runCatching { resolver.delete(output, "${C.IS_PENDING}=1", null) }
            throw error
        }
    }

    private fun hash(stream: InputStream, buffer: ByteArray, job: Job, write: (Int) -> Unit = {}): Pair<Long, ByteArray> {
        val hash = MessageDigest.getInstance("SHA-256")
        var count = 0L
        while (true) {
            job.signal.throwIfCanceled()
            check(authorized())
            val size = stream.read(buffer)
            if (size == -1) break
            hash.update(buffer, 0, size)
            write(size)
            count += size
        }
        return count to hash.digest()
    }

    companion object {
        private const val FOLDER_REQUEST = 7850
        private const val MOVE_REQUEST = 7851
        fun validName(name: String): Boolean = name.toByteArray(Charsets.UTF_8).size in 1..120 &&
            !name.startsWith('.') && !name.endsWith('.') && name.none { it.isISOControl() || it in "\\/:*?\"<>|" }
        fun eligible(path: String?): Boolean {
            if (path == null || !path.endsWith('/')) return false
            val components = path.dropLast(1).split('/')
            return components.size >= 2 && components.first() in setOf("DCIM", "Pictures", "Movies") &&
                components.all(::validName)
        }
    }
}
