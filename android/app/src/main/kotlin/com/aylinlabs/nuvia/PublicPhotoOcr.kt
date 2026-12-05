package com.aylinlabs.nuvia

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.os.CancellationSignal
import android.os.Handler
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.common.MlKit
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import java.util.concurrent.atomic.AtomicBoolean

internal class UnsupportedOcrImage : IllegalArgumentException()

internal data class OcrRegion(val left: Float, val top: Float, val right: Float, val bottom: Float) {
    fun contains(x: Float, y: Float) = x in left..right && y in top..bottom
    fun map(left: Float, top: Float, width: Float, height: Float) =
        OcrRegion(left + this.left * width, top + this.top * height,
            left + right * width, top + bottom * height)

    companion object {
        fun fromPixels(left: Int, top: Int, right: Int, bottom: Int, width: Int, height: Int): OcrRegion? {
            if (width <= 0 || height <= 0) return null
            fun unit(value: Int, extent: Int) = value.coerceIn(0, extent).toFloat() / extent
            return OcrRegion(unit(left, width), unit(top, height), unit(right, width), unit(bottom, height))
                .takeIf { it.right > it.left && it.bottom > it.top }
        }
    }
}

internal data class OcrLine(val block: Int, val text: String, val region: OcrRegion?)

internal fun ocrText(lines: List<OcrLine>, chosen: Set<Int>? = null): String = buildString {
    var lastBlock: Int? = null
    for ((index, line) in lines.withIndex()) {
        if (chosen != null && index !in chosen) continue
        if (lastBlock != null) append(if (lastBlock == line.block) "\n" else "\n\n")
        append(line.text)
        lastBlock = line.block
    }
}

internal class OcrRequest {
    private var revision = 0
    fun next(): Int = ++revision
    fun cancel() { revision++ }
    fun accepts(token: Int, authorized: Boolean, cancelled: Boolean): Boolean =
        token == revision && authorized && !cancelled
}

internal class PublicPhotoOcr(context: Context, private val photos: PhotoDecoder, private val main: Handler) {
    enum class Status { COMPLETE, UNSUPPORTED, UNAVAILABLE }
    data class Result(val status: Status, val lines: List<OcrLine> = emptyList())
    private val jobs = LatestViewerJob()
    private val requests = OcrRequest()
    private val app = context.applicationContext

    fun recognize(uri: Uri, authorized: () -> Boolean, publish: (Result) -> Unit) {
        if (!authorized()) return
        val token = requests.next()
        jobs.run { signal ->
            val result = if (!busy.compareAndSet(false, true)) Result(Status.UNAVAILABLE) else try {
                process(photos.ocrBitmap(uri, signal), signal)
            } catch (error: Exception) {
                val unsupported = error is UnsupportedOcrImage || error.cause is UnsupportedOcrImage
                Result(if (unsupported) Status.UNSUPPORTED else Status.UNAVAILABLE)
            } catch (_: OutOfMemoryError) {
                Result(Status.UNAVAILABLE)
            } finally {
                busy.set(false)
            }
            if (!signal.isCanceled) main.post {
                if (requests.accepts(token, authorized(), signal.isCanceled)) publish(result)
            }
        }
    }

    private fun process(bitmap: Bitmap, signal: CancellationSignal): Result = try {
        signal.throwIfCanceled()
        if (!initialized) {
            MlKit.initialize(app)
            initialized = true
        }
        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        try {
            // The worker holds the lease and bitmap until the native task actually completes.
            val text = Tasks.await(recognizer.process(InputImage.fromBitmap(bitmap, 0)))
            signal.throwIfCanceled()
            val lines = buildList {
                for ((block, group) in text.textBlocks.withIndex()) {
                    for (line in group.lines) {
                        if (size >= 512) break
                        if (line.text.isBlank()) continue
                        val bounds = line.boundingBox
                        add(OcrLine(block, line.text.take(2048), bounds?.let {
                            OcrRegion.fromPixels(it.left, it.top, it.right, it.bottom, bitmap.width, bitmap.height)
                        }))
                    }
                }
            }
            Result(Status.COMPLETE, lines)
        } finally { recognizer.close() }
    } finally { bitmap.recycle() }

    fun cancel() { requests.cancel(); jobs.cancel() }
    fun close() { requests.cancel(); jobs.close() }

    companion object {
        private val busy = AtomicBoolean()
        // Read and written only while holding the recognition lease.
        private var initialized = false
    }
}
