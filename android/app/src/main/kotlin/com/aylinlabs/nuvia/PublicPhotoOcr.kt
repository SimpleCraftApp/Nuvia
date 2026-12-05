package com.aylinlabs.nuvia

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.os.CancellationSignal
import android.os.Handler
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

internal data class OcrLine(val block: Int, val text: String, val region: OcrRegion?,
                            val words: List<OcrWord> = emptyList(), val shape: OcrQuad? = null)

internal class OcrRequest {
    private var revision = 0
    fun next(): Int = ++revision
    fun cancel() { revision++ }
    fun accepts(token: Int, authorized: Boolean, cancelled: Boolean): Boolean =
        token == revision && authorized && !cancelled
}

internal class PublicPhotoOcr(context: Context, private val photos: PhotoDecoder, private val main: Handler) {
    enum class Status { COMPLETE, UNSUPPORTED, UNAVAILABLE }
    data class Result(val status: Status, val document: OcrDocument? = null)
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
        Result(Status.COMPLETE, OcrEngine.recognize(app, bitmap, signal))
    } finally { bitmap.recycle() }

    fun cancel() { requests.cancel(); jobs.cancel() }
    fun close() { requests.cancel(); jobs.close() }

    companion object {
        private val busy = AtomicBoolean()
    }
}

internal fun clippedLine(text: String, limit: Int): String {
    if (text.length <= limit) return text
    val boundary = android.icu.text.BreakIterator.getCharacterInstance().apply { setText(text) }
    return text.substring(0, boundary.preceding(limit + 1).coerceAtLeast(0))
}
