package com.simplecraft.nuvia

import android.app.Activity
import android.app.AlertDialog
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.ScrollView
import androidx.core.widget.doAfterTextChanged
import kotlin.math.roundToInt

internal enum class ViewerScreen(val request: Int) {
    AUTOMATIC(ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED),
    PORTRAIT(ActivityInfo.SCREEN_ORIENTATION_USER_PORTRAIT),
    LANDSCAPE(ActivityInfo.SCREEN_ORIENTATION_USER_LANDSCAPE);

    val actionLabel get() = if (this == PORTRAIT) R.string.screen_switch_portrait else R.string.screen_switch_landscape

    companion object {
        fun opposite(configurationOrientation: Int) =
            if (configurationOrientation == Configuration.ORIENTATION_LANDSCAPE) PORTRAIT else LANDSCAPE
    }

    fun applyTo(activity: Activity) {
        val effective = if (activity.viewerCanRequestOrientation()) request else AUTOMATIC.request
        if (activity.requestedOrientation != effective) {
            runCatching { activity.requestedOrientation = effective }
        }
    }
}

internal fun Activity.viewerCanRequestOrientation(): Boolean =
    !isInMultiWindowMode && resources.configuration.smallestScreenWidthDp < 600

internal data class VideoRatio private constructor(val width: Double, val height: Double) {
    val value get() = width / height

    fun frame(availableWidth: Int, availableHeight: Int): Pair<Int, Int> {
        if (availableWidth <= 0 || availableHeight <= 0) return availableWidth to availableHeight
        return if (availableWidth.toDouble() / availableHeight > value) {
            (availableHeight * value).roundToInt().coerceIn(1, availableWidth) to availableHeight
        } else availableWidth to (availableWidth / value).roundToInt().coerceIn(1, availableHeight)
    }

    fun matches(other: VideoRatio) = kotlin.math.abs(value - other.value) < .0001

    companion object {
        fun valid(width: Double, height: Double): VideoRatio? {
            if (!width.isFinite() || !height.isFinite() || width <= 0 || height <= 0 ||
                width > 10_000 || height > 10_000 || width / height !in .2..5.0) return null
            return VideoRatio(width, height)
        }

        val presets = listOf(16 to 9, 4 to 3, 21 to 9, 1 to 1, 9 to 16).associate { (width, height) ->
            "$width:$height" to requireNotNull(valid(width.toDouble(), height.toDouble()))
        }
    }
}

internal data class VideoPresentation(val fit: VideoFit = VideoFit.FIT, val ratio: VideoRatio? = null)

internal fun showVideoPresentation(
    host: Activity,
    menu: AnchoredViewerMenu,
    anchor: View,
    current: VideoPresentation,
    protectScreen: Boolean,
    active: () -> Boolean,
    registerDialog: (AlertDialog) -> Unit,
    apply: (VideoPresentation) -> Unit,
) {
    val chrome = ViewerChrome(host)
    val rows = LinearLayout(host).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(chrome.dp(9), chrome.dp(5), chrome.dp(9), chrome.dp(5))
        addView(chrome.label(host.getString(R.string.text_aspect_ratio), 16f, true).apply {
            isAccessibilityHeading = true
            setPadding(chrome.dp(12), chrome.dp(8), chrome.dp(12), chrome.dp(5))
        })
    }
    fun row(label: String, selected: Boolean, select: () -> Unit) {
        rows.addView(RadioButton(host).apply {
            text = label
            setTextColor(if (selected) chrome.accent else chrome.ink)
            buttonTintList = android.content.res.ColorStateList.valueOf(if (selected) chrome.accent else chrome.secondary)
            textSize = 14f * chrome.factor
            typeface = NuviaVisualTheme.typeface(host)
            minimumHeight = chrome.touchSize
            background = chrome.touch()
            setPaddingRelative(chrome.dp(10), 0, chrome.dp(8), 0)
            isChecked = selected
            setOnClickListener { if (active()) select() }
        }, LinearLayout.LayoutParams(-1, -2))
    }

    fun choose(presentation: VideoPresentation) {
        apply(presentation)
        menu.dismiss()
    }

    VideoFit.entries.forEach { fit -> row(host.getString(fit.label), current.ratio == null && current.fit == fit) {
        choose(VideoPresentation(fit))
    } }
    for ((label, ratio) in VideoRatio.presets) {
        row(label, current.ratio?.matches(ratio) == true) { choose(VideoPresentation(VideoFit.CROP, ratio)) }
    }
    row(host.getString(R.string.text_custom_ratio), current.ratio != null && VideoRatio.presets.values.none { current.ratio.matches(it) }) {
        menu.dismiss(animated = false)
        registerDialog(showCustomRatio(host, current, protectScreen) { result -> if (active()) apply(result) })
    }
    menu.showPanel(anchor, ScrollView(host).apply { addView(rows); isFillViewport = false }, NativeFluidKind.BUBBLE)
}

