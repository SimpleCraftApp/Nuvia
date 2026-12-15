package com.simplecraft.nuvia

import android.content.ContentResolver
import android.graphics.Bitmap
import android.os.CancellationSignal
import android.util.Size
import kotlin.math.abs

/** 9x8 RGB samples. Hash bands only shortlist candidates, never establish file equality. */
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
        return max - min >= 32 && error <= 72 * 3 * 14 * 14
    }

    companion object {
        fun read(resolver: ContentResolver, item: StorageItem, signal: CancellationSignal): PhotoSignature {
            signal.throwIfCanceled()
            val source = resolver.loadThumbnail(item.uri, Size(128, 128), signal)
            try {
                signal.throwIfCanceled()
                // Scale before a possible hardware-to-software copy.
                val scaled = Bitmap.createScaledBitmap(source, 9, 8, true)
                try {
                    val pixels = IntArray(72)
                    val readable = if (scaled.config == Bitmap.Config.HARDWARE) {
                        scaled.copy(Bitmap.Config.ARGB_8888, false) ?: throw java.io.IOException()
                    } else scaled
                    try { readable.getPixels(pixels, 0, 9, 0, 0, 9, 8) }
                    finally { if (readable !== scaled) readable.recycle() }
                    return PhotoSignature(pixels)
                } finally { if (scaled !== source) scaled.recycle() }
            } finally { source.recycle() }
        }

        fun compatible(a: StorageItem, b: StorageItem): Boolean {
            if (a.identity.video || b.identity.video || a.identity.uri == b.identity.uri) return false
            val x = (a.width ?: return false).toDouble() * (b.height ?: return false)
            val y = (b.width ?: return false).toDouble() * (a.height ?: return false)
            return x > 0 && y > 0 && abs(x - y) <= .04 * maxOf(x, y)
        }
    }
}
