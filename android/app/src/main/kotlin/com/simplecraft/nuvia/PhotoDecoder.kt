package com.simplecraft.nuvia

import android.content.ContentResolver
import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapRegionDecoder
import android.graphics.ColorSpace
import android.graphics.ImageDecoder
import android.graphics.Rect
import android.graphics.drawable.AnimatedImageDrawable
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.media.ExifInterface
import android.net.Uri
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.util.Size

internal data class PhotoFrame(
    val drawable: Drawable,
    val source: PhotoSize,
    val mime: String,
    val previewOnly: Boolean = false,
    val releaseSource: (() -> Unit)? = null,
) {
    val bitmap get() = (drawable as? BitmapDrawable)?.bitmap
    val raster get() = bitmap?.let { PhotoSize(it.width, it.height) }
        ?: PhotoSize(drawable.intrinsicWidth, drawable.intrinsicHeight)
    val canRefine get() = !previewOnly && drawable !is AnimatedImageDrawable && bitmap != null

    // Only call before this frame has been attached to an ImageView or a cache.
    fun discardUnpublished() {
        (drawable as? AnimatedImageDrawable)?.stop()
        releaseSource?.invoke()
        bitmap?.recycle()
    }
}

internal data class ViewerPreview(val bitmap: Bitmap, val frame: PhotoFrame? = null)

internal class PhotoDecoder(private val resolver: ContentResolver, private val resources: Resources) {
    fun ocrBitmap(uri: Uri, signal: CancellationSignal): Bitmap = ImageDecoder.decodeBitmap(
        ImageDecoder.createSource {
            signal.throwIfCanceled()
            val input = resolver.openAssetFileDescriptor(uri, "r", signal) ?: throw UnsupportedOcrImage()
            if (input.length !in 1..40L * 1024 * 1024) {
                input.close()
                throw UnsupportedOcrImage()
            }
            input
        }
    ) { decoder, info, _ ->
        signal.throwIfCanceled()
        val width = info.size.width
        val height = info.size.height
        if (info.isAnimated || info.mimeType !in setOf("image/jpeg", "image/png", "image/webp") ||
            width !in 1..16000 || height !in 1..16000 || width.toLong() * height > 64_000_000) {
            throw UnsupportedOcrImage()
        }
        val target = PhotoSampling.target(PhotoSize(width, height), PhotoSize(2048, 2048), 2048, 3_200_000)
        decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        decoder.setTargetSize(target.width, target.height)
    }

    fun frame(uri: Uri, viewport: PhotoSize, edge: Int, pixels: Int, signal: CancellationSignal,
        allowRawPreview: Boolean = true
    ): PhotoFrame? {
        val frame = MemoryTelemetry.measure(MemoryResource.PUBLIC_PHOTO_DECODE) {
            val trace = ImageDecodeTrace.start("public")
            var result: PhotoFrame? = null
            try {
                result = attempt {
                    var original: PhotoSize? = null
                    var mime = ""
                    val drawable = ImageDecoder.decodeDrawable(source(uri, signal, trace)) { decoder, info, _ ->
                        signal.throwIfCanceled()
                        val size = PhotoSize(info.size.width, info.size.height)
                        val target = PhotoSampling.target(size, viewport, edge, pixels)
                        trace?.header(info.mimeType, size, target, info.isAnimated)
                        decoder.setTargetSize(target.width, target.height)
                        original = size
                        mime = info.mimeType
                    }
                    val decoded = PhotoFrame(drawable, requireNotNull(original), mime)
                    if (signal.isCanceled) {
                        decoded.discardUnpublished()
                        signal.throwIfCanceled()
                    }
                    decoded
                }
                result
            } finally {
                trace?.finish(result, signal.isCanceled)
            }
        }
        if (frame != null || !allowRawPreview || signal.isCanceled) return frame
        return attempt {
            val mime = resolver.getType(uri) ?: return@attempt null
            if (mime !in RAW_PREVIEWS) return@attempt null
            // RAW support depends on the thumbnail provider and available embedded previews.
            val bitmap = resolver.loadThumbnail(uri, Size(1024, 1024), signal)
            PhotoFrame(BitmapDrawable(resources, bitmap), PhotoSize(bitmap.width, bitmap.height), mime, previewOnly = true)
        }
    }

    fun launchPreview(jpeg: ByteArray, signal: CancellationSignal): Bitmap? = attempt {
        signal.throwIfCanceled()
        val bitmap = BitmapFactory.decodeByteArray(jpeg, 0, jpeg.size)
        if (signal.isCanceled) {
            bitmap?.recycle()
            return@attempt null
        }
        bitmap
    }