private fun showCustomRatio(host: Activity, current: VideoPresentation, protectScreen: Boolean,
                            apply: (VideoPresentation) -> Unit): AlertDialog {
    val themed = android.view.ContextThemeWrapper(host, R.style.VaultTheme)
    val style = VaultStyle(themed)
    val panel = LinearLayout(themed).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(style.dp(20), style.dp(10), style.dp(20), style.dp(5))
    }
    panel.addView(style.text(host.getString(R.string.text_the_video_is_cropped_to_fill_this_frame), 14f, style.secondary))
    val shape = View(themed)
    val frame = FrameLayout(themed).apply {
        background = style.flat(style.recessed, 12)
        addView(shape, FrameLayout.LayoutParams(1, 1, Gravity.CENTER))
        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
    }
    panel.addView(frame, LinearLayout.LayoutParams(-1, style.dp(75)).apply { topMargin = style.dp(10) })
    val numbers = LinearLayout(themed)
    fun number(label: String, starting: Double): EditText {
        val input = EditText(themed).apply {
            hint = label
            contentDescription = label
            setText(starting.toString().removeSuffix(".0"))
            setTextColor(style.ink)
            setHintTextColor(style.secondary)
            typeface = NuviaVisualTheme.typeface(themed)
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
            isSingleLine = true
            filters = arrayOf(android.text.InputFilter.LengthFilter(12))
        }
        numbers.addView(input, LinearLayout.LayoutParams(0, -2, 1f))
        return input
    }
    val width = number(host.getString(R.string.text_width), current.ratio?.width ?: 16.0)
    val height = number(host.getString(R.string.text_height), current.ratio?.height ?: 9.0)
    panel.addView(numbers, LinearLayout.LayoutParams(-1, -2))
    val validation = style.text("", 13f, style.secondary).apply { accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE }
    panel.addView(validation)
    fun value() = VideoRatio.valid(width.text.toString().replace(',', '.').toDoubleOrNull() ?: 0.0,
        height.text.toString().replace(',', '.').toDoubleOrNull() ?: 0.0)
    val dialog = AlertDialog.Builder(themed)
        .setTitle(host.getString(R.string.text_custom_aspect_ratio))
        .setView(ScrollView(themed).apply { addView(panel) })
        .setNegativeButton(host.getString(R.string.action_cancel), null)
        .setNeutralButton(host.getString(R.string.text_reset)) { _, _ -> apply(VideoPresentation()) }
        .setPositiveButton(host.getString(R.string.text_apply), null)
        .create()
    if (protectScreen) dialog.window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
    dialog.window?.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
    dialog.show()
    dialog.fitAdaptivePane(host, null, style.dp(520), style.dp(32))
    dialog.window?.decorView?.let { NuviaVisualTheme.applyDialogTypography(it) }
    val confirm = dialog.getButton(AlertDialog.BUTTON_POSITIVE)
    fun update() {
        val ratio = value()
        confirm.isEnabled = ratio != null
        validation.text = if (ratio == null) host.getString(R.string.text_use_positive_values_with_a_ratio_between_1) else ""
        val size = ratio?.frame(style.dp(160), style.dp(62))
        shape.visibility = if (size == null) View.INVISIBLE else View.VISIBLE
        shape.background = style.panel(style.selection, 5)
        shape.layoutParams = FrameLayout.LayoutParams(size?.first ?: 1, size?.second ?: 1, Gravity.CENTER)
    }
    width.doAfterTextChanged { update() }
    height.doAfterTextChanged { update() }
    confirm.setOnClickListener {
        val ratio = value() ?: return@setOnClickListener
        apply(VideoPresentation(VideoFit.CROP, ratio))
        dialog.dismiss()
    }
    update()
    return dialog
}
