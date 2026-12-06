package com.simplecraft.nuvia

import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

internal data class PhotoSize(val width: Int, val height: Int) {
    val pixels get() = width.toLong() * height
}

internal data class PhotoPoint(val x: Double, val y: Double)

internal data class PhotoRect(val left: Double, val top: Double, val right: Double, val bottom: Double)

internal data class PhotoZoom(val scale: Double = 1.0, val center: PhotoPoint = PhotoPoint(.5, .5))

/** A single transform maps oriented image coordinates to the viewport. */
internal class PhotoTransform(private val source: PhotoSize, initial: PhotoZoom = PhotoZoom()) {
    private var width = 0
    private var height = 0
    var state = initial
        private set
    val ready get() = width > 0 && height > 0
    private val fit get() = min(width.toDouble() / source.width, height.toDouble() / source.height)
    // Allow a closer view than 1:1 so a large viewport can show fewer, full-detail tiles.
    val maxZoom get() = (2.0 / fit).coerceIn(4.0, 64.0)
    val scale get() = fit * state.scale
    val zoomed get() = state.scale > 1.01
    private val imageWidth get() = source.width * scale
    private val imageHeight get() = source.height * scale
    val left get() = width / 2.0 - state.center.x * imageWidth
    val top get() = height / 2.0 - state.center.y * imageHeight
    val bounds get() = PhotoRect(left, top, left + imageWidth, top + imageHeight)
    val atLeftEdge get() = left >= -1
    val atRightEdge get() = left + imageWidth <= width + 1

    fun resize(width: Int, height: Int) {
        this.width = width
        this.height = height
        if (!ready) return
        state = state.copy(scale = state.scale.takeIf { it.isFinite() }?.coerceIn(1.0, maxZoom) ?: 1.0)
        constrain()
    }

    fun zoomBy(factor: Double, before: PhotoPoint, after: PhotoPoint = before) {
        if (!ready || !factor.isFinite() || factor <= 0.0) return
        val anchor = imageAt(before)
        state = state.copy(scale = (state.scale * factor).coerceIn(1.0, maxZoom))
        state = state.copy(center = PhotoPoint(
            anchor.x - (after.x - width / 2.0) / imageWidth,
            anchor.y - (after.y - height / 2.0) / imageHeight
        ))
        constrain()
    }

    fun pan(dx: Double, dy: Double) = zoomBy(1.0, PhotoPoint(0.0, 0.0), PhotoPoint(dx, dy))

    fun doubleTap(at: PhotoPoint) {
        if (!ready) return
        if (zoomed) {
            state = PhotoZoom()
        } else {
            val target = (1.0 / fit).coerceIn(2.5, 4.0)
            zoomBy(target / state.scale, at)
        }
    }

    fun settle(from: PhotoZoom, to: PhotoZoom, fraction: Double) {
        fun interpolate(a: Double, b: Double) = a + (b - a) * fraction
        // Reciprocal scale keeps a focal point stationary between two unconstrained zoom states.
        state = PhotoZoom(
            1.0 / interpolate(1.0 / from.scale, 1.0 / to.scale),
            PhotoPoint(interpolate(from.center.x, to.center.x), interpolate(from.center.y, to.center.y))
        )
        constrain()
    }

    fun imageAt(point: PhotoPoint) = PhotoPoint((point.x - left) / imageWidth, (point.y - top) / imageHeight)

    fun visible(): PhotoRect {
        val a = imageAt(PhotoPoint(0.0, 0.0))
        val b = imageAt(PhotoPoint(width.toDouble(), height.toDouble()))
        return PhotoRect(a.x.coerceIn(0.0, 1.0), a.y.coerceIn(0.0, 1.0),
            b.x.coerceIn(0.0, 1.0), b.y.coerceIn(0.0, 1.0))
    }

