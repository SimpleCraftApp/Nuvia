package com.aylinlabs.nuvia

import android.content.Context
import android.content.res.AssetFileDescriptor
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.graphics.drawable.Drawable
import android.media.MediaDataSource
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Handler
import android.os.HandlerThread
import android.os.ParcelFileDescriptor
import android.os.ProxyFileDescriptorCallback
import android.os.storage.StorageManager
import androidx.media3.common.C
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.TransferListener
import java.io.IOException
import java.nio.ByteBuffer
import java.nio.channels.SeekableByteChannel
import java.util.UUID
import java.util.concurrent.Callable
import java.util.concurrent.atomic.AtomicBoolean

internal class PrivateReader(channel: SeekableByteChannel, val length: Long, val digest: ByteArray,
    private val session: VaultSession, private val access: VaultSession.StorageAccess) : MediaDataSource() {
    private var stream: SeekableByteChannel? = channel
    private val scratch = ByteArray(VaultContainer.BUFFER)
    private val closed = AtomicBoolean()
    init { session.attach(this, access) }
    override fun getSize(): Long = session.withStorageAccess(access) { length }
    @Synchronized override fun readAt(position: Long, buffer: ByteArray, offset: Int, size: Int): Int {
        session.withStorageAccess(access) { if (closed.get()) throw IOException("Closed reader") }
        if (position < 0 || offset < 0 || size < 0 || offset > buffer.size - size) throw IOException("Invalid read range")
        if (size == 0) return 0
        if (position >= length) return -1
        val n = minOf(size.toLong(), scratch.size.toLong(), length-position).toInt()
        try {
            val input = stream ?: throw IOException("Closed reader")
            input.position(position)
            val block = ByteBuffer.wrap(scratch, 0, n)
            while (block.hasRemaining()) if (input.read(block) <= 0) throw IOException("Incomplete encrypted range")
            return session.withStorageAccess(access) {
                if (closed.get()) throw IOException("Closed reader")
                scratch.copyInto(buffer, offset, 0, n); n
            }
        } finally { scratch.fill(0, 0, n) }
    }
    fun revoke() {
        if (closed.compareAndSet(false, true)) cleanup.execute { release() }
    }
    @Synchronized private fun release() { try { stream?.close() } finally { stream = null; scratch.fill(0); digest.fill(0) } }
    override fun close() { closed.set(true); session.detach(this); release() }
    private companion object { val cleanup = java.util.concurrent.Executors.newSingleThreadExecutor() }
}

internal class PrivateDataSource(private val openReader: () -> PrivateReader, private val id: UUID) : DataSource {
    private var reader: PrivateReader? = null
    private var at = 0L
    private var left = 0L
    override fun addTransferListener(listener: TransferListener) {}
    override fun getUri(): Uri? = if (reader == null) null else Uri.parse("nuvia-private:/$id")
    override fun open(spec: DataSpec): Long {
        require(spec.uri == Uri.parse("nuvia-private:/$id"))
        close()
        val r = openReader()
        try {
            at = spec.position
            require(at in 0..r.length)
            left = if (spec.length == C.LENGTH_UNSET.toLong()) r.length-at else minOf(spec.length, r.length-at)
            reader = r
            return left
        } catch (e: Throwable) { r.close(); throw e }
    }
    override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
        if (length == 0) return 0
        if (left == 0L) return C.RESULT_END_OF_INPUT
        val n = requireNotNull(reader).readAt(at, buffer, offset, minOf(length.toLong(), left).toInt())
        if (n <= 0) throw IOException("Incomplete private stream")
        at += n; left -= n; return n
    }
    override fun close() { reader?.close(); reader = null }
}

internal object PrivateDecoder {
    private val handler by lazy { Handler(HandlerThread("Vault image I/O").apply { start() }.looper) }
    private fun descriptor(context: Context, open: () -> PrivateReader,
                           cancelled: () -> Boolean = { false }): AssetFileDescriptor {
        val r = open()
        try {
            val fd = context.getSystemService(StorageManager::class.java).openProxyFileDescriptor(
                ParcelFileDescriptor.MODE_READ_ONLY, object : ProxyFileDescriptorCallback() {
                    override fun onGetSize() = r.size
                    override fun onRead(offset: Long, size: Int, data: ByteArray): Int {
                        if (cancelled()) throw android.system.ErrnoException("read", android.system.OsConstants.ECANCELED)
                        if (offset < 0 || size !in 0..data.size) throw android.system.ErrnoException("read", android.system.OsConstants.EINVAL)
                        var copied = 0
                        try {
                            while (copied < size && offset < r.length - copied) {
                                val n = r.readAt(offset + copied, data, copied, size - copied)
                                if (n <= 0) break
                                copied += n
                            }
                            return copied
                        } catch (_: IOException) {
                            data.fill(0, 0, copied)
                            throw android.system.ErrnoException("read", android.system.OsConstants.EIO)
                        }
                    }
                    override fun onRelease() = r.close()
                }, handler)
            return AssetFileDescriptor(fd, 0, r.length)
        } catch (e: Throwable) { r.close(); throw e }
    }
    private fun source(context: Context, open: () -> PrivateReader) = ImageDecoder.createSource(Callable { descriptor(context, open) })

