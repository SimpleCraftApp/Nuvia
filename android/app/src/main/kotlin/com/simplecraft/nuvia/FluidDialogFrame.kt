package com.simplecraft.nuvia

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Path
import android.graphics.RectF
import android.view.View
import android.view.animation.PathInterpolator
import android.widget.FrameLayout
import androidx.core.view.doOnLayout

internal object NativeFluidMotion {
    const val OPEN = 310L
    const val CLOSE = 208L
    const val VAULT_MENU = 260L
    const val SEARCH = 235L
    fun opening() = PathInterpolator(.23f, .86f, .36f, 1.06f)
    fun closing() = PathInterpolator(.32f, .72f, 0f, 1f)
}

/** Animates inside the existing Dialog window. Window security and IME policy stay with its owner. */
internal class FluidDialogFrame(context: Context, content: View, radius: Int = 20,
                                private val openingTime: Long = NativeFluidMotion.OPEN) : FrameLayout(context) {
    private val path = Path()
    private val rect = RectF()
    private val origin = RectF()
    private val corner = radius * resources.displayMetrics.density
    private var motion: ValueAnimator? = null
    private var reveal = 1f
    private var reduced = false
    private var opened = false
    private var maxHeight = Int.MAX_VALUE

    init { addView(content, LayoutParams(-1, -2)) }

    fun limitHeight(height: Int) {
        if (maxHeight == height) return
        maxHeight = height
        requestLayout()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val mode = MeasureSpec.getMode(heightMeasureSpec)
        val size = MeasureSpec.getSize(heightMeasureSpec)
        val height = if (maxHeight < size || (maxHeight != Int.MAX_VALUE && mode == MeasureSpec.UNSPECIFIED)) {
            MeasureSpec.makeMeasureSpec(maxHeight, MeasureSpec.AT_MOST)
        } else heightMeasureSpec
        super.onMeasure(widthMeasureSpec, height)
    }

    fun revealFrom(anchor: View?, reduceMotion: Boolean) {
        reduced = reduceMotion
        if (reduced) return
        val source = anchor?.takeIf { it.isAttachedToWindow && it.width != 0 }?.let { view ->
            val screen = IntArray(2).also(view::getLocationOnScreen)
            RectF(screen[0].toFloat(), screen[1].toFloat(),
                (screen[0] + view.width).toFloat(), (screen[1] + view.height).toFloat())
        }
        reveal = 0f
        doOnLayout {
            val local = IntArray(2).also(::getLocationOnScreen)
            val w = width.toFloat()
            val h = height.toFloat()
            val initialWidth = (source?.width() ?: w * .8f).coerceIn(1f, w.coerceAtLeast(1f))
            val initialHeight = (source?.height() ?: h * .8f).coerceIn(1f, h.coerceAtLeast(1f))
            val x = (source?.centerX()?.minus(local[0]) ?: w / 2)
                .coerceIn(initialWidth / 2, (w - initialWidth / 2).coerceAtLeast(initialWidth / 2))
            val y = (source?.centerY()?.minus(local[1]) ?: h / 2)
                .coerceIn(initialHeight / 2, (h - initialHeight / 2).coerceAtLeast(initialHeight / 2))
            origin.set(x - initialWidth / 2, y - initialHeight / 2, x + initialWidth / 2, y + initialHeight / 2)
            opened = true
            play(1f)
        }
    }

    fun close(onEnd: () -> Unit) {
        if (reduced || !opened || !isAttachedToWindow) onEnd() else play(0f, onEnd)
    }

    private fun play(end: Float, onEnd: (() -> Unit)? = null) {
        motion?.removeAllListeners()
        motion?.cancel()
        motion = ValueAnimator.ofFloat(reveal, end).apply {
            duration = if (end == 1f) openingTime else (NativeFluidMotion.CLOSE * reveal.coerceIn(.35f, 1f)).toLong()
            interpolator = if (end == 1f) NativeFluidMotion.opening() else NativeFluidMotion.closing()
            addUpdateListener {
                reveal = it.animatedValue as Float
                invalidate()
            }
            if (onEnd != null) addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) = onEnd()
            })
            start()
        }
    }

    override fun dispatchDraw(canvas: Canvas) {
        if (reveal == 1f) { super.dispatchDraw(canvas); return }
        if (!opened) return
        fun blend(a: Float, b: Float) = a + (b - a) * reveal
        rect.set(blend(origin.left, 0f), blend(origin.top, 0f),
            blend(origin.right, width.toFloat()), blend(origin.bottom, height.toFloat()))
        path.rewind()
        val radius = blend(minOf(origin.width(), origin.height(), 26 * resources.displayMetrics.density) / 2f, corner)
        path.addRoundRect(rect, radius, radius, Path.Direction.CW)
        canvas.save()
        canvas.clipPath(path)
        super.dispatchDraw(canvas)
        canvas.restore()
    }

    override fun onDetachedFromWindow() {
        motion?.removeAllListeners()
        motion?.cancel()
        motion = null
        super.onDetachedFromWindow()
    }
}