    private fun constrain() {
        fun center(value: Double, viewport: Int, image: Double): Double {
            val margin = (viewport / (2 * image)).coerceAtMost(.5)
            return if (value.isFinite()) value.coerceIn(margin, 1 - margin) else .5
        }
        state = state.copy(center = PhotoPoint(
            center(state.center.x, width, imageWidth),
            center(state.center.y, height, imageHeight)
        ))
    }
}

internal object PhotoSampling {
    fun target(source: PhotoSize, viewport: PhotoSize, edge: Int, pixels: Int): PhotoSize {
        val scale = minOf(1.0, viewport.width.toDouble() / source.width, viewport.height.toDouble() / source.height,
            edge.toDouble() / maxOf(source.width, source.height), sqrt(pixels.toDouble() / source.pixels))
        return PhotoSize((source.width * scale).roundToInt().coerceAtLeast(1),
            (source.height * scale).roundToInt().coerceAtLeast(1))
    }

    fun needsDetail(source: PhotoSize, displayScale: Double, base: PhotoSize): Boolean {
        val resolution = min(base.width.toDouble() / source.width, base.height.toDouble() / source.height)
        return resolution < .99 && displayScale > resolution * 1.18
    }
}

/** EXIF orientation operates on normalized edge coordinates, including reflected rotations. */
internal data class PhotoOrientation(private val exif: Int) {
    fun orientedSize(raw: PhotoSize) = if (exif in 5..8) PhotoSize(raw.height, raw.width) else raw
    fun fromRaw(x: Double, y: Double) = when (exif) {
        2 -> PhotoPoint(1 - x, y)
        3 -> PhotoPoint(1 - x, 1 - y)
        4 -> PhotoPoint(x, 1 - y)
        5 -> PhotoPoint(y, x)
        6 -> PhotoPoint(1 - y, x)
        7 -> PhotoPoint(1 - y, 1 - x)
        8 -> PhotoPoint(y, 1 - x)
        else -> PhotoPoint(x, y)
    }

    private fun toRaw(x: Double, y: Double): PhotoPoint = when (exif) {
        6 -> PhotoPoint(y, 1 - x)
        8 -> PhotoPoint(1 - y, x)
        else -> fromRaw(x, y)
    }

    fun rawRect(oriented: PhotoRect): PhotoRect {
        val a = toRaw(oriented.left, oriented.top)
        val b = toRaw(oriented.right, oriented.bottom)
        return PhotoRect(minOf(a.x, b.x), minOf(a.y, b.y), maxOf(a.x, b.x), maxOf(a.y, b.y))
    }
}

internal data class PhotoTile(val left: Int, val top: Int, val right: Int, val bottom: Int)

internal data class PhotoTilePlan(val sample: Int, val tiles: List<PhotoTile>)

internal fun photoTiles(raw: PhotoSize, visible: PhotoRect, screenScale: Double, maxTiles: Int): PhotoTilePlan {
    val tilePixels = 384
    var sample = 1
    while (sample < 128 && sample * 2 * screenScale <= 1.0) sample *= 2
    while (true) {
        val span = tilePixels.toLong() * sample
        fun first(fraction: Double, extent: Int) = floor(fraction * extent / span).toLong()
        fun last(fraction: Double, extent: Int) = (ceil(fraction * extent / span).toLong() - 1).coerceAtMost((extent - 1) / span)
        val left = first(visible.left, raw.width)
        val right = last(visible.right, raw.width)
        val top = first(visible.top, raw.height)
        val bottom = last(visible.bottom, raw.height)
        val count = (right - left + 1) * (bottom - top + 1)
        if (count <= maxTiles) {
            return PhotoTilePlan(sample, buildList {
                for (y in top..bottom) for (x in left..right) {
                    add(PhotoTile((x * span).toInt(), (y * span).toInt(),
                        minOf((x + 1) * span, raw.width.toLong()).toInt(),
                        minOf((y + 1) * span, raw.height.toLong()).toInt()))
                }
            })
        }
        sample *= 2
    }
}