    fun preview(uri: Uri, signal: CancellationSignal): ViewerPreview? = attempt {
        var size: PhotoSize? = null
        var mime = ""
        var animated = false
        val bitmap = ImageDecoder.decodeBitmap(source(uri, signal)) { decoder, info, _ ->
            signal.throwIfCanceled()
            val original = PhotoSize(info.size.width, info.size.height)
            val target = PhotoSampling.target(original, PhotoSize(512, 512), 512, 512 * 512)
            decoder.setTargetSize(target.width, target.height)
            size = original
            mime = info.mimeType
            animated = info.isAnimated
        }
        if (signal.isCanceled) {
            bitmap.recycle()
            signal.throwIfCanceled()
        }
        // Animated containers must reach decodeDrawable even when the cached first frame is full-size.
        val still = if (!animated && mime == "image/jpeg") {
            PhotoFrame(BitmapDrawable(resources, bitmap), requireNotNull(size), mime)
        } else null
        ViewerPreview(bitmap, still)
    }

    fun thumbnail(uri: Uri, signal: CancellationSignal): ViewerPreview? = attempt {
        ViewerPreview(resolver.loadThumbnail(uri, Size(512, 512), signal))
    }

    fun openRegion(uri: Uri, frame: PhotoFrame, signal: CancellationSignal): PhotoRegion? {
        if (frame.mime !in REGION_FORMATS || !frame.canRefine) return null
        return attempt {
            val descriptor = resolver.openFileDescriptor(uri, "r", signal) ?: return@attempt null
            PhotoRegion.open(descriptor, frame.source, frame.bitmap?.colorSpace)
        }
    }

    private fun source(uri: Uri, signal: CancellationSignal, trace: ImageDecodeTrace? = null): ImageDecoder.Source =
        ImageDecoder.createSource {
            signal.throwIfCanceled()
            val descriptor = resolver.openAssetFileDescriptor(uri, "r", signal) ?: throw java.io.FileNotFoundException(uri.toString())
            if (trace != null) trace.encodedBytes = runCatching { descriptor.length }.getOrNull()
            descriptor
        }

    companion object {
        private val REGION_FORMATS = setOf("image/jpeg", "image/png")
        private val RAW_PREVIEWS = setOf("image/x-adobe-dng", "image/x-canon-cr2", "image/x-canon-cr3",
            "image/x-nikon-nef", "image/x-sony-arw", "image/x-fuji-raf", "image/x-olympus-orf",
            "image/x-panasonic-rw2", "image/x-pentax-pef", "image/x-samsung-srw")
    }
}

/** The region decoder and its descriptor are used and closed on one worker. */
internal class PhotoRegion private constructor(
    private val descriptor: ParcelFileDescriptor,
    private val decoder: BitmapRegionDecoder,
    val raw: PhotoSize,
    val orientation: PhotoOrientation,
    private val colorSpace: ColorSpace?
) : AutoCloseable {
    fun decode(tile: PhotoTile, sample: Int): Bitmap? = attempt {
        decoder.decodeRegion(Rect(tile.left, tile.top, tile.right, tile.bottom), BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
            inPreferredColorSpace = colorSpace?.takeIf { it.model == ColorSpace.Model.RGB }
        })
    }

    fun detail(viewport: PhotoViewport, maxTiles: Int, previous: PhotoLayer?, signal: CancellationSignal): PhotoDetail.Tiles? {
        if (signal.isCanceled) return null
        val plan = photoTiles(raw, orientation.rawRect(viewport.visible), viewport.scale, maxTiles)
        val reusable = previous?.takeIf {
            it.raw == raw && it.orientation == orientation && it.plan.sample == plan.sample
        }
        if (reusable != null && reusable.plan == plan && reusable.tiles.size == plan.tiles.size) {
            return PhotoDetail.Tiles(reusable)
        }
        val previousTiles = reusable?.tiles?.associateBy { it.rect }.orEmpty()
        val decoded = ArrayList<DecodedPhotoTile>(plan.tiles.size)
        var handedOff = false
        try {
            for (tile in plan.tiles) {
                if (signal.isCanceled) return null
                val result = previousTiles[tile] ?: decode(tile, plan.sample)?.let { DecodedPhotoTile(tile, it) }
                if (result != null) decoded += result
            }
            if (signal.isCanceled || decoded.isEmpty()) return null
            return PhotoDetail.Tiles(PhotoLayer(raw, orientation, plan, decoded)).also { handedOff = true }
        } finally {
            if (!handedOff) discardUnpublishedTiles(decoded, reusable)
        }
    }

    override fun close() {
        try {
            decoder.recycle()
        } finally {
            descriptor.close()
        }
    }

    companion object {
        @Suppress("DEPRECATION")
        fun open(descriptor: ParcelFileDescriptor, oriented: PhotoSize, colorSpace: ColorSpace?,
                 readProxyAsStream: Boolean = false): PhotoRegion? {
            var decoder: BitmapRegionDecoder? = null
            var keep = false
            try {
                val exif = ExifInterface(descriptor.fileDescriptor)
                val orientation = PhotoOrientation(exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, 1))
                val instance = if (readProxyAsStream) {
                    // Use the stream overload for Android 10 private proxy descriptors.
                    // The private caller caps the encoded input before choosing this overload.
                    android.system.Os.lseek(descriptor.fileDescriptor, 0L, android.system.OsConstants.SEEK_SET)
                    ParcelFileDescriptor.AutoCloseInputStream(ParcelFileDescriptor.dup(descriptor.fileDescriptor)).use {
                        BitmapRegionDecoder.newInstance(it, false)
                    }
                } else BitmapRegionDecoder.newInstance(descriptor.fileDescriptor, false)
                if (instance == null) return null
                decoder = instance
                val raw = PhotoSize(instance.width, instance.height)
                if (orientation.orientedSize(raw) != oriented) return null
                return PhotoRegion(descriptor, instance, raw, orientation, colorSpace).also { keep = true }
            } finally {
                if (!keep) {
                    decoder?.recycle()
                    descriptor.close()
                }
            }
        }
    }
}

