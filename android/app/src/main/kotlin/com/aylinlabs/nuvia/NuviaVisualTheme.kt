package com.aylinlabs.nuvia

import android.animation.ValueAnimator
import android.content.Context
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.Typeface
import android.os.Build
import android.view.View
import android.view.Window
import android.view.WindowInsetsController
import kotlin.math.roundToInt

/** Native counterparts to the Flutter design roles in lib/app/theme.dart. */
internal class NuviaVisualTheme(context: Context) {
    private val preferences = context.getSharedPreferences("nuvia_preferences", Context.MODE_PRIVATE)
    private val appearance = preferences.getString("appearance", "system")
    val dark = when (appearance) {
        "light" -> false
        "dark", "amoled" -> true
        else -> context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK ==
            Configuration.UI_MODE_NIGHT_YES
    }
    val surface = when {
        appearance == "amoled" -> Color.BLACK
        dark -> 0xff0d1210.toInt()
        else -> 0xfff4f7f5.toInt()
    }
    val raised = when {
        appearance == "amoled" -> 0xff101512.toInt()
        dark -> 0xff161e1a.toInt()
        else -> Color.WHITE
    }
    val recessed = when {
        appearance == "amoled" -> 0xff18201b.toInt()
        dark -> 0xff1c2721.toInt()
        else -> 0xffe8efea.toInt()
    }
    val outlineVariant = if (dark) 0xff36453b.toInt() else 0xffc9d8cf.toInt()
    val ink = if (dark) 0xffeef5f0.toInt() else 0xff14221a.toInt()
    val muted = if (dark) 0xffaab9b0.toInt() else 0xff52645a.toInt()
    val onAccent = if (dark) 0xff0b1912.toInt() else Color.WHITE
    val accent = run {
        val mint = if (dark) 0xff83e5b7.toInt() else 0xff1b6649.toInt()
        val rgb = preferences.getInt("accentRgb", -1)
        var color = when {
            Build.VERSION.SDK_INT >= 31 && preferences.getBoolean("dynamicColor", false) -> context.getColor(android.R.color.system_accent1_500)
            rgb in 0..0xffffff -> Color.BLACK or rgb
            else -> mint
        }
        while (if (dark) Color.luminance(color) < .43f else Color.luminance(color) > .13f) {
            color = blend(color, if (dark) Color.WHITE else Color.BLACK, .12)
        }
        color
    }

    @Suppress("DEPRECATION")
    fun applySystemBars(window: Window) {
        window.statusBarColor = surface
        window.navigationBarColor = surface
        if (Build.VERSION.SDK_INT >= 30) {
            val mask = WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS or
                WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS
            window.insetsController?.setSystemBarsAppearance(if (dark) 0 else mask, mask)
        } else {
            val mask = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
            val flags = window.decorView.systemUiVisibility
            window.decorView.systemUiVisibility = if (dark) flags and mask.inv() else flags or mask
        }
    }

    companion object {
        const val GUTTER = 16
        const val CONTROL_RADIUS = 14
        const val PANEL_RADIUS = 20
        const val TOUCH = 48
        const val BODY = 15f
        const val TITLE = 24f
        private const val MANROPE_ASSET = "flutter_assets/assets/fonts/Manrope.ttf"
        @Volatile private var manrope: Typeface? = null

        fun typeface(context: Context): Typeface = manrope ?: runCatching {
            Typeface.createFromAsset(context.assets, MANROPE_ASSET)
        }.getOrDefault(Typeface.DEFAULT).also { manrope = it }

        fun typeface(context: Context, weight: Int): Typeface =
            Typeface.Builder(context.assets, MANROPE_ASSET)
                .setFontVariationSettings("'wght' $weight")
                .setWeight(weight)
                .setFallback("sans-serif")
                .build() ?: Typeface.create(Typeface.DEFAULT, weight, false)

        fun reducedMotion(context: Context): Boolean {
            if (!ValueAnimator.areAnimatorsEnabled()) return true
            val prefs = context.getSharedPreferences("nuvia_preferences", Context.MODE_PRIVATE)
            return when (prefs.getString("motion", null)) {
                "minimal", "reduced" -> true
                "full" -> false
                else -> prefs.getBoolean("reduceMotion", false)
            }
        }

        private fun blend(from: Int, to: Int, fraction: Double): Int {
            fun mix(a: Int, b: Int) = (a + (b - a) * fraction).roundToInt()
            return Color.rgb(mix(Color.red(from), Color.red(to)),
                mix(Color.green(from), Color.green(to)), mix(Color.blue(from), Color.blue(to)))
        }
    }
}