    fun image(context: Context, open: () -> PrivateReader): PhotoFrame {
        var size = PhotoSize(1, 1)
        var mime = ""
        val drawable = ImageDecoder.decodeDrawable(source(context, open)) { decoder, info, _ ->
            size = PhotoSize(info.size.width, info.size.height)
            require(maxOf(size.width, size.height) <= 200_000)
            mime = info.mimeType
            val target = PrivatePhotoSampling.fullscreen(size, info.isAnimated)
            decoder.setTargetSize(target.width, target.height)
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        }
        return PhotoFrame(drawable, size, mime)
    }
    /** Refine just the visible region. Codec construction can buffer encoded data on some devices. */
    fun detail(context: Context, open: () -> PrivateReader, frame: PhotoFrame, viewport: PhotoViewport,
               cancel: android.os.CancellationSignal): PhotoDetail.Tiles? {
        if (frame.mime !in setOf("image/jpeg","image/png") || !frame.canRefine || cancel.isCanceled) return null
        return descriptor(context, open).use { asset ->
            if (asset.length > 32L*1024*1024) return@use null
            val copy=ParcelFileDescriptor.dup(asset.fileDescriptor)
            PhotoRegion.open(copy, frame.source, frame.bitmap?.colorSpace,
                readProxyAsStream = android.os.Build.VERSION.SDK_INT == 29)?.use { region ->
                val plan=photoTiles(region.raw,region.orientation.rawRect(viewport.visible),viewport.scale,8)
                val tiles=mutableListOf<DecodedPhotoTile>()
                for(tile in plan.tiles) {
                    cancel.throwIfCanceled()
                    region.decode(tile,plan.sample)?.let { tiles.add(DecodedPhotoTile(tile,it)) }
                }
                if (tiles.isEmpty()) null else PhotoDetail.Tiles(PhotoLayer(region.raw,region.orientation,plan,tiles))
            }
        }
    }

    fun thumbnail(context: Context, video: Boolean, viewport: PhotoSize,
                  signal: android.os.CancellationSignal = android.os.CancellationSignal(), open: () -> PrivateReader): Bitmap? {
        signal.throwIfCanceled()
        val bitmap = if (video) videoThumbnail(viewport, signal, open) else {
            fun decode(source: ImageDecoder.Source) = ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                signal.throwIfCanceled()
                val size = PhotoSize(info.size.width, info.size.height)
                if (maxOf(size.width, size.height) > 200_000) throw ThumbnailFailure(ThumbnailOutcome.UNSUPPORTED)
                val target = PrivatePhotoSampling.thumbnail(size, viewport)
                decoder.setTargetSize(target.width, target.height)
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            }
            var openFailure: Exception? = null
            try {
                decode(ImageDecoder.createSource(Callable {
                    try {
                        descriptor(context, open, { signal.isCanceled })
                    } catch (failure: Exception) {
                        openFailure = failure
                        throw failure
                    }
                }))
            } catch (error: ImageDecoder.DecodeException) {
                signal.throwIfCanceled()
                openFailure?.let { throw it }
                if (error.error != ImageDecoder.DecodeException.SOURCE_EXCEPTION) throw error
                // Some codecs cannot seek on an Android proxy descriptor. Retry small inputs in memory only.
                open().use { reader ->
                    if (reader.length !in 1L..MAX_THUMBNAIL_FALLBACK_BYTES) throw error
                    val bytes = ByteArray(reader.length.toInt())
                    try {
                        var copied = 0
                        while (copied < bytes.size) {
                            signal.throwIfCanceled()
                            val count = reader.readAt(copied.toLong(), bytes, copied, bytes.size - copied)
                            if (count <= 0) throw ThumbnailFailure(ThumbnailOutcome.TRUNCATED_IMAGE)
                            copied += count
                        }
                        decode(ImageDecoder.createSource(ByteBuffer.wrap(bytes)))
                    } finally { bytes.fill(0) }
                }
            }
        }
        return bitmap?.apply { density = Bitmap.DENSITY_NONE }
    }

    private fun videoThumbnail(viewport: PhotoSize, signal: android.os.CancellationSignal,
                               open: () -> PrivateReader): Bitmap? = open().use { reader ->
        val retriever = MediaMetadataRetriever()
        try {
            try {
                retriever.setDataSource(reader)
            } catch (e: RuntimeException) {
                signal.throwIfCanceled()
                throw ThumbnailFailure(ThumbnailOutcome.VIDEO_OPEN, e)
            }
            fun number(key: Int) = retriever.extractMetadata(key)?.toIntOrNull() ?: 0
            val width = number(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)
            val height = number(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)
            val rotated = number(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION) in listOf(90, 270)
            val target = if (width > 0 && height > 0)
                PrivatePhotoSampling.thumbnail(if (rotated) PhotoSize(height, width) else PhotoSize(width, height), viewport)
                else viewport
            signal.throwIfCanceled()
            try {
                retriever.getScaledFrameAtTime(-1, MediaMetadataRetriever.OPTION_CLOSEST_SYNC, target.width, target.height)
                    ?: retriever.getScaledFrameAtTime(0, MediaMetadataRetriever.OPTION_CLOSEST_SYNC, target.width, target.height)
            } catch (e: RuntimeException) {
                signal.throwIfCanceled()
                throw ThumbnailFailure(ThumbnailOutcome.VIDEO_FRAME, e)
            }
        } finally { retriever.release() }
    }

    private const val MAX_THUMBNAIL_FALLBACK_BYTES = 8L * 1024 * 1024
}
