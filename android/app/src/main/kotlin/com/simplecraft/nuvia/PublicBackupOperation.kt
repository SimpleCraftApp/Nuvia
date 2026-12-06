package com.simplecraft.nuvia

import android.content.Context
import android.net.Uri
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.security.DigestInputStream
import java.security.DigestOutputStream
import java.security.MessageDigest

internal interface PublicBackupDocument {
    fun read(): InputStream
    fun write(requiredBytes: Long): OutputStream
}

internal class SafPublicBackupDocument(
    private val context: Context, private val uri: Uri, private val signal: CancellationSignal,
) : PublicBackupDocument {
    private val resolver = context.contentResolver
    @Volatile private var active: ParcelFileDescriptor? = null

    init {
        signal.setOnCancelListener { runCatching { active?.close() } }
    }

    private fun open(mode: String): ParcelFileDescriptor {
        val descriptor = resolver.openFileDescriptor(uri, mode, signal) ?: throw IOException("Document unavailable")
        active = descriptor
        if (signal.isCanceled) {
            descriptor.close()
            signal.throwIfCanceled()
        }
        return descriptor
    }

    val filename: String? get() =
        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null, signal)
            ?.use { if (it.moveToFirst()) it.getString(0) else null }

    val location: String? get() = uri.authority?.let {
        context.packageManager.resolveContentProvider(it, 0)?.loadLabel(context.packageManager)?.toString()
    }

    override fun read(): InputStream = ParcelFileDescriptor.AutoCloseInputStream(
        open("r"))

    override fun write(requiredBytes: Long): OutputStream {
        val descriptor = open("rw")
        val out = emptyBackupOutput(descriptor)
        try {
            val free = runCatching {
                val stat = android.system.Os.fstatvfs(descriptor.fileDescriptor)
                Math.multiplyExact(stat.f_bavail, stat.f_frsize)
            }.getOrNull()
            if (free != null && requiredBytes > free) throw BackupNoSpace()
            return object : OutputStream() {
                private var closed = false
                override fun write(value: Int) = out.write(value)
                override fun write(data: ByteArray, off: Int, len: Int) = out.write(data, off, len)
                override fun flush() = out.flush()
                override fun close() {
                    if (closed) return
                    closed = true
                    try {
                        out.flush()
                        descriptor.fileDescriptor.sync()
                    } finally { out.close() }
                }
            }
        } catch (failure: Exception) {
            out.close()
            throw failure
        }
    }
}

