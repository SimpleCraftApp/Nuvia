package com.aylinlabs.nuvia

import android.app.Activity
import android.os.Build
import android.os.Handler
import android.os.SystemClock
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowInsets
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView

/** Full-height secure UI supplied by each credential owner. The surface only renders state. */
internal class CredentialSurface(
    activity: Activity,
    private val style: VaultStyle,
    domain: SecurityDomain,
    title: String,
    instructions: String? = null,
    onBack: () -> Unit = activity::finish
) : ScrollView(activity) {
    val actions = LinearLayout(activity).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER_HORIZONTAL
    }
    private val feedback = style.text("", 13f, style.secondary, strong = true).apply {
        gravity = Gravity.CENTER
        minimumHeight = style.dp(28)
        accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
    }
    private var disabled: Map<View, Boolean> = emptyMap()

    init {
        importantForContentCapture = View.IMPORTANT_FOR_CONTENT_CAPTURE_NO_EXCLUDE_DESCENDANTS
        importantForAutofill = View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS
        isFillViewport = true
        clipToPadding = false
        setBackgroundColor(style.surface)
        setOnApplyWindowInsetsListener { view, insets ->
            if (Build.VERSION.SDK_INT >= 30) {
                val bars = insets.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())
                view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            }
            insets
        }
        val isVault = domain == SecurityDomain.PRIVATE_VAULT
        val column = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            val gutter = style.dp(NuviaVisualTheme.GUTTER)
            setPadding(gutter, style.dp(4), gutter, style.dp(12))
            addView(LinearLayout(activity).apply {
                gravity = Gravity.CENTER_VERTICAL
                addView(FrameLayout(activity).apply {
                    contentDescription = "Back"
                    isFocusable = true
                    background = style.ripple(style.surface)
                    addView(VaultGlyph.BACK.view(activity, style.ink), FrameLayout.LayoutParams(-1, -1))
                    setOnClickListener { onBack() }
                }, LinearLayout.LayoutParams(style.dp(48), style.dp(48)))
                addView(View(activity), LinearLayout.LayoutParams(0, 1, 1f))
                addView(style.text(if (isVault) "Private Vault" else "App Lock", 12f, style.secondary, true))
            }, LinearLayout.LayoutParams(-1, -2))
            addView((if (isVault) VaultGlyph.LOCK else VaultGlyph.SHIELD).view(activity, style.accent, 27).apply {
                background = style.panel(if (isVault) style.selection else style.surface, 8)
            }, LinearLayout.LayoutParams(style.dp(51), style.dp(51)).apply {
                topMargin = style.dp(25)
                bottomMargin = style.dp(16)
            })
            addView(style.text(title, NuviaVisualTheme.TITLE, strong = true).apply {
                typeface = NuviaVisualTheme.typeface(activity, 790)
                isAccessibilityHeading = true
                letterSpacing = -.035f
            })
            if (instructions != null) addView(style.text(instructions, 14f, style.secondary).apply {
                setPadding(0, style.dp(6), 0, 0)
            })
            addView(View(activity), LinearLayout.LayoutParams(1, style.dp(16), 1f))
            addView(feedback, LinearLayout.LayoutParams(-1, -2))
            addView(actions, LinearLayout.LayoutParams(-1, -2))
        }
        addView(column, FrameLayout.LayoutParams(-1, -2))
    }

    fun message(text: String?, error: Boolean = false) {
        feedback.text = text.orEmpty()
        feedback.setTextColor(if (error) style.error else style.secondary)
    }

    fun checking(checking: Boolean) {
        if (checking) {
            if (disabled.isNotEmpty()) return
            disabled = buildMap {
                fun visit(view: View) {
                    if (view is ViewGroup) for (index in 0 until view.childCount) visit(view.getChildAt(index))
                    put(view, view.isEnabled)
                    view.isEnabled = false
                }
                visit(actions)
            }
            message("Checking credential…")
        } else {
            for ((view, enabled) in disabled) view.isEnabled = enabled
            disabled = emptyMap()
            message(null)
        }
    }

    fun retryTimer(wait: Long, handler: Handler, ready: () -> Unit): Runnable {
        val label = style.text("", 39f, style.accent, true)
        actions.addView(label)
        actions.addView(style.button("Try again", emphasized = true) {}.apply {
            isEnabled = false
            alpha = .58f
        }, LinearLayout.LayoutParams(-1, -2))
        val until = SystemClock.elapsedRealtime() + wait
        return object : Runnable {
            override fun run() {
                val remaining = until - SystemClock.elapsedRealtime()
                if (remaining <= 0) ready()
                else {
                    label.text = credentialWaitLabel(remaining)
                    handler.postDelayed(this, minOf(1000L, remaining))
                }
            }
        }
    }

    fun addCredential(view: View) {
        val width = minOf(style.dp(328), (resources.displayMetrics.widthPixels -
            style.dp(2 * NuviaVisualTheme.GUTTER)).coerceAtLeast(1))
        actions.addView(view, LinearLayout.LayoutParams(width, -2))
    }

    fun addFooter(fingerprint: (() -> Unit)?, recovery: (() -> Unit)?, pattern: Boolean) {
        if (fingerprint == null && recovery == null) return
        actions.addView(LinearLayout(context).apply {
            gravity = Gravity.CENTER
            if (resources.configuration.fontScale > 1.3f) orientation = LinearLayout.VERTICAL
            fun add(title: String, action: () -> Unit) {
                addView(style.button(title, click = action).apply {
                    textSize = 12f
                    setTextColor(style.accent)
                    background = style.ripple(style.surface)
                }, LinearLayout.LayoutParams(-2, -2))
            }
            if (fingerprint != null) add("Use fingerprint", fingerprint)
            if (recovery != null) add(if (pattern) "Forgot pattern?" else "Forgot PIN?", recovery)
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = style.dp(6) })
    }
}

private fun credentialWaitLabel(remaining: Long): String {
    val seconds = ((remaining + 999) / 1000).coerceAtLeast(0)
    return "${seconds / 60}:${(seconds % 60).toString().padStart(2, '0')}"
}
