package com.simplecraft.nuvia

import kotlin.math.roundToInt
import kotlin.math.sqrt

/** Sizes are oriented physical pixels. A grid preview retains its aspect for viewer transitions. */
internal object PrivatePhotoSampling {
    private const val THUMB_EDGE = 1536
    private const val THUMB_PIXELS = 860_000

    fun viewport(width: Int, height: Int): PhotoSize {
        fun bucket(size: Int) = (size.coerceIn(1, 768) + 63) / 64 * 64
        return PhotoSize(bucket(width), bucket(height))
    }

    fun thumbnail(source: PhotoSize, viewport: PhotoSize): PhotoSize {
        val cover = maxOf(viewport.width.toDouble() / source.width, viewport.height.toDouble() / source.height)
        val scale = minOf(1.0, cover, THUMB_EDGE.toDouble() / maxOf(source.width, source.height),
            sqrt(THUMB_PIXELS.toDouble() / source.pixels))
        return PhotoSize((source.width * scale).roundToInt().coerceAtLeast(1),
            (source.height * scale).roundToInt().coerceAtLeast(1))
    }

    fun fullscreen(source: PhotoSize, animated: Boolean): PhotoSize {
        val edge = if (animated) 1280 else 3072
        val pixels = if (animated) 1280 * 1280 else 6_000_000
        return PhotoSampling.target(source, PhotoSize(edge, edge), edge, pixels)
    }
}
