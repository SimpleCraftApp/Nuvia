package com.simplecraft.nuvia

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.accessibility.AccessibilityManager
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import kotlin.math.hypot
import kotlin.math.roundToInt

internal class VaultStyle(private val context: Context) {
    private val theme = NuviaVisualTheme(context)
    val factor = NuviaVisualTheme.interfaceScale(context)
    val dark get() = theme.dark
    val surface get() = theme.surface
    val ink get() = theme.ink
    val secondary get() = theme.muted
    val accent get() = theme.accent
    val raised get() = theme.raised
    val outline get() = theme.outlineVariant
    val controlOutline get() = theme.outline
    val selection get() = theme.selection
    val error get() = theme.error
    val recessed get() = theme.recessed
    val onAccent get() = theme.onAccent

    fun panel(fill: Int = raised, radius: Int = NuviaVisualTheme.PANEL_RADIUS) =
        GradientDrawable().apply {
            setColor(fill)
            cornerRadius = dp(radius).toFloat()
            setStroke(dp(1), outline)
        }

    fun flat(fill: Int, radius: Int) = GradientDrawable().apply {
        setColor(fill)
        cornerRadius = dp(radius).toFloat()
    }

    fun flatRipple(fill: Int, radius: Int) = RippleDrawable(
        ColorStateList.valueOf(if (dark) 0x33ffffff else 0x22000000),
        flat(fill, radius),
        flat(android.graphics.Color.WHITE, radius)
    )

    fun ripple(fill: Int = raised, radius: Int = NuviaVisualTheme.CONTROL_RADIUS) =
        RippleDrawable(ColorStateList.valueOf(if (dark) 0x33ffffff else 0x22000000), panel(fill, radius), null)

    fun groupHeading(title: String) = text(title, 13f, secondary, true).apply {
        isAccessibilityHeading = true
        setPadding(0, dp(18), 0, dp(8))
    }

    fun infoPanel(title: String, description: String) = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        background = panel()
        setPadding(dp(14), dp(12), dp(14), dp(12))
        addView(text(title, 15f, strong = true))
        addView(text(description, 13f, secondary).apply { setPadding(0, dp(4), 0, 0) })
    }

    fun setting(title: String, description: String?, icon: VaultGlyph, click: () -> Unit) =
        settingWithBadge(title, description, icon, null) { click() }

    fun settingWithBadge(title: String, description: String?, icon: VaultGlyph, badge: String?,
                         click: (android.view.View) -> Unit) = LinearLayout(context).apply {
        gravity = Gravity.CENTER_VERTICAL
        minimumHeight = maxOf(touch, uiDp(56))
        background = flatRipple(surface, 8)
        setPaddingRelative(0, dp(7), 0, dp(7))
        addView(icon.view(context, secondary, 19), LinearLayout.LayoutParams(dp(22), dp(34)))
        addView(LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPaddingRelative(dp(12), 0, dp(5), 0)
            addView(text(title, 15f, strong = true))
            if (description != null) addView(text(description, 12f, secondary))
            if (badge != null) addView(text(badge, 11f, secondary, strong = true).apply {
                setPadding(dp(6), dp(3), dp(6), dp(3))
                background = panel(recessed, 6)
            }, LinearLayout.LayoutParams(-2, -2).apply { topMargin = dp(4) })
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
        }, LinearLayout.LayoutParams(0, -2, 1f))
        addView(VaultGlyph.CHEVRON.view(context, secondary, 16), LinearLayout.LayoutParams(dp(20), dp(28)))
        layoutParams = LinearLayout.LayoutParams(-1, -2)
        contentDescription = listOfNotNull(title, description, badge).joinToString(". ")
        isFocusable = true
        setOnClickListener(click)
    }
    fun applySystemBars(window: android.view.Window) = theme.applySystemBars(window)
    private val medium = NuviaVisualTheme.typeface(context, 500)
    private val bold = NuviaVisualTheme.typeface(context, 700)

    fun dp(value: Int) = (value * context.resources.displayMetrics.density).roundToInt()
    fun uiDp(value: Int) = (dp(value) * factor).roundToInt()
    val touch get() = maxOf(dp(48), uiDp(48))

    fun text(value: String, size: Float = NuviaVisualTheme.BODY, color: Int = ink, strong: Boolean = false) =
        TextView(context).apply {
            text = value
            textSize = size * factor
            typeface = if (strong) bold else medium
            setTextColor(color)
        }

    fun button(title: String, emphasized: Boolean = false, click: () -> Unit) = Button(context).apply {
        text = title
        isAllCaps = false
        typeface = bold
        textSize = NuviaVisualTheme.BODY * factor
        setTextColor(if (emphasized) theme.onAccent else ink)
        minimumHeight = touch
        minHeight = touch
        minWidth = 0
        minimumWidth = 0
        background = RippleDrawable(ColorStateList.valueOf(if (dark) 0x33FFFFFF else 0x22000000),
            GradientDrawable().apply {
                setColor(if (emphasized) accent else theme.recessed)
                cornerRadius = dp(NuviaVisualTheme.CONTROL_RADIUS).toFloat()
            }, null)
        stateListAnimator = null
        setPadding(uiDp(12), uiDp(8), uiDp(12), uiDp(8))
        setOnClickListener { click() }
    }
}

