package com.simplecraft.nuvia

import android.media.MediaDataSource
import android.media.MediaExtractor
import android.media.MediaFormat
import android.os.CancellationSignal
import java.io.IOException

internal class VaultVideoDetected : IOException()

/** All reads stay inside the session's authenticated reader. No derivative is written to disk. */
internal class VaultDecodeInput(
    val reader: PrivateReader,
    private val cancel: CancellationSignal,
    private val trace: ImageDecodeTrace?,
) {
    val probe: VaultImageInput.Probe by lazy {
        val prefix = ByteArray(minOf(reader.length, VaultImageInput.PREFIX_BYTES.toLong()).toInt())
        try {
            if (probeRead(0, prefix) != prefix.size) throw ThumbnailFailure(ThumbnailOutcome.TRUNCATED_IMAGE)
            VaultImageInput.probe(prefix, reader.length)
                .also { if (trace != null) trace.detectedFormat = it.format }
        } finally {
            prefix.fill(0)
        }
    }

    fun imageWindow(thumbnail: Boolean): VaultImageInput.Window? {
        if (probe.format != VaultEncodedFormat.WEBP) return VaultImageInput.Window(reader.length)
        val length = probe.riffLength ?: throw ThumbnailFailure(ThumbnailOutcome.INVALID_IMAGE)
        if (!thumbnail || length <= VaultImageInput.MAX_WEBP_THUMBNAIL_BYTES) return VaultImageInput.Window(length)
        return VaultImageInput.firstWebpFrame(length, ::probeRead)
    }

    fun read(position: Long, data: ByteArray, offset: Int, size: Int): Int {
        cancel.throwIfCanceled()
        return reader.readAt(position, data, offset, size).also { trace?.read(it) }
    }

    private fun probeRead(position: Long, data: ByteArray): Int {
        cancel.throwIfCanceled()
        return reader.readAt(position, data, 0, data.size).also { trace?.read(it, probing = true) }
    }

    fun hasVideoTrack(): Boolean {
        if (!probe.format.canContainVideo) return false
        val extractor = MediaExtractor()
        val source = object : MediaDataSource() {
            private var left = 2 * 1024 * 1024
            override fun getSize() = reader.size
            @Synchronized override fun readAt(position: Long, data: ByteArray, offset: Int, size: Int): Int {
                cancel.throwIfCanceled()
                if (left == 0) throw IOException("Container probe exhausted")
                val count = reader.readAt(position, data, offset, minOf(left, size))
                if (count > 0) left -= count
                trace?.read(count, probing = true)
                return count
            }
            override fun close() = Unit
        }
        return try {
            extractor.setDataSource(source)
            (0 until extractor.trackCount).any { index ->
                extractor.getTrackFormat(index).getString(MediaFormat.KEY_MIME)?.startsWith("video/") == true
            }
        } catch (_: IOException) {
            cancel.throwIfCanceled()
            false
        } catch (_: RuntimeException) {
            cancel.throwIfCanceled()
            false
        } finally {
            extractor.release()
        }
    }

    fun asMediaSource() = object : MediaDataSource() {
        override fun getSize() = reader.size
        override fun readAt(position: Long, data: ByteArray, offset: Int, size: Int): Int =
            read(position, data, offset, size)
        override fun close() = Unit
    }
}
