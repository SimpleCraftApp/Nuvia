package com.simplecraft.nuvia

import android.app.Activity
import android.app.Dialog
import android.content.Context
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ScrollView
import androidx.core.content.ContextCompat
import androidx.core.util.Consumer
import androidx.core.view.ViewCompat
import androidx.window.java.layout.WindowInfoTrackerCallbackAdapter
import androidx.window.layout.FoldingFeature
import androidx.window.layout.WindowInfoTracker
import androidx.window.layout.WindowLayoutInfo

internal data class ContentPane(val left: Int, val top: Int, val right: Int, val bottom: Int) {
    val width get() = right - left
    val height get() = bottom - top

    fun offset(x: Int, y: Int) = ContentPane(left + x, top + y, right + x, bottom + y)

    fun split(feature: ContentPane): List<ContentPane> = when {
        feature.top <= top && feature.bottom >= bottom &&
            feature.left > left && feature.right < right ->
            listOf(copy(right = feature.left), copy(left = feature.right))
        feature.left <= left && feature.right >= right &&
            feature.top > top && feature.bottom < bottom ->
            listOf(copy(bottom = feature.top), copy(top = feature.bottom))
        else -> listOf(this)
    }
}

internal fun largestContentPane(window: ContentPane, obstacles: List<ContentPane>, rtl: Boolean): ContentPane =
    obstacles.fold(listOf(window)) { panes, feature -> panes.flatMap { it.split(feature) } }
        .maxWithOrNull(compareBy<ContentPane> { it.width.toLong() * it.height }
            .thenBy { -it.top }.thenBy { if (rtl) it.right else -it.left }) ?: window

/**
 * One layout listener per native activity. Relayout keeps the current content and its owners
 * attached, including a viewer's surface and a credential form's input focus.
 */
internal class AdaptiveWindowFrame(private val activity: Activity) : FrameLayout(activity) {
    private val tracker = WindowInfoTrackerCallbackAdapter(WindowInfoTracker.getOrCreate(activity))
    private val location = IntArray(2)
    private var obstacles = emptyList<ContentPane>()
    private val listener = Consumer<WindowLayoutInfo> { info ->
        val current = info.displayFeatures.filterIsInstance<FoldingFeature>()
            .filter { it.isSeparating || it.occlusionType == FoldingFeature.OcclusionType.FULL }
            .map { feature -> feature.bounds.let { ContentPane(it.left, it.top, it.right, it.bottom) } }
        if (obstacles != current) {
            obstacles = current
            requestLayout()
        }
    }
    private var pane = ContentPane(0, 0, 0, 0)
    private var insetEdges = ContentPane(0, 0, 0, 0)
    val activePane get() = pane

    init {
        setBackgroundColor(VaultStyle(activity).surface)
        ViewCompat.setOnApplyWindowInsetsListener(this) { _, insets ->
            insets.inset(insetEdges.left, insetEdges.top, insetEdges.right, insetEdges.bottom)
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        tracker.addWindowLayoutInfoListener(activity, ContextCompat.getMainExecutor(activity), listener)
    }

    override fun onDetachedFromWindow() {
        tracker.removeWindowLayoutInfoListener(listener)
        super.onDetachedFromWindow()
    }

    private fun paneFor(width: Int, height: Int): ContentPane {
        getLocationInWindow(location)
        return largestContentPane(ContentPane(0, 0, width, height),
            obstacles.map { it.offset(-location[0], -location[1]) },
            layoutDirection == LAYOUT_DIRECTION_RTL)
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.getSize(widthMeasureSpec)
        val height = MeasureSpec.getSize(heightMeasureSpec)
        pane = paneFor(width, height)
        val updatedEdges = ContentPane(pane.left, pane.top, width - pane.right, height - pane.bottom)
        if (updatedEdges != insetEdges) {
            insetEdges = updatedEdges
            requestApplyInsets()
        }
        getChildAt(0)?.measure(MeasureSpec.makeMeasureSpec(pane.width, MeasureSpec.EXACTLY),
            MeasureSpec.makeMeasureSpec(pane.height, MeasureSpec.EXACTLY))
        setMeasuredDimension(width, height)
    }

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        getChildAt(0)?.layout(pane.left, pane.top, pane.right, pane.bottom)
        if (obstacles.isNotEmpty() && pane != paneFor(width, height)) post { requestLayout() }
    }
}

private fun Activity.adaptiveWindowFrame(): AdaptiveWindowFrame? {
    val decor = window.decorView as ViewGroup
    return decor.getChildAt(decor.childCount - 1) as? AdaptiveWindowFrame
        ?: findViewById<ViewGroup>(android.R.id.content).getChildAt(0) as? AdaptiveWindowFrame
}

internal fun Dialog.fitAdaptivePane(
    activity: Activity, panel: FluidDialogFrame?, maxWidth: Int, margin: Int
) {
    val frame = activity.adaptiveWindowFrame() ?: return
    val dialogWindow = window ?: return
    fun fit() {
        val pane = frame.activePane
        if (pane.width <= 0 || pane.height <= 0) return
        val width = minOf(maxWidth, (pane.width - margin).coerceAtLeast(1))
        panel?.limitHeight((pane.height - margin).coerceAtLeast(1))
        val x = (pane.left + pane.right - frame.width) / 2
        val y = (pane.top + pane.bottom - frame.height) / 2
        val attributes = dialogWindow.attributes
        if (attributes.width != width || attributes.height != -2 ||
            attributes.gravity != Gravity.CENTER || attributes.x != x || attributes.y != y) {
            attributes.gravity = Gravity.CENTER
            attributes.width = width
            attributes.height = -2
            attributes.x = x
            attributes.y = y
            dialogWindow.attributes = attributes
        }
    }
    val onLayout = View.OnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> fit() }
    val paneContent = frame.getChildAt(0)
    paneContent?.addOnLayoutChangeListener(onLayout)
    (panel ?: dialogWindow.decorView).addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
        override fun onViewAttachedToWindow(v: View) = Unit

        override fun onViewDetachedFromWindow(v: View) {
            paneContent?.removeOnLayoutChangeListener(onLayout)
            v.removeOnAttachStateChangeListener(this)
        }
    })
    fit()
}

internal open class ReadableScrollView(context: Context, private val maxContentWidth: Int) : ScrollView(context) {
    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        getChildAt(0)?.layoutParams?.width = (MeasureSpec.getSize(widthMeasureSpec) - paddingLeft - paddingRight)
            .coerceIn(0, maxContentWidth)
        super.onMeasure(widthMeasureSpec, heightMeasureSpec)
    }
}

internal fun Activity.setAdaptiveContentView(content: View) {
    val host = findViewById<ViewGroup>(android.R.id.content)
    val existing = host.getChildAt(0) as? AdaptiveWindowFrame
    if (existing != null && host.childCount == 1) {
        existing.removeAllViews()
        existing.addView(content, FrameLayout.LayoutParams(-1, -1))
        existing.requestApplyInsets()
    } else {
        setContentView(AdaptiveWindowFrame(this).apply {
            addView(content, FrameLayout.LayoutParams(-1, -1))
        })
    }
}
