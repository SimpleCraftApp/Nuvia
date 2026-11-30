package com.aylinlabs.nuvia

import android.content.Context
import android.view.MotionEvent
import android.widget.GridView
import kotlin.math.abs

internal fun privateMediaColumns(widthDp: Int): Int = ((widthDp + 3) / 74).coerceIn(2, 5)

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
    var pinchEnabled = false
    var onPinchStart: () -> Unit = {}
    var onPinchUpdate: (Float, Float, Float) -> Unit = { _, _, _ -> }
    var onPinchEnd: (Boolean) -> Unit = {}
    var pinching = false
        private set

    override fun dispatchTouchEvent(event: MotionEvent): Boolean {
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
