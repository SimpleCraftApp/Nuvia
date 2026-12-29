package com.simplecraft.nuvia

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
import androidx.exifinterface.media.ExifInterface as Exif
import java.io.IOException
import java.security.MessageDigest
import java.util.UUID

internal class PrivateTransfers(private val context: Context, private val storage: VaultStorage,
                               private val session: VaultSession) {
    private val resolver = context.contentResolver
    private fun check(a: VaultSession.StorageAccess, c: CancellationSignal) = session.withStorageAccess(a) { c.throwIfCanceled() }

    fun recover(a: VaultSession.StorageAccess) {
        storage.recoverImports(a)
    }

    private fun fingerprint(uri: Uri): Pair<Long, Long>? {
        if (Build.VERSION.SDK_INT < 30 || uri.authority != MediaStore.AUTHORITY ||
            !uri.path.orEmpty().matches(Regex("/[^/]+/(images|video)/media/[0-9]+"))) return null
        return resolver.query(uri, arrayOf("generation_modified","date_added"), null, null, null)?.use {
            if (it.moveToFirst()) it.getLong(0) to it.getLong(1) else null
        }
    }
    fun copy(a: VaultSession.StorageAccess, uri: Uri, album: UUID?, cancel: CancellationSignal,
             expectedGen: Long? = null, expectedAdded: Long? = null, exactOriginal: Boolean = false,
             published: (UUID) -> Unit = {}, progress: (Long, Long) -> Unit = { _, _ -> }): UUID {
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
        val handle = if (exactOriginal)
            resolver.openFileDescriptor(MediaStore.setRequireOriginal(candidate), "r", cancel)
                ?: throw VaultFailure(VaultFault.ACCESS_DENIED)
        else (if (candidate.authority == MediaStore.AUTHORITY) runCatching {
            resolver.openFileDescriptor(MediaStore.setRequireOriginal(candidate), "r", cancel)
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
                    val exif = Exif(input.fd)
                    orientation = exif.getAttributeInt(Exif.TAG_ORIENTATION, 0).coerceIn(0, 8)
                    if (taken == now) {
                        taken = MediaDetailsFormat.originalCaptureMillis(
                            exif.getAttribute(Exif.TAG_DATETIME_ORIGINAL),
                            exif.getAttribute(Exif.TAG_OFFSET_TIME_ORIGINAL),
                            exif.getAttribute(Exif.TAG_SUBSEC_TIME_ORIGINAL),
                        ) ?: now
                    }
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
            storage.importItem(a, row, input, cancel, progress) {
                if (stamp != null && stamp != fingerprint(candidate)) throw VaultFailure(VaultFault.SOURCE_CHANGED)
            }
            published(id)
        }
        return id
    }

    /**
     * Move one authenticated item into the public media collection. A failed or
     * interrupted publication never authorizes removal of the Vault original.
     * If interruption happens after publication, the public copy stays put.
     */
    fun moveOut(a: VaultSession.StorageAccess, item: PrivateItem, cancel: CancellationSignal,
                progress: (Long) -> Unit): Uri {
        val uri = export(a, item, downloads = false, cancel, progress)
        check(a, cancel)
        val pending = MediaStore.MediaColumns.IS_PENDING
        val published = resolver.query(uri, arrayOf(pending), null, null, null, cancel)?.use {
            it.moveToFirst() && !it.isNull(0) && it.getInt(0) == 0
        } == true
        if (!published) throw VaultFailure(VaultFault.COMMIT_UNCERTAIN)
        val length = resolver.openFileDescriptor(uri, "r", cancel)?.use { it.statSize }
        if (length != item.bytes) throw VaultFailure(VaultFault.COMMIT_UNCERTAIN)
        storage.removeMovedItem(a, item, cancel)
        return uri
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
