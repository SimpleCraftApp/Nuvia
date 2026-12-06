package com.simplecraft.nuvia

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.app.Activity
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.os.Build
import android.view.Gravity
import android.view.View
import android.view.animation.PathInterpolator
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

internal data class ViewerMenuAction(val label: String, val glyph: VaultGlyph,
                                     val destructive: Boolean = false, val afterCollapse: Boolean = false,
                                     val run: () -> Unit)

internal data class ViewerMenuPosition(val left: Int, val top: Int, val above: Boolean)

internal fun viewerMenuPosition(anchorLeft: Int, anchorTop: Int, anchorRight: Int, anchorBottom: Int,
                                width: Int, height: Int, safeLeft: Int, safeTop: Int,
                                safeRight: Int, safeBottom: Int, gap: Int, rtl: Boolean): ViewerMenuPosition {
    val preferred = if (rtl) anchorLeft else anchorRight - width
    val below = anchorBottom + gap
    val above = below + height > safeBottom && anchorTop - safeTop > safeBottom - anchorBottom
    return ViewerMenuPosition(
        preferred.coerceIn(safeLeft, maxOf(safeLeft, safeRight - width)),
        (if (above) anchorTop - height - gap else below).coerceIn(safeTop, maxOf(safeTop, safeBottom - height)),
        above
    )
}

internal enum class NativeFluidKind(val width: Int, val fraction: Float) {
    BUBBLE(276, .72f), VAULT(248, .76f), PANEL(416, .82f), DETAILS(530, .88f), CONFIRM(420, .84f), PREFERENCE(344, .94f)
}

