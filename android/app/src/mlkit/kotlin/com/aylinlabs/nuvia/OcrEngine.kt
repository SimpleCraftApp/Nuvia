package com.aylinlabs.nuvia

import android.content.Context
import android.graphics.Bitmap
import android.os.CancellationSignal
import android.graphics.Point
import android.graphics.Rect
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.common.MlKit
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions

internal object OcrEngine {
    private var initialized = false

    fun recognize(app: Context, bitmap: Bitmap, signal: CancellationSignal): OcrDocument {
        if (!initialized) {
            MlKit.initialize(app)
            initialized = true
        }
        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        try {
            // The worker holds the lease and bitmap until the native task actually completes.
            val text = Tasks.await(recognizer.process(InputImage.fromBitmap(bitmap, 0)))
            signal.throwIfCanceled()
            fun region(box: Rect?) = box?.let {
                OcrRegion.fromPixels(it.left, it.top, it.right, it.bottom, bitmap.width, bitmap.height)
            }
            fun shape(corners: Array<Point>?, box: Rect?): OcrQuad? =
                corners?.takeIf { it.size == 4 }?.map {
                    OcrPoint(it.x.toFloat() / bitmap.width, it.y.toFloat() / bitmap.height)
                }?.let(OcrQuad::fromCorners) ?: region(box)?.let(OcrQuad::rectangle)
            var geometryBudget = 8192
            var textBudget = 96 * 1024
            val lines = buildList {
                for ((block, group) in text.textBlocks.withIndex()) {
                    if (size >= 512 || textBudget <= 0) break
                    for (line in group.lines) {
                        signal.throwIfCanceled()
                        if (size >= 512 || textBudget <= 0) break
                        if (line.text.isBlank()) continue
                        val content = clippedLine(line.text, minOf(textBudget, 2048))
                        if (content.isEmpty()) break
                        textBudget -= content.length + 2
                        val words = buildList {
                            for (word in line.elements.take(256)) {
                                if (geometryBudget <= 0) break
                                geometryBudget--
                                val symbols = word.symbols.take(minOf(64, geometryBudget)).map { symbol ->
                                    OcrSymbol(symbol.text, shape(symbol.cornerPoints, symbol.boundingBox))
                                }
                                geometryBudget -= symbols.size
                                add(OcrWord(word.text, shape(word.cornerPoints, word.boundingBox), symbols))
                            }
                        }
                        add(OcrLine(block, content, region(line.boundingBox), words, shape(line.cornerPoints, line.boundingBox)))
                    }
                }
            }
            return OcrDocument(lines)
        } finally { recognizer.close() }
    }
}
