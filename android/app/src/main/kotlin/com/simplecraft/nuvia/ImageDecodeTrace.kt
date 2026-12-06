package com.simplecraft.nuvia

import android.os.SystemClock

/** Profile recording keeps a small timeline with no URI, identifier or exception message. */
internal class ImageDecodeTrace private constructor(
    private val run: ProcessResourceSamples,
    private val scope: String,
    private val token: ProcessResourceSamples.DecodeToken? = null,
    catalogMime: String? = null,
) {
    private val start = SystemClock.elapsedRealtime()
    private var header: Long? = null
    var encodedBytes: Long? = null
    private var format: String? = null
    private var source: PhotoSize? = null
    private var target: PhotoSize? = null
    private var animated: Boolean? = null
    private val cancelAt = java.util.concurrent.atomic.AtomicLong()
    private val bytes = java.util.concurrent.atomic.AtomicLong()
    private val probeBytes = java.util.concurrent.atomic.AtomicLong()
    private val catalogFormat = catalogMime?.let(::safeFormat)
    var detectedFormat: VaultEncodedFormat? = null
    var route: String? = null
    var decoderInputBytes: Long? = null

    fun header(mime: String, source: PhotoSize, target: PhotoSize, animated: Boolean) {
        header = SystemClock.elapsedRealtime()
        format = safeFormat(mime)
        this.source = source
        this.target = target
        this.animated = animated
    }

    fun cancelled() { cancelAt.compareAndSet(0, SystemClock.elapsedRealtime()) }
    fun read(count: Int, probing: Boolean = false) {
        if (count > 0) (if (probing) probeBytes else bytes).addAndGet(count.toLong())
    }

    fun finish(frame: PhotoFrame?, cancelled: Boolean) = finish(frame?.bitmap, frame != null, cancelled)

    fun finish(bitmap: android.graphics.Bitmap?, decoded: Boolean, cancelled: Boolean) {
        val end = SystemClock.elapsedRealtime()
        try {
            run.imageDecode(start, header, end, mapOf(
            "scope" to scope,
            "operation" to token?.operation, "sourceToken" to token?.source,
            "catalogMime" to catalogFormat, "detectedFormat" to detectedFormat?.name, "decoderRoute" to route,
            "decoderInputBytes" to decoderInputBytes,
            "probeBytesRead" to token?.let { probeBytes.get() },
            "decoderBytesRead" to token?.let { bytes.get() },
            "cancelOffsetMs" to cancelAt.get().takeIf { it != 0L }?.minus(start),
            "result" to when {
                cancelled -> "cancelled"
                decoded -> "decoded"
                route == "verified_video_redirect" -> "redirected"
                else -> "failed"
            },
            "format" to format, "animated" to animated,
            "encodedBytes" to encodedBytes?.takeIf { it >= 0 },
            "sourceWidth" to source?.width, "sourceHeight" to source?.height,
            "targetWidth" to target?.width, "targetHeight" to target?.height,
            "nominalSourceRgba8888Bytes" to source?.pixels?.times(4L),
            "nominalTargetRgba8888Bytes" to target?.pixels?.times(4L),
            "returnedBitmapBytes" to bitmap?.takeUnless { it.isRecycled }?.allocationByteCount,
            ))
        } finally {
            token?.let(run::endVaultDecode)
        }
    }

    companion object {
        fun start(scope: String): ImageDecodeTrace? =
            MemoryTelemetry.recording?.let { ImageDecodeTrace(it, scope) }

        fun vault(scope: String, item: java.util.UUID, catalogMime: String): ImageDecodeTrace? =
            MemoryTelemetry.recording?.let { ImageDecodeTrace(it, scope, it.beginVaultDecode(item), catalogMime) }

        private fun safeFormat(mime: String) = when (mime) {
            "image/jpeg", "image/png", "image/gif", "image/webp", "image/avif", "image/heif",
            "image/heic", "image/bmp", "image/x-icon", "video/mp4", "video/webm", "video/quicktime",
            "video/x-matroska", "video/3gpp", "video/x-msvideo" -> mime
            else -> when {
                mime.startsWith("image/") -> "image/other"
                mime.startsWith("video/") -> "video/other"
                else -> "other"
            }
        }
    }
}
