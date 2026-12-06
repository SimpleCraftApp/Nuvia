package com.simplecraft.nuvia

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.view.View
import android.view.animation.LinearInterpolator

/** One decorative pass, owned by the authorized completion view. */
internal class VaultCompletionArt(context: Context, private val kind: Kind, animate: Boolean = true) : View(context) {
    enum class Kind(val duration: Long) { MOVE(1600), CREATE(1700), RESTORE(1700) }

    private val palette = NuviaVisualTheme(context)
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeCap = Paint.Cap.ROUND }
    private var fraction = 1f
    private var played = !animate
    private var motion: ValueAnimator? = null

    init {
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        isClickable = false
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (played || windowVisibility != VISIBLE) return
        played = true
        if (NuviaVisualTheme.reducedMotion(context) || !ValueAnimator.areAnimatorsEnabled()) return
        fraction = 0f
        motion = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = kind.duration
            interpolator = LinearInterpolator()
            addUpdateListener {
                fraction = it.animatedFraction
                if (fraction >= 1f) {
                    it.removeAllUpdateListeners()
                    motion = null
                }
                invalidate()
            }
            start()
        }
    }

    override fun onWindowVisibilityChanged(visibility: Int) {
        super.onWindowVisibilityChanged(visibility)
        if (visibility != VISIBLE) settle()
    }

    override fun onDetachedFromWindow() {
        settle()
        super.onDetachedFromWindow()
    }

    private fun settle() {
        motion?.run {
            removeAllUpdateListeners()
            cancel()
        }
        motion = null
        fraction = 1f
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val size = minOf(width, height).toFloat()
        canvas.save()
        canvas.translate((width - size) / 2f, (height - size) / 2f)
        canvas.scale(size / 200f, size / 200f)
        if (kind == Kind.MOVE) drawMove(canvas) else drawArchive(canvas)
        canvas.restore()
    }

    private fun drawMove(canvas: Canvas) {
        val drop = ease(segment(.04f, .49f))
        val squash = segment(.46f, .76f)
        canvas.save()
        val compression = if (squash < .4f) squash / .4f else (1f - squash) / .6f
        canvas.scale(1f + .09f * compression, 1f - .08f * compression, 100f, 163f)
        box(canvas, 44f, 79f, 156f, 165f, 23f, palette.selection)
        if (drop < 1f) document(canvas, 100f, 34f + 91f * drop, -12f * (1f - drop))
        box(canvas, 44f, 105f, 156f, 165f, 21f, palette.accent)
        dot(canvas, 100f, 133f, 5f, palette.onAccent)
        box(canvas, 98f, 133f, 102f, 145f, 2f, palette.onAccent)
        canvas.restore()
        badge(canvas, 144f, 148f, segment(.64f, .88f))
    }

    private fun drawArchive(canvas: Canvas) {
        val restore = kind == Kind.RESTORE
        val travel = ease(segment(.12f, .60f))
        val lid = if (restore) ease(segment(.04f, .24f)) else 1f - ease(segment(.40f, .68f))
        box(canvas, 50f, 85f, 150f, 153f, 20f, palette.selection)
        if (restore || travel < 1f) {
            val spread = if (restore) travel else 1f - travel
            val y = 106f - 48f * spread
            document(canvas, 100f - 31f * spread, y + 6f, -17f * spread)
            document(canvas, 100f + 32f * spread, y + 8f, 17f * spread)
            document(canvas, 100f, y - 8f, 0f)
        }
        box(canvas, 49f, 98f - 17f * lid, 151f, 115f - 17f * lid, 8f, palette.accent)
        box(canvas, 51f, 105f, 149f, 151f, 15f, palette.selection)
        val lift = if (restore) 9f * lid else 7f * lid
        paint.color = palette.accent
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 5f
        canvas.drawArc(90f, 108f - lift, 110f, 128f - lift, 180f, 180f, false, paint)
        line(canvas, 90f, 118f - lift, 90f, 125f - lift, 5f, palette.accent)
        line(canvas, 110f, 118f - lift, 110f, 125f - lift, 5f, palette.accent)
        box(canvas, 83f, 121f, 117f, 142f, 7f, palette.accent)
        dot(canvas, 100f, 131f, 3f, palette.onAccent)
        badge(canvas, 146f, 145f, segment(.67f, .91f))
    }

    private fun document(canvas: Canvas, x: Float, y: Float, angle: Float) {
        canvas.save()
        canvas.translate(x, y)
        canvas.rotate(angle)
        box(canvas, -18f, -23f, 18f, 23f, 7f, palette.accent)
        line(canvas, -8f, -5f, 8f, -5f, 3f, palette.onAccent)
        line(canvas, -8f, 5f, 4f, 5f, 3f, palette.onAccent)
        canvas.restore()
    }

    private fun badge(canvas: Canvas, x: Float, y: Float, progress: Float) {
        if (progress <= 0f) return
        val scale = ease(progress) + .09f * 4f * progress * (1f - progress)
        canvas.save()
        canvas.scale(scale, scale, x, y)
        dot(canvas, x, y, 23f, palette.ink)
        line(canvas, x - 8f, y, x - 2f, y + 6f, 3.5f, palette.surface)
        line(canvas, x - 2f, y + 6f, x + 9f, y - 7f, 3.5f, palette.surface)
        canvas.restore()
    }

    private fun box(c: Canvas, l: Float, t: Float, r: Float, b: Float, radius: Float, color: Int) {
        paint.style = Paint.Style.FILL
        paint.color = color
        c.drawRoundRect(l, t, r, b, radius, radius, paint)
    }

    private fun dot(c: Canvas, x: Float, y: Float, radius: Float, color: Int) {
        paint.style = Paint.Style.FILL
        paint.color = color
        c.drawCircle(x, y, radius, paint)
    }

    private fun line(c: Canvas, x: Float, y: Float, endX: Float, endY: Float, width: Float, color: Int) {
        paint.color = color
        paint.strokeWidth = width
        c.drawLine(x, y, endX, endY, paint)
    }

    private fun segment(start: Float, end: Float) = ((fraction - start) / (end - start)).coerceIn(0f, 1f)
    private fun ease(t: Float) = 1f - (1f - t) * (1f - t) * (1f - t)
}
