package com.aylinlabs.nuvia

import android.os.SystemClock

/** Profile recording keeps a small timeline with no URI, identifier or exception message. */
internal class ImageDecodeTrace private constructor(
    private val run: ProcessResourceSamples,
    private val scope: String,
) {
    private val start = SystemClock.elapsedRealtime()
    private var header: Long? = null
    var encodedBytes: Long? = null
    private var format: String? = null
    private var source: PhotoSize? = null
    private var target: PhotoSize? = null
    private var animated: Boolean? = null

    fun header(mime: String, source: PhotoSize, target: PhotoSize, animated: Boolean) {
        header = SystemClock.elapsedRealtime()
        format = when (mime) {
            "image/jpeg", "image/png", "image/gif", "image/webp", "image/avif", "image/heif",
            "image/heic", "image/bmp", "image/x-icon" -> mime
            else -> "other"
        }
        this.source = source
        this.target = target
        this.animated = animated
    }

    fun finish(frame: PhotoFrame?, cancelled: Boolean) = run.imageDecode(
        start, header, SystemClock.elapsedRealtime(), mapOf(
            "scope" to scope,
            "result" to when {
                cancelled -> "cancelled"
                frame != null -> "decoded"
                else -> "failed"
            },
            "format" to format, "animated" to animated,
            "encodedBytes" to encodedBytes?.takeIf { it >= 0 },
            "sourceWidth" to source?.width, "sourceHeight" to source?.height,
            "targetWidth" to target?.width, "targetHeight" to target?.height,
            "nominalSourceRgba8888Bytes" to source?.pixels?.times(4L),
            "nominalTargetRgba8888Bytes" to target?.pixels?.times(4L),
            "returnedBitmapBytes" to frame?.bitmap?.takeUnless { it.isRecycled }?.allocationByteCount,
        )
    )

    companion object {
        fun start(scope: String): ImageDecodeTrace? =
            MemoryTelemetry.recording?.let { ImageDecodeTrace(it, scope) }
    }
}