internal class PublicBackupOperation(
    private val context: Context,
    private val media: PublicBackupMedia,
    private val check: () -> Unit,
    private val progress: (Stage, Long, Long, Int, Int) -> Unit,
) {
    enum class Stage { PREPARING, ENCRYPTING, WRITING, VERIFYING, DESTINATION, RESTORING, SETTINGS, FINALIZING }

    data class Verified(val manifest: PublicBackupArchive.Manifest, val fingerprint: ByteArray)
    data class Receipt(
        var published: Int = 0,
        var identical: Int = 0,
        var favorites: Int = 0,
        var unmatched: Int = 0,
        var ambiguous: Int = 0,
        var preferences: Int = 0,
        var emptyAlbums: Int = 0,
        var uncertain: Boolean = false,
    ) {
        val hasChanges get() = published > 0 || favorites > 0 || preferences > 0 || uncertain
    }

    fun create(document: PublicBackupDocument, plan: PublicBackupMedia.Plan, secret: CharArray,
               mode: BackupUnlock): PublicBackupArchive.Manifest {
        val manifest = plan.manifest
        var bytes = 0L
        val total = manifest.items.sumOf { it.size }
        progress(Stage.PREPARING, 0, 0, 0, 0)
        val fingerprint = MessageDigest.getInstance("SHA-256")
        document.write(manifest.mediaBytes).use { out ->
            progress(Stage.WRITING, 0, total, 0, manifest.items.size)
            PublicBackupArchive.write(DigestOutputStream(out, fingerprint), secret, mode, manifest, check) { index, item, body ->
                media.readOriginal(plan.rows[index], body.takeIf { item.media }, check) { n ->
                    bytes += n
                    progress(Stage.ENCRYPTING, bytes, total, index, manifest.items.size)
                }
            }
        }
        val verified = verify(document, secret)
        if (verified.manifest != manifest || !MessageDigest.isEqual(fingerprint.digest(), verified.fingerprint))
            throw IOException("Saved archive differs from the archive written")
        progress(Stage.FINALIZING, 0, 0, 0, 0)
        media.requireUnchanged(plan.rows, check)
        return manifest
    }

    fun verify(document: PublicBackupDocument, secret: CharArray): Verified {
        progress(Stage.VERIFYING, 0, 0, 0, 0)
        var bytes = 0L
        var total = 0L
        var count = 0
        val fingerprint = MessageDigest.getInstance("SHA-256")
        val manifest = document.read().use { input ->
            PublicBackupArchive.read(DigestInputStream(input, fingerprint), secret, check, prepare = {
                PublicBackupPreferences.validate(it.preferences)
                total = it.mediaBytes
                count = it.items.size
            }, payload = { index, item, body ->
                if (item.media) media.transfer(body, null, item.size, check) { n ->
                    bytes += n
                    progress(Stage.VERIFYING, bytes, total, index, count)
                }.fill(0)
            }, digestRead = { index, _, _ ->
                progress(Stage.VERIFYING, bytes, total, index + 1, count)
            })
        }
        return Verified(manifest, fingerprint.digest())
    }

    fun restore(document: PublicBackupDocument, secret: CharArray, verified: Verified,
                scope: Int, receipt: Receipt, checkpoint: (Receipt) -> Unit) {
        val manifest = verified.manifest
        require(scope != 0 && scope and manifest.scope == scope)
        val restoreMedia = scope and PublicBackupArchive.MEDIA != 0
        val restoreFavorites = scope and PublicBackupArchive.FAVORITES != 0
        val restorePreferences = scope and PublicBackupArchive.PREFERENCES != 0
        val preferences = PublicBackupPreferences.validate(manifest.preferences)
        val current = MessageDigest.getInstance("SHA-256")
        val staged = HashMap<Int, Uri>()
        val match = HashMap<Int, PublicBackupMedia.Match>()
        var bytes = 0L
        var items = 0
        progress(Stage.DESTINATION, 0, 0, 0, 0)
        media.cleanup()
        if (restoreMedia) media.checkRestoreSpace(manifest.mediaBytes)
        val prefix = if (restoreMedia) media.pendingPrefix() else null
        try {
            // Authenticate this entire second read before publishing any staged MediaStore row.
            document.read().use { input ->
                PublicBackupArchive.read(DigestInputStream(input, current), secret, check,
                    prepare = { require(it == manifest) },
                    payload = { index, item, body ->
                        if (restoreMedia && item.media) {
                            staged[index] = media.stage(requireNotNull(prefix), index, item, body, check) { n ->
                                bytes += n
                                progress(Stage.RESTORING, bytes, manifest.mediaBytes, items, manifest.mediaCount)
                            }
                            items++
                            progress(Stage.RESTORING, bytes, manifest.mediaBytes, items, manifest.mediaCount)
                        } else if (item.media) {
                            media.transfer(body, null, item.size, check) { n ->
                                bytes += n
                                progress(Stage.VERIFYING, bytes, manifest.mediaBytes, items, manifest.mediaCount)
                            }.fill(0)
                            items++
                        }
                    }, digestRead = { index, item, digest ->
                        val pending = staged[index]
                        if (pending != null) {
                            media.verifyPending(pending, item, digest, check)
                            val existing = media.identical(item, digest, sameName = true, check)
                            if (existing.identity != null) match[index] = existing
                        } else if (restoreFavorites && item.favorite) {
                            match[index] = media.identical(item, digest, sameName = false, check)
                        }
                    })
            }
            if (!MessageDigest.isEqual(current.digest(), verified.fingerprint))
                throw IOException("Selected archive changed after checking")
            progress(Stage.FINALIZING, 0, 0, 0, 0)
            for ((index, item) in manifest.items.withIndex()) {
                check()
                val uri = staged[index] ?: continue
                val existing = match[index]?.row
                if (existing != null && media.stillMatches(existing)) {
                    media.dropPending(uri, requireNotNull(prefix))
                    receipt.identical++
                    continue
                }
                val name = media.uniqueName(item, check)
                check()
                receipt.uncertain = true
                checkpoint(receipt)
                check()
                val identity = media.publish(uri, requireNotNull(prefix), name)
                receipt.published++
                receipt.uncertain = false
                checkpoint(receipt)
                if (restoreFavorites && item.favorite) match[index] = PublicBackupMedia.Match(identity, false)
            }
            if (restoreMedia) {
                val populated = manifest.items.asSequence().filter { it.media }.map { it.folder }.toHashSet()
                receipt.emptyAlbums = manifest.albums.count { it !in populated }
            }
            progress(Stage.SETTINGS, 0, 0, 0, 0)
            if (restoreFavorites) {
                for ((index, item) in manifest.items.withIndex()) {
                    if (!item.favorite) continue
                    check()
                    val result = match[index]
                    val identity = result?.identity
                    if (identity != null && media.restoreFavorite(identity, result.row)) receipt.favorites++
                    else if (result?.ambiguous == true) receipt.ambiguous++
                    else receipt.unmatched++
                }
            }
            if (restorePreferences) PublicBackupPreferences.apply(context, preferences, check) { receipt.preferences++ }
            check()
        } finally {
            if (prefix != null) media.cleanup()
        }
    }
}
