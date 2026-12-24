package com.simplecraft.nuvia

import android.app.Activity
import android.os.Handler
import android.os.SystemClock
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

/** Full-height secure UI supplied by each credential owner. The surface only renders state. */
internal class CredentialSurface(
    activity: Activity,
    private val style: VaultStyle,
    domain: SecurityDomain,
    title: String,
    instructions: String? = null,
    onBack: () -> Unit = activity::finish,
    compact: Boolean = false,
    private val orbit: Boolean = false
) : ReadableScrollView(activity, style.dp(520)) {
    val actions = LinearLayout(activity).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER_HORIZONTAL
    }
    private val feedback = style.text("", 13f, style.secondary, strong = true).apply {
        gravity = Gravity.CENTER
        minimumHeight = style.dp(28)
        visibility = if (orbit) View.INVISIBLE else View.GONE
        accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
    }
    private var orbitPad: VaultPinPad? = null
    private var disabled: Map<View, Boolean> = emptyMap()

    init {
        excludeFromContentCapture()
        importantForAutofill = View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS
        isFillViewport = true
        clipToPadding = false
        setBackgroundColor(style.surface)
        applySecurityInsets()
        val isVault = domain == SecurityDomain.PRIVATE_VAULT
        val column = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            val gutter = style.dp(NuviaVisualTheme.GUTTER)
            setPadding(gutter, style.dp(4), gutter, style.dp(12))
            addView(LinearLayout(activity).apply {
                gravity = Gravity.CENTER_VERTICAL
                addView(style.backButton(activity, onBack).apply {
                    if (orbit) background = style.flatRipple(style.surface, 24)
                })
                addView(View(activity), LinearLayout.LayoutParams(0, 1, 1f))
                if (!orbit) addView(style.text(if (isVault) context.getString(R.string.copy_private_vault) else context.getString(R.string.text_app_lock), 12f, style.secondary, true))
            }, LinearLayout.LayoutParams(-1, -2))
            if (orbit) addView(View(activity), LinearLayout.LayoutParams(1, style.dp(12), 2f))
            if (!orbit || isVault) addView((if (isVault) VaultGlyph.LOCK else VaultGlyph.SHIELD).view(activity, style.accent, 27).apply {
                background = style.panel(if (isVault) style.selection else style.surface, 8)
            }, LinearLayout.LayoutParams(style.dp(if (orbit) 42 else 51), style.dp(if (orbit) 42 else 51)).apply {
                if (orbit) gravity = Gravity.CENTER_HORIZONTAL
                topMargin = style.dp(if (orbit) 0 else 25)
                bottomMargin = style.dp(if (orbit) 10 else 16)
            })
            addView(style.text(title, NuviaVisualTheme.TITLE, strong = true).apply {
                if (orbit) gravity = Gravity.CENTER
                typeface = NuviaVisualTheme.typeface(activity, if (orbit) 720 else 790)
                isAccessibilityHeading = true
                letterSpacing = -.035f
            })
            if (instructions != null) addView(style.text(instructions, 14f, style.secondary).apply {
                if (orbit) gravity = Gravity.CENTER
                setPadding(0, style.dp(6), 0, 0)
            })
            addView(View(activity), LinearLayout.LayoutParams(1, style.dp(if (compact) 18 else 16),
                if (compact || orbit) 0f else 1f))
            addView(feedback, LinearLayout.LayoutParams(-1, -2))
            addView(actions, LinearLayout.LayoutParams(-1, -2))
            if (orbit) addView(View(activity), LinearLayout.LayoutParams(1, style.dp(8), 1f))
        }
        addView(column, FrameLayout.LayoutParams(-1, -2, Gravity.TOP or Gravity.CENTER_HORIZONTAL))
    }

    fun message(text: String?, error: Boolean = false) {
        feedback.text = text.orEmpty()
        feedback.visibility = if (!text.isNullOrEmpty()) View.VISIBLE else if (orbit) View.INVISIBLE else View.GONE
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
            message(context.getString(R.string.checking_credential))
        } else {
            for ((view, enabled) in disabled) view.isEnabled = enabled
            disabled = emptyMap()
            message(null)
        }
    }

    fun retryTimer(wait: Long, handler: Handler, ready: () -> Unit): Runnable {
        val label = style.text("", 39f, style.accent, true)
        actions.addView(label)
        actions.addView(style.button(context.getString(R.string.try_again), emphasized = true) {}.apply {
            isEnabled = false
            alpha = .58f
        }, LinearLayout.LayoutParams(-1, -2))
        val until = SystemClock.elapsedRealtime() + wait
        return object : Runnable {
            override fun run() {
                val remaining = until - SystemClock.elapsedRealtime()
                if (remaining <= 0) ready()
                else {
                    label.text = credentialWaitLabel(remaining, resources.configuration.locales[0])
                    handler.postDelayed(this, minOf(1000L, remaining))
                }
            }
        }
    }

    fun addCredential(view: View) {
        orbitPad = (view as? VaultPinPad)?.takeIf { it.orbit }
        val slot = object : FrameLayout(context) {
            override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
                val width = minOf(MeasureSpec.getSize(widthMeasureSpec), style.uiDp(328))
                super.onMeasure(MeasureSpec.makeMeasureSpec(width, MeasureSpec.EXACTLY), heightMeasureSpec)
            }
        }
        slot.addView(view, FrameLayout.LayoutParams(-1, -2))
        actions.addView(slot, LinearLayout.LayoutParams(-1, -2))
    }

    fun addFooter(fingerprint: (() -> Unit)?, recovery: (() -> Unit)?, pattern: Boolean) {
        val pin = orbitPad
        if (fingerprint != null && pin != null) pin.bindBiometric(fingerprint)
        if ((fingerprint == null || pin != null) && recovery == null) return
        actions.addView(LinearLayout(context).apply {
            gravity = Gravity.CENTER
            if (orbit || recovery != null || resources.configuration.fontScale > 1.3f) orientation = LinearLayout.VERTICAL
            fun add(title: String, action: () -> Unit) {
                addView(style.button(title, click = action).apply {
                    minimumHeight = maxOf(style.touch, style.dp(48))
                    isSingleLine = false
                    textSize = 12f
                    setTextColor(style.accent)
                    background = if (orbit) style.flatRipple(style.surface, 24) else style.ripple(style.surface)
                }, LinearLayout.LayoutParams(-2, -2))
            }
            if (fingerprint != null && pin == null) {
                if (orbit) {
                    addView(VaultGlyph.FINGERPRINT.view(context, style.accent, 23).apply {
                        background = style.ripple(style.surface, 40)
                        contentDescription = context.getString(R.string.use_fingerprint)
                        isFocusable = true
                        setOnClickListener { fingerprint() }
                    }, LinearLayout.LayoutParams(style.touch, style.touch).apply { gravity = Gravity.CENTER_HORIZONTAL })
                } else add(context.getString(R.string.use_fingerprint), fingerprint)
            }
            if (recovery != null && fingerprint != null && pin == null) {
                addView(android.widget.Space(context), LinearLayout.LayoutParams(1, style.dp(14)))
            }
            if (recovery != null) add(if (pattern) context.getString(R.string.forgot_pattern) else context.getString(R.string.forgot_pin), recovery)
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = style.dp(if (pin != null && fingerprint != null) 20 else 6) })
    }
}

