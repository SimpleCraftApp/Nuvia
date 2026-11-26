package com.aylinlabs.nuvia

import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.os.CancellationSignal
import android.os.Environment
import android.os.ParcelFileDescriptor
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.system.Os
import android.system.OsConstants
import java.io.IOException
import java.security.MessageDigest
import java.util.UUID

internal data class Original(val uri: Uri, val id: UUID, val generation: Long, val added: Long)
internal class PrivateTransfers(private val context: Context, private val storage: VaultStorage,
                               private val session: VaultSession) {
    private val resolver = context.contentResolver
    private fun check(a: VaultSession.StorageAccess, c: CancellationSignal) = session.withStorageAccess(a) { c.throwIfCanceled() }

    fun recover(a: VaultSession.StorageAccess) {
        storage.recover(a)
        while (true) {
            val pending = storage.catalog(a) { it.outstanding() } ?: return
            if (pending.state == "deleting") { storage.finishDeletion(a, pending.id); continue }
            try { storage.verify(a, pending.id) } catch (e: VaultFailure) {
                if (e.fault != VaultFault.MISSING) throw e
                storage.catalog(a) { it.removePending(pending.id) }; continue
            }
            storage.catalog(a) { it.mark(pending.id, "pending", "ready") }
        }
    }

    private fun fingerprint(uri: Uri): Pair<Long, Long>? {
        if (Build.VERSION.SDK_INT < 30 || uri.authority != MediaStore.AUTHORITY ||
            !uri.path.orEmpty().matches(Regex("/[^/]+/(images|video)/media/[0-9]+"))) return null
        return resolver.query(uri, arrayOf("generation_modified","date_added"), null, null, null)?.use {
            if (it.moveToFirst()) it.getLong(0) to it.getLong(1) else null
        }
    }
    fun copy(a: VaultSession.StorageAccess, uri: Uri, album: UUID?, cancel: CancellationSignal,
             expectedGen: Long? = null, expectedAdded: Long? = null, progress: (Long, Long) -> Unit = { _, _ -> }): Original? {
        check(a, cancel)
        require(uri.scheme == "content" && uri.authority != null)
        val candidate = if (Build.VERSION.SDK_INT >= 30 && android.provider.DocumentsContract.isDocumentUri(context,uri))
            runCatching { MediaStore.getMediaUri(context,uri) }.getOrNull() ?: uri else uri
        val stamp = runCatching { fingerprint(candidate) }.getOrNull()
        if (expectedGen != null && Build.VERSION.SDK_INT >= 30) {
            val created = resolver.query(uri,arrayOf("generation_added"),null,null,null,cancel)?.use {
                if (it.moveToFirst()) it.getLong(0) else null
            }
            if (expectedGen != created) throw VaultFailure(VaultFault.SOURCE_CHANGED)
        }
        if (expectedAdded != null) {
            val added = stamp?.second ?: resolver.query(uri,arrayOf("date_added"),null,null,null,cancel)?.use {
                if(it.moveToFirst()) it.getLong(0) else null
            }
            if (added != expectedAdded) throw VaultFailure(VaultFault.SOURCE_CHANGED)
        }
        val mime = resolver.getType(uri)?.lowercase(java.util.Locale.ROOT) ?: throw VaultFailure(VaultFault.UNSUPPORTED)
        require(mime.startsWith("image/") || mime.startsWith("video/"))
        val id = UUID.randomUUID()
        val now = System.currentTimeMillis()
        val handle = (if (candidate.authority == MediaStore.AUTHORITY) runCatching {
            resolver.openFileDescriptor(MediaStore.setRequireOriginal(candidate),"r",cancel)
        }.getOrNull() else null) ?: resolver.openFileDescriptor(uri, "r", cancel) ?: throw IOException()
        ParcelFileDescriptor.AutoCloseInputStream(handle).use { input ->
            val stat = Os.fstat(input.fd)
            require(OsConstants.S_ISREG(stat.st_mode) && stat.st_size in 1..VaultContainer.MAX_LENGTH)
            var name = "Media"
            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),null,null,null,cancel)?.use {
                if (it.moveToFirst()) {
                    name = it.getString(0)?.filterNot(Char::isISOControl)?.trim()?.take(255)?.ifBlank { "Media" } ?: "Media"
                    if (!it.isNull(1) && it.getLong(1) != stat.st_size) throw VaultFailure(VaultFault.SOURCE_CHANGED)
                }
            }
            var w = 0; var h = 0; var duration = 0L; var taken = now
            if (uri.authority == MediaStore.AUTHORITY) runCatching {
                resolver.query(uri, arrayOf("width","height","duration","datetaken"), null,null,null,cancel)?.use {
                    if (it.moveToFirst()) {
                        w = it.getInt(0).coerceAtLeast(0); h = it.getInt(1).coerceAtLeast(0)
                        duration = it.getLong(2).coerceAtLeast(0); taken = it.getLong(3).takeIf { t -> t > 0 } ?: now
                    }
                }
            }
            var orientation = 0
            if (mime.startsWith("image/")) {
                runCatching {
                    val exif = androidx.exifinterface.media.ExifInterface(input.fd)
                    orientation = exif.getAttributeInt("Orientation",0).coerceIn(0,8)
                    if (taken == now) exif.dateTimeOriginal?.takeIf { it > 0 }?.let { taken=it }
                }
                if(w==0 || h==0) {
                    val info = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds=true }
                    android.graphics.BitmapFactory.decodeFileDescriptor(input.fd,null,info)
                    w=info.outWidth.coerceAtLeast(0);h=info.outHeight.coerceAtLeast(0)
                }
            } else if (w==0 || h==0 || duration==0L) {
                val retriever=MediaMetadataRetriever()
                try {
                    runCatching {
                        retriever.setDataSource(input.fd)
                        w=retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: w
                        h=retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: h
                        duration=retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: duration
                    }
                } finally { retriever.release() }
            }
            input.channel.position(0L)
            val row = PrivateItem(id, album, name, mime, taken, now, stat.st_size, w,h,duration, orientation=orientation)
            storage.catalog(a) { it.insert(row) }
            storage.writeDescriptorSource(a, id, input, byteArrayOf(1), cancel, progress)
            check(a, cancel)
            storage.catalog(a) { it.mark(id, "pending", "ready") }
        }
        return stamp?.takeIf { it == runCatching { fingerprint(candidate) }.getOrNull() }?.let { Original(candidate,id,it.first,it.second) }
    }

    /** The OS grants write access first. The application still owns the final guarded delete. */
    fun removeOriginal(a: VaultSession.StorageAccess, original: Original, cancel: CancellationSignal) {
        check(a,cancel)
        require(Build.VERSION.SDK_INT >= 30)
        val expected = original.generation to original.added
        if (fingerprint(original.uri) != expected) throw VaultFailure(VaultFault.SOURCE_CHANGED)
        storage.verify(a, original.id, cancel)
        val row = storage.catalog(a) { it.item(original.id) }; require(row?.state == "ready")
        storage.reader(a, original.id).use { r ->
            val digest = MessageDigest.getInstance("SHA-256")
            val bytes = ByteArray(VaultContainer.BUFFER)
            try {
                resolver.openInputStream(MediaStore.setRequireOriginal(original.uri))?.use { input ->
                    while (true) {
                        check(a,cancel); val n = input.read(bytes); if (n < 0) break
                        digest.update(bytes,0,n)
                    }
                } ?: throw IOException()
                if (!MessageDigest.isEqual(digest.digest(), r.digest)) throw VaultFailure(VaultFault.SOURCE_CHANGED)
            } finally { bytes.fill(0) }
        }
        session.withStorageAccess(a) {
            cancel.throwIfCanceled()
            if (resolver.delete(original.uri, "generation_modified=? AND date_added=?",
                arrayOf(original.generation.toString(), original.added.toString())) != 1) throw VaultFailure(VaultFault.SOURCE_CHANGED)
        }
    }

    fun export(a: VaultSession.StorageAccess, v: PrivateItem, downloads: Boolean, cancel: CancellationSignal,
               progress: (Long) -> Unit): Uri {
        require(!v.album && v.state == "ready" && storage.catalog(a) { it.item(v.id) } == v)
        storage.reader(a,v.id).use { reader ->
            val video = v.mime.startsWith("video/")
            val destination = when {
                downloads -> MediaStore.Downloads.EXTERNAL_CONTENT_URI
                video -> MediaStore.Video.Media.EXTERNAL_CONTENT_URI
                else -> MediaStore.Images.Media.EXTERNAL_CONTENT_URI
            }
            val dir = if (downloads) Environment.DIRECTORY_DOWNLOADS else if (video) Environment.DIRECTORY_MOVIES else Environment.DIRECTORY_PICTURES
            val values = ContentValues().apply {
                put("_display_name",v.name.replace('/','_').replace('\\','_'))
                put("mime_type",v.mime); put("relative_path","$dir/Nuvia/"); put("is_pending",1)
            }
            check(a,cancel)
            val uri = resolver.insert(destination,values) ?: throw IOException()
            var published = false
            val buffer = ByteArray(VaultContainer.BUFFER)
            try {
                val fd = resolver.openFileDescriptor(uri,"w") ?: throw IOException()
                ParcelFileDescriptor.AutoCloseOutputStream(fd).use { out ->
                    var at = 0L
                    while (at < reader.length) {
                        check(a,cancel)
                        val n = reader.readAt(at,buffer,0,buffer.size); require(n > 0)
                        out.write(buffer,0,n); at += n; progress(at)
                    }
                    out.fd.sync()
                }
                val hash = MessageDigest.getInstance("SHA-256")
                var count = 0L
                resolver.openInputStream(uri)!!.use {
                    while (true) {
                        check(a,cancel); val n = it.read(buffer); if (n < 0) break
                        hash.update(buffer,0,n); count += n
                    }
                }
                if (count != reader.length || !MessageDigest.isEqual(hash.digest(),reader.digest)) throw VaultFailure(VaultFault.CORRUPT)
                session.withStorageAccess(a) {
                    cancel.throwIfCanceled()
                    require(resolver.update(uri,ContentValues().apply { put("is_pending",0) },null,null) == 1)
                    published = true
                }
                return uri
            } finally {
                buffer.fill(0)
                if (!published) runCatching { resolver.delete(uri,"is_pending=1",null) }
            }
        }
    }
}
