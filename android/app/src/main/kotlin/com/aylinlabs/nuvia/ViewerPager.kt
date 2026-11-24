package com.aylinlabs.nuvia

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import android.os.Bundle
import android.os.SystemClock
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.view.View
import android.view.ViewConfiguration
import android.view.accessibility.AccessibilityNodeInfo
import android.view.animation.DecelerateInterpolator
import android.widget.FrameLayout
import android.widget.ImageView
import kotlin.math.abs
import kotlin.math.roundToLong

/** Displays one active media surface and lightweight previews beside it. */
internal class ViewerPager(
    context: Context,
    private val reducedMotion: Boolean,
    private val canPage: (PageDirection) -> Boolean,
    private val onPage: (PageDirection) -> Unit,
    private val onToggleControls: () -> Unit
) : FrameLayout(context) {
    private val previous = preview()
    private val next = preview()
    val page = FrameLayout(context)
    var picture: ZoomPicture? = null
    var onVideoDoubleTap: ((Float) -> Boolean)? = null

    private val slop = ViewConfiguration.get(context).scaledTouchSlop.toFloat()
    private var downX = 0f
    private var downY = 0f
    private var lastX = 0f
    private var lastY = 0f
    private var swipe: ViewerSwipe? = null
    private var direction: PageDirection? = null
    private var panning = false
    private var pinched = false
    private var moved = false
    private var settling: ValueAnimator? = null
    private var settlingTarget: PageDirection? = null
    private val settleCurve = DecelerateInterpolator()
    private var doubleTapped = false
    private var focus = PhotoPoint(0.0, 0.0)
    private val taps = GestureDetector(context, object : GestureDetector.SimpleOnGestureListener() {
        override fun onDown(event: MotionEvent): Boolean = true

        override fun onSingleTapConfirmed(event: MotionEvent): Boolean {
            if (settling == null && !pinched && !moved) performClick()
            return true
        }

        override fun onDoubleTap(event: MotionEvent): Boolean {
            doubleTapped = true
            return true
        }

        override fun onDoubleTapEvent(event: MotionEvent): Boolean = true
    }).apply { setIsLongpressEnabled(false) }

    private val scale = ScaleGestureDetector(context, object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
        override fun onScaleBegin(detector: ScaleGestureDetector): Boolean {
            focus = PhotoPoint(detector.focusX.toDouble(), detector.focusY.toDouble())
            return picture != null
        }

        override fun onScale(detector: ScaleGestureDetector): Boolean {
            val next = PhotoPoint(detector.focusX.toDouble(), detector.focusY.toDouble())
            picture?.zoomBy(detector.scaleFactor, focus, next)
            focus = next
            return true
        }
    }).apply { isQuickScaleEnabled = false }

    init {
        isClickable = true
        isFocusable = true
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_YES
        addView(previous, LayoutParams(-1, -1))
        addView(next, LayoutParams(-1, -1))
        addView(page, LayoutParams(-1, -1))
    }

    private fun preview() = ImageView(context).apply {
        scaleType = ImageView.ScaleType.FIT_CENTER
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        visibility = INVISIBLE
    }

    fun setPreview(direction: PageDirection, bitmap: Bitmap?) {
        val view = if (direction == PageDirection.PREVIOUS) previous else next
        if ((view.drawable as? BitmapDrawable)?.bitmap !== bitmap) view.setImageBitmap(bitmap)
    }

    fun cancelInteraction() {
        finishSettle(commit = false)
        swipe = null
        direction = null
        panning = false
        pinched = false
        moved = false
        doubleTapped = false
        cancelTaps()
        place(0f)
    }

    private fun cancelTaps() {
        val time = SystemClock.uptimeMillis()
        val cancel = MotionEvent.obtain(time, time, MotionEvent.ACTION_CANCEL, 0f, 0f, 0)
        taps.onTouchEvent(cancel)
        scale.onTouchEvent(cancel)
        cancel.recycle()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        cancelInteraction()
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (settling != null) {
            if (event.actionMasked != MotionEvent.ACTION_DOWN) return true
            finishSettle(commit = true)
        }
        scale.onTouchEvent(event)
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = event.x
                downY = event.y
                lastX = downX
                lastY = downY
                val image = picture
                swipe = ViewerSwipe(image?.zoomed == true, image?.atLeftEdge != false, image?.atRightEdge != false)
                direction = null
                panning = false
                pinched = false
                moved = false
                doubleTapped = false
                taps.onTouchEvent(event)
            }
            MotionEvent.ACTION_POINTER_DOWN -> {
                pinched = true
                doubleTapped = false
                direction = null
                val cancel = MotionEvent.obtain(event)
                cancel.action = MotionEvent.ACTION_CANCEL
                taps.onTouchEvent(cancel)
                cancel.recycle()
                place(0f)
            }
            MotionEvent.ACTION_POINTER_UP -> {
                val index = if (event.actionIndex == 0) 1 else 0
                lastX = event.getX(index)
                lastY = event.getY(index)
            }
            MotionEvent.ACTION_MOVE -> if (event.pointerCount == 1 && !scale.isInProgress) {
                if (!pinched) taps.onTouchEvent(event)
                drag(event.x, event.y)
            }
            MotionEvent.ACTION_UP -> {
                val active = direction
                if (active != null) {
                    val commit = swipe?.commits(active, event.x - downX, width, resources.displayMetrics.density) == true
                    settle(active.takeIf { commit && canPage(it) })
                }
                if (!pinched) {
                    taps.onTouchEvent(event)
                    if (doubleTapped && !moved && abs(event.x - downX) < slop && abs(event.y - downY) < slop) {
                        val image = picture
                        if (image != null) image.doubleTap(event.x, event.y)
                        else if (width == 0 || onVideoDoubleTap?.invoke(event.x / width) != true) performClick()
                    }
                }
                doubleTapped = false
                swipe = null
                direction = null
            }
            MotionEvent.ACTION_CANCEL -> cancelInteraction()
        }
        return true
    }

    private fun drag(x: Float, y: Float) {
        val dx = x - downX
        val dy = y - downY
        moved = moved || abs(dx) >= slop || abs(dy) >= slop
        val gesture = swipe ?: return
        if (!panning && direction == null && moved) {
            direction = gesture.direction(dx, dy, slop, pinched || doubleTapped)
            panning = direction == null && gesture.zoomed
        }
        val active = direction
        if (active != null) {
            val travel = (dx * active.dragSign).coerceIn(0f, width.toFloat()) * active.dragSign
            place(if (canPage(active)) travel else travel * .16f)
        } else if (picture?.zoomed == true && (panning || pinched)) {
            picture?.panBy(x - lastX, y - lastY)
        }
        lastX = x
        lastY = y
    }

    private fun place(offset: Float) {
        page.translationX = offset
        previous.translationX = offset - width
        next.translationX = offset + width
        val showPrevious = if (offset > 0f) VISIBLE else INVISIBLE
        val showNext = if (offset < 0f) VISIBLE else INVISIBLE
        if (previous.visibility != showPrevious) previous.visibility = showPrevious
        if (next.visibility != showNext) next.visibility = showNext
    }

    private fun settle(target: PageDirection?) {
        settlingTarget = target
        if (reducedMotion || width == 0) {
            finishSettle(commit = true)
            return
        }
        val destination = (target?.dragSign ?: 0f) * width
        val remaining = (abs(destination - page.translationX) / width).coerceIn(0f, 1f)
        val animator = ValueAnimator.ofFloat(page.translationX, destination).apply {
            duration = if (target == null) 130 else (90 + 90 * remaining).roundToLong()
            interpolator = settleCurve
            addUpdateListener { place(it.animatedValue as Float) }
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    if (settling === animation) finishSettle(commit = true)
                }
            })
        }
        settling = animator
        animator.start()
    }

    private fun finishSettle(commit: Boolean) {
        val animator = settling
        val target = settlingTarget
        settling = null
        settlingTarget = null
        animator?.removeAllListeners()
        animator?.cancel()
        if (commit && target != null && canPage(target)) onPage(target)
        place(0f)
    }

    override fun performClick(): Boolean {
        super.performClick()
        onToggleControls()
        return true
    }

    override fun onInitializeAccessibilityNodeInfo(info: AccessibilityNodeInfo) {
        super.onInitializeAccessibilityNodeInfo(info)
        info.isScrollable = canPage(PageDirection.NEXT) || canPage(PageDirection.PREVIOUS)
        if (canPage(PageDirection.NEXT)) info.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_FORWARD)
        if (canPage(PageDirection.PREVIOUS)) info.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_BACKWARD)
        picture?.let {
            info.addAction(AccessibilityNodeInfo.AccessibilityAction(
                R.id.viewer_zoom, if (it.zoomed) "Fit photo to screen" else "Zoom photo"
            ))
        }
    }

    override fun performAccessibilityAction(action: Int, arguments: Bundle?): Boolean {
        if (action == R.id.viewer_zoom) {
            val image = picture ?: return false
            if (settling != null) return false
            image.doubleTap(width / 2f, height / 2f)
            return true
        }
        val target = when (action) {
            AccessibilityNodeInfo.ACTION_SCROLL_FORWARD -> PageDirection.NEXT
            AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD -> PageDirection.PREVIOUS
            else -> return super.performAccessibilityAction(action, arguments)
        }
        if (!canPage(target) || settling != null) return false
        settle(target)
        return true
    }
}
