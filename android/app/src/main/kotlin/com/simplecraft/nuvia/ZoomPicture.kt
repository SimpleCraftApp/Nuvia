package com.simplecraft.nuvia

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.drawable.AnimatedImageDrawable
import android.view.animation.DecelerateInterpolator
import android.widget.ImageView
import android.widget.OverScroller
import kotlin.math.roundToInt

internal class ZoomPicture(
    context: Context,
    initial: PhotoFrame,
    zoom: PhotoZoom,
    private val privateMedia: Boolean = false,
    private val onViewportChanged: (ZoomPicture) -> Unit,
) : ImageView(context) {
    private val transform = PhotoTransform(initial.source, zoom)
    private val scroller = OverScroller(context)
    private var zoomMotion: ValueAnimator? = null
    private var flingX = 0
    private var flingY = 0
    private val panFrame = object : Runnable {
        override fun run() {
            if (!scroller.computeScrollOffset()) return
            val stateBefore = transform.state
            val x = scroller.currX
            val y = scroller.currY
            panBy((x - flingX).toFloat(), (y - flingY).toFloat())
            flingX = x
            flingY = y
            if (transform.state != stateBefore || (x == 0 && y == 0)) {
                postOnAnimation(this)
            } else {
                scroller.forceFinished(true)
            }
        }
    }
    private val baseMatrix = Matrix()
    private val rawMatrix = Matrix()
    private val rawValues = floatArrayOf(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 1f)
    private val tileRect = RectF()
    private val clipRect = RectF()
    private val tilePaint = Paint(Paint.FILTER_BITMAP_FLAG)
    private var layer: PhotoLayer? = null
    private var original: PhotoFrame? = initial
    private val imageMemory = MemoryTelemetry.open(
        when {
            privateMedia && initial.drawable is AnimatedImageDrawable -> MemoryResource.VAULT_ANIMATION
            privateMedia -> MemoryResource.VAULT_STILL
            initial.drawable is AnimatedImageDrawable -> MemoryResource.PUBLIC_ANIMATION
            else -> MemoryResource.PUBLIC_STILL
        }, allocatedBytes = initial.bitmap?.allocationByteCount?.toLong() ?: 0L,
    )
    private val tileMemory = MemoryTelemetry.open(MemoryResource.DISPLAYED_ZOOM_TILES, count = 0)
    var frame: PhotoFrame? = initial
        private set
    val state get() = transform.state
    val zoomed get() = transform.zoomed
    val atLeftEdge get() = transform.atLeftEdge
    val atRightEdge get() = transform.atRightEdge
    var rendererEdge = 2048
        private set
    val tileCount get() = layer?.tiles?.size ?: 0
    val displayedTiles get() = layer
    val hasRefinedFrame get() = frame != null && frame !== original
    val viewport get() = if (transform.ready) PhotoViewport(transform.visible(), transform.scale) else null
    val ocrImageBounds get() = transform.bounds.takeIf { transform.ready }

    init {
        scaleType = ScaleType.MATRIX
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        setImageDrawable(initial.drawable)
    }

    fun zoomBy(factor: Float, before: PhotoPoint, after: PhotoPoint) {
        transform.zoomBy(factor.toDouble(), before, after)
        applyTransform()
    }

    fun panBy(dx: Float, dy: Float) {
        transform.pan(dx.toDouble(), dy.toDouble())
        applyTransform()
    }

    fun doubleTap(x: Float, y: Float, animate: Boolean = false) {
        stopMotion()
        val before = transform.state
        transform.doubleTap(PhotoPoint(x.toDouble(), y.toDouble()))
        val target = transform.state
        if (!animate || before == target) {
            applyTransform()
            return
        }
        transform.settle(before, target, 0.0)
        zoomMotion = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = ViewerMotion.CONTROLS
            interpolator = DecelerateInterpolator()
            addUpdateListener {
                transform.settle(before, target, it.animatedFraction.toDouble())
                applyTransform()
            }
            start()
        }
    }

    fun fling(vx: Float, vy: Float) {
        if (!zoomed || maxOf(kotlin.math.abs(vx), kotlin.math.abs(vy)) < 420f) return
        stopMotion()
        flingX = 0
        flingY = 0
        scroller.fling(0, 0, vx.roundToInt(), vy.roundToInt(), -width, width, -height, height)
        postOnAnimation(panFrame)
    }

    fun stopMotion() {
        zoomMotion?.removeAllUpdateListeners()
        zoomMotion?.cancel()
        zoomMotion = null
        scroller.forceFinished(true)
        removeCallbacks(panFrame)
    }

    override fun onDetachedFromWindow() {
        stopMotion()
        super.onDetachedFromWindow()
    }

    fun showDetail(detail: PhotoDetail) {
        when (detail) {
            is PhotoDetail.Tiles -> layer = detail.layer
            is PhotoDetail.Frame -> {
                layer = null
                frame = detail.photo
                setImageDrawable(detail.photo.drawable)
            }
        }
        updateMemory()
        applyTransform(notify = false)
    }

    fun clearDetail(releaseFrame: Boolean) {
        val base = original ?: return
        layer = null
        if (releaseFrame && frame !== base) {
            frame = base
            setImageDrawable(base.drawable)
        }
        updateMemory()
        applyTransform(notify = false)
    }

    fun releaseMedia() {
        val base = original ?: return
        stopMotion()
        layer = null
        frame = null
        original = null
        (base.drawable as? AnimatedImageDrawable)?.stop()
        setImageDrawable(null)
        try {
            base.releaseSource?.invoke()
        } finally {
            imageMemory?.close()
            tileMemory?.close()
        }
    }

    private fun updateMemory() {
        if (imageMemory != null) {
            val originalBitmap = original?.bitmap
            val base = originalBitmap?.allocationByteCount?.toLong() ?: 0L
            val refined = frame?.bitmap?.takeUnless { it === originalBitmap }?.allocationByteCount ?: 0
            imageMemory.update(1, base + refined)
        }
        if (tileMemory != null) {
            val tiles = layer?.tiles.orEmpty()
            tileMemory.update(tiles.size, tiles.sumOf { it.bitmap.allocationByteCount.toLong() })
        }
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        stopMotion()
        transform.resize(w, h)
        applyTransform()
    }

    private fun applyTransform(notify: Boolean = true) {
        if (!transform.ready) return
        val shown = drawable ?: return
        val bounds = transform.bounds
        baseMatrix.setScale(
            ((bounds.right - bounds.left) / shown.intrinsicWidth).toFloat(),
            ((bounds.bottom - bounds.top) / shown.intrinsicHeight).toFloat()
        )
        baseMatrix.postTranslate(bounds.left.toFloat(), bounds.top.toFloat())
        imageMatrix = baseMatrix
        layer?.let { detail ->
            fun point(x: Double, y: Double): PhotoPoint {
                val oriented = detail.orientation.fromRaw(x, y)
                return PhotoPoint(bounds.left + oriented.x * (bounds.right - bounds.left),
                    bounds.top + oriented.y * (bounds.bottom - bounds.top))
            }
            val a = point(0.0, 0.0)
            val b = point(1.0, 0.0)
            val c = point(0.0, 1.0)
            rawValues[0] = ((b.x - a.x) / detail.raw.width).toFloat()
            rawValues[1] = ((c.x - a.x) / detail.raw.height).toFloat()
            rawValues[2] = a.x.toFloat()
            rawValues[3] = ((b.y - a.y) / detail.raw.width).toFloat()
            rawValues[4] = ((c.y - a.y) / detail.raw.height).toFloat()
            rawValues[5] = a.y.toFloat()
            rawMatrix.setValues(rawValues)
        }
        invalidate()
        if (notify) onViewportChanged(this)
    }

    override fun onDraw(canvas: Canvas) {
        rendererEdge = minOf(canvas.maximumBitmapWidth, canvas.maximumBitmapHeight).coerceAtLeast(1)
        val tiles = layer?.tiles.orEmpty()
        if (tiles.isEmpty()) {
            super.onDraw(canvas)
            return
        }
        if (frame?.mime == "image/jpeg") {
            super.onDraw(canvas)
        } else {
            // Exclude the low-resolution layer so transparent PNG regions are composited once.
            val base = canvas.save()
            for (tile in tiles) {
                if (maxOf(tile.bitmap.width, tile.bitmap.height) <= rendererEdge) {
                    rect(tile)
                    rawMatrix.mapRect(clipRect, tileRect)
                    canvas.clipOutRect(clipRect)
                }
            }
            super.onDraw(canvas)
            canvas.restoreToCount(base)
        }
        val detail = canvas.save()
        canvas.concat(rawMatrix)
        for (tile in tiles) {
            if (maxOf(tile.bitmap.width, tile.bitmap.height) <= rendererEdge) {
                rect(tile)
                canvas.drawBitmap(tile.bitmap, null, tileRect, tilePaint)
            }
        }
        canvas.restoreToCount(detail)
    }

    private fun rect(tile: DecodedPhotoTile) {
        val rect = tile.rect
        tileRect.set(rect.left.toFloat(), rect.top.toFloat(), rect.right.toFloat(), rect.bottom.toFloat())
    }
}