internal data class PhotoViewport(val visible: PhotoRect, val scale: Double)
internal data class DecodedPhotoTile(val rect: PhotoTile, val bitmap: Bitmap)
internal data class PhotoLayer(
    val raw: PhotoSize, val orientation: PhotoOrientation, val plan: PhotoTilePlan, val tiles: List<DecodedPhotoTile>
)

internal sealed interface PhotoDetail {
    data class Tiles(val layer: PhotoLayer) : PhotoDetail
    data class Frame(val photo: PhotoFrame) : PhotoDetail

    fun discardUnpublished(previous: PhotoLayer?) {
        when (this) {
            is Tiles -> discardUnpublishedTiles(layer.tiles, previous)
            is Frame -> photo.discardUnpublished()
        }
    }
}

private fun discardUnpublishedTiles(tiles: List<DecodedPhotoTile>, previous: PhotoLayer?) {
    for (tile in tiles) {
        // A previously displayed tile may still be used by the renderer.
        if (previous?.tiles?.any { it.bitmap === tile.bitmap } != true) tile.bitmap.recycle()
    }
}

internal class PhotoDetails(private val decoder: PhotoDecoder, private val uri: Uri, private val frame: PhotoFrame) {
    private var initialized = false
    private var region: PhotoRegion? = null
    private var triedFallback = false

    fun load(viewport: PhotoViewport, constrained: Boolean, rendererEdge: Int, previous: PhotoLayer?,
             signal: CancellationSignal): PhotoDetail? {
        if (!initialized && !signal.isCanceled) {
            val opened = decoder.openRegion(uri, frame, signal)
            if (signal.isCanceled) {
                opened?.close()
                return null
            }
            region = opened
            initialized = true
        }
        if (signal.isCanceled) return null
        val codec = region
        if (codec != null) {
            val wideGamut = frame.bitmap?.colorSpace?.isWideGamut == true
            val maxTiles = (if (constrained) 8 else 24) / (if (wideGamut) 2 else 1)
            codec.detail(viewport, maxTiles, previous, signal)?.let { return it }
            if (signal.isCanceled) return null
            codec.close()
            region = null
        }
        if (triedFallback) return null
        val edge = minOf(rendererEdge, if (constrained) 2304 else 3072)
        val pixels = if (constrained) 1_800_000 else 3_500_000
        val target = PhotoSampling.target(frame.source, PhotoSize(edge, edge), edge, pixels)
        if (target.pixels <= frame.raster.pixels) {
            triedFallback = true
            return null
        }
        val photo = decoder.frame(uri, PhotoSize(edge, edge), edge, pixels, signal, allowRawPreview = false)
        if (signal.isCanceled) {
            photo?.discardUnpublished()
            return null
        }
        if (photo != null && photo.canRefine && photo.source == frame.source &&
            photo.raster.pixels > frame.raster.pixels) return PhotoDetail.Frame(photo)
        photo?.discardUnpublished()
        triedFallback = true
        return null
    }

    fun close() {
        attempt { region?.close() }
        region = null
    }
}

/** A decode allocation failure leaves the original preview in place. */
private inline fun <T> attempt(block: () -> T?): T? = try {
    block()
} catch (_: Exception) {
    null
} catch (_: OutOfMemoryError) {
    null
}
