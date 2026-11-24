package com.aylinlabs.nuvia

import android.app.Activity
import android.app.Dialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.res.ColorStateList
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.os.Build
import android.os.PersistableBundle
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.view.Window
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import kotlin.math.roundToInt

internal class MediaDetailsSheet(
    private val activity: Activity,
    reduceMotion: Boolean,
    private val onLocationRequest: () -> Unit,
    private val canCopy: (Boolean) -> Boolean,
    onDismiss: () -> Unit
) {
    private val appearance = activity.getSharedPreferences("nuvia_preferences", Activity.MODE_PRIVATE).getString("appearance", "system")
    private val dark = when (appearance) {
        "light" -> false
        "dark", "amoled" -> true
        else -> activity.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES
    }
    private val surface = if (appearance == "amoled") Color.BLACK else if (dark) 0xFF161819.toInt() else 0xFFFAF9F7.toInt()
    private val ink = if (dark) 0xFFF3F3F2.toInt() else 0xFF232626.toInt()
    private val secondary = if (dark) 0xFFB2B6B7.toInt() else 0xFF555C5B.toInt()
    private val divider = if (dark) 0xFF303435.toInt() else 0xFFE4E6E3.toInt()
    private val font = runCatching {
        Typeface.createFromAsset(activity.assets, "flutter_assets/assets/fonts/Manrope.ttf")
    }.getOrDefault(Typeface.DEFAULT)
    private val bold = Typeface.create(font, 700, false)
    private val content = LinearLayout(activity).apply { orientation = LinearLayout.VERTICAL }
    private val expanded = mutableSetOf<String>()
    private val scroll = object : ScrollView(activity) {
        override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
            val limit = (activity.resources.displayMetrics.heightPixels * .66f).roundToInt()
            val available = if (MeasureSpec.getMode(heightMeasureSpec) == MeasureSpec.UNSPECIFIED) limit
                else minOf(limit, MeasureSpec.getSize(heightMeasureSpec))
            super.onMeasure(widthMeasureSpec, MeasureSpec.makeMeasureSpec(available, MeasureSpec.AT_MOST))
        }
    }.apply { addView(content, FrameLayout.LayoutParams(-1, -2)) }
    private val dialog: Dialog = Dialog(activity, if (dark) android.R.style.Theme_Material_Dialog_NoActionBar
        else android.R.style.Theme_Material_Light_Dialog_NoActionBar).apply {
        requestWindowFeature(Window.FEATURE_NO_TITLE)
        setCancelable(true)
        setCanceledOnTouchOutside(true)
        setOnDismissListener { onDismiss() }
        setContentView(LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            background = GradientDrawable().apply {
                setColor(surface)
                val radius = dp(22).toFloat()
                cornerRadii = floatArrayOf(radius, radius, radius, radius, 0f, 0f, 0f, 0f)
            }
            setPadding(dp(20), dp(8), dp(20), dp(12))
            addView(header(), LinearLayout.LayoutParams(-1, dp(54)))
            addView(scroll, LinearLayout.LayoutParams(-1, -2))
        })
        window?.apply {
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
            setDimAmount(.32f)
            setGravity(Gravity.BOTTOM)
            setWindowAnimations(if (reduceMotion) 0 else R.style.MediaDetailsMotion)
        }
    }

    fun show() {
        dialog.show()
        dialog.window?.setLayout(minOf(activity.resources.displayMetrics.widthPixels, dp(600)), -2)
    }

    fun dismiss() {
        dialog.dismiss()
    }

    fun loading() {
        content.removeAllViews()
        content.addView(LinearLayout(activity).apply {
            gravity = Gravity.CENTER_VERTICAL
            minimumHeight = dp(76)
            addView(ProgressBar(activity).apply { indeterminateTintList = ColorStateList.valueOf(secondary) },
                LinearLayout.LayoutParams(dp(22), dp(22)))
            addView(label("Reading media details…", 14f, secondary).apply { setPadding(dp(12), 0, 0, 0) })
        }, LinearLayout.LayoutParams(-1, -2))
    }

    fun unavailable() {
        content.removeAllViews()
        content.addView(label("Media details are unavailable.", 14f, secondary).apply {
            accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
            setPadding(0, dp(12), 0, dp(20))
        })
    }

    fun render(details: MediaDetails) {
        val offset = scroll.scrollY
        content.removeAllViews()
        details.sections.forEach(::addSection)
        when (details.location) {
            PhotoLocation.LOCKED -> addLocation("Android keeps original photo coordinates private.", request = true)
            PhotoLocation.ABSENT -> addLocation("No coordinates are available for this photo.")
            PhotoLocation.UNAVAILABLE -> addLocation("Android did not provide the original location metadata.")
            PhotoLocation.AVAILABLE, null -> Unit
        }
        scroll.post { scroll.scrollTo(0, offset) }
    }

    private fun header() = LinearLayout(activity).apply {
        gravity = Gravity.CENTER_VERTICAL
        addView(label("Media details", 20f, ink, true).apply { isAccessibilityHeading = true },
            LinearLayout.LayoutParams(0, -2, 1f))
        addView(label("Close", 14f, ink, true).apply {
            gravity = Gravity.CENTER
            contentDescription = "Close media details"
            background = feedback()
            setPadding(dp(8), 0, dp(8), 0)
            setOnClickListener { dismiss() }
        }, LinearLayout.LayoutParams(-2, dp(48)))
    }

    private fun addSection(section: DetailSection) {
        addDivider()
        val body = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            visibility = if (!section.advanced || section.label in expanded) View.VISIBLE else View.GONE
            for (entry in section.rows) addView(copyRow(entry), LinearLayout.LayoutParams(-1, -2))
        }
        val title = LinearLayout(activity).apply {
            gravity = Gravity.CENTER_VERTICAL
            minimumHeight = dp(44)
            addView(label(section.label, 14f, ink, true).apply { isAccessibilityHeading = true },
                LinearLayout.LayoutParams(0, -2, 1f))
            if (section.advanced) {
                val sign = label(if (body.visibility == View.VISIBLE) "−" else "+", 18f, secondary)
                sign.importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
                addView(sign)
                background = feedback()
                contentDescription = if (body.visibility == View.VISIBLE) "Collapse ${section.label}" else "Expand ${section.label}"
                setOnClickListener {
                    val open = body.visibility != View.VISIBLE
                    body.visibility = if (open) View.VISIBLE else View.GONE
                    if (open) expanded.add(section.label) else expanded.remove(section.label)
                    sign.text = if (open) "−" else "+"
                    contentDescription = if (open) "Collapse ${section.label}" else "Expand ${section.label}"
                }
            }
        }
        content.addView(title, LinearLayout.LayoutParams(-1, -2))
        content.addView(body, LinearLayout.LayoutParams(-1, -2))
    }

    private fun copyRow(value: DetailValue) = LinearLayout(activity).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(0, dp(4), 0, dp(6))
        minimumHeight = dp(46)
        background = feedback()
        addView(label(value.label, 11f, secondary))
        addView(label(value.value, 14f, ink).apply {
            maxLines = 4
            ellipsize = TextUtils.TruncateAt.END
        })
        contentDescription = "${value.label}, ${value.value}. Tap to copy."
        setOnClickListener {
            if (!canCopy(value.sensitive)) return@setOnClickListener
            val clip = ClipData.newPlainText(value.label, value.value)
            if (value.sensitive) clip.description.extras = PersistableBundle().apply {
                putBoolean("android.content.extra.IS_SENSITIVE", true)
            }
            activity.getSystemService(ClipboardManager::class.java).setPrimaryClip(clip)
            if (Build.VERSION.SDK_INT < 33) Toast.makeText(activity, "Copied", Toast.LENGTH_SHORT).show()
        }
    }

    private fun addLocation(message: String, request: Boolean = false) {
        addDivider()
        content.addView(label("Location", 14f, ink, true).apply {
            setPadding(0, dp(10), 0, dp(4))
            isAccessibilityHeading = true
        })
        content.addView(label(message, 13f, secondary).apply { setPadding(0, 0, 0, dp(8)) })
        if (request) content.addView(label("Allow photo location access", 14f, ink, true).apply {
            minimumHeight = dp(48)
            gravity = Gravity.CENTER_VERTICAL
            background = feedback()
            setOnClickListener { onLocationRequest() }
        }, LinearLayout.LayoutParams(-1, -2))
    }

    private fun addDivider() {
        content.addView(View(activity).apply { setBackgroundColor(divider) }, LinearLayout.LayoutParams(-1, dp(1)))
    }

    private fun label(value: String, size: Float, color: Int, emphasized: Boolean = false) = TextView(activity).apply {
        text = value
        textSize = size
        setTextColor(color)
        typeface = if (emphasized) bold else font
    }

    private fun feedback() = RippleDrawable(ColorStateList.valueOf(if (dark) 0x28FFFFFF else 0x16000000),
        null, ColorDrawable(Color.WHITE))
    private fun dp(value: Int) = (activity.resources.displayMetrics.density * value).roundToInt()
}