internal interface VaultInput {
    fun clear()
}

internal class VaultPinPad(
    context: Context,
    private val style: VaultStyle,
    private val digits: Int,
    internal val orbit: Boolean = false,
    private val autoVerify: Boolean = orbit,
    private val onSubmit: (CharArray) -> Unit
) : LinearLayout(context), VaultInput {
    private val secret = CharArray(digits)
    private var size = 0
    private lateinit var submit: Button
    private var biometricKey: Button? = null

    fun bindBiometric(action: () -> Unit) {
        biometricKey?.apply { visibility = View.VISIBLE; setOnClickListener { action() } }
    }
    private val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val indicators = object : View(context) {
        override fun onDraw(canvas: Canvas) {
            val gap = style.uiDp(if (orbit) 22 else 19)
            val center = (width - (digits - 1) * gap) / 2f
            for (i in 0 until digits) {
                dotPaint.color = if (i < size) style.accent else style.controlOutline
                dotPaint.style = if (i < size) Paint.Style.FILL else Paint.Style.STROKE
                dotPaint.strokeWidth = style.dp(17) / 10f
                canvas.drawCircle(center + i * gap, height / 2f, style.uiDp(if (orbit) 11 else 13) / 2f, dotPaint)
            }
        }
    }.apply { importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_YES }

    init {
        orientation = VERTICAL
        layoutDirection = LAYOUT_DIRECTION_LTR
        addView(indicators, LayoutParams(-1, style.dp(34)))
        for (row in listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"),
            listOf(if (orbit) "" else context.getString(R.string.text_clear), "0", "⌫"))) {
            addView(LinearLayout(context).apply {
                gravity = Gravity.CENTER
                for (value in row) {
                    addView(style.button(value) {
                        when (value) {
                            context.getString(R.string.text_clear) -> clear()
                            "⌫" -> if (size > 0) {
                                secret[--size] = '\u0000'
                                update()
                            }
                            else -> if (value.isNotEmpty() && size < digits) {
                                secret[size++] = value[0]
                                update()
                                if (autoVerify && size == digits) dispatch()
                            }
                        }
                    }.apply {
                        background = style.flatRipple(if (value == context.getString(R.string.text_clear) || value == "⌫") style.surface else style.raised, 8)
                        textSize = (if (value == context.getString(R.string.text_clear)) 12f else 26f) * style.factor
                        typeface = NuviaVisualTheme.typeface(context, if (value == context.getString(R.string.text_clear)) 780 else 670)
                        if (orbit) {
                            val base = GradientDrawable().apply {
                                shape = GradientDrawable.OVAL
                                setColor(style.surface)
                                setStroke(style.dp(1), style.controlOutline)
                            }
                            background = RippleDrawable(ColorStateList.valueOf(style.selection), base, null)
                            setPadding(0, 0, 0, 0)
                            textSize = 24f * style.factor
                            typeface = NuviaVisualTheme.typeface(context, 400)
                            if (!NuviaVisualTheme.reducedMotion(context)) {
                                setOnTouchListener { target, event ->
                                    when (event.actionMasked) {
                                        MotionEvent.ACTION_DOWN -> target.animate().scaleX(.97f).scaleY(.97f).setDuration(100).start()
                                        MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> target.animate().scaleX(1f).scaleY(1f)
                                            .setInterpolator(android.view.animation.PathInterpolator(.23f, 1f, .32f, 1f)).setDuration(155).start()
                                    }
                                    false
                                }
                            }
                            if (value == "⌫") {
                                text = ""
                                setCompoundDrawablesWithIntrinsicBounds(null, VaultGlyph.BACKSPACE.drawable(style.dp(23)).apply {
                                    colorFilter = android.graphics.PorterDuffColorFilter(style.secondary, android.graphics.PorterDuff.Mode.SRC_IN)
                                }, null, null)
                                val inset = (maxOf(style.touch, style.uiDp(56)) - style.dp(23)) / 2
                                setPadding(0, inset, 0, inset)
                            }
                            if (value.isEmpty()) {
                                biometricKey = this
                                visibility = View.INVISIBLE
                                contentDescription = context.getString(R.string.use_fingerprint)
                                setCompoundDrawablesWithIntrinsicBounds(null, VaultGlyph.FINGERPRINT.drawable(style.dp(23)).apply {
                                    colorFilter = android.graphics.PorterDuffColorFilter(style.accent, android.graphics.PorterDuff.Mode.SRC_IN)
                                }, null, null)
                                val inset = (maxOf(style.touch, style.uiDp(56)) - style.dp(23)) / 2
                                setPadding(0, inset, 0, inset)
                            }
                        }
                        if (value == "⌫") contentDescription = context.getString(R.string.text_backspace)
                    }, (if (orbit) LayoutParams(maxOf(style.touch, style.uiDp(56)), maxOf(style.touch, style.uiDp(56)))
                        else LayoutParams(0, maxOf(style.touch, style.uiDp(49)), 1f)).apply {
                        setMargins(style.dp(3), style.dp(3), style.dp(3), style.dp(3))
                    })
                }
            }, LayoutParams(-1, -2))
        }
        submit = style.button(context.getString(R.string.text_continue), emphasized = true) {
            if (size == digits) {
                dispatch()
            }
        }
        if (!autoVerify) addView(submit, LayoutParams(-1, -2).apply { topMargin = style.dp(10) })
        update()
    }

    private fun dispatch() {
        NuviaHaptics.perform(this)
        onSubmit(secret.copyOf())
    }

    private fun update(animate: Boolean = size > 0) {
        indicators.contentDescription = context.getString(R.string.pin_digits_entered, size, digits)
        indicators.invalidate()
        val previous = submit.isEnabled
        submit.isEnabled = size == digits
        val opacity = if (submit.isEnabled) 1f else .58f
        submit.animate().cancel()
        if (animate && previous != submit.isEnabled && !NuviaVisualTheme.reducedMotion(context)) {
            submit.animate().alpha(opacity).setDuration(ViewerMotion.TOUCH).start()
        } else submit.alpha = opacity
    }

    override fun onDetachedFromWindow() {
        submit.animate().cancel()
        super.onDetachedFromWindow()
    }

    override fun clear() {
        secret.fill('\u0000')
        size = 0
        update()
    }
}

