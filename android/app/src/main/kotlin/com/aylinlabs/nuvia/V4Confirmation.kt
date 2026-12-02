package com.aylinlabs.nuvia

import android.app.Activity
import android.graphics.Bitmap
import android.view.Gravity
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView

internal fun v4Confirmation(
    host: Activity,
    title: String,
    body: String,
    glyph: VaultGlyph,
    action: String,
    destructive: Boolean = false,
    preview: Bitmap? = null,
    alternative: Pair<String, () -> Unit>? = null,
    cancelLabel: String? = host.getString(R.string.action_cancel),
    cancel: () -> Unit,
    confirm: () -> Unit,
): ScrollView {
    val style = VaultStyle(host)
    val content = LinearLayout(host).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(style.dp(16), style.dp(13), style.dp(16), style.dp(12))
        addView(style.text(title, 19f, strong = true).apply { isAccessibilityHeading = true })
        addView(FrameLayout(host).apply {
            background = style.panel(style.recessed, 12)
            addView(glyph.view(host, if (destructive) style.error else style.ink, 21),
                FrameLayout.LayoutParams(-1, -1, Gravity.CENTER))
        }, LinearLayout.LayoutParams(style.dp(42), style.dp(42)).apply { topMargin = style.dp(10) })
        if (preview != null && !preview.isRecycled) {
            addView(ImageView(host).apply {
                scaleType = ImageView.ScaleType.CENTER_CROP
                setImageBitmap(preview)
                background = style.panel(radius = 8)
                clipToOutline = true
                importantForAccessibility = android.view.View.IMPORTANT_FOR_ACCESSIBILITY_NO
            }, LinearLayout.LayoutParams(style.dp(53), style.dp(53)).apply { topMargin = style.dp(8) })
        }
        addView(style.text(body, 14f, style.secondary), LinearLayout.LayoutParams(-1, -2).apply {
            topMargin = style.dp(10)
            bottomMargin = style.dp(8)
        })
        alternative?.let { (label, run) -> addView(style.button(label, click = run)) }
        if (cancelLabel != null) addView(style.button(cancelLabel, click = cancel))
        addView(style.button(action, emphasized = !destructive, click = confirm).apply {
            if (destructive) setTextColor(style.error)
        })
    }
    return ScrollView(host).apply {
        importantForAutofill = android.view.View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS
        importantForContentCapture = android.view.View.IMPORTANT_FOR_CONTENT_CAPTURE_NO_EXCLUDE_DESCENDANTS
        addView(content)
    }
}
