package com.simplecraft.nuvia

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Rect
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
                check(api.init(home.path, languages.joinToString("+"), TessBaseAPI.OEM_LSTM_ONLY))
                signal.throwIfCanceled()
                api.pageSegMode = TessBaseAPI.PageSegMode.PSM_AUTO
                val width = bitmap.width
                val height = bitmap.height
                api.setImage(bitmap)
                // Tesseract4Android copies the pixels into a native Pix in setImage.
                bitmap.recycle()
                signal.throwIfCanceled()
                signal.setOnCancelListener { api.stop() }
                try {
                    signal.throwIfCanceled()
                    if (api.getUTF8Text().isNullOrBlank()) return OcrDocument(emptyList())
                    signal.throwIfCanceled()
                    return readLines(api, width, height, signal)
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

    private fun readLines(api: TessBaseAPI, width: Int, height: Int, signal: CancellationSignal): OcrDocument {
        val iterator = api.resultIterator ?: return OcrDocument(emptyList())
        fun region(rect: Rect?) = rect?.let {
            OcrRegion.fromPixels(it.left, it.top, it.right, it.bottom, width, height)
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
                val box = region(iterator.getBoundingRect(RIL_TEXTLINE))
                val words = mutableListOf<OcrWord>()
                do {
                    signal.throwIfCanceled()
                    val word = iterator.getUTF8Text(RIL_WORD).orEmpty()
                    val wordBox = region(iterator.getBoundingRect(RIL_WORD))?.let(OcrQuad::rectangle)
                    val symbols = mutableListOf<OcrSymbol>()
                    do {
                        val symbol = iterator.getUTF8Text(RIL_SYMBOL).orEmpty()
                        if (symbol.isNotEmpty() && symbols.size < 64 && geometryBudget > 0) {
                            val shape = region(iterator.getBoundingRect(RIL_SYMBOL))?.let(OcrQuad::rectangle)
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
                    lines.add(OcrLine(block, text, box, words, box?.let(OcrQuad::rectangle)))
                    textBudget -= text.length + 2
                }
            }
            return OcrDocument(lines)
        } finally { iterator.delete() }
    }
}
