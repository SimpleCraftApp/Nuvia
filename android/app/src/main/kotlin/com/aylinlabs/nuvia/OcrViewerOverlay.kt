package com.aylinlabs.nuvia

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.view.Gravity
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.view.View
import android.view.ViewGroup
import android.view.WindowInsets
import android.widget.Button
import android.widget.BaseAdapter
import android.widget.CheckBox
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.Toast
import androidx.core.graphics.ColorUtils

/** Read-only viewer mode. The gesture layer consumes paging and dismiss gestures. */
internal class OcrViewerOverlay(
    context: Context, private val picture: ZoomPicture, private val chrome: ViewerChrome,
    private val authorized: () -> Boolean, close: () -> Unit,
) : FrameLayout(context) {
    private val chosen = linkedSetOf<Int>()
    private var lines: List<OcrLine> = emptyList()
    private val panel = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        background = chrome.panel()
        isClickable = true
        setPadding(chrome.dp(12), chrome.dp(6), chrome.dp(12), chrome.dp(6))
    }
    private val status = chrome.label(context.getString(R.string.ocr_working), 15f, true).apply {
        accessibilityLiveRegion = ACCESSIBILITY_LIVE_REGION_POLITE
    }
    private val textAdapter = object : BaseAdapter() {
        override fun getCount() = lines.size
        override fun getItem(position: Int) = lines[position]
        override fun getItemId(position: Int) = position.toLong()
        override fun hasStableIds() = true
        override fun getView(position: Int, convertView: View?, parent: ViewGroup): View =
            ((convertView as? CheckBox) ?: CheckBox(context).apply {
                setTextColor(chrome.ink)
                textSize = 14f * chrome.factor
                typeface = NuviaVisualTheme.typeface(context)
                minHeight = chrome.touchSize
            }).apply {
                text = getItem(position).text
                isChecked = position in chosen
                setOnClickListener { select(position, isChecked) }
            }
    }
    private val reader = ListView(context).apply {
        visibility = GONE
        adapter = textAdapter
    }
    private val toolbar = LinearLayout(context)
    private val copy = action(R.string.ocr_copy_selection) { copyText(chosen) }
    private val outline = object : View(context) {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        private var focus = PhotoPoint(0.0, 0.0)
        private val scale = ScaleGestureDetector(context, object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
            override fun onScaleBegin(detector: ScaleGestureDetector): Boolean {
                focus = PhotoPoint(detector.focusX.toDouble(), detector.focusY.toDouble())
                return true
            }

            override fun onScale(detector: ScaleGestureDetector): Boolean {
                val next = PhotoPoint(detector.focusX.toDouble(), detector.focusY.toDouble())
                picture.zoomBy(detector.scaleFactor, focus, next)
                focus = next
                invalidate()
                return true
            }
        }).apply { isQuickScaleEnabled = false }
        private var pinched = false
        private val taps = GestureDetector(context, object : GestureDetector.SimpleOnGestureListener() {
            override fun onDown(e: MotionEvent) = true
            override fun onSingleTapUp(e: MotionEvent): Boolean {
                if (!pinched) lines.indices.firstOrNull { mapped(lines[it])?.contains(e.x, e.y) == true }?.let {
                    select(it, it !in chosen)
                }
                return true
            }
            override fun onScroll(e1: MotionEvent?, e2: MotionEvent, distanceX: Float, distanceY: Float): Boolean {
                if (!pinched) picture.panBy(-distanceX, -distanceY)
                invalidate()
                return true
            }
        }).apply { setIsLongpressEnabled(false) }

        override fun onTouchEvent(event: MotionEvent): Boolean {
            if (!authorized()) return true
            if (event.actionMasked == MotionEvent.ACTION_DOWN) pinched = false
            if (event.actionMasked == MotionEvent.ACTION_POINTER_DOWN) pinched = true
            scale.onTouchEvent(event)
            taps.onTouchEvent(event)
            return true
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            if (!authorized()) return
            lines.forEachIndexed { index, line ->
                val rect = mapped(line) ?: return@forEachIndexed
                if (rect.right < 0 || rect.left > width || rect.bottom < 0 || rect.top > height) return@forEachIndexed
                val selected = index in chosen
                paint.style = Paint.Style.FILL
                paint.color = ColorUtils.setAlphaComponent(if (selected) chrome.accent else Color.BLACK, if (selected) 108 else 32)
                canvas.drawRoundRect(rect.left, rect.top, rect.right, rect.bottom, 4f, 4f, paint)
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = if (selected) chrome.dp(2).toFloat() else resources.displayMetrics.density
                paint.color = if (selected) chrome.accent else 0xd9ffffff.toInt()
                canvas.drawRoundRect(rect.left, rect.top, rect.right, rect.bottom, 4f, 4f, paint)
            }
        }
    }.apply { importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO }

    init {
        addView(outline, LayoutParams(-1, -1))
        addView(panel, LayoutParams(-1, -2, Gravity.BOTTOM).apply {
            marginStart = chrome.dp(10)
            marginEnd = chrome.dp(10)
            bottomMargin = chrome.dp(10)
        })
        val header = LinearLayout(context).apply { gravity = Gravity.CENTER_VERTICAL }
        header.addView(status, LinearLayout.LayoutParams(0, -2, 1f))
        header.addView(action(R.string.ocr_close) { close() })
        panel.addView(header)
        panel.addView(reader, LinearLayout.LayoutParams(-1, -2))
        panel.addView(HorizontalScrollView(context).apply {
            isHorizontalScrollBarEnabled = false
            addView(toolbar)
        })
        setOnApplyWindowInsetsListener { _, insets ->
            val safe = if (android.os.Build.VERSION.SDK_INT >= 30)
                insets.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout()).bottom
            else @Suppress("DEPRECATION") insets.systemWindowInsetBottom
            val lp = panel.layoutParams as LayoutParams
            if (lp.bottomMargin != safe + chrome.dp(10)) {
                lp.bottomMargin = safe + chrome.dp(10)
                panel.layoutParams = lp
            }
            insets
        }
    }

    fun show(result: PublicPhotoOcr.Result) {
        if (!authorized()) return
        lines = result.lines
        status.setText(when (result.status) {
            PublicPhotoOcr.Status.UNSUPPORTED -> R.string.ocr_unsupported
            PublicPhotoOcr.Status.UNAVAILABLE -> R.string.ocr_failed
            PublicPhotoOcr.Status.COMPLETE -> if (lines.isEmpty()) R.string.ocr_empty else R.string.ocr_title
        })
        if (lines.isEmpty()) return
        toolbar.addView(action(R.string.ocr_read_text) {
            if (!authorized()) return@action
            reader.visibility = if (reader.visibility == VISIBLE) GONE else VISIBLE
            updateReaderSize()
        })
        toolbar.addView(action(R.string.ocr_select_all) {
            if (authorized()) {
                chosen.addAll(lines.indices)
                updateSelection()
            }
        })
        toolbar.addView(copy)
        toolbar.addView(action(R.string.ocr_copy_all) { copyText(null) })
        updateSelection()
    }

    private fun action(label: Int, clicked: () -> Unit) = Button(context, null, android.R.attr.borderlessButtonStyle).apply {
        setText(label)
        minHeight = chrome.touchSize
        minWidth = chrome.touchSize
        textSize = 13f * chrome.factor
        isAllCaps = false
        typeface = NuviaVisualTheme.typeface(context, 600)
        setTextColor(chrome.ink)
        background = chrome.touch()
        setOnClickListener { clicked() }
    }

    private fun select(index: Int, selected: Boolean) {
        if (!authorized()) return
        if (selected) chosen.add(index) else chosen.remove(index)
        updateSelection()
    }

    private fun updateSelection() {
        copy.isEnabled = chosen.isNotEmpty()
        copy.alpha = if (copy.isEnabled) 1f else .55f
        textAdapter.notifyDataSetChanged()
        outline.invalidate()
    }

    private fun mapped(line: OcrLine): OcrRegion? {
        val bounds = picture.ocrImageBounds ?: return null
        return line.region?.map(bounds.left.toFloat(), bounds.top.toFloat(),
            (bounds.right - bounds.left).toFloat(), (bounds.bottom - bounds.top).toFloat())
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        updateReaderSize()
        outline.invalidate()
    }

    private fun updateReaderSize() {
        val desired = (height * .34f).toInt().coerceAtMost(chrome.dp(300))
        if (reader.layoutParams.height != desired) {
            reader.layoutParams = reader.layoutParams.apply { height = desired }
        }
    }

    private fun copyText(indices: Set<Int>?) {
        if (!authorized()) return
        val text = ocrText(lines, indices)
        if (text.isBlank()) return
        context.getSystemService(ClipboardManager::class.java)
            ?.setPrimaryClip(ClipData.newPlainText(context.getString(R.string.ocr_title), text))
        if (android.os.Build.VERSION.SDK_INT < 33)
            Toast.makeText(context, R.string.ocr_copied, Toast.LENGTH_SHORT).show()
    }

    fun clear() {
        lines = emptyList()
        chosen.clear()
        reader.adapter = null
        (parent as? FrameLayout)?.removeView(this)
    }
}