internal fun View.applySecurityInsets() {
    ViewCompat.setOnApplyWindowInsetsListener(this) { view, insets ->
        val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
        val ime = insets.getInsets(WindowInsetsCompat.Type.ime())
        view.setPadding(bars.left, bars.top, bars.right, maxOf(bars.bottom, ime.bottom))
        insets
    }
}

internal fun VaultStyle.backButton(activity: Activity, onBack: () -> Unit) =
    FrameLayout(activity).apply {
        contentDescription = context.getString(R.string.action_back)
        tooltipText = context.getString(R.string.action_back)
        isFocusable = true
        background = ripple(surface)
        addView(VaultGlyph.BACK.view(activity, ink).apply {
            if (activity.resources.configuration.layoutDirection == View.LAYOUT_DIRECTION_RTL) scaleX = -1f
        }, FrameLayout.LayoutParams(-1, -1))
        layoutParams = LinearLayout.LayoutParams(touch, touch)
        setOnClickListener { onBack() }
    }

internal fun CredentialSurface.addCredentialChoices(style: VaultStyle, choose: (VaultMethod) -> Unit) {
    for ((index, method) in VaultMethod.enrollmentMethods.withIndex()) {
        val pin = method == VaultMethod.PIN4
        actions.addView(style.setting(context.getString(method.label), if (pin) context.getString(R.string.pin_choice_instructions) else context.getString(R.string.pattern_choice_instructions),
            if (pin) VaultGlyph.PIN else VaultGlyph.PATTERN) { choose(method) }.apply {
            minimumHeight = maxOf(style.touch, style.uiDp(60))
            setPaddingRelative(style.dp(12), style.dp(9), style.dp(10), style.dp(9))
            background = style.ripple(style.raised, 10)
        }, LinearLayout.LayoutParams(-1, -2).apply { if (index > 0) topMargin = style.dp(10) })
    }
}

private fun credentialWaitLabel(remaining: Long, locale: java.util.Locale): String {
    val seconds = ((remaining + 999) / 1000).coerceAtLeast(0)
    return String.format(locale, "%d:%02d", seconds / 60, seconds % 60)
}
