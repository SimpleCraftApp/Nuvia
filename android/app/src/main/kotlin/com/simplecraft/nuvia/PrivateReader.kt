package com.simplecraft.nuvia

import android.content.Context
import android.content.res.AssetFileDescriptor
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.graphics.drawable.AnimatedImageDrawable
import android.media.MediaDataSource
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Handler
import android.os.HandlerThread
import android.os.CancellationSignal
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
    private val memory = MemoryTelemetry.open(MemoryResource.VAULT_AUTHENTICATED_READER,
        allocatedBytes = scratch.size.toLong())
    init {
        try { session.attach(this, access) } catch (failure: Throwable) {
            try { close() } catch (cleanup: Throwable) { failure.addSuppressed(cleanup) }
            throw failure
        }
    }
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
        if (!closed.compareAndSet(false, true)) return
        val pending = MemoryTelemetry.open(MemoryResource.VAULT_READER_CLEANUP)
        cleanup.execute {
            try { release() } finally { pending?.close() }
        }
    }
    @Synchronized private fun release() {
        val channel = stream ?: return
        try { channel.close() } finally {
            stream = null
            scratch.fill(0)
            digest.fill(0)
            session.detach(this)
            memory?.close()
        }
    }
    override fun close() { closed.set(true); release() }
    private companion object { val cleanup = java.util.concurrent.Executors.newSingleThreadExecutor() }
}

