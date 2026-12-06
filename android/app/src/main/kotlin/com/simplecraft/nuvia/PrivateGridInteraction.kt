package com.simplecraft.nuvia

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import androidx.core.view.ViewCompat
import android.view.MotionEvent
import android.widget.GridView
import kotlin.math.abs

internal fun effectivePrivateColumns(widthDp: Int, preferred: Int): Int {
    val extra = if (widthDp >= 600) ((widthDp - 440) / 160).coerceIn(0, 4) else 0
    val capacity = ((widthDp + 3) / 74).coerceIn(1, 9)
    return (preferred.coerceIn(2, 5) + extra).coerceAtMost(capacity)
}

internal fun privateAlbumColumns(widthDp: Int): Int = when {
    widthDp < 220 -> 1
    widthDp < 520 -> 2
    else -> (widthDp / 172).coerceIn(3, 6)
}

internal class PrivateGridPinch(private var span: Float, initialColumns: Int) {
    var columns: Int = initialColumns
        private set

    fun update(distance: Float, maximum: Int): Int {
        if (distance < 12f) return columns
        if (span < 12f) { span = distance; return columns }
        val ratio = distance / span
        if (ratio < .8f || ratio > 1.25f) {
            columns = (columns + if (ratio < .8f) 1 else -1).coerceIn(2, maximum)
            span = distance
        }
        return columns
    }
}

