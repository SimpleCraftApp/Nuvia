package com.simplecraft.nuvia

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Rect
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import kotlin.math.abs
import kotlin.math.atan
import kotlin.math.sqrt
import android.os.CancellationSignal
import com.googlecode.tesseract.android.TessBaseAPI
import com.googlecode.tesseract.android.TessBaseAPI.PageIteratorLevel.*
import java.io.File

/** On-device recognition. The viewer owns the OCR job, access checks and selection document. */
internal object OcrEngine {
    private val languages = listOf("eng", "deu", "fra", "spa", "por", "ind")

    /** Takes ownership of the unshared software bitmap, including on failure and cancellation. */
    fun recognize(app: Context, bitmap: Bitmap, signal: CancellationSignal): OcrDocument {
        try {
            signal.throwIfCanceled()
            val home = prepareModels(app, signal)
            val api = TessBaseAPI()
            try {
                val primary = when (app.resources.configuration.locales[0].language) {
                    "pt" -> "por"
                    "de" -> "deu"
                    "fr" -> "fra"
                    "es" -> "spa"
                    "id", "in" -> "ind"
                    else -> "eng"
                }
                val ordered = listOf(primary) + (languages - primary)
                check(api.init(home.path, ordered.joinToString("+"), TessBaseAPI.OEM_LSTM_ONLY))
                signal.throwIfCanceled()
                api.pageSegMode = TessBaseAPI.PageSegMode.PSM_AUTO
                val width = bitmap.width
                val height = bitmap.height
                val correction = singleLine(bitmap, signal)
                if (correction != null) api.pageSegMode = TessBaseAPI.PageSegMode.PSM_SINGLE_LINE
                try {
                    api.setImage(correction?.first ?: bitmap)
                } finally {
                    correction?.first?.recycle()
                }
                // Tesseract4Android copies the pixels into a native Pix in setImage.
                bitmap.recycle()
                signal.throwIfCanceled()
                signal.setOnCancelListener { api.stop() }
                try {
                    signal.throwIfCanceled()
                    if (api.getUTF8Text().isNullOrBlank()) return OcrDocument(emptyList())
                    signal.throwIfCanceled()
                    return readLines(api, width, height, signal, correction?.second)
                } finally {
                    signal.setOnCancelListener(null)
                }
            } finally {
                api.recycle()
            }
        } finally {
            if (!bitmap.isRecycled) bitmap.recycle()
        }
    }

    private fun prepareModels(app: Context, signal: CancellationSignal): File {
        val home = File(app.noBackupFilesDir, "ocr-benchmark-4.9.0-latin")
        val data = File(home, "tessdata").apply { check(isDirectory || mkdirs()) }
        for (lang in languages) {
            signal.throwIfCanceled()
            val name = "$lang.traineddata"
            val file = File(data, name)
            if (file.isFile) continue
            val pending = File(data, "$name.partial")
            try {
                app.assets.open("tessdata/$name").use { input ->
                    pending.outputStream().use { output -> input.copyTo(output) }
                }
                signal.throwIfCanceled()
                check(pending.renameTo(file))
            } finally { pending.delete() }
        }
        return home
    }

