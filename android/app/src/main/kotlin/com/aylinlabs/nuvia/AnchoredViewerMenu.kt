package com.aylinlabs.nuvia

import android.app.Activity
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
                                     val destructive: Boolean = false, val run: () -> Unit)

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

/** Lives in the viewer's own window, including when the parent is a protected Vault surface. */
internal class AnchoredViewerMenu(private val host: Activity, private val root: FrameLayout,
                                  private val reducedMotion: Boolean, private val changed: () -> Unit) {
    private val chrome = ViewerChrome(host)
    private var overlay: FrameLayout? = null
    private var panel: ScrollView? = null
    private var source: View? = null
    private var backCallback: android.window.OnBackInvokedCallback? = null
    private var accessibility = emptyMap<View, Int>()
    private var exiting = false
    private val curve = PathInterpolator(.2f, .76f, .23f, 1f)
    val showing get() = overlay != null

    fun show(anchor: View, actions: List<ViewerMenuAction>) {
        if (!anchor.isAttachedToWindow || !anchor.isShown || root.width <= 0 || root.height <= 0 || actions.isEmpty()) return
        dismiss(animated = false)
        val actual = ViewCompat.getRootWindowInsets(root)?.getInsetsIgnoringVisibility(
            WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
        val safeLeft = (actual?.left ?: 0) + chrome.dp(10)
        val safeTop = (actual?.top ?: 0) + chrome.dp(6)
        val safeRight = root.width - (actual?.right ?: 0) - chrome.dp(10)
        val safeBottom = root.height - (actual?.bottom ?: 0) - chrome.dp(8)
        if (safeRight <= safeLeft || safeBottom <= safeTop) return
        val width = minOf(chrome.dp(258), safeRight - safeLeft)
        val menuRows = LinearLayout(host).apply {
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
                        if (overlay != null && !exiting) {
                            dismiss(animated = false)
                            action.run()
                        }
                    }
                }, LinearLayout.LayoutParams(-1, -2))
            }
        }
        val surface = ScrollView(host).apply {
            background = chrome.panel(18)
            clipToOutline = true
            isClickable = true
            addView(menuRows)
        }
        surface.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(safeBottom - safeTop, View.MeasureSpec.AT_MOST))
        val rootAt = IntArray(2).also(root::getLocationInWindow)
        val at = IntArray(2).also(anchor::getLocationInWindow)
        val rtl = anchor.layoutDirection == View.LAYOUT_DIRECTION_RTL
        val left = at[0] - rootAt[0]
        val top = at[1] - rootAt[1]
        val position = viewerMenuPosition(left, top, left + anchor.width, top + anchor.height,
            width, surface.measuredHeight, safeLeft, safeTop, safeRight, safeBottom, chrome.dp(7), rtl)
        val layer = FrameLayout(host).apply {
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            setOnClickListener { dismiss() }
            addView(surface, FrameLayout.LayoutParams(width, surface.measuredHeight).apply {
                gravity = Gravity.TOP or Gravity.LEFT
                leftMargin = position.left
                topMargin = position.top
            })
        }
        source = anchor
        panel = surface
        overlay = layer
        accessibility = (0 until root.childCount).associate { index ->
            root.getChildAt(index).let { it to it.importantForAccessibility }
        }
        accessibility.keys.forEach { it.importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS }
        root.addView(layer, FrameLayout.LayoutParams(-1, -1))
        ViewCompat.setAccessibilityPaneTitle(surface, anchor.contentDescription)
        menuRows.getChildAt(0)?.requestFocus()
        if (Build.VERSION.SDK_INT >= 33) {
            backCallback = android.window.OnBackInvokedCallback { dismiss() }.also {
                host.onBackInvokedDispatcher.registerOnBackInvokedCallback(
                    android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT, it)
            }
        }
        surface.pivotX = if (rtl) 0f else width.toFloat()
        surface.pivotY = if (position.above) surface.measuredHeight.toFloat() else 0f
        if (!reducedMotion) {
            surface.alpha = 0f
            surface.scaleX = .94f
            surface.scaleY = .94f
            surface.translationY = chrome.dp(if (position.above) 7 else -7).toFloat()
            surface.animate().alpha(1f).scaleX(1f).scaleY(1f).translationY(0f)
                .setDuration(ViewerMotion.CONTROLS).setInterpolator(curve).start()
        }
        changed()
    }

    fun dismiss(animated: Boolean = true): Boolean {
        val layer = overlay ?: return false
        val surface = panel
        if (exiting && animated) return true
        exiting = true
        surface?.animate()?.withEndAction(null)?.cancel()
        if (animated && !reducedMotion && surface != null && surface.isAttachedToWindow) {
            surface.animate().alpha(0f).scaleX(.96f).scaleY(.96f)
                .translationY(if (surface.pivotY > 0f) chrome.dp(5).toFloat() else -chrome.dp(5).toFloat())
                .setInterpolator(curve).setDuration(ViewerMotion.TOUCH).withEndAction { remove(layer) }.start()
        } else remove(layer)
        return true
    }

    private fun remove(layer: FrameLayout) {
        if (overlay !== layer) return
        if (Build.VERSION.SDK_INT >= 33) backCallback?.let(host.onBackInvokedDispatcher::unregisterOnBackInvokedCallback)
        backCallback = null
        overlay = null
        panel = null
        exiting = false
        root.removeView(layer)
        accessibility.forEach { (view, original) -> view.importantForAccessibility = original }
        accessibility = emptyMap()
        source?.requestFocus()
        source = null
        changed()
    }
}
