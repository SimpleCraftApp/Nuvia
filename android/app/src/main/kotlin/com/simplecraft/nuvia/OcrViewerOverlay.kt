package com.simplecraft.nuvia

import android.app.SearchManager
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.net.Uri
import android.os.Build
import android.view.ActionMode
import android.view.GestureDetector
import android.view.Gravity
import android.view.Menu
import android.view.MenuItem
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.view.View
import android.view.WindowInsets
import android.view.textclassifier.TextClassifier
import android.widget.Button
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.core.graphics.ColorUtils
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** Paints only the current text range. All text and gesture state belongs to one public image. */
internal class OcrViewerOverlay(
    context: Context, private val picture: ZoomPicture, private val chrome: ViewerChrome,
    private val authorized: () -> Boolean, private val initialHit: OcrPoint?, private val close: () -> Unit,
) : FrameLayout(context) {
    private var document: OcrDocument? = null
    private var range: OcrRange? = null
    private var reader: View? = null
    private var more = false
    private var touching = false
    private var insets = android.graphics.Insets.NONE
    private var image = OcrRegion(0f, 0f, 0f, 0f)
    private val guide = LinearLayout(context).apply {
        gravity = Gravity.CENTER_VERTICAL
        background = chrome.panel()
        setPaddingRelative(chrome.dp(10), 0, chrome.dp(4), 0)
    }
    private val status = chrome.label(context.getString(R.string.ocr_working), 14f, true).apply {
        accessibilityLiveRegion = ACCESSIBILITY_LIVE_REGION_POLITE
    }
    private val read = action(R.string.ocr_read_text) { showReader() }.apply { visibility = GONE }
    private val menu = LinearLayout(context).apply {
        gravity = Gravity.CENTER_VERTICAL
        setPadding(chrome.dp(3), 0, chrome.dp(3), 0)
    }
    private val menuFrame = ScrollView(context).apply {
        background = chrome.panel()
        visibility = INVISIBLE
        isVerticalScrollBarEnabled = false
        addView(menu, LayoutParams(-2, -2))
    }
    private val surface = SelectionSurface()

    init {
        addView(surface, LayoutParams(-1, -1))
        guide.addView(status, LinearLayout.LayoutParams(0, -2, 1f))
        guide.addView(read)
        guide.addView(chrome.button(R.drawable.viewer_close, context.getString(R.string.ocr_close), close),
            LinearLayout.LayoutParams(chrome.touchSize, chrome.touchSize))
        addView(guide, LayoutParams(-1, -2, Gravity.TOP))
        // Physical anchor coordinates remain independent of the interface's text direction.
        addView(menuFrame, LayoutParams(-2, -2, Gravity.TOP or Gravity.LEFT))
        populateMenu()
        setOnApplyWindowInsetsListener { _, window ->
            insets = if (Build.VERSION.SDK_INT >= 30)
                window.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())
            else @Suppress("DEPRECATION") android.graphics.Insets.of(window.systemWindowInsetLeft,
                window.systemWindowInsetTop, window.systemWindowInsetRight, window.systemWindowInsetBottom)
            placeGuide()
            updateMenu()
            window
        }
    }

    fun show(result: PublicPhotoOcr.Result) {
        if (!authorized()) return
        val page = result.document
        document = page
        read.visibility = if (page?.text.isNullOrBlank()) GONE else VISIBLE
        status.setText(when (result.status) {
            PublicPhotoOcr.Status.UNSUPPORTED -> R.string.ocr_unsupported
            PublicPhotoOcr.Status.UNAVAILABLE -> R.string.ocr_failed
            PublicPhotoOcr.Status.COMPLETE -> when {
                page?.text.isNullOrBlank() -> R.string.ocr_empty
                page?.atoms.isNullOrEmpty() -> R.string.ocr_title
                else -> R.string.ocr_tap_text
            }
        })
        viewportChanged()
        initialHit?.let { hit ->
            if (page != null && imageWidth > 0 && imageHeight > 0) {
                choose(hit.x, hit.y)
                if (range == null && page.text.isNotBlank()) status.setText(R.string.ocr_no_text_here)
            }
        }
    }

    fun viewportChanged() {
        val bounds = picture.ocrImageBounds ?: return
        image = OcrRegion(bounds.left.toFloat(), bounds.top.toFloat(), bounds.right.toFloat(), bounds.bottom.toFloat())
        surface.invalidate()
        updateMenu()
    }

    fun dismissReader(): Boolean {
        val view = reader ?: return false
        reader = null
        removeView(view)
        updateMenu()
        return true
    }

    fun clear() {
        document = null
        range = null
        dismissReader()
        (parent as? FrameLayout)?.removeView(this)
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        placeGuide()
        reader?.let { layoutReader(it) }
        viewportChanged()
    }

    private val imageWidth get() = image.right - image.left
    private val imageHeight get() = image.bottom - image.top
    private val density get() = resources.displayMetrics.density

    private fun choose(x: Float, y: Float) {
        val page = document ?: return
        val selected = page.hit(x, y, imageWidth, imageHeight, 9 * density)
        if (selected != null) NuviaHaptics.perform(this)
        more = false
        range = selected
        status.setText(R.string.ocr_tap_text)
        surface.invalidate()
        updateMenu()
    }

    private fun populateMenu() {
        menu.removeAllViews()
        if (more) {
            menu.addView(action(R.string.ocr_read_text) { showReader() })
            menu.addView(action(R.string.text_share) { share(selectionText()) })
            menu.addView(action(R.string.action_close) {
                more = false
                populateMenu()
                updateMenu()
            })
        } else {
            menu.addView(action(R.string.text_copy) { copyText(selectionText()) })
            menu.addView(action(R.string.ocr_select_all) {
                range = document?.all()
                surface.invalidate()
                updateMenu()
            })
            menu.addView(action(R.string.ocr_search) { search(selectionText()) })
            val overflow = VaultGlyph.MORE.drawable(chrome.dp(20))
            menu.addView(android.widget.ImageButton(context).apply {
                setImageDrawable(overflow)
                imageTintList = ColorStateList.valueOf(chrome.ink)
                background = chrome.touch()
                contentDescription = context.getString(R.string.text_more_options)
                tooltipText = contentDescription
                minimumHeight = chrome.touchSize
                minimumWidth = chrome.touchSize
                setOnClickListener {
                    more = true
                    populateMenu()
                    updateMenu()
                }
            }, LinearLayout.LayoutParams(chrome.touchSize, chrome.touchSize))
        }
    }

    private fun placeGuide() {
        val margin = chrome.dp(10)
        guide.layoutParams = (guide.layoutParams as LayoutParams).apply {
            leftMargin = insets.left + margin
            rightMargin = insets.right + margin
            topMargin = insets.top + margin
        }
    }

    private fun updateMenu() {
        val active = range
        guide.visibility = if (active == null && reader == null) VISIBLE else GONE
        if (active == null || reader != null || touching || width <= 0 || height <= 0 || imageWidth <= 0) {
            menuFrame.visibility = INVISIBLE
            return
        }
        val page = document ?: return
        val margin = chrome.dp(8).toFloat()
        val area = OcrRegion(insets.left + margin, insets.top + margin,
            width - insets.right - margin, height - insets.bottom - margin)
        val available = (area.right - area.left).toInt()
        if (available <= 0 || area.bottom <= area.top) {
            menuFrame.visibility = INVISIBLE
            return
        }
        val first = page.atoms[active.first].shape.bounds
        val last = page.atoms[active.end - 1].shape.bounds
        val anchor = OcrRegion(min(first.left, last.left), min(first.top, last.top),
            max(first.right, last.right), max(first.bottom, last.bottom))
            .map(image.left, image.top, imageWidth, imageHeight)
        menu.orientation = LinearLayout.HORIZONTAL
        menu.measure(MeasureSpec.UNSPECIFIED, MeasureSpec.UNSPECIFIED)
        if (menu.measuredWidth > available) menu.orientation = LinearLayout.VERTICAL
        menu.measure(MeasureSpec.makeMeasureSpec(available, MeasureSpec.AT_MOST), MeasureSpec.UNSPECIFIED)
        val heightLimit = (area.bottom - area.top).toInt().coerceAtLeast(1)
        val barHeight = min(menu.measuredHeight, heightLimit)
        val size = menuFrame.layoutParams
        if (size.width != menu.measuredWidth || size.height != barHeight) {
            size.width = menu.measuredWidth
            size.height = barHeight
            menuFrame.layoutParams = size
        }
        val position = placeOcrMenu(area, anchor, menu.measuredWidth, barHeight, 22 * density)
        menuFrame.translationX = position.x
        menuFrame.translationY = position.y
        menuFrame.visibility = VISIBLE
    }

    private fun action(label: Int, clicked: () -> Unit) =
        Button(context, null, android.R.attr.borderlessButtonStyle).apply {
            setText(label)
            minHeight = chrome.touchSize
            minWidth = chrome.touchSize
            textSize = 13f * chrome.factor
            isAllCaps = false
            typeface = NuviaVisualTheme.typeface(context, 600)
            setTextColor(chrome.ink)
            setPaddingRelative(chrome.dp(9), chrome.dp(6), chrome.dp(9), chrome.dp(6))
            background = chrome.touch()
            setOnClickListener { if (authorized()) clicked() }
        }

    private fun selectionText(): String {
        val page = document ?: return ""
        val active = range ?: return ""
        return page.selected(active)
    }

    private fun showReader() {
        val page = document ?: return
        if (reader != null || page.text.isBlank()) return
        val text = chrome.label(page.text, 16f).apply {
            setTextIsSelectable(true)
            setTextClassifier(TextClassifier.NO_OP)
            setLineSpacing(chrome.dp(3).toFloat(), 1f)
            customSelectionActionModeCallback = object : ActionMode.Callback {
                override fun onCreateActionMode(mode: ActionMode, menu: Menu) = true
                override fun onPrepareActionMode(mode: ActionMode, menu: Menu): Boolean {
                    val unwanted = (0 until menu.size()).map(menu::getItem)
                        .filter { it.itemId != android.R.id.copy && it.itemId != android.R.id.selectAll }
                    unwanted.forEach { menu.removeItem(it.itemId) }
                    return unwanted.isNotEmpty()
                }
                override fun onActionItemClicked(mode: ActionMode, item: MenuItem) = false
                override fun onDestroyActionMode(mode: ActionMode) = Unit
            }
            val selection = range
            if (selection != null && !selection.wholeDocument) {
                (this.text as? android.text.Spannable)?.let {
                    android.text.Selection.setSelection(it,
                        page.atoms[selection.first].start, page.atoms[selection.end - 1].end)
                }
            }
        }
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            background = chrome.panel()
            isClickable = true
            setPadding(chrome.dp(16), chrome.dp(8), chrome.dp(16), chrome.dp(8))
            addView(LinearLayout(context).apply {
                gravity = Gravity.CENTER_VERTICAL
                addView(chrome.label(context.getString(R.string.ocr_title), 18f, true),
                    LinearLayout.LayoutParams(0, -2, 1f))
                addView(chrome.button(R.drawable.viewer_close, context.getString(R.string.action_close)) { dismissReader() },
                    LinearLayout.LayoutParams(chrome.touchSize, chrome.touchSize))
            })
            addView(ScrollView(context).apply { addView(text) }, LinearLayout.LayoutParams(-1, 0, 1f))
            addView(HorizontalScrollView(context).apply {
                isHorizontalScrollBarEnabled = false
                addView(LinearLayout(context).apply {
                    addView(action(R.string.ocr_copy_all) { copyText(page.text) })
                    addView(action(R.string.text_share) {
                        val first = min(text.selectionStart, text.selectionEnd)
                        val last = max(text.selectionStart, text.selectionEnd)
                        share(if (first >= 0 && last > first) page.text.substring(first, last) else page.text)
                    })
                })
            })
        }
        val shade = FrameLayout(context).apply {
            setBackgroundColor(0x68000000)
            setOnClickListener { dismissReader() }
            importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
            addView(panel, LayoutParams(-1, -2, Gravity.CENTER))
        }
        reader = shade
        addView(shade, LayoutParams(-1, -1))
        layoutReader(shade)
        updateMenu()
        text.requestFocus()
    }

    private fun layoutReader(shade: View) {
        val panel = (shade as? FrameLayout)?.getChildAt(0) ?: return
        val margin = chrome.dp(12)
        val safeWidth = (width - insets.left - insets.right - margin * 2).coerceAtLeast(1)
        val safeHeight = (height - insets.top - insets.bottom - margin * 2).coerceAtLeast(1)
        panel.layoutParams = LayoutParams(min(chrome.dp(560), safeWidth),
            min(chrome.dp(520), (safeHeight * .72f).roundToInt().coerceAtLeast(1)), Gravity.CENTER).apply {
            leftMargin = insets.left
            rightMargin = insets.right
            topMargin = insets.top
            bottomMargin = insets.bottom
        }
    }

    private fun copyText(text: String) {
        if (text.isBlank() || !authorized()) return
        context.getSystemService(ClipboardManager::class.java)
            ?.setPrimaryClip(ClipData.newPlainText(context.getString(R.string.ocr_title), text))
        if (Build.VERSION.SDK_INT < 33) feedback(R.string.ocr_copied)
    }

    private fun search(text: String) {
        if (text.isBlank() || !authorized()) return
        val query = text.take(2048).dropLastWhile { it.isHighSurrogate() }
        val intent = Intent(Intent.ACTION_WEB_SEARCH).putExtra(SearchManager.QUERY, query)
        if (!launch(intent)) {
            val uri = Uri.Builder().scheme("https").authority("www.google.com").path("search")
                .appendQueryParameter("q", query).build()
            if (!launch(Intent(Intent.ACTION_VIEW, uri))) feedback(R.string.text_search_is_unavailable_try_again)
        }
    }

    private fun share(text: String) {
        if (text.isBlank() || !authorized()) return
        val intent = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
        if (!launch(Intent.createChooser(intent, context.getString(R.string.text_share)))) feedback(R.string.ocr_share_failed)
    }

    private fun launch(intent: Intent): Boolean = try {
        context.startActivity(intent)
        true
    } catch (_: ActivityNotFoundException) {
        false
    } catch (_: SecurityException) {
        false
    }

    private fun feedback(label: Int) = Toast.makeText(context, label, Toast.LENGTH_SHORT).show()

    private inner class SelectionSurface : View(context) {
        private val path = Path()
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        private var startX = 0f
        private var startY = 0f
        private var endX = 0f
        private var endY = 0f
        private var fixed: Int? = null
        private var gripX = 0f
        private var gripY = 0f
        private var pinched = false
        private var focus = PhotoPoint(0.0, 0.0)
        private val scale = ScaleGestureDetector(context,
            object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
                override fun onScaleBegin(detector: ScaleGestureDetector): Boolean {
                    focus = PhotoPoint(detector.focusX.toDouble(), detector.focusY.toDouble())
                    return true
                }
                override fun onScale(detector: ScaleGestureDetector): Boolean {
                    val next = PhotoPoint(detector.focusX.toDouble(), detector.focusY.toDouble())
                    picture.zoomBy(detector.scaleFactor, focus, next)
                    focus = next
                    return true
                }
            }).apply { isQuickScaleEnabled = false }
        private val gesture = GestureDetector(context, object : GestureDetector.SimpleOnGestureListener() {
            override fun onDown(e: MotionEvent) = true
            override fun onSingleTapUp(e: MotionEvent): Boolean {
                if (!pinched && imageWidth > 0 && imageHeight > 0) choose(
                    (e.x - image.left) / imageWidth, (e.y - image.top) / imageHeight)
                return true
            }
            override fun onScroll(e1: MotionEvent?, e2: MotionEvent, dx: Float, dy: Float): Boolean {
                if (!pinched) picture.panBy(-dx, -dy)
                return true
            }
        }).apply { setIsLongpressEnabled(false) }

        init { importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO }

        override fun onTouchEvent(event: MotionEvent): Boolean {
            if (!authorized()) return true
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    touching = true
                    pinched = false
                    beginHandle(event.x, event.y)
                    updateMenu()
                }
                MotionEvent.ACTION_POINTER_DOWN -> {
                    pinched = true
                    fixed = null
                }
            }
            scale.onTouchEvent(event)
            val anchor = fixed
            if (anchor != null && event.actionMasked == MotionEvent.ACTION_MOVE) {
                val active = range
                if (active != null && imageWidth > 0 && imageHeight > 0) {
                    val x = (event.x - gripX - image.left) / imageWidth
                    val y = (event.y - gripY - image.top) / imageHeight
                    val next = document?.boundaryAt(x, y, imageWidth, imageHeight, 42 * density, active.block)
                    if (next != null) {
                        range = moveOcrHandle(active, anchor, next)
                        invalidate()
                    }
                }
            } else if (anchor == null && !pinched) gesture.onTouchEvent(event)
            if (event.actionMasked == MotionEvent.ACTION_UP || event.actionMasked == MotionEvent.ACTION_CANCEL) {
                touching = false
                fixed = null
                updateMenu()
            }
            return true
        }

        private fun endpoints(active: OcrRange, page: OcrDocument) {
            val first = page.atoms[active.first]
            val last = page.atoms[active.end - 1]
            val start = if (first.rtl) first.shape.trailing else first.shape.leading
            val end = if (last.rtl) last.shape.leading else last.shape.trailing
            startX = image.left + start.x * imageWidth
            startY = image.top + start.y * imageHeight
            endX = image.left + end.x * imageWidth
            endY = image.top + end.y * imageHeight
        }

        private fun beginHandle(x: Float, y: Float) {
            fixed = null
            val active = range ?: return
            val page = document ?: return
            endpoints(active, page)
            fun squared(px: Float, py: Float): Float {
                if (px !in 0f..width.toFloat() || py !in 0f..height.toFloat()) return Float.POSITIVE_INFINITY
                val dx = x - px
                val dy = y - (py + 9 * density)
                return dx * dx + dy * dy
            }
            val toStart = squared(startX, startY)
            val toEnd = squared(endX, endY)
            val radius = chrome.touchSize / 2f
            if (min(toStart, toEnd) > radius * radius) return
            val start = toStart <= toEnd
            fixed = if (start) active.end else active.first
            gripX = x - if (start) startX else endX
            gripY = y - if (start) startY else endY
        }

        override fun onDraw(canvas: Canvas) {
            val active = range ?: return
            val page = document ?: return
            if (!authorized() || imageWidth <= 0 || imageHeight <= 0) return
            paint.style = Paint.Style.FILL
            paint.color = ColorUtils.setAlphaComponent(chrome.accent, 88)
            for (word in page.words) {
                if (word.end <= active.first) continue
                if (word.first >= active.end) break
                if (word.first >= active.first && word.end <= active.end) {
                    highlight(canvas, word.shape)
                } else {
                    for (index in max(word.first, active.first) until min(word.end, active.end))
                        highlight(canvas, page.atoms[index].shape)
                }
            }
            endpoints(active, page)
            handle(canvas, startX, startY)
            handle(canvas, endX, endY)
        }

        private fun highlight(canvas: Canvas, quad: OcrQuad) {
            val bounds = quad.bounds
            if (image.left + bounds.right * imageWidth < 0 || image.left + bounds.left * imageWidth > width ||
                image.top + bounds.bottom * imageHeight < 0 || image.top + bounds.top * imageHeight > height) return
            path.rewind()
            for (i in quad.corners.indices) {
                val point = quad.corners[i]
                val x = image.left + point.x * imageWidth
                val y = image.top + point.y * imageHeight
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            path.close()
            canvas.drawPath(path, paint)
        }

        private fun handle(canvas: Canvas, x: Float, y: Float) {
            val center = y + 9 * density
            paint.color = 0xaa13161c.toInt()
            canvas.drawCircle(x, center, 6.5f * density, paint)
            paint.color = chrome.accent
            paint.strokeWidth = 2 * density
            canvas.drawLine(x, y - 2 * density, x, center, paint)
            canvas.drawCircle(x, center, 5.5f * density, paint)
        }
    }
}
