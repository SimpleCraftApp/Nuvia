package com.simplecraft.nuvia

internal data class EditCrop(val left: Float = 0f, val top: Float = 0f,
                            val right: Float = 1f, val bottom: Float = 1f) {
    val width get() = right - left
    val height get() = bottom - top

    /** Convert the oriented selection back into the source image's normalized coordinates. */
    fun source(turns: Int): EditCrop = when (turns.mod(4)) {
        1 -> EditCrop(top, 1f - right, bottom, 1f - left)
        2 -> EditCrop(1f - right, 1f - bottom, 1f - left, 1f - top)
        3 -> EditCrop(1f - bottom, left, 1f - top, right)
        else -> this
    }

    fun move(dx: Float, dy: Float): EditCrop {
        val x = dx.coerceIn(-left, 1f - right)
        val y = dy.coerceIn(-top, 1f - bottom)
        return EditCrop(left + x, top + y, right + x, bottom + y)
    }

    fun pixels(size: PhotoSize): PhotoTile {
        fun start(value: Float, limit: Int) =
            kotlin.math.floor(value.toDouble() * limit).toInt().coerceIn(0, limit - 1)
        fun end(value: Float, limit: Int, low: Int) =
            kotlin.math.ceil(value.toDouble() * limit).toInt().coerceIn(low + 1, limit)
        val x = start(left, size.width)
        val y = start(top, size.height)
        return PhotoTile(x, y, end(right, size.width, x), end(bottom, size.height, y))
    }

    companion object {
        fun centered(target: Float, image: Float): EditCrop {
            require(target > 0 && image > 0)
            val ratio = target / image
            val width = minOf(1f, ratio)
            val height = minOf(1f, 1f / ratio)
            return EditCrop((1 - width) / 2, (1 - height) / 2, (1 + width) / 2, (1 + height) / 2)
        }
    }
}

internal fun editSample(tile: PhotoTile): Int {
    val width = (tile.right - tile.left).toLong()
    val height = (tile.bottom - tile.top).toLong()
    var sample = 1
    while (maxOf(width, height) > 5120L * sample || width * height / sample / sample > 8_000_000L) {
        sample *= 2
    }
    return sample
}
