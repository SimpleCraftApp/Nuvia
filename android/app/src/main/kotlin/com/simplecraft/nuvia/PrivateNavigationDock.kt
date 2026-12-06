package com.simplecraft.nuvia

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.animation.PathInterpolator
import android.widget.FrameLayout
import android.widget.LinearLayout
import kotlin.math.roundToInt

/** Both destinations and the indicator share a single interruptible layout animation. */
internal class PrivateNavigationDock(
    context: Context,
    private val style: VaultStyle,
    initialAlbum: Boolean,
    onSelect: (Boolean) -> Unit
) : ViewGroup(context) {
    private val theme = NuviaVisualTheme(context)
    private val preferences = GalleryPreferences.load(context)["navigationBar"] as? Map<*, *>
    private val dark = when (preferences?.get("color")) {
        "light" -> false
        "dark" -> true
        else -> theme.dark
    }
    private val inactiveInk = if (dark) 0xfff0f2f7.toInt() else 0xff1b2028.toInt()
    private val activeInk = 0xff1b2028.toInt()
    private val strength = (preferences?.get("opacity") as? Int ?: 30).coerceIn(0, 100)
    private val shell = if (dark) 0x202228 else 0xf1f3f7
    private val heightPercent = (preferences?.get("height") as? Int ?: 90).coerceIn(70, 150)
    private val widthPercent = (preferences?.get("width") as? Int ?: 70).coerceIn(50, 100)
    val bottomSpace = style.dp((preferences?.get("position") as? Int ?: 8).coerceIn(0, 32))
    val barHeight = maxOf(style.touch + 2 * style.uiDp(NuviaVisualTheme.DOCK_INSET),
        style.uiDp((NuviaVisualTheme.DOCK_HEIGHT * heightPercent / 100f).roundToInt()))
    fun barWidth(available: Int): Int = minOf(available, maxOf(style.dp(160),
        (minOf(available, style.uiDp(324)) * widthPercent / 100f).roundToInt()))
    private val inset = style.uiDp(NuviaVisualTheme.DOCK_INSET)
    private val radius = style.dp(24).toFloat()
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = if (dark) 0xffdbe0e7.toInt() else 0xffffffff.toInt() }
    private var albums = initialAlbum
    private var fraction = if (albums) 1f else 0f
    private var animation: ValueAnimator? = null
    val autoHideDisabled = preferences?.get("disableAutoHide") == true
    var systemBottom = 0
    private var hidden = false

    fun setScrollHidden(hide: Boolean, immediately: Boolean = false) {
        val target = hide && !autoHideDisabled
        if (hidden == target && !immediately) return
        hidden = target
        animate().cancel()
        if (target) {
            importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
            clearFocus()
        } else {
            visibility = VISIBLE
            importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_AUTO
        }
        val destination = if (target) (height + bottomSpace + systemBottom + style.dp(12)).toFloat() else 0f
        if (immediately || NuviaVisualTheme.reducedMotion(context) || !isAttachedToWindow) {
            translationY = destination
            alpha = if (target) 0f else 1f
            visibility = if (target) INVISIBLE else VISIBLE
        } else {
            animate().translationY(destination).alpha(if (target) 0f else 1f)
                .setDuration(NuviaVisualTheme.DOCK_VISIBILITY)
                .setInterpolator(PathInterpolator(.2f, .76f, .23f, 1f))
                .withEndAction { if (hidden) visibility = INVISIBLE }
                .start()
        }
    }

    override fun dispatchTouchEvent(event: android.view.MotionEvent): Boolean =
        if (hidden) false else super.dispatchTouchEvent(event)
    private val tabs = listOf(
        destination("Photos", VaultGlyph.PHOTOS) { onSelect(false) },
        destination("Albums", VaultGlyph.ALBUMS) { onSelect(true) }
    )

    init {
        // Draw directly over the protected activity surface. No snapshot or blurred cache.
        background = style.flat(
            ((178 + .77f * strength).roundToInt() shl 24) or shell,
            if (preferences?.get("roundEnds") == false) 13 else maxOf(31, (NuviaVisualTheme.DOCK_HEIGHT * heightPercent / 200f).roundToInt())
        )
        elevation = style.dp(4).toFloat()
        setWillNotDraw(false)
        tabs.forEach { addView(it.root) }
        updateSelection()
    }

    fun select(isAlbum: Boolean) {
        if (albums == isAlbum) return
        albums = isAlbum
        updateSelection()
        animation?.cancel()
        val target = if (albums) 1f else 0f
        if (NuviaVisualTheme.reducedMotion(context) || !isAttachedToWindow) {
            applyFraction(target)
        } else {
            animation = ValueAnimator.ofFloat(fraction, target).apply {
                duration = NuviaVisualTheme.DOCK_TRAVEL
                interpolator = PathInterpolator(.2f, .76f, .23f, 1f)
                addUpdateListener { applyFraction(it.animatedValue as Float) }
                start()
            }
        }
    }

    private fun updateSelection() {
        tabs.forEachIndexed { index, tab -> tab.root.isSelected = (index == 1) == albums }
    }

    private fun firstWidth(width: Int): Float {
        val available = (width - 2 * inset).coerceAtLeast(0)
        val minimum = minOf(style.touch, available / 2)
        val first = style.uiDp(115).coerceIn(minimum, available - minimum)
        val second = style.uiDp(111).coerceIn(minimum, available - minimum)
        return first + (available - second - first) * fraction
    }

    private fun applyFraction(value: Float) {
        fraction = value
        placeChildren()
        invalidate()
    }

    private fun placeChildren() {
        if (width == 0 || height == 0) return
        val start = firstWidth(width).roundToInt()
        val space = (width - 2 * inset).coerceAtLeast(0)
        val rtl = layoutDirection == View.LAYOUT_DIRECTION_RTL
        for ((index, tab) in tabs.withIndex()) {
            val span = if (index == 0) start else space - start
            val logical = if (index == 0) 0 else start
            val left = inset + if (rtl) space - logical - span else logical
            val amount = if (index == 0) 1f - fraction else fraction
            if (tab.root.width != span || tab.root.height != height - inset * 2 || tab.root.isLayoutRequested) {
                tab.root.measure(MeasureSpec.makeMeasureSpec(span, MeasureSpec.EXACTLY),
                    MeasureSpec.makeMeasureSpec(height - 2 * inset, MeasureSpec.EXACTLY))
            }
            tab.root.layout(left, inset, left + span, height - inset)
            tab.row.layoutDirection = layoutDirection
            val labelFits = resources.configuration.fontScale <= 1.75f && span >= style.dp(78)
            tab.label.visibility = if (labelFits && amount > 0f) VISIBLE else GONE
            tab.label.alpha = amount
            tab.ink.alpha = amount
            tab.muted.alpha = 1f - amount
        }
    }

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) = placeChildren()

    override fun onDraw(canvas: Canvas) {
        val available = (width - inset * 2).coerceAtLeast(0)
        val left = (available - minOf(available, style.uiDp(111))) * fraction
        val activeWidth = minOf(available, style.uiDp(115)) +
            (minOf(available, style.uiDp(111)) - minOf(available, style.uiDp(115))) * fraction
        val x = inset + if (layoutDirection == View.LAYOUT_DIRECTION_RTL) available - left - activeWidth else left
        canvas.drawRoundRect(x, inset.toFloat(), x + activeWidth, (height - inset).toFloat(), radius, radius, paint)
    }

    override fun onDetachedFromWindow() {
        setScrollHidden(false, immediately = true)
        animation?.cancel()
        animation = null
        fraction = if (albums) 1f else 0f
        super.onDetachedFromWindow()
    }

    private data class Destination(
        val root: FrameLayout, val row: LinearLayout, val label: View, val ink: View, val muted: View
    )

    private fun destination(name: String, glyph: VaultGlyph, onClick: () -> Unit): Destination {
        val muted = glyph.view(context, inactiveInk, 23)
        val ink = glyph.view(context, activeInk, 23)
        val icon = FrameLayout(context).apply {
            addView(muted, FrameLayout.LayoutParams(-1, -1))
            addView(ink, FrameLayout.LayoutParams(-1, -1))
        }
        val label = style.text(name, 12f, activeInk, true).apply {
            maxLines = 1
            ellipsize = android.text.TextUtils.TruncateAt.END
            importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        }
        val row = LinearLayout(context).apply {
            gravity = Gravity.CENTER
            importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
            addView(icon, LinearLayout.LayoutParams(style.uiDp(23), style.uiDp(23)))
            addView(label, LinearLayout.LayoutParams(-2, -2).apply { marginStart = style.dp(7) })
        }
        val root = FrameLayout(context).apply {
            contentDescription = name
            tooltipText = name
            isFocusable = true
            background = style.flatRipple(android.graphics.Color.TRANSPARENT, 24)
            addView(row, FrameLayout.LayoutParams(-1, -1))
            setOnClickListener { onClick() }
        }
        return Destination(root, row, label, ink, muted)
    }
}
