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
import kotlin.math.ceil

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
    private fun descriptor(context: Context, open: () -> PrivateReader): AssetFileDescriptor {
        val r = open()
        try {
            val fd = context.getSystemService(StorageManager::class.java).openProxyFileDescriptor(
                ParcelFileDescriptor.MODE_READ_ONLY, object : ProxyFileDescriptorCallback() {
                    override fun onGetSize() = r.size
                    override fun onRead(offset: Long, size: Int, data: ByteArray): Int {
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

    private fun limit(decoder: ImageDecoder, info: ImageDecoder.ImageInfo, edge: Int) {
        val longest = maxOf(info.size.width, info.size.height)
        require(longest in 1..200000)
        decoder.setTargetSampleSize(ceil(longest.toDouble()/edge).toInt().coerceAtLeast(1))
        decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
    }
    fun image(context: Context, open: () -> PrivateReader): PhotoFrame {
        var size = PhotoSize(1,1)
        var mime = ""
        val drawable = ImageDecoder.decodeDrawable(source(context, open)) { decoder, info, _ ->
            size = PhotoSize(info.size.width, info.size.height); mime = info.mimeType
            limit(decoder, info, if (info.isAnimated) 1280 else 3072)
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

    fun thumbnail(context: Context, video: Boolean, open: () -> PrivateReader): Bitmap? {
        if (!video) return ImageDecoder.decodeBitmap(source(context, open)) { d, info, _ -> limit(d, info, 192) }
        return open().use { r ->
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(r)
                retriever.getScaledFrameAtTime(-1, MediaMetadataRetriever.OPTION_CLOSEST_SYNC, 192, 192)
            } finally { retriever.release() }
        }
    }
}
