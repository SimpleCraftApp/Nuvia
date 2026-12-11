package com.simplecraft.nuvia

import android.animation.ValueAnimator
import android.content.Context
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.Typeface
import android.os.Build
import android.view.View
import android.view.Window
import androidx.core.view.WindowCompat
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
        dark -> 0xff111216.toInt()
        else -> 0xfff4f5f6.toInt()
    }
    val raised = when {
        appearance == "amoled" -> 0xff101114.toInt()
        dark -> 0xff1a1c21.toInt()
        else -> Color.WHITE
    }
    val recessed = when {
        appearance == "amoled" -> 0xff1b1d23.toInt()
        dark -> 0xff24262d.toInt()
        else -> 0xffe7e9ed.toInt()
    }
    val outlineVariant = when {
        appearance == "amoled" -> 0xff2f3239.toInt()
        dark -> 0xff363941.toInt()
        else -> 0xffd8dbe0.toInt()
    }
    val outline = if (dark) 0xff777c87.toInt() else 0xff6d727c.toInt()
    val selection = when {
        appearance == "amoled" -> 0xff262931.toInt()
        dark -> 0xff2c3039.toInt()
        else -> 0xffe2e6eb.toInt()
    }
    val error = if (dark) 0xffffb4ad.toInt() else 0xff942f2a.toInt()
    val dock = when {
        appearance == "amoled" -> 0xff181a1f.toInt()
        dark -> 0xff202228.toInt()
        else -> 0xff272a30.toInt()
    }
    val dockActive = if (dark) 0xffdbe0e7.toInt() else 0xffe1e5ec.toInt()
    val dockInk = if (dark) 0xffc8cbd3.toInt() else 0xffd3d6de.toInt()
    val dockActiveInk = 0xff1b2028.toInt()
    val ink = if (dark) 0xfff5f5f7.toInt() else 0xff17191d.toInt()
    val muted = if (dark) 0xffb1b4be.toInt() else 0xff4c535e.toInt()
    val onAccent = if (dark) 0xff1b2028.toInt() else Color.WHITE
    val accent = run {
        val neutral = if (dark) 0xffdbe0e7.toInt() else 0xff252b34.toInt()
        val supporter = GalleryPreferences.supporterAccent(context)?.let { GalleryPreferences.supporterAccents[it] }
        val rgb = preferences.getInt("accentRgb", -1)
        var color = when {
            supporter != null -> 0xff000000.toInt() or supporter
            Build.VERSION.SDK_INT >= 31 && preferences.getBoolean("dynamicColor", false) -> context.getColor(android.R.color.system_accent1_500)
            rgb in 0..0xffffff -> Color.BLACK or rgb
            else -> neutral
        }
        while (if (dark) Color.luminance(color) < .43f else Color.luminance(color) > .13f) {
            color = blend(color, if (dark) Color.WHITE else Color.BLACK, .12)
        }
        color
    }

    @Suppress("DEPRECATION")
    fun applySystemBars(window: Window) {
        if (Build.VERSION.SDK_INT < 35) {
            window.statusBarColor = surface
            window.navigationBarColor = surface
        }
        // Accessing the decor installs it before WindowCompat asks PhoneWindow for its controller.
        val decor = window.decorView
        WindowCompat.getInsetsController(window, decor).apply {
            isAppearanceLightStatusBars = !dark
            isAppearanceLightNavigationBars = !dark
        }
    }

    companion object {
        const val GUTTER = 18
        const val CONTROL_RADIUS = 10
        const val PANEL_RADIUS = 20
        const val TOUCH = 48
        const val BODY = 15f
        const val TITLE = 32f
        const val DOCK_HEIGHT = 62
        const val DOCK_INSET = 7
        const val VAULT_DOCK_WIDTH = 227
        const val DOCK_TRAVEL = 245L
        const val DOCK_VISIBILITY = 170L
        private const val FONT_ASSETS = "flutter_assets/assets/fonts/"
        private val fonts = android.util.LruCache<Pair<String, Int>, Typeface>(16)

        fun interfaceScale(context: Context): Float {
            val value = context.getSharedPreferences("nuvia_preferences", Context.MODE_PRIVATE)
                .getInt("interfaceScale", 100)
            return if (value in 85..120 && value % 5 == 0) value / 100f else 1f
        }

        fun typeface(context: Context, weight: Int = 400): Typeface {
            val preference = context.getSharedPreferences("nuvia_preferences", Context.MODE_PRIVATE)
                .getString("interfaceFont", "manrope")
            if (preference == "system") return Typeface.create(Typeface.DEFAULT, weight, false)
            val asset = when (preference) {
                "googleSans" -> "GoogleSans.ttf"
                "roboto" -> "Roboto.ttf"
                "varelaRound" -> "VarelaRound.ttf"
                "fredoka" -> "Fredoka.ttf"
                "plusJakartaSans" -> "PlusJakartaSans.ttf"
                else -> "Manrope.ttf"
            }
            val supported = when (asset) {
                "GoogleSans.ttf" -> weight.coerceIn(400, 700)
                "VarelaRound.ttf" -> 400
                "Fredoka.ttf" -> 600
                "PlusJakartaSans.ttf" -> weight.coerceIn(200, 800)
                else -> weight
            }
            val key = asset to supported
            fonts.get(key)?.let { return it }
            val resolved = runCatching {
                Typeface.Builder(context.assets, FONT_ASSETS + asset)
                    .apply { if (asset != "VarelaRound.ttf") setFontVariationSettings("'wght' $supported") }
                    .setWeight(supported)
                    .setFallback("sans-serif")
                    .build()
            }.getOrNull() ?: Typeface.create(Typeface.DEFAULT, weight, false)
            fonts.put(key, resolved)
            return resolved
        }

        /** Apply only to app-owned native dialog content after it is inflated. */
        fun applyDialogTypography(root: View) {
            val context = root.context
            val factor = interfaceScale(context)
            fun visit(view: View) {
                if (view is android.widget.TextView) {
                    val weight = view.typeface?.weight ?: 400
                    view.typeface = typeface(context, weight)
                    val metrics = view.resources.displayMetrics
                    val originalSp = if (Build.VERSION.SDK_INT >= 34) android.util.TypedValue.deriveDimension(
                        android.util.TypedValue.COMPLEX_UNIT_SP, view.textSize, metrics)
                    else view.textSize / metrics.scaledDensity
                    view.textSize = originalSp * factor
                }
                if (view is android.view.ViewGroup) for (i in 0 until view.childCount) visit(view.getChildAt(i))
            }
            visit(root)
        }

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
