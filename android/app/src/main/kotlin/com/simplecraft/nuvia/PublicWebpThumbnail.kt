package com.simplecraft.nuvia

import android.content.ContentResolver
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.CancellationSignal
import android.system.Os
import java.nio.ByteBuffer
import kotlin.math.roundToInt

/** Returns null only when the source may still go through Android's ordinary provider path. */
internal object PublicWebpThumbnail {
    private const val MAX_CANVAS_EDGE = 8192
    private const val MAX_CANVAS_PIXELS = 16L * 1024 * 1024

    fun decode(resolver: ContentResolver, uri: Uri, edge: Int, cancel: CancellationSignal,
               timed: (String) -> Unit): Bitmap? {
        val descriptor = resolver.openFileDescriptor(uri, "r", cancel)
            ?: throw ThumbnailFailure(ThumbnailOutcome.UNAVAILABLE)
        descriptor.use {
            val length = it.statSize
            if (length < 0) throw ThumbnailFailure(ThumbnailOutcome.UNSUPPORTED)
            fun read(position: Long, data: ByteArray): Int {
                var copied = 0
                while (copied < data.size) {
                    cancel.throwIfCanceled()
                    val count = Os.pread(it.fileDescriptor, data, copied,
                        minOf(data.size - copied, 128 * 1024), position + copied)
                    if (count <= 0) break
                    copied += count
                }
                return copied
            }
            val prefix = ByteArray(minOf(length, VaultImageInput.PREFIX_BYTES.toLong()).toInt())
            if (read(0, prefix) != prefix.size) throw ThumbnailFailure(ThumbnailOutcome.TRUNCATED_IMAGE)
            val probe = VaultImageInput.probe(prefix, length)
            if (probe.format != VaultEncodedFormat.WEBP) return null
            if (length > VaultImageInput.MAX_WEBP_THUMBNAIL_BYTES) timed("largeWebpCandidates")
            val riff = probe.riffLength ?: throw ThumbnailFailure(ThumbnailOutcome.TRUNCATED_IMAGE)
            if (length <= VaultImageInput.MAX_WEBP_THUMBNAIL_BYTES) return null
            val window = if (riff <= VaultImageInput.MAX_WEBP_THUMBNAIL_BYTES) VaultImageInput.Window(riff)
                else VaultImageInput.firstWebpFrame(riff, ::read)
                    ?: throw ThumbnailFailure(ThumbnailOutcome.UNSUPPORTED)
            if (!fitsCanvas(prefix)) throw ThumbnailFailure(ThumbnailOutcome.UNSUPPORTED)
            val bytes = ByteArray(window.length.toInt())
            if (read(0L, bytes) != bytes.size) throw ThumbnailFailure(ThumbnailOutcome.TRUNCATED_IMAGE)
            if (window.rewriteRiffLength) VaultImageInput.rewriteRiffLength(bytes, 0, bytes.size, window.length)
            timed("boundedWebpInputs")
            cancel.throwIfCanceled()
            return ImageDecoder.decodeBitmap(ImageDecoder.createSource(ByteBuffer.wrap(bytes))) { decoder, info, _ ->
                cancel.throwIfCanceled()
                val width = info.size.width
                val height = info.size.height
                if (!fitsCanvas(width, height)) throw ThumbnailFailure(ThumbnailOutcome.UNSUPPORTED)
                val scale = minOf(1.0, edge.toDouble() / maxOf(width, height))
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                decoder.setTargetSize((width * scale).roundToInt().coerceAtLeast(1),
                    (height * scale).roundToInt().coerceAtLeast(1))
            }
        }
    }

    internal fun fitsCanvas(width: Int, height: Int): Boolean =
        width in 1..MAX_CANVAS_EDGE && height in 1..MAX_CANVAS_EDGE &&
            width.toLong() * height <= MAX_CANVAS_PIXELS

    private fun fitsCanvas(prefix: ByteArray): Boolean {
        if (prefix.size < 30 || String(prefix, 12, 4, Charsets.US_ASCII) != "VP8X") return true
        fun axis(start: Int) = 1 + (0..2).sumOf { (prefix[start + it].toInt() and 255) shl (it * 8) }
        return fitsCanvas(axis(24), axis(27))
    }
}
