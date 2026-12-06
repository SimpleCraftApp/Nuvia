package com.simplecraft.nuvia

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.os.Bundle
import android.view.View
import android.widget.FrameLayout

/** The public launch carries screen pixels only. Private origins stay in the vault Activity. */
internal class ViewerOrigin private constructor(
    private val screen: RectF,
    val radius: Float,
    private val rotation: Int,
    private val windowWidth: Int
) {
    fun inView(root: View): RectF? {
        if (!root.isAttachedToWindow || root.width == 0 || root.height == 0 ||
            root.display?.rotation != rotation || root.rootView.width != windowWidth) return null
        val (x, y) = IntArray(2).also(root::getLocationOnScreen)
        val bounds = RectF(screen).apply { offset(-x.toFloat(), -y.toFloat()) }
        return bounds.takeIf {
            it.left >= -1 && it.top >= -1 && it.right <= root.width + 1 && it.bottom <= root.height + 1
        }
    }

    private fun bundle() = Bundle().apply {
        putFloatArray("rect", floatArrayOf(screen.left, screen.top, screen.right, screen.bottom, radius))
        putInt("rotation", rotation)
        putInt("width", windowWidth)
    }

    companion object {
        private const val EXTRA = "nuvia.viewer.origin"

        fun attach(activity: Activity, intent: Intent, map: Map<*, *>?) {
            val root = activity.findViewById<View>(android.R.id.content) ?: return
            val rotation = root.display?.rotation ?: return
            val (x, y) = IntArray(2).also(root::getLocationOnScreen)
            val view = activity.window.decorView
            val numbers = listOf("left", "top", "right", "bottom", "radius").map {
                (map?.get(it) as? Number)?.toFloat() ?: return
            }
            val (left, top, right, bottom, radius) = numbers
            if (!numbers.all(Float::isFinite) || left < 0 || top < 0 ||
                right > view.width || bottom > view.height || right - left < 16 || bottom - top < 16 ||
                radius !in 0f..96f) return
            val origin = ViewerOrigin(RectF(left + x, top + y, right + x, bottom + y),
                radius, rotation, view.width)
            intent.putExtra(EXTRA, origin.bundle())
        }

        fun take(intent: Intent): ViewerOrigin? {
            val bundle = intent.getBundleExtra(EXTRA) ?: return null
            intent.removeExtra(EXTRA)
            val values = bundle.getFloatArray("rect") ?: return null
            if (values.size != 5 || !values.all(Float::isFinite)) return null
            return ViewerOrigin(RectF(values[0], values[1], values[2], values[3]),
                values[4], bundle.getInt("rotation"), bundle.getInt("width"))
        }

        fun fromTile(tile: View, radius: Float): ViewerOrigin? {
            val rotation = tile.display?.rotation ?: return null
            val visible = Rect()
            if (!tile.getLocalVisibleRect(visible) || visible.width() != tile.width ||
                visible.height() != tile.height || tile.width < 16 || tile.height < 16) return null
            val (x, y) = IntArray(2).also(tile::getLocationOnScreen)
            return ViewerOrigin(RectF(x.toFloat(), y.toFloat(), (x + tile.width).toFloat(),
                (y + tile.height).toFloat()), radius, rotation, tile.rootView.width)
        }
    }
}

/** One transient crop layer over the existing renderer. It never captures a screen or a frame. */
internal class ViewerMorph(private val root: FrameLayout) {
    private var layer: MorphLayer? = null
    private var animator: ValueAnimator? = null
    val playing get() = animator != null