/** Once two pointers are involved, the grid's tap and scroll recognizers stay cancelled. */
internal class PrivateMediaGrid(context: Context) : GridView(context) {
    var columnsForWidth: ((Int) -> Int)? = null
    private var measuredGridWidth = 0

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val available = MeasureSpec.getSize(widthMeasureSpec) - paddingLeft - paddingRight
        if (available > 0 && measuredGridWidth != available) {
            measuredGridWidth = available
            val next = columnsForWidth?.invoke((available / resources.displayMetrics.density).toInt())
            if (next != null && next != numColumns) {
                val first = firstVisiblePosition
                val top = getChildAt(0)?.top
                numColumns = next
                if (top != null) setSelectionFromTop(first, top - paddingTop)
            }
        }
        super.onMeasure(widthMeasureSpec, heightMeasureSpec)
    }

    var pinchEnabled = false
    var onPinchStart: () -> Unit = {}
    var onPinchUpdate: (Float, Float, Float) -> Unit = { _, _, _ -> }
    var onPinchEnd: (Boolean) -> Unit = {}
    var pinching = false
        private set

    var showFastScroll = true
        set(value) {
            if (field == value) return
            field = value
            if (!value) finishRail(cancelled = true)
            invalidate()
        }
    private val chrome = ViewerChrome(context)
    private val reduced = NuviaVisualTheme.reducedMotion(context)
    private val railPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val railBounds = RectF()
    private val railTouch = chrome.touchSize.toFloat()
    private var railDragging = false
    private var railOwnsGesture = false
    private var railFraction = 0f
    private var railExpansion = 0f
    private var railTarget = -1
    private var railAnimation: ValueAnimator? = null
    private val applyRail = Runnable {
        val target = railTarget
        railTarget = -1
        if (target >= 0 && showFastScroll && isAttachedToWindow && target < count &&
            target != firstVisiblePosition) setSelectionFromTop(target, paddingTop)
    }
    private val railAvailable get() = showFastScroll && count > 0 && height > railTouch * 2 &&
        (canScrollVertically(1) || canScrollVertically(-1) || railDragging)
    private val railX get() = if (layoutDirection == LAYOUT_DIRECTION_RTL)
        railTouch / 2 + chrome.dp(7) else width - railTouch / 2 - chrome.dp(7)
    private val railTop get() = paddingTop + railTouch / 2
    private val railTravel get() = (height - paddingBottom - railTop - railTouch / 2).coerceAtLeast(1f)

    init {
        ViewCompat.addAccessibilityAction(this, context.getString(R.string.ui_jump_forward_in_this_page)) { _, _ -> jumpPage(1) }
        ViewCompat.addAccessibilityAction(this, context.getString(R.string.ui_jump_back_in_this_page)) { _, _ -> jumpPage(-1) }
    }

    private fun jumpPage(direction: Int): Boolean {
        if (!railAvailable) return false
        railTarget = (firstVisiblePosition + direction * maxOf(numColumns, childCount - numColumns))
            .coerceIn(0, count - 1)
        applyRail.run()
        return true
    }

    private fun activeRail(active: Boolean) {
        railAnimation?.cancel()
        val target = if (active) 1f else 0f
        if (reduced) {
            railExpansion = target
            invalidate()
        } else {
            railAnimation = ValueAnimator.ofFloat(railExpansion, target).apply {
                duration = ViewerMotion.CONTROLS
                addUpdateListener { railExpansion = it.animatedValue as Float; invalidate() }
                start()
            }
        }
    }

    private fun finishRail(cancelled: Boolean) {
        if (!railDragging) return
        railDragging = false
        if (cancelled) {
            removeCallbacks(applyRail)
            railTarget = -1
        }
        activeRail(false)
        parent?.requestDisallowInterceptTouchEvent(false)
    }

    private fun scrollRail(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                railOwnsGesture = false
                if (railAvailable && abs(event.x - railX) <= railTouch / 2 &&
                    abs(event.y - (railTop + scrollFraction() * railTravel)) <= railTouch / 2) {
                    railOwnsGesture = true
                    railDragging = true
                    railFraction = scrollFraction()
                    parent?.requestDisallowInterceptTouchEvent(true)
                    activeRail(true)
                }
            }
            MotionEvent.ACTION_MOVE -> if (railDragging) {
                railFraction = ((event.y - railTop) / railTravel).coerceIn(0f, 1f)
                val last = (count - 1).coerceAtLeast(0)
                val target = (last * railFraction).toInt() / numColumns * numColumns
                if (target != railTarget && target != firstVisiblePosition) {
                    removeCallbacks(applyRail)
                    railTarget = target
                    postOnAnimation(applyRail)
                }
                invalidate()
            }
            MotionEvent.ACTION_POINTER_DOWN, MotionEvent.ACTION_CANCEL -> finishRail(cancelled = true)
            MotionEvent.ACTION_UP -> finishRail(cancelled = false)
        }
        return railOwnsGesture
    }

    private fun scrollFraction(): Float {
        val lastStart = (count - maxOf(childCount - numColumns, numColumns)).coerceAtLeast(1)
        return (firstVisiblePosition / lastStart.toFloat()).coerceIn(0f, 1f)
    }

    override fun dispatchDraw(canvas: Canvas) {
        super.dispatchDraw(canvas)
        if (!railAvailable) return
        val center = railTop + (if (railDragging) railFraction else scrollFraction()) * railTravel
        val x = railX
        if (railExpansion > .02f) {
            railPaint.color = 0xe72b3040.toInt()
            railBounds.set(x - chrome.dp(8), railTop, x + chrome.dp(8), railTop + railTravel)
            canvas.drawRoundRect(railBounds, chrome.dp(8).toFloat(), chrome.dp(8).toFloat(), railPaint)
        }
        val halfWidth = chrome.dp(3) + chrome.dp(10) * railExpansion
        val halfHeight = chrome.dp(13) + chrome.dp(10) * railExpansion
        railPaint.color = if (railExpansion > .5f) chrome.accent else chrome.secondary
        railBounds.set(x - halfWidth, center - halfHeight, x + halfWidth, center + halfHeight)
        canvas.drawRoundRect(railBounds, halfWidth, halfWidth, railPaint)
        if (railDragging) {
            val d = chrome.dp(4).toFloat()
            railPaint.color = 0xff1b2028.toInt()
            railPaint.strokeWidth = chrome.dp(2).toFloat()
            canvas.drawLine(x - d, center - d, x, center - 2 * d, railPaint)
            canvas.drawLine(x, center - 2 * d, x + d, center - d, railPaint)
            canvas.drawLine(x - d, center + d, x, center + 2 * d, railPaint)
            canvas.drawLine(x, center + 2 * d, x + d, center + d, railPaint)
            val text = "${(railFraction * 100).toInt()}% of page"
            val chipCenter = x + (if (layoutDirection == LAYOUT_DIRECTION_RTL) 1 else -1) * chrome.dp(64)
            railBounds.set(chipCenter - chrome.dp(44), center - chrome.dp(14),
                chipCenter + chrome.dp(44), center + chrome.dp(14))
            railPaint.color = 0xef2b3040.toInt()
            canvas.drawRoundRect(railBounds, chrome.dp(12).toFloat(), chrome.dp(12).toFloat(), railPaint)
            railPaint.color = chrome.ink
            railPaint.textSize = chrome.dp(12).toFloat()
            railPaint.textAlign = Paint.Align.CENTER
            canvas.drawText(text, chipCenter, center - (railPaint.ascent() + railPaint.descent()) / 2, railPaint)
        }
    }

    override fun onDetachedFromWindow() {
        removeCallbacks(applyRail)
        finishRail(cancelled = true)
        railAnimation?.cancel()
        railExpansion = 0f
        railOwnsGesture = false
        super.onDetachedFromWindow()
    }

    override fun dispatchTouchEvent(event: MotionEvent): Boolean {
        if (scrollRail(event)) return true
        if (!pinchEnabled && !pinching) return super.dispatchTouchEvent(event)
        if (!pinching && event.actionMasked == MotionEvent.ACTION_POINTER_DOWN) {
            pinching = true
            onPinchStart()
            val cancel = MotionEvent.obtain(event)
            cancel.action = MotionEvent.ACTION_CANCEL
            try { super.dispatchTouchEvent(cancel) } finally { cancel.recycle() }
            parent?.requestDisallowInterceptTouchEvent(true)
        }
        if (!pinching) return super.dispatchTouchEvent(event)
        if (event.pointerCount == 2 &&
            (event.actionMasked == MotionEvent.ACTION_POINTER_DOWN || event.actionMasked == MotionEvent.ACTION_MOVE)) {
            val x = event.getX(0)
            val y = event.getY(0)
            val secondX = event.getX(1)
            val secondY = event.getY(1)
            val density = resources.displayMetrics.density
            val span = kotlin.math.hypot(x - secondX, y - secondY) / density
            onPinchUpdate(span, (x + secondX) / 2, (y + secondY) / 2)
        }
        if (event.actionMasked == MotionEvent.ACTION_CANCEL || event.actionMasked == MotionEvent.ACTION_UP) {
            val commit = event.actionMasked == MotionEvent.ACTION_UP
            pinching = false
            parent?.requestDisallowInterceptTouchEvent(false)
            onPinchEnd(commit)
        }
        return true
    }
}

internal class GalleryDockTravel {
    private var travel = 0f
    var hidden = false
        private set

    fun show() {
        hidden = false
        reset()
    }

    fun reset() { travel = 0f }

    fun scroll(deltaDp: Float, atTop: Boolean, scrollable: Boolean): Boolean {
        if (atTop || !scrollable) {
            show()
        } else if (deltaDp.isFinite() && abs(deltaDp) >= .5f) {
            if (travel * deltaDp < 0f) travel = 0f
            travel += deltaDp
            if ((!hidden && travel >= 40f) || (hidden && travel <= -18f)) {
                hidden = !hidden
                reset()
            }
        }
        return hidden
    }
}
