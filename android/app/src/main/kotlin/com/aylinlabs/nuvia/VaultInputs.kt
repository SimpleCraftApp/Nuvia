package com.aylinlabs.nuvia

import android.content.Context
import android.content.res.ColorStateList
import android.content.res.Configuration
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.view.Gravity
import android.view.HapticFeedbackConstants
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
    private val appearance = context.getSharedPreferences("nuvia_preferences", Context.MODE_PRIVATE)
        .getString("appearance", "system")
    val dark = when (appearance) {
        "light" -> false
        "dark", "amoled" -> true
        else -> context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES
    }
    val surface = if (appearance == "amoled") Color.BLACK else if (dark) 0xFF131716.toInt() else 0xFFFAF9F6.toInt()
    private val raised = if (dark) 0xFF242A28.toInt() else 0xFFECEFEB.toInt()
    val ink = if (dark) 0xFFF1F4EF.toInt() else 0xFF202622.toInt()
    val secondary = if (dark) 0xFFB4C1B9.toInt() else 0xFF4B5A53.toInt()
    val accent = if (dark) 0xFFA7DCC1.toInt() else 0xFF245744.toInt()
    private val font = ViewerWindow.typeface(context)
    private val bold = Typeface.create(font, 700, false)

    fun dp(value: Int) = (value * context.resources.displayMetrics.density).roundToInt()

    fun text(value: String, size: Float = 15f, color: Int = ink, strong: Boolean = false) =
        TextView(context).apply {
            text = value
            textSize = size
            typeface = if (strong) bold else font
            setTextColor(color)
        }

    fun button(title: String, emphasized: Boolean = false, click: () -> Unit) = Button(context).apply {
        text = title
        isAllCaps = false
        typeface = bold
        textSize = 15f
        setTextColor(if (emphasized) surface else ink)
        minimumHeight = dp(50)
        minHeight = dp(50)
        minWidth = 0
        minimumWidth = 0
        background = RippleDrawable(ColorStateList.valueOf(if (dark) 0x33FFFFFF else 0x22000000),
            GradientDrawable().apply {
                setColor(if (emphasized) accent else raised)
                cornerRadius = dp(12).toFloat()
            }, null)
        setPadding(dp(10), dp(8), dp(10), dp(8))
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
    private val onSubmit: (CharArray) -> Unit
) : LinearLayout(context), VaultInput {
    private val secret = CharArray(digits)
    private var size = 0
    private lateinit var submit: Button
    private val indicators = style.text("", 24f, style.accent, true).apply {
        gravity = Gravity.CENTER
        accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
    }

    init {
        orientation = VERTICAL
        addView(indicators, LayoutParams(-1, style.dp(52)))
        for (row in listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"),
            listOf("Clear", "0", "⌫"))) {
            addView(LinearLayout(context).apply {
                for (value in row) {
                    addView(style.button(value) {
                        when (value) {
                            "Clear" -> clear()
                            "⌫" -> if (size > 0) {
                                secret[--size] = '\u0000'
                                update()
                            }
                            else -> if (size < digits) {
                                secret[size++] = value[0]
                                update()
                            }
                        }
                    }.apply {
                        if (value == "⌫") contentDescription = "Backspace"
                    }, LayoutParams(0, style.dp(52), 1f).apply {
                        setMargins(style.dp(3), style.dp(3), style.dp(3), style.dp(3))
                    })
                }
            }, LayoutParams(-1, -2))
        }
        submit = style.button("Continue", emphasized = true) {
            if (size == digits) onSubmit(secret.copyOf())
        }
        addView(submit, LayoutParams(-1, -2).apply { topMargin = style.dp(10) })
        update()
    }

    private fun update() {
        indicators.text = (0 until digits).joinToString("  ") { if (it < size) "●" else "○" }
        indicators.contentDescription = "$size of $digits digits entered"
        submit.isEnabled = size == digits
        submit.alpha = if (submit.isEnabled) 1f else .58f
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
    private val onSubmit: (CharArray) -> Unit
) : LinearLayout(context), VaultInput {
    private val dots = PatternDots()
    private val submit: Button
    private val count = style.text("Connect at least four dots", 13f, style.secondary).apply {
        gravity = Gravity.CENTER
        accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
    }
    private val board = Board(context, hideTrail)

    init {
        orientation = VERTICAL
        addView(board, LayoutParams(-1, style.dp(234)).apply { gravity = Gravity.CENTER_HORIZONTAL })
        addView(count, LayoutParams(-1, -2).apply { bottomMargin = style.dp(12) })
        val actions = LinearLayout(context)
        actions.addView(style.button("Clear pattern", click = ::clear), LayoutParams(0, -2, 1f).apply {
            marginEnd = style.dp(8)
        })
        submit = style.button("Continue", emphasized = true) { if (dots.size >= 4) onSubmit(dots.secret()) }
        actions.addView(submit, LayoutParams(0, -2, 1f))
        addView(actions, LayoutParams(-1, -2))
        update()
    }

    override fun clear() {
        board.stop()
        dots.clear()
        update()
    }

    private fun update() {
        count.text = if (dots.size == 0) "Connect at least four dots" else "${dots.size} dots selected"
        submit.isEnabled = dots.size >= 4
        submit.alpha = if (submit.isEnabled) 1f else .58f
        board.redraw()
    }

    private inner class Board(context: Context, private val hideTrail: Boolean) : FrameLayout(context) {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = this@VaultPatternPad.style.accent
            strokeWidth = this@VaultPatternPad.style.dp(3).toFloat()
            strokeCap = Paint.Cap.ROUND
        }
        private val touchExploration = context.getSystemService(AccessibilityManager::class.java)
        private var pointer = -1
        private var x = 0f
        private var y = 0f
        private val labels = ArrayList<TextView>(9)

        init {
            val rows = LinearLayout(context).apply { orientation = VERTICAL }
            repeat(3) { row ->
                val line = LinearLayout(context)
                repeat(3) { col ->
                    val dot = row * 3 + col
                    val label = style.text("●", 24f, style.secondary).apply {
                        contentDescription = "Dot ${dot + 1}"
                        gravity = Gravity.CENTER
                        isFocusable = true
                        setOnClickListener { append(dot) }
                    }
                    labels += label
                    line.addView(label, LinearLayout.LayoutParams(0, -1, 1f))
                }
                rows.addView(line, LinearLayout.LayoutParams(-1, 0, 1f))
            }
            addView(rows, FrameLayout.LayoutParams(-1, -1))
        }

        private fun append(dot: Int) {
            val old = dots.size
            dots.add(dot)
            if (dots.size != old) {
                performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                update()
            }
        }

        fun stop() {
            pointer = -1
            x = 0f
            y = 0f
        }

        fun redraw() {
            labels.forEachIndexed { index, label ->
                val selected = dots.contains(index)
                label.isSelected = selected
                label.setTextColor(if (!hideTrail && selected) style.accent else style.secondary)
            }
            invalidate()
        }

        override fun onInterceptTouchEvent(event: MotionEvent): Boolean = !touchExploration.isTouchExplorationEnabled

        override fun onTouchEvent(event: MotionEvent): Boolean {
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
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
        }
    }
}
