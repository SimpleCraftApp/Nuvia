package com.aylinlabs.nuvia

import android.app.Activity
import android.app.ActivityOptions
import android.content.Intent
import android.os.Build
import android.view.View
import android.view.Window
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.view.WindowManager
import kotlin.math.roundToInt

@Suppress("DEPRECATION")
internal class ViewerWindow(private val window: Window) {
    fun configureClose(activity: Activity, reducedMotion: Boolean) {
        if (Build.VERSION.SDK_INT >= 34) {
            activity.overrideActivityTransition(Activity.OVERRIDE_TRANSITION_CLOSE,
                if (reducedMotion) 0 else R.anim.viewer_window_hold,
                if (reducedMotion) 0 else R.anim.viewer_window_exit)
        }
    }

    fun configureLegacyClose(activity: Activity, reducedMotion: Boolean) {
        if (Build.VERSION.SDK_INT < 34) {
            activity.overridePendingTransition(if (reducedMotion) 0 else R.anim.viewer_window_hold,
                if (reducedMotion) 0 else R.anim.viewer_window_exit)
        }
    }

    fun configure(root: View, controls: View) {
        window.attributes = window.attributes.apply {
            layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }
        if (Build.VERSION.SDK_INT >= 30) window.setDecorFitsSystemWindows(false)
        window.statusBarColor = android.graphics.Color.TRANSPARENT
        window.navigationBarColor = android.graphics.Color.TRANSPARENT
        window.isNavigationBarContrastEnforced = false
        root.setOnApplyWindowInsetsListener { _, insets ->
            val padding = (12 * root.resources.displayMetrics.density).roundToInt()
            if (Build.VERSION.SDK_INT >= 30) {
                val safe = insets.getInsetsIgnoringVisibility(
                    WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout()
                )
                controls.setPadding(padding + safe.left, padding + safe.top, padding + safe.right, padding + safe.bottom)
            } else {
                val cutout = insets.displayCutout
                controls.setPadding(
                    padding + maxOf(insets.stableInsetLeft, cutout?.safeInsetLeft ?: 0),
                    padding + maxOf(insets.stableInsetTop, cutout?.safeInsetTop ?: 0),
                    padding + maxOf(insets.stableInsetRight, cutout?.safeInsetRight ?: 0),
                    padding + maxOf(insets.stableInsetBottom, cutout?.safeInsetBottom ?: 0)
                )
            }
            insets
        }
    }

    fun restore() {
        showControls(true)
        if (Build.VERSION.SDK_INT >= 30) window.setDecorFitsSystemWindows(true)
        else window.decorView.systemUiVisibility = 0
    }

    fun showControls(show: Boolean) {
        if (Build.VERSION.SDK_INT >= 30) {
            window.insetsController?.let { controller ->
                controller.setSystemBarsAppearance(
                    0,
                    WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS or
                        WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS
                )
                controller.systemBarsBehavior = WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                if (show) controller.show(WindowInsets.Type.systemBars())
                else controller.hide(WindowInsets.Type.systemBars())
            }
        } else {
            val layout = View.SYSTEM_UI_FLAG_LAYOUT_STABLE or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
                View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
            val immersive = View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or View.SYSTEM_UI_FLAG_FULLSCREEN or
                View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
            window.decorView.systemUiVisibility = if (show) layout else layout or immersive
        }
    }

    companion object {
        fun open(activity: Activity, intent: Intent) {
            val reduced = NuviaVisualTheme.reducedMotion(activity)
            val options = ActivityOptions.makeCustomAnimation(activity,
                if (reduced) 0 else R.anim.viewer_window_enter,
                if (reduced) 0 else R.anim.viewer_window_hold)
            activity.startActivity(intent, options.toBundle())
        }
    }
}