    // Only consider a single small tilted strip of dark ink on a light page.
    // Dense pages, photographs and full-size inputs keep automatic segmentation.
    private fun singleLine(src: Bitmap, signal: CancellationSignal): Pair<Bitmap, Matrix>? {
        val w = src.width
        val h = src.height
        if (w < 100 || h < 60 || w.toLong() * h > 1500000 || src.config == Bitmap.Config.HARDWARE) return null
        val row = IntArray(w)
        var n = 0
        var xSum = 0.0
        var ySum = 0.0
        var xx = 0.0
        var yy = 0.0
        var xy = 0.0
        var left = w
        var right = 0
        var top = h
        var bottom = 0
        for (y in 0 until h) {
            if (y % 32 == 0) signal.throwIfCanceled()
            src.getPixels(row, 0, w, 0, y, w, 1)
            for (x in row.indices) {
                val pixel = row[x]
                if (Color.alpha(pixel) < 200 || Color.green(pixel) > 190) continue
                if (++n > w * h / 80) return null
                xSum += x
                ySum += y
                xx += x.toDouble() * x
                yy += y.toDouble() * y
                xy += x.toDouble() * y
                left = minOf(left, x)
                right = maxOf(right, x)
                top = minOf(top, y)
                bottom = maxOf(bottom, y)
            }
        }
        if (n < 100 || right - left !in 64..720 || bottom - top > 260) return null
        val variance = xx - xSum * xSum / n
        val slope = (xy - xSum * ySum / n) / variance
        val residual = (yy - ySum * ySum / n - slope * slope * variance) / n
        if (abs(slope) !in .10.. .45 || residual !in 2.0..75.0 || variance < n * residual * 12) return null
        val angle = -Math.toDegrees(atan(slope)).toFloat()
        val width = ((right - left + 8) * sqrt(1 + slope * slope)).toInt() + 32
        val height = (sqrt(residual) * 10).toInt() + 32
        val transform = Matrix().apply {
            setTranslate(-(left + right) / 2f, -(ySum / n + slope * ((left + right) / 2.0 - xSum / n)).toFloat())
            postRotate(angle)
            postTranslate(width / 2f, height / 2f)
            postScale(2f, 2f)
        }
        val inverse = Matrix()
        if (!transform.invert(inverse)) return null
        // Do not lose outliers such as punctuation outside the fitted line.
        val point = FloatArray(2)
        for (y in top..bottom) {
            signal.throwIfCanceled()
            src.getPixels(row, 0, w, 0, y, w, 1)
            for (x in left..right) if (Color.green(row[x]) <= 190) {
                point[0] = x.toFloat()
                point[1] = y.toFloat()
                transform.mapPoints(point)
                if (point[0] !in 4f..(2f*width-4) || point[1] !in 4f..(2f*height-4)) return null
            }
        }
        val out = Bitmap.createBitmap(width * 2, height * 2, Bitmap.Config.ARGB_8888)
        Canvas(out).apply {
            drawColor(Color.WHITE)
            drawBitmap(src, transform, Paint(Paint.FILTER_BITMAP_FLAG))
        }
        return out to inverse
    }

    private fun readLines(api: TessBaseAPI, width: Int, height: Int, signal: CancellationSignal, inverse: Matrix?): OcrDocument {
        val iterator = api.resultIterator ?: return OcrDocument(emptyList())
        fun quad(rect: Rect?): OcrQuad? {
            if (rect == null || rect.isEmpty) return null
            if (inverse == null) return OcrRegion.fromPixels(rect.left, rect.top, rect.right, rect.bottom,
                width, height)?.let(OcrQuad::rectangle)
            val l = rect.left.toFloat()
            val r = rect.right.toFloat()
            val t = rect.top.toFloat()
            val b = rect.bottom.toFloat()
            val points = floatArrayOf(l,t,r,t,r,b,l,b)
            inverse.mapPoints(points)
            return OcrQuad.fromCorners(List(4) {
                OcrPoint((points[2*it]/width).coerceIn(0f,1f), (points[2*it+1]/height).coerceIn(0f,1f))
            })
        }
        val lines = mutableListOf<OcrLine>()
        var block = -1
        var textBudget = 96 * 1024
        var geometryBudget = 8192
        try {
            iterator.begin()
            var more = true
            while (more && lines.size < 512 && textBudget > 0 && geometryBudget > 0) {
                signal.throwIfCanceled()
                if (iterator.isAtBeginningOf(RIL_BLOCK) || block < 0) block++
                val raw = iterator.getUTF8Text(RIL_TEXTLINE).orEmpty().trim()
                val text = clippedLine(raw, minOf(textBudget, 2048))
                val box = quad(iterator.getBoundingRect(RIL_TEXTLINE))
                val words = mutableListOf<OcrWord>()
                do {
                    signal.throwIfCanceled()
                    val word = iterator.getUTF8Text(RIL_WORD).orEmpty()
                    val wordBox = quad(iterator.getBoundingRect(RIL_WORD))
                    val symbols = mutableListOf<OcrSymbol>()
                    do {
                        val symbol = iterator.getUTF8Text(RIL_SYMBOL).orEmpty()
                        if (symbol.isNotEmpty() && symbols.size < 64 && geometryBudget > 0) {
                            val shape = quad(iterator.getBoundingRect(RIL_SYMBOL))
                            symbols.add(OcrSymbol(symbol, shape))
                            geometryBudget--
                        }
                        more = iterator.next(RIL_SYMBOL)
                    } while (more && !iterator.isAtBeginningOf(RIL_WORD))
                    if (word.isNotBlank() && words.size < 256 && geometryBudget > 0) {
                        words.add(OcrWord(word, wordBox, symbols))
                        geometryBudget--
                    }
                } while (more && !iterator.isAtBeginningOf(RIL_TEXTLINE))
                if (text.isNotBlank()) {
                    lines.add(OcrLine(block, text, box?.bounds, words, box))
                    textBudget -= text.length + 2
                }
            }
            return OcrDocument(lines)
        } finally { iterator.delete() }
    }
}