    fun start(
        origin: ViewerOrigin,
        bitmap: Bitmap,
        closing: Boolean,
        active: () -> Boolean,
        shiftY: Float = 0f,
        scale: Float = 1f,
        holdForWindowExit: Boolean = false,
        onEnd: () -> Unit
    ): Boolean {
        val tile = origin.inView(root) ?: return false
        if (!active() || bitmap.isRecycled) return false
        cancel()
        val fit = minOf(root.width / bitmap.width.toFloat(), root.height / bitmap.height.toFloat())
        val imageW = bitmap.width * fit
        val imageH = bitmap.height * fit
        val fullscreen = RectF(0f, 0f, imageW * scale, imageH * scale).apply {
            offset((root.width - width()) / 2, (root.height - height()) / 2 + shiftY)
        }
        val image = MorphLayer(root, bitmap, tile, fullscreen, origin.radius, closing)
        layer = image
        image.fraction = if (closing) 1f else 0f
        root.addView(image, FrameLayout.LayoutParams(-1, -1))
        val animation = ValueAnimator.ofFloat(image.fraction, if (closing) 0f else 1f).apply {
            duration = if (closing) ViewerMotion.MORPH_OUT else ViewerMotion.MORPH_IN
            interpolator = if (closing) NativeFluidMotion.closing() else NativeFluidMotion.opening()
            addUpdateListener {
                if (!active()) this@ViewerMorph.cancel() else image.fraction = it.animatedValue as Float
            }
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    if (animation !== animator) return
                    if (holdForWindowExit && active()) {
                        animator = null
                        // Keep the final crop mounted until the Activity transition takes ownership.
                        onEnd()
                    } else {
                        this@ViewerMorph.cancel()
                        if (active()) onEnd()
                    }
                }
            })
        }
        animator = animation
        animation.start()
        return true
    }

    /** An authorized full-quality image can take over the current animation without a new surface. */
    fun replaceBitmap(bitmap: Bitmap) {
        layer?.replaceBitmap(bitmap)
    }

    fun cancel() {
        val animation = animator
        animator = null
        animation?.removeAllListeners()
        animation?.removeAllUpdateListeners()
        animation?.cancel()
        layer?.let(root::removeView)
        layer = null
    }

    private class MorphLayer(
        root: View,
        private var bitmap: Bitmap,
        private val tile: RectF,
        private val fullscreen: RectF,
        private val radius: Float,
        private val closing: Boolean
    ) : View(root.context) {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        private val outline = Path()
        private val clip = RectF()
        private val draw = RectF()
        var fraction = 0f
            set(value) { field = value; invalidate() }

        init { importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO }

        fun replaceBitmap(next: Bitmap) {
            if (next.isRecycled) return
            bitmap = next
            invalidate()
        }

        override fun onDraw(canvas: Canvas) {
            if (bitmap.isRecycled) return
            fun mix(a: Float, b: Float) = a + (b - a) * fraction
            clip.set(mix(tile.left, fullscreen.left), mix(tile.top, fullscreen.top),
                mix(tile.right, fullscreen.right), mix(tile.bottom, fullscreen.bottom))
            val cover = maxOf(clip.width() / bitmap.width, clip.height() / bitmap.height)
            val halfWidth = bitmap.width * cover / 2
            val halfHeight = bitmap.height * cover / 2
            draw.set(clip.centerX() - halfWidth, clip.centerY() - halfHeight,
                clip.centerX() + halfWidth, clip.centerY() + halfHeight)
            // The actual media surface takes over as the crop reaches its fitted bounds.
            val coverage = if (closing) ((1f - fraction) / .13f).coerceIn(0f, 1f)
                else (1f - fraction * fraction * fraction).coerceIn(0f, 1f)
            canvas.drawARGB((255 * coverage).toInt(), 0, 0, 0)
            val corner = (radius * (1f - fraction)).coerceAtLeast(0f)
            outline.rewind()
            outline.addRoundRect(clip, corner, corner, Path.Direction.CW)
            val save = canvas.save()
            canvas.clipPath(outline)
            paint.alpha = if (closing) (255 * coverage).toInt() else
                (255 * (1f - ((fraction - .88f) / .12f).coerceIn(0f, 1f))).toInt()
            canvas.drawBitmap(bitmap, null, draw, paint)
            canvas.restoreToCount(save)
        }
    }
}
