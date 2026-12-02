package com.aylinlabs.nuvia

import android.app.Activity
import android.app.Dialog
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.view.Gravity
import android.view.View
import android.view.Window
import android.widget.GridLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.core.view.ViewCompat
import java.util.concurrent.Executors

internal enum class LauncherIcon(val title: String, val icon: Int) {
    Default("Default", R.mipmap.ic_launcher),
    Mint("Mint", R.mipmap.ic_launcher_mint),
    Charcoal("Charcoal", R.mipmap.ic_launcher_charcoal),
    Indigo("Indigo", R.mipmap.ic_launcher_indigo),
    Orange("Orange", R.mipmap.ic_launcher_orange),
    Blue("Blue", R.mipmap.ic_launcher_blue),
    Pink("Pink", R.mipmap.ic_launcher_pink),
    Lavender("Lavender", R.mipmap.ic_launcher_lavender),
    Silver("Silver", R.mipmap.ic_launcher_silver),
    Gold("Gold", R.mipmap.ic_launcher_gold),
    Forest("Forest", R.mipmap.ic_launcher_forest);

    fun component(context: Context) = ComponentName(context.packageName, context.packageName + ".Launcher" + name)
}

internal object LauncherIcons {
    private const val JOURNAL = "pending"
    private const val SELECTED = "selected"
    private val executor = Executors.newSingleThreadExecutor()
    private fun prefs(context: Context) = context.getSharedPreferences("nuvia_launcher_icon", Context.MODE_PRIVATE)
    fun selected(context: Context): LauncherIcon =
        LauncherIcon.entries.firstOrNull { it.name == prefs(context).getString(SELECTED, null) } ?: LauncherIcon.Default

    fun reconcile(context: Context) {
        val app = context.applicationContext
        executor.execute {
            val pending = prefs(app).getString(JOURNAL, null) ?: return@execute
            val desired = LauncherIcon.entries.firstOrNull { it.name == pending } ?: LauncherIcon.Default
            apply(app, desired)
        }
    }

    fun select(owner: Activity, desired: LauncherIcon, done: (Boolean) -> Unit) {
        val app = owner.applicationContext
        val weakOwner = java.lang.ref.WeakReference(owner)
        executor.execute {
            val result = apply(app, desired)
            weakOwner.get()?.runOnUiThread { done(result) }
        }
    }

    private fun apply(app: Context, desired: LauncherIcon): Boolean = runCatching {
        val journal = prefs(app)
        if (!journal.edit().putString(JOURNAL, desired.name).commit()) return false
        val manager = app.packageManager
        val flags = PackageManager.DONT_KILL_APP or PackageManager.SYNCHRONOUS
        val disable = PackageManager.COMPONENT_ENABLED_STATE_DISABLED
        val enable = PackageManager.COMPONENT_ENABLED_STATE_ENABLED
        if (Build.VERSION.SDK_INT >= 33) {
            manager.setComponentEnabledSettings(LauncherIcon.entries.map { icon ->
                PackageManager.ComponentEnabledSetting(icon.component(app), if (icon == desired) enable else disable, flags)
            })
        } else {
            // Enable first. If the process exits between calls the journal finishes the switch next launch.
            manager.setComponentEnabledSetting(desired.component(app), enable, flags)
            for (icon in LauncherIcon.entries) if (icon != desired) {
                manager.setComponentEnabledSetting(icon.component(app), disable, flags)
            }
        }
        journal.edit().putString(SELECTED, desired.name).remove(JOURNAL).commit()
    }.getOrDefault(false)
}

internal class LauncherIconPicker(private val owner: Activity) {
    private val style = VaultStyle(owner)
    private var current = LauncherIcons.selected(owner)
    private var applying = false
    private val cells = mutableMapOf<LauncherIcon, LinearLayout>()
    private val dialog = Dialog(owner)
    private val message = style.text("Choose the icon shown on your Home screen.", 13f, style.secondary).apply {
        accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
    }

    fun show() {
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        val root = LinearLayout(owner).apply {
            orientation = LinearLayout.VERTICAL
            background = style.panel(radius = 24)
            setPadding(style.dp(20), style.dp(18), style.dp(20), style.dp(10))
        }
        root.addView(style.text("Nuvia Icon", 20f, strong = true).apply { isAccessibilityHeading = true })
        root.addView(message, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = style.dp(12) })
        val screen = owner.resources.configuration
        val count = if (screen.screenWidthDp < 330 || screen.fontScale * style.factor > 1.35f) 2 else 3
        val grid = GridLayout(owner).apply { columnCount = count; useDefaultMargins = false }
        for ((index, icon) in LauncherIcon.entries.withIndex()) {
            val cell = LinearLayout(owner).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setPadding(style.dp(3), style.dp(8), style.dp(3), style.dp(8))
                minimumHeight = style.dp(82)
                isFocusable = true
                contentDescription = icon.title
                addView(ImageView(owner).apply {
                    setImageResource(icon.icon)
                    importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
                }, LinearLayout.LayoutParams(style.dp(43), style.dp(43)))
                addView(style.text(icon.title, 12f, strong = true).apply {
                    gravity = Gravity.CENTER
                    importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
                    setPadding(0, style.dp(5), 0, 0)
                })
                setOnClickListener { choose(icon) }
            }
            cells[icon] = cell
            grid.addView(cell, GridLayout.LayoutParams(GridLayout.spec(index / count),
                GridLayout.spec(index % count, 1f)).apply {
                width = 0
                height = -2
                setMargins(style.dp(3), style.dp(3), style.dp(3), style.dp(3))
            })
        }
        root.addView(ScrollView(owner).apply { addView(grid) },
            LinearLayout.LayoutParams(-1, -2, 1f))
        redraw()
        dialog.setOnDismissListener { cells.clear() }
        dialog.setContentView(root)
        dialog.show()
        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)
        dialog.window?.setLayout(
            minOf(owner.resources.displayMetrics.widthPixels - style.dp(28), style.dp(396)), -2)
        val displayHeight = owner.resources.displayMetrics.heightPixels
        root.post {
            if (dialog.isShowing && root.height > displayHeight - style.dp(50)) {
                dialog.window?.setLayout(dialog.window?.attributes?.width ?: -1, displayHeight - style.dp(50))
            }
        }
    }

    fun dismiss() = dialog.dismiss()

    private fun choose(icon: LauncherIcon) {
        if (applying) return
        if (icon == current) { dialog.dismiss(); return }
        applying = true
        message.text = "Switching to " + icon.title + "…"
        LauncherIcons.select(owner, icon) { success ->
            applying = false
            if (!dialog.isShowing) return@select
            if (success) {
                current = icon
                dialog.dismiss()
            }
            redraw()
            message.text = if (success) "Your launcher may take a moment to update."
                else "The icon change couldn’t finish. Try again."
        }
    }

    private fun redraw() {
        for ((icon, cell) in cells) {
            val selected = icon == current
            cell.isSelected = selected
            ViewCompat.setStateDescription(cell, if (selected) "Selected" else null)
            cell.background = style.ripple(if (selected) style.selection else style.raised, 13)
        }
    }
}