internal class VaultPatternPad(
    context: Context,
    private val style: VaultStyle,
    hideTrail: Boolean,
    private val orbit: Boolean = false,
    private val autoVerify: Boolean = orbit,
    private val onSubmit: (CharArray) -> Unit
) : LinearLayout(context), VaultInput {
    private val dots = PatternDots()
    private val submit: Button
    private val count = style.text(context.getString(R.string.pattern_choice_instructions), 13f, style.secondary).apply {
        gravity = Gravity.CENTER
        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
    }
    private val board = Board(context, hideTrail)
    private val actions = LinearLayout(context)
    private var stacked: Boolean? = null

    init {
        orientation = VERTICAL
        addView(board, LayoutParams(-1, -2).apply { gravity = Gravity.CENTER_HORIZONTAL })
        addView(count, LayoutParams(-1, -2).apply { bottomMargin = style.dp(12) })
        actions.addView(style.button(context.getString(R.string.text_clear_pattern), click = ::clear).apply {
            if (autoVerify) visibility = View.GONE
        })
        submit = style.button(context.getString(R.string.text_continue), emphasized = true) {
            if (dots.size >= 4) {
                NuviaHaptics.perform(this)
                onSubmit(dots.secret())
            }
        }
        actions.addView(submit)
        addView(actions, LayoutParams(-1, -2))
        update()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val needsStack = resources.configuration.fontScale > 1.3f ||
            MeasureSpec.getSize(widthMeasureSpec) < style.dp(290)
        if (stacked != needsStack) {
            stacked = needsStack
            actions.orientation = if (needsStack) VERTICAL else HORIZONTAL
            actions.getChildAt(0).layoutParams = if (needsStack) LayoutParams(-1, -2)
                else LayoutParams(0, -2, 1f).apply { marginEnd = style.dp(8) }
            submit.layoutParams = if (needsStack) LayoutParams(-1, -2).apply { topMargin = style.dp(8) }
                else LayoutParams(0, -2, 1f)
        }
        super.onMeasure(widthMeasureSpec, heightMeasureSpec)
    }

    override fun clear() {
        board.stop()
        dots.clear()
        update()
    }

    private fun update() {
        count.visibility = if (orbit && !board.discrete) View.GONE else View.VISIBLE
        count.text = if (dots.size == 0) context.getString(R.string.pattern_choice_instructions) else context.getString(R.string.pattern_dots_selected, dots.size)
        submit.visibility = if (!autoVerify || board.discrete) View.VISIBLE else View.GONE
        submit.isEnabled = dots.size >= 4
        submit.alpha = if (submit.isEnabled) 1f else .58f
        board.redraw()
    }

    private inner class Board(context: Context, private val hideTrail: Boolean) : FrameLayout(context) {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = this@VaultPatternPad.style.accent
            strokeWidth = this@VaultPatternPad.style.dp(if (orbit) 2 else 3).toFloat()
            strokeCap = Paint.Cap.ROUND
        }
        private val dotsPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val touchExploration = context.getSystemService(AccessibilityManager::class.java)
        private var pointer = -1
        var discrete = false
            private set
        private var x = 0f
        private var y = 0f

        init {
            // The geometry of an existing credential must survive a locale change.
            layoutDirection = LAYOUT_DIRECTION_LTR
            val rows = LinearLayout(context).apply { orientation = VERTICAL }
            repeat(3) { row ->
                val line = LinearLayout(context)
                repeat(3) { col ->
                    val dot = row * 3 + col
                    val label = style.text("", 24f, style.secondary).apply {
                        contentDescription = context.getString(R.string.pattern_dot, dot + 1)
                        gravity = Gravity.CENTER
                        isFocusable = true
                        setOnClickListener { discrete = true; append(dot); update() }
                    }
                    line.addView(label, LinearLayout.LayoutParams(0, -1, 1f))
                }
                rows.addView(line, LinearLayout.LayoutParams(-1, 0, 1f))
            }
            addView(rows, FrameLayout.LayoutParams(-1, -1))
        }

        override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
            val edge = minOf(MeasureSpec.getSize(widthMeasureSpec), style.uiDp(252))
            val square = MeasureSpec.makeMeasureSpec(edge, MeasureSpec.EXACTLY)
            super.onMeasure(square, square)
        }

        private fun append(dot: Int) {
            val old = dots.size
            dots.add(dot)
            if (dots.size != old) {
                update()
            }
        }

        fun stop() {
            pointer = -1
            x = 0f
            y = 0f
        }

        fun redraw() {
            invalidate()
        }

        override fun onInterceptTouchEvent(event: MotionEvent): Boolean = !touchExploration.isTouchExplorationEnabled

        override fun onTouchEvent(event: MotionEvent): Boolean {
            if (!isEnabled) return false
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    discrete = false
                    clear()
                    parent.requestDisallowInterceptTouchEvent(true)
                    pointer = event.getPointerId(0)
                    track(event.x, event.y)
                }
                MotionEvent.ACTION_MOVE -> if (pointer != -1) {
                    val index = event.findPointerIndex(pointer)
                    if (index >= 0) {
                        for (sample in 0 until event.historySize) {
                            track(event.getHistoricalX(index, sample), event.getHistoricalY(index, sample))
                        }
                        track(event.getX(index), event.getY(index))
                    }
                }
                MotionEvent.ACTION_UP -> if (pointer != -1) {
                    track(event.x, event.y)
                    stop()
                    invalidate()
                    if (autoVerify && dots.size >= 4) {
                        NuviaHaptics.perform(this@VaultPatternPad)
                        onSubmit(dots.secret())
                    } else if (autoVerify) clear()
                }
                MotionEvent.ACTION_POINTER_DOWN, MotionEvent.ACTION_CANCEL -> clear()
            }
            return true
        }

        private fun centerX(dot: Int) = width * (dot % 3 + .5f) / 3f
        private fun centerY(dot: Int) = height * (dot / 3 + .5f) / 3f

        private fun track(nextX: Float, nextY: Float) {
            x = nextX
            y = nextY
            val radius = minOf(width, height) * .105f
            val node = (0..8).firstOrNull { hypot(x - centerX(it), y - centerY(it)) <= radius }
            if (node != null) append(node)
            invalidate()
        }

        override fun dispatchDraw(canvas: Canvas) {
            if (!hideTrail && dots.size > 0) {
                for (index in 1 until dots.size) {
                    val a = dots[index - 1]
                    val b = dots[index]
                    canvas.drawLine(centerX(a), centerY(a), centerX(b), centerY(b), paint)
                }
                if (pointer != -1) {
                    val last = dots[dots.size - 1]
                    canvas.drawLine(centerX(last), centerY(last), x, y, paint)
                }
            }
            super.dispatchDraw(canvas)
            repeat(9) { index ->
                val selected = !hideTrail && dots.contains(index)
                dotsPaint.color = if (selected) style.accent else style.ink
                dotsPaint.style = Paint.Style.FILL
                if (selected) {
                    dotsPaint.alpha = 68
                    canvas.drawCircle(centerX(index), centerY(index), style.dp(14).toFloat(), dotsPaint)
                    dotsPaint.alpha = 255
                }
                canvas.drawCircle(centerX(index), centerY(index), style.dp(if (selected) 6 else 4).toFloat(), dotsPaint)
            }
        }
    }
}
