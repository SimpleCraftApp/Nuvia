package com.simplecraft.nuvia

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.provider.MediaStore
import android.system.Os
import java.security.MessageDigest
import java.util.UUID

/** A transfer ticket exists only in the originating activity, never in saved state. */
internal data class VaultMoveTicket(val uri: Uri, val item: UUID, val stamp: VaultMoveStamp)

internal data class VaultMoveStamp(val version: String, val added: Long, val changed: Long,
                                   val date: Long, val size: Long) {
    fun arguments() = arrayOf(added.toString(), changed.toString(), date.toString(), size.toString())
    companion object {
        const val MATCH = "generation_added=? AND generation_modified=? AND date_added=? AND _size=? AND is_pending=0 AND is_trashed=0"
    }
}

internal class VaultMove(private val context: Context, private val service: VaultService) {
    private val resolver = context.contentResolver

    fun prepare(access: VaultSession.StorageAccess, uri: Uri, album: UUID?, cancel: CancellationSignal,
                generation: Long?, added: Long?, prior: (Uri) -> VaultMoveTicket?,
                published: (VaultMoveTicket) -> Unit, progress: (Long, Long) -> Unit): VaultMoveTicket {
        val original = canonical(uri)
        val stamp = read(original, cancel)
        if ((generation != null && stamp.added != generation) || (added != null && stamp.date != added))
            throw VaultFailure(VaultFault.SOURCE_CHANGED)
        val existing = prior(original)
        val id = if (existing?.stamp == stamp) {
            service.storage.verify(access, existing.item, cancel)
            published(existing)
            existing.item
        } else PrivateTransfers(context, service.storage, service.session)
            .copy(access, original, album, cancel, generation, added, exactOriginal = true,
                published = { published(VaultMoveTicket(original, it, stamp)) }, progress = progress)
        if (read(original, cancel) != stamp) throw VaultFailure(VaultFault.SOURCE_CHANGED)
        return VaultMoveTicket(original, id, stamp)
    }

    fun removeFromGallery(access: VaultSession.StorageAccess, ticket: VaultMoveTicket,
                          cancel: CancellationSignal, moved: () -> Unit = {}, moving: () -> Unit = {}) {
        val buffer = ByteArray(VaultContainer.BUFFER)
        val digest = MessageDigest.getInstance("SHA-256")
        try {
            if (read(ticket.uri, cancel) != ticket.stamp) throw VaultFailure(VaultFault.SOURCE_CHANGED)
            service.storage.verify(access, ticket.item, cancel)
            service.storage.reader(access, ticket.item).use { encrypted ->
                val descriptor = resolver.openFileDescriptor(MediaStore.setRequireOriginal(ticket.uri), "r", cancel)
                    ?: throw VaultFailure(VaultFault.ACCESS_DENIED)
                ParcelFileDescriptor.AutoCloseInputStream(descriptor).use { source ->
                    val before = Os.fstat(source.fd)
                    require(before.st_size == ticket.stamp.size && encrypted.length == before.st_size)
                    while (true) {
                        cancel.throwIfCanceled()
                        service.session.withStorageAccess(access) { Unit }
                        val count = source.read(buffer)
                        if (count < 0) break
                        digest.update(buffer, 0, count)
                    }
                    val after = Os.fstat(source.fd)
                    if (!MessageDigest.isEqual(digest.digest(), encrypted.digest) ||
                        after.st_size != before.st_size || after.st_mtim != before.st_mtim ||
                        after.st_ctim != before.st_ctim || read(ticket.uri, cancel) != ticket.stamp)
                        throw VaultFailure(VaultFault.SOURCE_CHANGED)
                    service.session.withStorageAccess(access) {
                        cancel.throwIfCanceled()
                        moving()
                        // MediaStore can atomically match a row, but cannot compare file bytes and
                        // permanently unlink them in the same operation. Keep removal recoverable.
                        val changed = try {
                            resolver.update(ticket.uri, ContentValues().apply {
                                put(MediaStore.MediaColumns.IS_TRASHED, 1)
                            }, VaultMoveStamp.MATCH, ticket.stamp.arguments())
                        } catch (denied: SecurityException) {
                            throw denied
                        } catch (error: Exception) {
                            throw VaultFailure(VaultFault.COMMIT_UNCERTAIN, error)
                        }
                        if (changed == 0) throw VaultFailure(VaultFault.SOURCE_CHANGED)
                        if (changed != 1) throw VaultFailure(VaultFault.COMMIT_UNCERTAIN)
                        moved()
                    }
                }
            }
        } finally { buffer.fill(0) }
    }

    private fun canonical(uri: Uri): Uri {
        if (Build.VERSION.SDK_INT < 30) throw VaultFailure(VaultFault.UNSUPPORTED)
        val candidate = if (android.provider.DocumentsContract.isDocumentUri(context, uri))
            MediaStore.getMediaUri(context, uri) ?: throw VaultFailure(VaultFault.UNSUPPORTED) else uri
        val path = candidate.pathSegments
        if (candidate.scheme != "content" || candidate.authority != MediaStore.AUTHORITY ||
            candidate.query != null || candidate.fragment != null || path.size != 4 ||
            path[0] == "external" || path[1] !in setOf("images", "video") ||
            path[2] != "media" || path[3].toLongOrNull() == null) throw VaultFailure(VaultFault.UNSUPPORTED)
        return candidate
    }

    private fun read(uri: Uri, cancel: CancellationSignal): VaultMoveStamp {
        val source = canonical(uri)
        val version = MediaStore.getVersion(context, source.pathSegments[0])
        val cols = arrayOf("generation_added", "generation_modified", "date_added", "_size", "is_pending", "is_trashed")
        return resolver.query(source, cols, null, null, null, cancel)?.use { row ->
            if (!row.moveToFirst() || cols.indices.any(row::isNull) || row.getLong(0) <= 0 ||
                row.getLong(1) <= 0 || row.getLong(3) <= 0 || row.getInt(4) != 0 || row.getInt(5) != 0)
                throw VaultFailure(VaultFault.SOURCE_CHANGED)
            VaultMoveStamp(version, row.getLong(0), row.getLong(1), row.getLong(2), row.getLong(3))
        } ?: throw VaultFailure(VaultFault.ACCESS_DENIED)
    }
}
