package com.simplecraft.nuvia

import android.content.Context
import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.accessibility.AccessibilityNodeInfo
import android.view.animation.DecelerateInterpolator
import android.widget.FrameLayout
import android.widget.ImageView
import kotlin.math.abs

internal class PlaybackUnlock(
    context: Context,
    private val chrome: ViewerChrome,
    private val reducedMotion: Boolean,
    private val unlocked: () -> Unit,
) : FrameLayout(context) {
    private val edge = chrome.touchSize
    private val margin = chrome.dp(4)
    private val title = chrome.label(context.getString(R.string.ui_slide_to_unlock), 14f, true)
    private val thumb = ImageView(context)
    private var pointer = MotionEvent.INVALID_POINTER_ID
    private var start = 0f
    private val travel get() = (width - edge - margin * 2).coerceAtLeast(1).toFloat()
    private val sign get() = if (layoutDirection == View.LAYOUT_DIRECTION_RTL) -1 else 1

    init {
        background = chrome.panel(32)
        addView(title.apply {
            gravity = Gravity.CENTER
            importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
            setPaddingRelative(edge, 0, chrome.dp(15), 0)
        }, LayoutParams(-1, -1))
        addView(thumb.apply {
            setImageDrawable(VaultGlyph.LOCK.drawable(chrome.dp(20)))
            setColorFilter(chrome.accent)
            scaleType = ImageView.ScaleType.CENTER
            background = chrome.touch(30, 0xff2c3443.toInt())
            importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        }, LayoutParams(edge, edge, Gravity.START or Gravity.CENTER_VERTICAL).apply { marginStart = margin })
        isClickable = true
        isFocusable = true
        contentDescription = context.getString(R.string.ui_unlock_playback_controls)
        setOnClickListener { unlocked() }
        accessibilityLiveRegion = ACCESSIBILITY_LIVE_REGION_POLITE
    }

    override fun onInitializeAccessibilityNodeInfo(info: AccessibilityNodeInfo) {
        super.onInitializeAccessibilityNodeInfo(info)
        info.className = android.widget.Button::class.java.name
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                val startSide = if (sign > 0) event.x else width - event.x
                if (startSide > edge + margin + abs(thumb.translationX)) return true
                thumb.animate().cancel()
                thumb.translationX = 0f
                start = event.x
                pointer = event.getPointerId(0)
            }
            MotionEvent.ACTION_MOVE -> {
                val index = event.findPointerIndex(pointer)
                if (index >= 0) {
                    val distance = ((event.getX(index) - start) * sign).coerceIn(0f, travel)
                    thumb.translationX = distance * sign
                    title.alpha = (1f - distance / travel).coerceAtLeast(.18f)
                }
            }
            MotionEvent.ACTION_UP -> {
                if (pointer != MotionEvent.INVALID_POINTER_ID && abs(thumb.translationX) >= travel * .78f) {
                    performHapticFeedback(
                        if (Build.VERSION.SDK_INT >= 30) HapticFeedbackConstants.CONFIRM
                        else HapticFeedbackConstants.VIRTUAL_KEY
                    )
                    reset(animate = false)
                    performClick()
                } else reset()
            }
            MotionEvent.ACTION_CANCEL, MotionEvent.ACTION_POINTER_DOWN -> reset()
        }
        return true
    }

    fun reset(animate: Boolean = true) {
        pointer = MotionEvent.INVALID_POINTER_ID
        thumb.animate().cancel()
        if (!reducedMotion && animate && isShown) {
            thumb.animate().translationX(0f).setDuration(ViewerMotion.CONTROLS)
                .setInterpolator(DecelerateInterpolator()).start()
        } else thumb.translationX = 0f
        title.alpha = 1f
    }

    override fun onDetachedFromWindow() {
        reset(animate = false)
        super.onDetachedFromWindow()
    }
}
