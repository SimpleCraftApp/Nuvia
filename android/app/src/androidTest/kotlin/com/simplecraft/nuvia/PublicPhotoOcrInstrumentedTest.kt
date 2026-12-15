package com.simplecraft.nuvia

import android.app.Activity
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.net.Uri
import android.os.Bundle
import android.os.Debug
import android.os.Handler
import android.os.Looper
import android.os.CancellationSignal
import android.os.OperationCanceledException
import android.os.SystemClock
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PublicPhotoOcrInstrumentedTest {
    @Test fun recognizerRecyclesCancelledInputWithoutStartingRecognition() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val image = Bitmap.createBitmap(32, 32, Bitmap.Config.ARGB_8888)
        val cancelled = CancellationSignal().apply { cancel() }
        try {
            OcrEngine.recognize(context, image, cancelled)
            fail("Accepted a cancelled OCR request")
        } catch (_: OperationCanceledException) {
            assertTrue(image.isRecycled)
        } finally {
            if (!image.isRecycled) image.recycle()
        }
    }

    @Test fun nativeRecognitionWorksAfterTheInputIsRecycled() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val image = Bitmap.createBitmap(540, 140, Bitmap.Config.ARGB_8888)
        Canvas(image).apply {
            drawColor(Color.WHITE)
            drawText("OFFLINE TEXT", 25f, 96f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.BLACK
                typeface = Typeface.DEFAULT_BOLD
                textSize = 56f
            })
        }
        try {
            val result = OcrEngine.recognize(context, image, CancellationSignal())
            assertTrue(image.isRecycled)
            assertTrue(result.text.contains("OFFLINE TEXT", ignoreCase = true))
            assertTrue(result.words.isNotEmpty())
            assertTrue(result.atoms.isNotEmpty())
        } finally {
            if (!image.isRecycled) image.recycle()
        }
    }

    @Test fun syntheticCorpusUsesBundledRecognizerAndReportsLocalMeasurements() {
        val instrument = InstrumentationRegistry.getInstrumentation()
        val context = instrument.targetContext
        val ocr = PublicPhotoOcr(context, PhotoDecoder(context.contentResolver, context.resources),
            Handler(Looper.getMainLooper()))
        val samples = listOf(
            Sample("screenshot_cold", listOf("OFFLINE TEXT", "Meeting agenda")),
            Sample("screenshot_warm", listOf("OFFLINE TEXT", "Meeting agenda")),
            Sample("french", listOf("École nationale", "Réunion à midi")),
            Sample("german", listOf("Grüße aus Köln", "Öffnungszeiten")),
            Sample("spanish", listOf("Información pública", "Mañana por la mañana")),
            Sample("portuguese", listOf("Atenção à recepção", "Informações gerais")),
            Sample("indonesian", listOf("Selamat pagi", "Perpustakaan umum")),
            Sample("print", listOf("Quarterly report", "First paragraph", "Operating costs", "Second paragraph", "Actions and owners")),
            Sample("sign", listOf("STATION ROAD"), background = 0xffffdf74.toInt()),
            Sample("small_rotated", listOf("Room 204"), size = 25f, angle = -17f),
            Sample("low_light", listOf("Evening hours"), background = 0xff292a2c.toInt(), ink = 0xff777a80.toInt()),
            Sample("no_text", emptyList())
        )
        try {
            for (sample in samples) {
                val file = File.createTempFile("ocr-fixture-", ".png", context.cacheDir)
                try {
                    render(sample, file)
                    val done = CountDownLatch(1)
                    var result: PublicPhotoOcr.Result? = null
                    val baseline = Debug.getPss()
                    val peak = AtomicLong(baseline)
                    val sampling = AtomicBoolean(true)
                    val sampler = Thread {
                        while (sampling.get()) {
                            peak.accumulateAndGet(Debug.getPss(), ::maxOf)
                            SystemClock.sleep(50)
                        }
                    }.apply { start() }
                    val start = SystemClock.elapsedRealtime()
                    try {
                        instrument.runOnMainSync { ocr.recognize(Uri.fromFile(file), { true }) {
                            result = it
                            done.countDown()
                        } }
                        assertTrue("Recognition timed out", done.await(30, TimeUnit.SECONDS))
                    } finally {
                        sampling.set(false)
                        sampler.join()
                    }
                    val elapsed = SystemClock.elapsedRealtime() - start
                    val outcome = requireNotNull(result)
                    assertEquals(PublicPhotoOcr.Status.COMPLETE, outcome.status)
                    val raw = requireNotNull(outcome.document).text
                    val expected = sample.lines.joinToString(" ")
                    val normalize = { value: String -> value.lowercase(java.util.Locale.ROOT)
                        .replace(Regex("\\s+"), " ").trim() }
                    val actual = normalize(raw)
                    val truth = normalize(expected)
                    val vocab = (truth.split(" ") + actual.split(" ")).distinct()
                    fun words(s: String) = if (s.isEmpty()) "" else s.split(" ").map { vocab.indexOf(it).toChar() }.joinToString("")
                    val errorRate = distance(actual, truth).toDouble() / truth.length.coerceAtLeast(1)
                    SystemClock.sleep(500)
                    instrument.sendStatus(Activity.RESULT_OK, Bundle().apply {
                        putString("ocr_fixture", sample.name)
                        putLong("elapsedMs", elapsed)
                        putDouble("characterErrorRate", errorRate)
                        putDouble("wordErrorRate", distance(words(actual), words(truth)).toDouble() / words(truth).length.coerceAtLeast(1))
                        putBoolean("miss", actual.isEmpty() && truth.isNotEmpty())
                        putBoolean("falsePositive", actual.isNotEmpty() && truth.isEmpty())
                        putLong("baselinePssKiB", baseline)
                        putLong("peakPssKiB", peak.get())
                        putLong("settledPssKiB", Debug.getPss())
                    })
                    if (sample.name.startsWith("screenshot") || sample.name in
                        setOf("french", "german", "spanish", "portuguese", "indonesian"))
                        assertTrue("${sample.name}: CER $errorRate", errorRate < .25)
                    if (sample.name == "no_text") assertTrue(actual.isEmpty())
                } finally { file.delete() }
            }
        } finally { instrument.runOnMainSync { ocr.close() } }
    }

    private data class Sample(val name: String, val lines: List<String>,
                              val size: Float = 64f, val angle: Float = 0f,
                              val background: Int = Color.WHITE, val ink: Int = Color.BLACK)

    private fun render(sample: Sample, file: File) {
        val bitmap = Bitmap.createBitmap(1100, 790, Bitmap.Config.ARGB_8888)
        try {
            val canvas = Canvas(bitmap)
            canvas.drawColor(sample.background)
            canvas.rotate(sample.angle, 400f, 310f)
            val ink = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = sample.ink
                textSize = sample.size
                typeface = Typeface.create("sans-serif", Typeface.NORMAL)
            }
            sample.lines.forEachIndexed { index, line -> canvas.drawText(line, 80f, 135f + 105f * index, ink) }
            file.outputStream().use { assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)) }
        } finally { bitmap.recycle() }
    }

    private fun distance(actual: String, expected: String): Int {
        var previous = IntArray(expected.length + 1) { it }
        for ((index, char) in actual.withIndex()) {
            val line = IntArray(expected.length + 1)
            line[0] = index + 1
            for (j in expected.indices) {
                line[j + 1] = minOf(line[j] + 1, previous[j + 1] + 1,
                    previous[j] + if (char == expected[j]) 0 else 1)
            }
            previous = line
        }
        return previous.last()
    }
}
