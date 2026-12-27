package com.simplecraft.nuvia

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
import android.view.VelocityTracker
import android.view.ViewConfiguration
import android.view.accessibility.AccessibilityManager
import android.view.accessibility.AccessibilityNodeInfo
import android.view.animation.LinearInterpolator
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
    var videoLevels: ViewerLevels? = null
    private var adjustingLevel = false
    var onVideoDoubleTap: ((Float) -> Boolean)? = null
    var onTouchStart: (() -> Boolean)? = null
    var onPhotoLongPress: ((PhotoPoint) -> Boolean)? = null
        set(value) {
            field = value
            taps.setIsLongpressEnabled(value != null)
        }
    var canDismiss: () -> Boolean = { false }
    var onDismiss: () -> Unit = {}
    var onDismissProgress: (Float) -> Unit = {}
    val dismissOffset get() = page.translationY
    val dismissScale get() = page.scaleX

    private val touchConfig = ViewConfiguration.get(context)
    private val accessibility = context.getSystemService(AccessibilityManager::class.java)
    private val density get() = resources.displayMetrics.density
    private var velocity: VelocityTracker? = null
    private var dismissing = false
    private var routed = false
    private var dismissSettle: ValueAnimator? = null
    private var skipTouch = false

    private val slop = touchConfig.scaledTouchSlop.toFloat()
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
    private var quickScaling = false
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

        override fun onLongPress(event: MotionEvent) {
            if (!doubleTapped && !moved && !pinched && !dismissing && direction == null && settling == null &&
                onPhotoLongPress?.invoke(PhotoPoint(event.x.toDouble(), event.y.toDouble())) == true) {
                skipTouch = true
            }
        }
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
    }).apply {
        // The pager owns second-tap arbitration, including OCR and video gestures.
        isQuickScaleEnabled = false
    }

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
        adjustingLevel = false
        videoLevels?.cancelInteraction()
        finishSettle(commit = false)
        dismissSettle?.cancel()
        dismissSettle = null
        placeDismiss(0f)
        velocity?.recycle()
        velocity = null
        picture?.stopMotion()
        dismissing = false
        routed = false
        skipTouch = false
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

    override fun onDetachedFromWindow() {
        cancelInteraction()
        previous.setImageDrawable(null)
        next.setImageDrawable(null)
        super.onDetachedFromWindow()
    }

    var playbackLocked = false
        set(value) {
            if (field == value) return
            cancelInteraction()
            field = value
            lockedTap = false
        }
    private var lockedTap = false
    private var lockedX = 0f
    private var lockedY = 0f

    override fun dispatchTouchEvent(event: MotionEvent): Boolean {
        if (!playbackLocked) return super.dispatchTouchEvent(event)
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                lockedX = event.x
                lockedY = event.y
                lockedTap = true
            }
            MotionEvent.ACTION_MOVE -> {
                if (abs(event.x - lockedX) > slop || abs(event.y - lockedY) > slop) lockedTap = false
            }
            MotionEvent.ACTION_UP -> {
                if (lockedTap) performClick()
                lockedTap = false
            }
            MotionEvent.ACTION_CANCEL, MotionEvent.ACTION_POINTER_DOWN -> lockedTap = false
        }
        return true
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.actionMasked == MotionEvent.ACTION_DOWN) {
            skipTouch = onTouchStart?.invoke() == true
        }
        if (skipTouch) return true
        if (settling != null) {
            if (event.actionMasked != MotionEvent.ACTION_DOWN) return true
            finishSettle(commit = true)
        }
        if (event.actionMasked == MotionEvent.ACTION_DOWN) {
            picture?.stopMotion()
            dismissSettle?.cancel()
            dismissSettle = null
            placeDismiss(0f)
            velocity?.recycle()
            velocity = VelocityTracker.obtain()
        }
        velocity?.addMovement(event)
        scale.onTouchEvent(event)
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                quickScaling = false
                downX = event.x
                downY = event.y
                lastX = downX
                lastY = downY
                val image = picture
                swipe = ViewerSwipe(image?.zoomed == true, image?.atLeftEdge != false, image?.atRightEdge != false)
                direction = null
                routed = false
                dismissing = false
                panning = false
                pinched = false
                moved = false
                doubleTapped = false
                taps.onTouchEvent(event)
            }
            MotionEvent.ACTION_POINTER_DOWN -> {
                if (adjustingLevel) videoLevels?.cancelInteraction()
                adjustingLevel = false
                pinched = true
                dismissing = false
                placeDismiss(0f)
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
                if (doubleTapped && picture != null && !pinched) {
                    // Claim the whole second tap. Crossing slop permanently cancels the toggle,
                    // even if the finger reverses direction or reaches a scale boundary.
                    val dy = event.y - downY
                    moved = moved || abs(dy) >= slop || abs(event.x - downX) >= slop
                    if (quickScaling || abs(dy) >= slop) {
                        if (!quickScaling) {
                            quickScaling = true
                            lastY = downY + if (dy > 0) slop else -slop
                            focus = PhotoPoint(downX.toDouble(), downY.toDouble())
                        }
                        val factor = kotlin.math.exp((event.y - lastY) / (160f * density))
                        picture?.zoomBy(factor, focus, focus)
                        lastY = event.y
                    }
                } else drag(event.x, event.y)
            }
            MotionEvent.ACTION_UP -> {
                velocity?.computeCurrentVelocity(1000, touchConfig.scaledMaximumFlingVelocity.toFloat())
                val vx = velocity?.getXVelocity(event.getPointerId(0)) ?: 0f
                val vy = velocity?.getYVelocity(event.getPointerId(0)) ?: 0f
                velocity?.recycle()
                velocity = null
                val wasAdjustingLevel = adjustingLevel
                adjustingLevel = false
                if (wasAdjustingLevel) videoLevels?.finishDrag()
                val active = direction
                if (dismissing) {
                    dismissing = false
                    if (canDismiss() && ViewerMotion.dismisses(event.y - downY, vy, height, density)) {
                        onDismiss()
                    } else {
                        settleDismiss(vy)
                    }
                } else if (active != null) {
                    val dx = event.x - downX
                    val speed = vx * active.dragSign
                    val commit = swipe?.commits(active, dx, width, density) == true ||
                        ViewerMotion.pages(dx * active.dragSign, speed, width, density, swipe?.zoomed == true)
                    settle(active.takeIf { commit && canPage(it) }, vx)
                } else if (panning && !pinched && !reducedMotion) {
                    picture?.fling(vx, vy)
                }
                if (!pinched && !wasAdjustingLevel) {
                    taps.onTouchEvent(event)
                    if (doubleTapped && !moved && abs(event.x - downX) < slop && abs(event.y - downY) < slop) {
                        val image = picture
                        if (image != null) image.doubleTap(event.x, event.y, animate = !reducedMotion)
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
        if (adjustingLevel) {
            videoLevels?.dragBy(-dy)
            return
        }
        if (!routed && moved) {
            val reserved = 24f * density
            val levels = videoLevels
            if (levels != null && picture == null && !pinched && !doubleTapped &&
                accessibility?.isTouchExplorationEnabled != true && canDismiss()) {
                val side = videoLevelForDrag(downX, width, dx, dy, slop, reserved)
                if (side != null && levels.beginDrag(side, height)) {
                    routed = true
                    adjustingLevel = true
                    cancelTaps()
                    levels.dragBy(-dy)
                    return
                }
                // Wait out a diagonal lead-in instead of assigning two competing gestures.
                if (side == null && abs(dy) <= abs(dx) * 1.25f && abs(dx) <= abs(dy) * 1.25f) return
            }
            routed = true
            dismissing = !pinched && !doubleTapped && !gesture.zoomed &&
                dy > slop && dy > abs(dx) * 1.25f &&
                downX >= reserved && downX <= width - reserved &&
                accessibility?.isTouchExplorationEnabled != true && canDismiss()
            if (!dismissing) {
                direction = gesture.direction(dx, dy, slop, pinched || doubleTapped)
                panning = direction == null && gesture.zoomed
            }
        }
        val active = direction
        if (dismissing) {
            placeDismiss(dy.coerceIn(0f, height.toFloat()))
        } else if (active != null) {
            val travel = (dx * active.dragSign).coerceIn(0f, width.toFloat()) * active.dragSign
            val resisted = travel / (3f + 5f * abs(travel) / width.coerceAtLeast(1))
            if (!reducedMotion) place(if (canPage(active)) travel else resisted)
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

    private fun placeDismiss(offset: Float) {
        val progress = if (height == 0) 0f else (offset / (height * .55f)).coerceIn(0f, 1f)
        page.translationY = if (reducedMotion) 0f else offset
        val scale = if (reducedMotion) 1f else 1f - .12f * progress
        page.scaleX = scale
        page.scaleY = scale
        onDismissProgress(if (reducedMotion) 0f else progress)
    }

    fun previewSystemBack(progress: Float) {
        if (!reducedMotion) placeDismiss(progress.coerceIn(0f, 1f) * height * .12f)
    }

    fun cancelSystemBack() = settleDismiss(0f)

    private fun settleDismiss(speed: Float) {
        val start = page.translationY
        if (reducedMotion || start == 0f) {
            placeDismiss(0f)
            return
        }
        val animation = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = ViewerMotion.DISMISS_SPRING
            interpolator = LinearInterpolator()
            addUpdateListener {
                placeDismiss(ViewerMotion.spring(start, 0f, speed, it.animatedFraction,
                    ViewerMotion.DISMISS_SPRING).coerceAtLeast(0f))
            }
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    if (dismissSettle === animation) dismissSettle = null
                }
            })
        }
        dismissSettle = animation
        animation.start()
    }

    private fun settle(target: PageDirection?, speed: Float = 0f) {
        settlingTarget = target
        if (reducedMotion || width == 0) {
            finishSettle(commit = true)
            return
        }
        val destination = (target?.dragSign ?: 0f) * width
        val start = page.translationX
        val remaining = (abs(destination - start) / width).coerceIn(0f, 1f)
        val animator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = if (target == null) ViewerMotion.SPRING
                else ((abs(destination - start) / (abs(speed) + width * 3f)) * 1000f)
                    .coerceIn(115f, 205f).roundToLong()
            interpolator = if (target == null) LinearInterpolator() else settleCurve
            addUpdateListener {
                val fraction = it.animatedFraction
                val offset = if (target == null) ViewerMotion.spring(start, destination, speed, fraction)
                    else start + (destination - start) * fraction
                place(if (remaining == 0f) destination else offset)
            }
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
        if (playbackLocked) return
        info.isScrollable = canPage(PageDirection.NEXT) || canPage(PageDirection.PREVIOUS)
        if (canPage(PageDirection.NEXT)) info.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_FORWARD)
        if (canPage(PageDirection.PREVIOUS)) info.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_BACKWARD)
        picture?.let {
            info.addAction(AccessibilityNodeInfo.AccessibilityAction(
                R.id.viewer_zoom, if (it.zoomed) context.getString(R.string.ui_fit_photo_to_screen) else context.getString(R.string.ui_zoom_photo)
            ))
        }
    }

    override fun performAccessibilityAction(action: Int, arguments: Bundle?): Boolean {
        if (playbackLocked) return super.performAccessibilityAction(action, arguments)
        if (action == R.id.viewer_zoom) {
            val image = picture ?: return false
            if (settling != null) return false
            image.doubleTap(width / 2f, height / 2f, animate = !reducedMotion)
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
