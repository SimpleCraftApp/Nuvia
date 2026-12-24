package com.simplecraft.nuvia

import android.content.ContentResolver
import android.graphics.Bitmap
import android.os.CancellationSignal
import android.util.Size
import kotlin.math.abs

/** 9x9 RGB samples. Hash bands only shortlist candidates, never establish file equality. */
internal class PhotoSignature(private val pixels: IntArray) {
    private fun light(i: Int): Int {
        val color = pixels[i]
        return ((color shr 16 and 255) * 3 + (color shr 8 and 255) * 6 + (color and 255)) / 10
    }
    private val hash = (0 until 64).fold(0L) { bits, i ->
        val j = i + i / 8
        if (light(j) > light(j + 1) + 3) bits or (1L shl i) else bits
    }
    fun bands() = List(4) { ((hash ushr (it * 16)) and 65535L).toString() }

    fun resembles(other: PhotoSignature): Boolean {
        if (java.lang.Long.bitCount(hash xor other.hash) > 8) return false
        var error = 0
        var min = 255
        var max = 0
        for (i in pixels.indices) {
            val value = light(i)
            min = minOf(min, value)
            max = maxOf(max, value)
            for (channel in 0..2) {
                val shift = channel * 8
                val delta = (pixels[i] shr shift and 255) - (other.pixels[i] shr shift and 255)
                error += delta * delta
            }
        }
        return max - min >= 32 && error <= pixels.size * 3 * 14 * 14
    }

    // Resolve orientation from the rendered provider thumbnail, which may already
    // incorporate EXIF. Never rotate the user's pixels or trust EXIF twice.
    fun orientations(): List<PhotoSignature> {
        if (pixels.size != 81) return listOf(this)
        // A one-dimensional ramp cannot reliably distinguish reversal from inversion.
        val textured = (9..80).any { abs(light(it) - light(it - 9)) > 8 } &&
            (1..80).any { it % 9 != 0 && abs(light(it) - light(it - 1)) > 8 }
        return listOf(this, rotate(1), rotate(3)) + if (textured) listOf(rotate(2)) else emptyList()
    }

    private fun rotate(turns: Int) = PhotoSignature(IntArray(81) {
        val x = it % 9
        val y = it / 9
        pixels[when (turns) {
            1 -> (8 - x) * 9 + y
            2 -> 80 - it
            else -> x * 9 + 8 - y
        }]
    })

    companion object {
        fun read(resolver: ContentResolver, item: StorageItem, signal: CancellationSignal): PhotoSignature {
            signal.throwIfCanceled()
            val source = resolver.loadThumbnail(item.uri, Size(128, 128), signal)
            try {
                signal.throwIfCanceled()
                // Scale before a possible hardware-to-software copy.
                val scaled = Bitmap.createScaledBitmap(source, 9, 9, true)
                try {
                    val pixels = IntArray(81)
                    val readable = if (scaled.config == Bitmap.Config.HARDWARE) {
                        scaled.copy(Bitmap.Config.ARGB_8888, false) ?: throw java.io.IOException()
                    } else scaled
                    try { readable.getPixels(pixels, 0, 9, 0, 0, 9, 9) }
                    finally { if (readable !== scaled) readable.recycle() }
                    return PhotoSignature(pixels)
                } finally { if (scaled !== source) scaled.recycle() }
            } finally { source.recycle() }
        }

        fun compatible(a: StorageItem, b: StorageItem): Boolean {
            if (a.identity.video || b.identity.video || a.identity.uri == b.identity.uri) return false
            val x = (a.width ?: return false).toDouble() * (b.height ?: return false)
            val y = (b.width ?: return false).toDouble() * (a.height ?: return false)
            if (x <= 0 || y <= 0) return false
            val rotatedX = a.width.toDouble() * b.width
            val rotatedY = a.height.toDouble() * b.height
            return abs(x - y) <= .04 * maxOf(x, y) ||
                abs(rotatedX - rotatedY) <= .04 * maxOf(rotatedX, rotatedY)
        }
    }
}
