package com.aylinlabs.nuvia

import android.app.Activity
import android.app.Dialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.res.ColorStateList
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
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import kotlin.math.roundToInt

internal class MediaDetailsSheet(
    private val activity: Activity,
    private val reduceMotion: Boolean,
    private val onLocationRequest: () -> Unit,
    private val canCopy: (Boolean) -> Boolean,
    onDismiss: () -> Unit,
    private val allowCopy: Boolean = true,
    secure: Boolean = false,
    private val anchor: View? = null,
    private val filename: String? = null,
    private val preview: android.graphics.Bitmap? = null
) {
    private val theme = NuviaVisualTheme(activity)
    private val dark = theme.dark
    private val surface = theme.raised
    private val ink = theme.ink
    private val secondary = theme.muted
    private val divider = theme.outlineVariant
    private val font = NuviaVisualTheme.typeface(activity, 500)
    private val bold = NuviaVisualTheme.typeface(activity, 700)
    private val content = LinearLayout(activity).apply { orientation = LinearLayout.VERTICAL }
    private val expanded = mutableSetOf<String>()
    private val chrome = ViewerChrome(activity)
    private val badges = LinearLayout(activity).apply { orientation = LinearLayout.HORIZONTAL }
    private val scroll = object : ScrollView(activity) {
        override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
            val limit = (activity.resources.displayMetrics.heightPixels * .66f).roundToInt()
            val available = if (MeasureSpec.getMode(heightMeasureSpec) == MeasureSpec.UNSPECIFIED) limit
                else minOf(limit, MeasureSpec.getSize(heightMeasureSpec))
            super.onMeasure(widthMeasureSpec, MeasureSpec.makeMeasureSpec(available, MeasureSpec.AT_MOST))
        }
    }.apply {
        addView(LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            if (filename != null || preview != null) addView(fileHeader())
            addView(content)
        }, FrameLayout.LayoutParams(-1, -2))
    }
    private lateinit var motionFrame: FluidDialogFrame
    private val dialog: Dialog = Dialog(activity, if (dark) android.R.style.Theme_Material_Dialog_NoActionBar
        else android.R.style.Theme_Material_Light_Dialog_NoActionBar).apply {
        requestWindowFeature(Window.FEATURE_NO_TITLE)
        setCancelable(true)
        setCanceledOnTouchOutside(true)
        setOnDismissListener { onDismiss() }
        val body = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            background = GradientDrawable().apply {
                setColor(surface)
                val radius = dp(NuviaVisualTheme.PANEL_RADIUS).toFloat()
                cornerRadius = radius
            }
            setPadding(dp(NuviaVisualTheme.GUTTER), dp(8), dp(NuviaVisualTheme.GUTTER), dp(12))
            addView(header(), LinearLayout.LayoutParams(-1, -2))
            addView(scroll, LinearLayout.LayoutParams(-1, -2))
        }
        motionFrame = FluidDialogFrame(activity, body)
        setContentView(motionFrame)
        window?.apply {
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
            if (secure) {
                addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                decorView.importantForAutofill = View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS
                decorView.importantForContentCapture = View.IMPORTANT_FOR_CONTENT_CAPTURE_NO_EXCLUDE_DESCENDANTS
            }
            setDimAmount(.32f)
            setGravity(Gravity.CENTER)
            setWindowAnimations(0)
        }
    }

    fun show() {
        dialog.show()
        dialog.window?.setLayout(minOf(activity.resources.displayMetrics.widthPixels - dp(32), dp(520)), -2)
        motionFrame.revealFrom(anchor, reduceMotion)
        dialog.setOnKeyListener { _, key, event ->
            if (key == android.view.KeyEvent.KEYCODE_BACK && event.action == android.view.KeyEvent.ACTION_UP) {
                motionFrame.close { dialog.dismiss() }
                true
            } else false
        }
    }

    fun dismiss() {
        dialog.dismiss()
    }

    private fun fileHeader() = LinearLayout(activity).apply {
        orientation = LinearLayout.VERTICAL
        addView(LinearLayout(activity).apply {
            gravity = Gravity.CENTER_VERTICAL
            if (preview != null) addView(ImageView(activity).apply {
                scaleType = ImageView.ScaleType.CENTER_CROP
                setImageBitmap(preview)
            }, LinearLayout.LayoutParams(dp(64), dp(64)).apply { marginEnd = dp(10) })
            addView(label(filename.orEmpty(), 16f, ink, true).apply {
                maxLines = 2
                ellipsize = TextUtils.TruncateAt.END
            }, LinearLayout.LayoutParams(0, -2, 1f))
        }, LinearLayout.LayoutParams(-1, -2))
        addView(android.widget.HorizontalScrollView(activity).apply {
            isHorizontalScrollBarEnabled = false
            addView(badges)
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(7) })
    }

    fun loading() {
        content.removeAllViews()
        content.addView(LinearLayout(activity).apply {
            gravity = Gravity.CENTER_VERTICAL
            minimumHeight = dp(76)
            addView(ProgressBar(activity).apply { indeterminateTintList = ColorStateList.valueOf(secondary) },
                LinearLayout.LayoutParams(dp(22), dp(22)))
            addView(label(activity.getString(R.string.text_reading_media_details), 14f, secondary).apply { setPadding(dp(12), 0, 0, 0) })
        }, LinearLayout.LayoutParams(-1, -2))
    }

    fun unavailable() {
        content.removeAllViews()
        content.addView(label(activity.getString(R.string.text_media_details_are_unavailable), 14f, secondary).apply {
            accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
            setPadding(0, dp(12), 0, dp(20))
        })
    }

    fun render(details: MediaDetails) {
        val offset = scroll.scrollY
        content.removeAllViews()
        badges.removeAllViews()
        for (entry in details.sections.flatMap { it.rows }.filter {
            it.label in setOf(activity.getString(R.string.text_format), activity.getString(R.string.text_pixel_dimensions), activity.getString(R.string.text_resolution), activity.getString(R.string.text_megapixels))
        }.distinctBy { it.label }) {
            badges.addView(label(entry.value, 12f, secondary, true).apply {
                setPadding(dp(8), dp(5), dp(8), dp(5))
                background = GradientDrawable().apply { setColor(theme.recessed); cornerRadius = dp(8).toFloat() }
            }, LinearLayout.LayoutParams(-2, -2).apply { marginEnd = dp(6) })
        }
        val camera = details.sections.firstOrNull { it.label == activity.getString(R.string.text_camera) }?.rows.orEmpty()
            .filter { it.label in setOf("ISO", activity.getString(R.string.text_aperture), activity.getString(R.string.text_exposure_time), activity.getString(R.string.text_focal_length)) }
        if (camera.isNotEmpty()) content.addView(android.widget.HorizontalScrollView(activity).apply {
            isHorizontalScrollBarEnabled = false
            addView(LinearLayout(activity).apply {
                for (spec in camera) addView(LinearLayout(activity).apply {
                    orientation = LinearLayout.VERTICAL
                    setPadding(dp(10), dp(7), dp(10), dp(7))
                    background = GradientDrawable().apply {
                        setColor(theme.recessed)
                        cornerRadius = dp(10).toFloat()
                    }
                    addView(label(spec.value, 15f, ink, true))
                    addView(label(spec.label, 11f, secondary))
                }, LinearLayout.LayoutParams(-2, -2).apply { marginEnd = dp(6) })
            })
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(9); bottomMargin = dp(9) })
        details.sections.forEach(::addSection)
        when (details.location) {
            PhotoLocation.LOCKED -> addLocation(activity.getString(R.string.text_android_keeps_original_photo_coordinates_private), request = true)
            PhotoLocation.ABSENT -> addLocation(activity.getString(R.string.text_no_coordinates_are_available_for_this_photo))
            PhotoLocation.UNAVAILABLE -> addLocation(activity.getString(R.string.text_android_did_not_provide_the_original_location_metadata))
            PhotoLocation.AVAILABLE, null -> Unit
        }
        scroll.post { scroll.scrollTo(0, offset) }
    }

    private fun header() = LinearLayout(activity).apply {
        gravity = Gravity.CENTER_VERTICAL
        minimumHeight = dp(54)
        addView(label(activity.getString(R.string.text_media_details), 20f, ink, true).apply { isAccessibilityHeading = true },
            LinearLayout.LayoutParams(0, -2, 1f))
        addView(label(activity.getString(R.string.action_close), 14f, ink, true).apply {
            gravity = Gravity.CENTER
            contentDescription = activity.getString(R.string.text_close_media_details)
            background = feedback()
            setPadding(dp(8), 0, dp(8), 0)
            setOnClickListener { motionFrame.close { dialog.dismiss() } }
        }, LinearLayout.LayoutParams(-2, chrome.touchSize))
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
            minimumHeight = chrome.touchSize
            addView(label(section.label, 13f, theme.accent, true).apply { isAccessibilityHeading = true },
                LinearLayout.LayoutParams(0, -2, 1f))
            if (section.advanced) {
                val sign = label(if (body.visibility == View.VISIBLE) "−" else "+", 18f, secondary)
                sign.importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
                addView(sign)
                background = feedback()
                contentDescription = if (body.visibility == View.VISIBLE) "Collapse ${section.label}" else "Expand ${section.label}"
                setOnClickListener {
                    val open = body.visibility != View.VISIBLE
                    body.animate().cancel()
                    body.visibility = if (open) View.VISIBLE else View.GONE
                    if (open) {
                        expanded.add(section.label)
                        if (!reduceMotion) {
                            body.alpha = .3f
                            body.translationY = -dp(5).toFloat()
                            body.animate().alpha(1f).translationY(0f).setDuration(150).start()
                        }
                    } else expanded.remove(section.label)
                    sign.text = if (open) "−" else "+"
                    contentDescription = if (open) "Collapse ${section.label}" else "Expand ${section.label}"
                }
            }
        }
        content.addView(title, LinearLayout.LayoutParams(-1, -2))
        content.addView(body, LinearLayout.LayoutParams(-1, -2))
    }

    private fun copyRow(value: DetailValue) = LinearLayout(activity).apply {
        gravity = Gravity.CENTER_VERTICAL
        setPaddingRelative(dp(10), dp(6), dp(9), dp(8))
        minimumHeight = chrome.touchSize
        background = feedback()
        addView(LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            addView(label(value.label, 11f, secondary))
            addView(label(value.value, 14f, ink).apply {
                maxLines = 4
                ellipsize = TextUtils.TruncateAt.END
            })
        }, LinearLayout.LayoutParams(0, -2, 1f))
        if (!allowCopy) {
            contentDescription = "${value.label}, ${value.value}"
            background = null
            return@apply
        }
        addView(ImageView(activity).apply {
            setImageResource(R.drawable.viewer_copy)
            imageTintList = ColorStateList.valueOf(secondary)
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }, LinearLayout.LayoutParams(dp(18), dp(18)).apply { marginStart = dp(10) })
        contentDescription = "${value.label}, ${value.value}. Tap to copy."
        setOnClickListener {
            if (!canCopy(value.sensitive)) return@setOnClickListener
            val clip = ClipData.newPlainText(value.label, value.value)
            if (value.sensitive) clip.description.extras = PersistableBundle().apply {
                putBoolean("android.content.extra.IS_SENSITIVE", true)
            }
            activity.getSystemService(ClipboardManager::class.java).setPrimaryClip(clip)
            if (Build.VERSION.SDK_INT < 33) Toast.makeText(activity, activity.getString(R.string.text_copied), Toast.LENGTH_SHORT).show()
        }
    }

    private fun addLocation(message: String, request: Boolean = false) {
        addDivider()
        content.addView(label(activity.getString(R.string.text_location), 14f, ink, true).apply {
            setPadding(0, dp(10), 0, dp(4))
            isAccessibilityHeading = true
        })
        content.addView(label(message, 13f, secondary).apply { setPadding(0, 0, 0, dp(8)) })
        if (request) content.addView(label(activity.getString(R.string.text_allow_photo_location_access), 14f, ink, true).apply {
            minimumHeight = chrome.touchSize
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
        textSize = size * chrome.factor
        setTextColor(color)
        typeface = if (emphasized) bold else font
    }

    private fun feedback() = RippleDrawable(ColorStateList.valueOf(if (dark) 0x28FFFFFF else 0x16000000),
        null, GradientDrawable().apply {
            setColor(Color.WHITE)
            cornerRadius = dp(NuviaVisualTheme.CONTROL_RADIUS).toFloat()
        })
    private fun dp(value: Int) = chrome.dp(value)
}