// Internal Media3 adapter for the authenticated Vault reader.
@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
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
    private fun descriptor(context: Context, r: PrivateReader,
                           cancelled: () -> Boolean = { false }, input: VaultDecodeInput? = null,
                           window: VaultImageInput.Window = VaultImageInput.Window(r.length)): AssetFileDescriptor {
        val fd = context.getSystemService(StorageManager::class.java).openProxyFileDescriptor(
            ParcelFileDescriptor.MODE_READ_ONLY, object : ProxyFileDescriptorCallback() {
                override fun onGetSize(): Long {
                    r.size // Check current session before reporting the logical extent.
                    return window.length
                }
                override fun onRead(offset: Long, size: Int, data: ByteArray): Int {
                    if (cancelled()) throw android.system.ErrnoException("read", android.system.OsConstants.ECANCELED)
                    if (offset < 0 || size !in 0..data.size) throw android.system.ErrnoException("read", android.system.OsConstants.EINVAL)
                    var copied = 0
                    try {
                        while (copied < size && offset < window.length - copied) {
                            val position = offset + copied
                            val want = minOf((size - copied).toLong(), window.length - position).toInt()
                            val n = if (input == null) r.readAt(position, data, copied, want)
                                else input.read(position, data, copied, want)
                            if (n <= 0) break
                            copied += n
                        }
                        if (window.rewriteRiffLength) VaultImageInput.rewriteRiffLength(data, offset, copied, window.length)
                        return copied
                    } catch (_: android.os.OperationCanceledException) {
                        data.fill(0, 0, copied)
                        throw android.system.ErrnoException("read", android.system.OsConstants.ECANCELED)
                    } catch (_: IOException) {
                        data.fill(0, 0, copied)
                        throw android.system.ErrnoException("read", android.system.OsConstants.EIO)
                    }
                }
                // The decode scope (or the displayed animation) owns the reader.
                override fun onRelease() = Unit
            }, handler)
        return AssetFileDescriptor(fd, 0, window.length)
    }

    fun image(context: Context, cancel: CancellationSignal = CancellationSignal(),
              trace: ImageDecodeTrace? = null, open: () -> PrivateReader): PhotoFrame =
        MemoryTelemetry.measure(MemoryResource.VAULT_PHOTO_DECODE) {
            var frame: PhotoFrame? = null
            try {
                cancel.throwIfCanceled()
                val reader = open()
                var retained = false
                cancel.setOnCancelListener { trace?.cancelled(); reader.revoke() }
                try {
                    val input = VaultDecodeInput(reader, cancel, trace)
                    if (trace != null) trace.encodedBytes = reader.length
                    if (input.probe.format.canContainVideo) {
                        if (trace != null) trace.route = "container_probe"
                        if (!input.hasVideoTrack()) throw ThumbnailFailure(ThumbnailOutcome.INVALID_IMAGE)
                        if (trace != null) trace.route = "verified_video_redirect"
                        throw VaultVideoDetected()
                    }
                    val window = requireNotNull(input.imageWindow(thumbnail = false))
                    if (trace != null) {
                        trace.route = "image_decoder"
                        trace.decoderInputBytes = window.length
                    }
                    var size = PhotoSize(1, 1)
                    var mime = ""
                    val source = ImageDecoder.createSource(Callable {
                        cancel.throwIfCanceled()
                        descriptor(context, reader, { cancel.isCanceled }, input, window)
                    })
                    val drawable = ImageDecoder.decodeDrawable(source) { decoder, info, _ ->
                        cancel.throwIfCanceled()
                        size = PhotoSize(info.size.width, info.size.height)
                        require(maxOf(size.width, size.height) <= 200_000)
                        mime = info.mimeType
                        val target = PrivatePhotoSampling.fullscreen(size, info.isAnimated)
                        trace?.header(mime, size, target, info.isAnimated)
                        decoder.setTargetSize(target.width, target.height)
                        decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    }
                    // An animation retains its authenticated source after decodeDrawable returns.
                    val releaseSource = if (drawable is AnimatedImageDrawable) reader::revoke else null
                    PhotoFrame(drawable, size, mime, releaseSource = releaseSource).also {
                        if (cancel.isCanceled) {
                            it.discardUnpublished()
                            cancel.throwIfCanceled()
                        }
                        frame = it
                        retained = releaseSource != null
                    }
                } finally {
                    cancel.setOnCancelListener(null)
                    if (!retained) reader.close()
                }
            } finally {
                trace?.finish(frame, cancel.isCanceled)
            }
        }
    /** Refine just the visible region. Codec construction can buffer encoded data on some devices. */
    fun detail(context: Context, open: () -> PrivateReader, frame: PhotoFrame, viewport: PhotoViewport,
               cancel: android.os.CancellationSignal, previous: PhotoLayer? = null): PhotoDetail.Tiles? {
        if (frame.mime !in setOf("image/jpeg","image/png") || !frame.canRefine || cancel.isCanceled) return null
        return MemoryTelemetry.measure(MemoryResource.VAULT_ZOOM_DECODE) {
            open().use { reader ->
                if (reader.length > 32L*1024*1024) return@use null
                descriptor(context, reader, { cancel.isCanceled }).use { asset ->
                    val copy = ParcelFileDescriptor.dup(asset.fileDescriptor)
                    PhotoRegion.open(copy, frame.source, frame.bitmap?.colorSpace,
                        readProxyAsStream = android.os.Build.VERSION.SDK_INT == 29)?.use { region ->
                        region.detail(viewport, 8, previous, cancel)
                    }
                }
            }
        }
    }

    fun thumbnail(context: Context, video: Boolean, viewport: PhotoSize,
                  signal: CancellationSignal = CancellationSignal(), open: () -> PrivateReader): Bitmap? =
        thumbnail(context, if (video) "video/other" else "image/other", viewport, signal, null, open)

    fun thumbnail(context: Context, mime: String, viewport: PhotoSize, signal: CancellationSignal,
                  trace: ImageDecodeTrace?, open: () -> PrivateReader): Bitmap? {
        var bitmap: Bitmap? = null
        try {
            signal.throwIfCanceled()
            return open().use { reader ->
                signal.setOnCancelListener { trace?.cancelled(); reader.revoke() }
                try {
                    if (trace != null) trace.encodedBytes = reader.length
                    val input = VaultDecodeInput(reader, signal, trace)
                    val video = mime.startsWith("video/") || if (input.probe.format.canContainVideo) {
                        if (trace != null) trace.route = "container_probe"
                        if (!input.hasVideoTrack()) throw ThumbnailFailure(ThumbnailOutcome.INVALID_IMAGE)
                        true
                    } else false
                    val kind = if (video) MemoryResource.VAULT_VIDEO_THUMBNAIL else MemoryResource.VAULT_IMAGE_THUMBNAIL
                    MemoryTelemetry.measure(kind) {
                        if (trace != null) trace.route = if (video) "video_retriever" else "image_decoder"
                        val result = if (video) {
                            if (trace != null) trace.detectedFormat = input.probe.format
                            videoThumbnail(viewport, signal, input, trace)
                        } else imageThumbnail(context, viewport, signal, input, trace)
                        if (signal.isCanceled) {
                            result?.recycle()
                            signal.throwIfCanceled()
                        }
                        result?.apply { density = Bitmap.DENSITY_NONE }.also { bitmap = it }
                    }
                } finally {
                    signal.setOnCancelListener(null)
                }
            }
        } finally {
            trace?.finish(bitmap, bitmap != null, signal.isCanceled)
        }
    }

    private fun imageThumbnail(context: Context, viewport: PhotoSize, signal: CancellationSignal,
                               input: VaultDecodeInput, trace: ImageDecodeTrace?): Bitmap {
        val reader = input.reader
        val window = input.imageWindow(thumbnail = true) ?: run {
            if (trace != null) trace.route = "webp_preview_budget"
            throw ThumbnailFailure(ThumbnailOutcome.NO_PREVIEW)
        }
        if (trace != null) {
            if (window.rewriteRiffLength) trace.route = "webp_first_frame"
            trace.decoderInputBytes = window.length
        }
        fun decode(source: ImageDecoder.Source) = ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
            signal.throwIfCanceled()
            val size = PhotoSize(info.size.width, info.size.height)
            if (maxOf(size.width, size.height) > 200_000) throw ThumbnailFailure(ThumbnailOutcome.UNSUPPORTED)
            val target = PrivatePhotoSampling.thumbnail(size, viewport)
            trace?.header(info.mimeType, size, target, info.isAnimated)
            decoder.setTargetSize(target.width, target.height)
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        }
        var openFailure: Exception? = null
        return try {
            decode(ImageDecoder.createSource(Callable {
                try {
                    descriptor(context, reader, { signal.isCanceled }, input, window)
                } catch (failure: Exception) {
                    openFailure = failure
                    throw failure
                }
            }))
        } catch (error: ImageDecoder.DecodeException) {
            signal.throwIfCanceled()
            openFailure?.let { throw it }
            if (error.error != ImageDecoder.DecodeException.SOURCE_EXCEPTION ||
                window.length !in 1L..MAX_THUMBNAIL_FALLBACK_BYTES) throw error
            // A seek-incompatible codec may use only this bounded, in-memory encoded window.
            val bytes = ByteArray(window.length.toInt())
            val fallback = MemoryTelemetry.open(MemoryResource.VAULT_THUMBNAIL_FALLBACK,
                allocatedBytes = bytes.size.toLong())
            if (trace != null) trace.route = "bounded_image_buffer"
            try {
                var copied = 0
                while (copied < bytes.size) {
                    val count = input.read(copied.toLong(), bytes, copied, bytes.size - copied)
                    if (count <= 0) throw ThumbnailFailure(ThumbnailOutcome.TRUNCATED_IMAGE)
                    copied += count
                }
                if (window.rewriteRiffLength) VaultImageInput.rewriteRiffLength(bytes, 0, bytes.size, window.length)
                decode(ImageDecoder.createSource(ByteBuffer.wrap(bytes)))
            } finally {
                bytes.fill(0)
                fallback?.close()
            }
        }
    }

    private fun videoThumbnail(viewport: PhotoSize, signal: CancellationSignal, input: VaultDecodeInput,
                               trace: ImageDecodeTrace?): Bitmap? {
        val retriever = MediaMetadataRetriever()
        try {
            try {
                retriever.setDataSource(input.asMediaSource())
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
            trace?.header(retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_MIMETYPE) ?: "video/other",
                if (width > 0 && height > 0) PhotoSize(width, height) else target, target, false)
            signal.throwIfCanceled()
            return try {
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