/** Draws the measured control-to-panel shape in the same window as its source. */
internal class AnchoredViewerMenu(private val host: Activity, private val root: FrameLayout,
                                  private val reducedMotion: Boolean, private val changed: () -> Unit) {
    private val chrome = ViewerChrome(host)
    private var overlay: FluidLayer? = null
    private var source: View? = null
    private var sourceAlpha = 1f
    private var backCallback: android.window.OnBackInvokedCallback? = null
    private var accessibility = emptyMap<View, Int>()
    private var animator: ValueAnimator? = null
    private var exiting = false
    private var pendingAction: (() -> Unit)? = null
    private var dismissed: (() -> Unit)? = null
    private var layoutListener: View.OnLayoutChangeListener? = null
    val showing get() = overlay != null

    fun show(anchor: View, actions: List<ViewerMenuAction>) {
        if (actions.isEmpty()) return
        val rows = LinearLayout(host).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(chrome.dp(6), chrome.dp(5), chrome.dp(6), chrome.dp(5))
            for (action in actions) {
                addView(LinearLayout(host).apply {
                    gravity = Gravity.CENTER_VERTICAL
                    minimumHeight = chrome.touchSize
                    isFocusable = true
                    background = chrome.touch()
                    val color = if (action.destructive) 0xffffb4ad.toInt() else chrome.ink
                    addView(action.glyph.view(host, color, 21), LinearLayout.LayoutParams(chrome.dp(34), chrome.touchSize))
                    addView(chrome.label(action.label, 14f, true).apply {
                        setTextColor(color)
                        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
                        setPaddingRelative(chrome.dp(6), chrome.dp(8), chrome.dp(8), chrome.dp(8))
                    }, LinearLayout.LayoutParams(0, -2, 1f))
                    contentDescription = action.label
                    setOnClickListener {
                        if (showing && !exiting) {
                            if (action.afterCollapse) {
                                pendingAction = action.run
                                dismiss()
                            } else {
                                dismiss(animated = false)
                                action.run()
                            }
                        }
                    }
                }, LinearLayout.LayoutParams(-1, -2))
            }
        }
        showPanel(anchor, ScrollView(host).apply { addView(rows) }, NativeFluidKind.BUBBLE)
        rows.getChildAt(0)?.requestFocus()
    }

    fun showPanel(anchor: View?, content: View, kind: NativeFluidKind,
                  fill: Int = 0xf21c2029.toInt(),
                  animateContents: ((Float) -> Unit)? = null,
                  onDismiss: (() -> Unit)? = null): Boolean {
        if (!root.isAttachedToWindow || root.width <= 0 || root.height <= 0) return false
        dismiss(animated = false)
        val actual = ViewCompat.getRootWindowInsets(root)
        val safe = actual?.getInsetsIgnoringVisibility(
            WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
        val ime = actual?.getInsets(WindowInsetsCompat.Type.ime())?.bottom ?: 0
        val left = (safe?.left ?: 0) + chrome.dp(10)
        val top = (safe?.top ?: 0) + chrome.dp(8)
        val right = root.width - (safe?.right ?: 0) - chrome.dp(10)
        val bottom = root.height - maxOf(safe?.bottom ?: 0, ime) - chrome.dp(8)
        if (right <= left || bottom <= top) return false
        val width = minOf(chrome.dp(kind.width), right - left)
        content.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(((bottom - top) * kind.fraction).toInt().coerceAtLeast(1), View.MeasureSpec.AT_MOST))
        val height = content.measuredHeight.coerceAtLeast(1)
        val measuredAnchor = anchor?.takeIf { it.isAttachedToWindow && it.isShown && it.width > 0 && it.height > 0 }
        val origin = measuredAnchor?.let {
            val rootAt = IntArray(2).also(root::getLocationInWindow)
            val at = IntArray(2).also(it::getLocationInWindow)
            val x = at[0] - rootAt[0]
            val y = at[1] - rootAt[1]
            RectF(x.toFloat(), y.toFloat(), (x + it.width).toFloat(), (y + it.height).toFloat())
        }
        val rtl = measuredAnchor?.layoutDirection == View.LAYOUT_DIRECTION_RTL
        val position = when {
            origin == null || kind == NativeFluidKind.CONFIRM ->
                ViewerMenuPosition(left + (right - left - width) / 2, top + (bottom - top - height) / 2, false)
            kind == NativeFluidKind.VAULT || kind == NativeFluidKind.PREFERENCE -> ViewerMenuPosition(
                (if (rtl) origin.left.toInt() else origin.right.toInt() - width).coerceIn(left, right - width),
                origin.top.toInt().coerceIn(top, maxOf(top, bottom - height)), false)
            else -> viewerMenuPosition(origin.left.toInt(), origin.top.toInt(), origin.right.toInt(), origin.bottom.toInt(),
                width, height, left, top, right, bottom, chrome.dp(7), rtl)
        }
        val target = RectF(position.left.toFloat(), position.top.toFloat(),
            (position.left + width).toFloat(), (position.top + height).toFloat())
        val start = origin ?: RectF(target).apply { inset(width * .08f, height * .06f) }
        val layer = FluidLayer(host, start, target, fill,
            chrome.dp(if (kind == NativeFluidKind.PREFERENCE) 24 else if (kind == NativeFluidKind.VAULT) 22 else 20).toFloat(),
            kind, animateContents).apply {
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            setOnClickListener { dismiss() }
            content.isClickable = true
            addView(content, FrameLayout.LayoutParams(width, height, Gravity.TOP or Gravity.LEFT).apply {
                leftMargin = position.left
                topMargin = position.top
            })
        }
        source = measuredAnchor
        sourceAlpha = measuredAnchor?.alpha ?: 1f
        measuredAnchor?.alpha = 0f
        dismissed = onDismiss
        overlay = layer
        accessibility = (0 until root.childCount).associate { index ->
            root.getChildAt(index).let { it to it.importantForAccessibility }
        }
        accessibility.keys.forEach { it.importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS }
        root.addView(layer, FrameLayout.LayoutParams(-1, -1))
        ViewCompat.setAccessibilityPaneTitle(content, measuredAnchor?.contentDescription ?: "Options")
        layoutListener = View.OnLayoutChangeListener { _, l, t, r, b, oldL, oldT, oldR, oldB ->
            if (r - l != oldR - oldL || b - t != oldB - oldT) dismiss(animated = false)
        }.also(root::addOnLayoutChangeListener)
        if (Build.VERSION.SDK_INT >= 33) {
            backCallback = android.window.OnBackInvokedCallback { dismiss() }.also {
                host.onBackInvokedDispatcher.registerOnBackInvokedCallback(
                    android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT, it)
            }
        }
        layer.progress = if (reducedMotion) 1f else 0f
        if (!reducedMotion) animate(layer, 1f, false)
        changed()
        return true
    }

    fun dismiss(animated: Boolean = true): Boolean {
        val layer = overlay ?: return false
        if (exiting) pendingAction = null
        if (exiting && animated) return true
        exiting = true
        if (animated && !reducedMotion && layer.isAttachedToWindow) animate(layer, 0f, true)
        else remove(layer, runSelection = animated && layer.isAttachedToWindow)
        return true
    }

    private fun animate(layer: FluidLayer, end: Float, close: Boolean) {
        animator?.removeAllListeners()
        animator?.cancel()
        animator = ValueAnimator.ofFloat(layer.progress, end).apply {
            val v4 = layer.kind == NativeFluidKind.PREFERENCE
            duration = if (close) ((if (v4) 260L else NativeFluidMotion.CLOSE) * layer.progress.coerceIn(.35f, 1f)).toLong()
                else if (v4) 380L else if (layer.kind == NativeFluidKind.VAULT) NativeFluidMotion.VAULT_MENU else NativeFluidMotion.OPEN
            interpolator = when {
                v4 && close -> PathInterpolator(.5f, 0f, .15f, 1f)
                v4 -> PathInterpolator(.2f, .9f, .2f, 1f)
                close -> NativeFluidMotion.closing()
                else -> NativeFluidMotion.opening()
            }
            addUpdateListener { layer.progress = it.animatedValue as Float }
            if (close) addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) = remove(layer, runSelection = true)
            })
            start()
        }
    }

    private fun remove(layer: FluidLayer, runSelection: Boolean) {
        if (overlay !== layer) return
        animator?.removeAllListeners()
        animator?.cancel()
        animator = null
        if (Build.VERSION.SDK_INT >= 33) backCallback?.let(host.onBackInvokedDispatcher::unregisterOnBackInvokedCallback)
        backCallback = null
        layoutListener?.let(root::removeOnLayoutChangeListener)
        layoutListener = null
        overlay = null
        exiting = false
        root.removeView(layer)
        accessibility.forEach { (view, original) -> view.importantForAccessibility = original }
        accessibility = emptyMap()
        source?.let { it.alpha = sourceAlpha; it.requestFocus() }
        source = null
        val done = dismissed
        dismissed = null
        val action = pendingAction
        pendingAction = null
        done?.invoke()
        changed()
        if (runSelection) action?.invoke()
    }

    private class FluidLayer(context: Activity, private val source: RectF, private val target: RectF,
                             private val fill: Int, private val radius: Float, val kind: NativeFluidKind,
                             private val animateContents: ((Float) -> Unit)?)
        : FrameLayout(context) {
        private val bounds = RectF()
        private val path = Path()
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        var progress = 0f
            set(value) {
                field = value
                if (animateContents == null) getChildAt(0)?.alpha = ((value - .10f) / .62f).coerceIn(0f, 1f)
                else animateContents.invoke(value)
                invalidate()
            }

        override fun dispatchDraw(canvas: Canvas) {
            val t = progress
            canvas.drawColor(((if (kind == NativeFluidKind.VAULT) 66 else if (kind == NativeFluidKind.BUBBLE) 75 else 112) * t.coerceIn(0f, 1f)).toInt() shl 24)
            fun blend(a: Float, b: Float) = a + (b - a) * t
            bounds.set(blend(source.left, target.left), blend(source.top, target.top),
                blend(source.right, target.right), blend(source.bottom, target.bottom))
            path.rewind()
            val corner = blend(minOf(source.width(), source.height(), 26 * resources.displayMetrics.density) / 2f, radius).coerceAtLeast(0f)
            path.addRoundRect(bounds, corner, corner, Path.Direction.CW)
            paint.color = fill
            canvas.drawPath(path, paint)
            canvas.save()
            canvas.clipPath(path)
            super.dispatchDraw(canvas)
            canvas.restore()
        }
    }
}
