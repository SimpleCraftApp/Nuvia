package com.aylinlabs.nuvia

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.TextView
import kotlin.math.roundToInt

/** Media-facing controls use the dark surface roles in both light and dark app themes. */
internal class ViewerChrome(private val context: Context) {
    private val theme = NuviaVisualTheme(context)
    val ink = 0xffeef5f0.toInt()
    val secondary = 0xffc4d0c8.toInt()
    val accent = if (theme.dark || Color.luminance(theme.accent) >= .45f) theme.accent
        else androidx.core.graphics.ColorUtils.blendARGB(theme.accent, Color.WHITE, .68f)
    private val surface = if (theme.surface == Color.BLACK) 0xf20b100d.toInt() else 0xeb161e1a.toInt()
    private val outline = 0x386a8474

    fun dp(value: Int) = (value * context.resources.displayMetrics.density).roundToInt()

    fun panel(radius: Int = NuviaVisualTheme.PANEL_RADIUS, color: Int = surface) =
        GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(radius).toFloat()
            setStroke(dp(1), outline)
        }

    fun touch(radius: Int = NuviaVisualTheme.CONTROL_RADIUS, fill: Int? = null) =
        RippleDrawable(ColorStateList.valueOf(0x36ffffff), fill?.let { panel(radius, it) },
            GradientDrawable().apply { setColor(Color.WHITE); cornerRadius = dp(radius).toFloat() })

    fun label(value: String, size: Float, emphasized: Boolean = false) = TextView(context).apply {
        text = value
        textSize = size
        setTextColor(ink)
        val font = NuviaVisualTheme.typeface(context)
        typeface = if (emphasized) Typeface.create(font, 700, false) else font
    }

    fun button(resource: Int, description: String, clicked: () -> Unit) = ImageButton(context).apply {
        setImageResource(resource)
        imageTintList = ColorStateList.valueOf(ink)
        contentDescription = description
        tooltipText = description
        background = touch()
        minimumWidth = dp(NuviaVisualTheme.TOUCH)
        minimumHeight = dp(NuviaVisualTheme.TOUCH)
        scaleType = android.widget.ImageView.ScaleType.CENTER_INSIDE
        setPadding(dp(12), dp(12), dp(12), dp(12))
        setOnClickListener { clicked() }
    }

    fun actionStrip(vararg children: View) = LinearLayout(context).apply {
        gravity = Gravity.CENTER_VERTICAL
        background = panel()
        for (child in children) addView(child, LinearLayout.LayoutParams(dp(48), dp(48)))
    }

    fun top(close: View, actions: View? = null) = FrameLayout(context).apply {
        background = null
        val row = LinearLayout(context).apply {
            gravity = Gravity.CENTER_VERTICAL
            addView(actionStrip(close), LinearLayout.LayoutParams(-2, -2))
            addView(View(context), LinearLayout.LayoutParams(0, 1, 1f))
            if (actions != null) addView(actions, LinearLayout.LayoutParams(-2, -2))
        }
        addView(row, FrameLayout.LayoutParams(-1, -2, Gravity.TOP))
    }

    fun caption() = label("", 13f, true).apply {
        background = panel(NuviaVisualTheme.CONTROL_RADIUS)
        setPadding(dp(12), dp(6), dp(12), dp(6))
        maxLines = 2
        ellipsize = TextUtils.TruncateAt.END
        visibility = View.GONE
    }
}

/** Immediately hides hit targets. A single interruptible reveal avoids stale animations. */
internal fun View.revealViewerChrome(show: Boolean, reducedMotion: Boolean) {
    if (show == (visibility == View.VISIBLE)) return
    animate().cancel()
    visibility = if (show) View.VISIBLE else View.GONE
    alpha = 1f
    if (show && !reducedMotion) {
        alpha = .45f
        animate().alpha(1f).setDuration(ViewerMotion.CONTROLS).start()
    }
}
