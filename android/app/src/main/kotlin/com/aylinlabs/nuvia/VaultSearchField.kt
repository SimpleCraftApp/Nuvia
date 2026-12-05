package com.aylinlabs.nuvia

import android.graphics.Color
import android.text.InputFilter
import android.view.Gravity
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.doOnLayout
import androidx.core.widget.doAfterTextChanged

/** A live search field placed over the actual action row in the protected gallery window. */
internal class VaultSearchField(
    private val host: VaultActivity,
    private val root: FrameLayout,
    private val header: View,
    private val source: View,
    private val style: VaultStyle,
    private val onQuery: (String) -> Unit,
    private val onCancel: () -> Unit,
    private val onClosed: () -> Unit
) {
    private var closing = false
    private val originalAlpha = source.alpha
    private val originalAccessibility = header.importantForAccessibility
    private val input = EditText(host).apply {
        setSingleLine()
        typeface = NuviaVisualTheme.typeface(host)
        textSize = 16f * style.factor
        hint = host.getString(R.string.ui_search_by_name)
        setTextColor(style.ink)
        setHintTextColor(style.secondary)
        setBackgroundColor(Color.TRANSPARENT)
        setPaddingRelative(style.dp(14), 0, 0, 0)
        minimumHeight = style.touch
        isSaveEnabled = false
        importantForAutofill = View.IMPORTANT_FOR_AUTOFILL_NO
        importantForContentCapture = View.IMPORTANT_FOR_CONTENT_CAPTURE_NO
        imeOptions = EditorInfo.IME_ACTION_SEARCH or EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING or
            EditorInfo.IME_FLAG_NO_EXTRACT_UI
        filters = arrayOf(InputFilter.LengthFilter(96))
        setOnEditorActionListener { _, action, _ ->
            if (action != EditorInfo.IME_ACTION_SEARCH) false
            else {
                WindowCompat.getInsetsController(host.window, this).hide(WindowInsetsCompat.Type.ime())
                true
            }
        }
    }
    private val row = LinearLayout(host).apply {
        gravity = Gravity.CENTER_VERTICAL
        background = style.panel(style.raised, 16)
        val clear = button(VaultGlyph.BACKSPACE, host.getString(R.string.ui_clear_search)) { input.text.clear() }
        addView(input, LinearLayout.LayoutParams(0, -2, 1f))
        addView(clear, LinearLayout.LayoutParams(style.touch, style.touch))
        addView(button(VaultGlyph.CLOSE, host.getString(R.string.ui_cancel_search), onCancel), LinearLayout.LayoutParams(style.touch, style.touch))
        clear.isEnabled = false
        clear.alpha = .45f
        input.doAfterTextChanged { editable ->
            clear.isEnabled = !editable.isNullOrEmpty()
            clear.alpha = if (clear.isEnabled) 1f else .45f
            if (!closing) onQuery(editable.toString())
        }
    }
    private val frame = FluidDialogFrame(host, row, 16, NativeFluidMotion.SEARCH).apply {
        importantForAutofill = View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS
        importantForContentCapture = View.IMPORTANT_FOR_CONTENT_CAPTURE_NO_EXCLUDE_DESCENDANTS
    }

    private val reposition = View.OnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> updatePlacement() }

    private fun updatePlacement() {
        val params = frame.layoutParams as? FrameLayout.LayoutParams ?: return
        if (header.width <= 0) return
        val origin = IntArray(2).also(root::getLocationInWindow)
        val headerPosition = IntArray(2).also(header::getLocationInWindow)
        val buttonPosition = IntArray(2).also(source::getLocationInWindow)
        val left = (headerPosition[0] - origin[0]).coerceAtLeast(0)
        val top = (buttonPosition[1] - origin[1]).coerceAtLeast(0)
        if (params.width != header.width || params.leftMargin != left || params.topMargin != top) {
            params.width = header.width
            params.leftMargin = left
            params.topMargin = top
            frame.layoutParams = params
        }
    }

    fun show(initial: String) {
        closing = true
        input.setText(initial)
        input.setSelection(input.length())
        closing = false
        root.addView(frame, FrameLayout.LayoutParams(-1, -2, Gravity.TOP or Gravity.LEFT))
        root.addOnLayoutChangeListener(reposition)
        header.addOnLayoutChangeListener(reposition)
        updatePlacement()
        source.alpha = 0f
        header.importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
        frame.revealFrom(source, NuviaVisualTheme.reducedMotion(host))
        input.requestFocus()
        input.doOnLayout {
            if (!closing && it.isAttachedToWindow) WindowCompat.getInsetsController(host.window, it)
                .show(WindowInsetsCompat.Type.ime())
        }
    }

    fun close(animated: Boolean) {
        if (closing && animated) return
        closing = true
        if (input.isAttachedToWindow) WindowCompat.getInsetsController(host.window, input)
            .hide(WindowInsetsCompat.Type.ime())
        input.clearFocus()
        fun remove() {
            root.removeOnLayoutChangeListener(reposition)
            header.removeOnLayoutChangeListener(reposition)
            if (frame.parent !== root) return
            input.text.clear()
            root.removeView(frame)
            source.alpha = originalAlpha
            header.importantForAccessibility = originalAccessibility
            onClosed()
        }
        if (animated) frame.close(::remove) else remove()
    }

    private fun button(glyph: VaultGlyph, label: String, click: () -> Unit) = FrameLayout(host).apply {
        contentDescription = label
        tooltipText = label
        isFocusable = true
        background = style.ripple(style.raised, radius = 10)
        addView(glyph.view(host, style.ink), FrameLayout.LayoutParams(-1, -1))
        setOnClickListener { click() }
    }
}
