package com.simplecraft.nuvia

import android.app.Activity
import android.app.Dialog
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.content.res.Configuration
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

internal enum class LauncherIcon(val title: Int, val icon: Int) {
    Default(R.string.text_default, R.mipmap.ic_launcher),
    Mint(R.string.launcher_mint, R.mipmap.ic_launcher_mint),
    Charcoal(R.string.launcher_charcoal, R.mipmap.ic_launcher_charcoal),
    Indigo(R.string.launcher_indigo, R.mipmap.ic_launcher_indigo),
    Orange(R.string.launcher_orange, R.mipmap.ic_launcher_orange),
    Blue(R.string.launcher_blue, R.mipmap.ic_launcher_blue),
    Pink(R.string.launcher_pink, R.mipmap.ic_launcher_pink),
    Lavender(R.string.launcher_lavender, R.mipmap.ic_launcher_lavender),
    Silver(R.string.launcher_silver, R.mipmap.ic_launcher_silver),
    Gold(R.string.launcher_gold, R.mipmap.ic_launcher_gold),
    Forest(R.string.launcher_forest, R.mipmap.ic_launcher_forest),
    Champagne(R.string.metal_champagne, R.mipmap.ic_launcher_champagne),
    Bronze(R.string.metal_bronze, R.mipmap.ic_launcher_bronze),
    RoseChampagne(R.string.metal_rose, R.mipmap.ic_launcher_rose_champagne);


    fun component(context: Context) = ComponentName(context.packageName, context.packageName + ".Launcher" + name)
}

internal object LauncherIcons {
    private const val JOURNAL = "pending"
    private const val SELECTED = "selected"
    private val executor = Executors.newSingleThreadExecutor()
    private fun prefs(context: Context) = context.getSharedPreferences("nuvia_launcher_icon", Context.MODE_PRIVATE)
    fun available() = LauncherIcon.entries
    private fun stored(context: Context): LauncherIcon =
        LauncherIcon.entries.firstOrNull { it.name == prefs(context).getString(SELECTED, null) } ?: LauncherIcon.Default

    fun selected(context: Context) = stored(context)

    fun previewContext(context: Context): Context {
        val configuration = Configuration(context.resources.configuration)
        val night = if (NuviaVisualTheme(context).dark) Configuration.UI_MODE_NIGHT_YES
            else Configuration.UI_MODE_NIGHT_NO
        configuration.uiMode = (configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or night
        return context.createConfigurationContext(configuration)
    }

    fun choices(previews: Context) = mapOf(
        "selected" to selected(previews).name,
        "choices" to available().map { icon ->
            mapOf("id" to icon.name, "title" to previews.getString(icon.title),
                "art" to AboutNuvia.iconBytes(requireNotNull(previews.getDrawable(icon.icon))))
        }
    )

    fun reconcile(context: Context) {
        val app = context.applicationContext
        executor.execute {
            // Old standalone receipt evidence has no role in access or customization.
            // Retire only its dedicated key and file, on the existing serial worker.
            val legacy = java.io.File(app.noBackupFilesDir, "nuvia-pro-receipt-v1")
            if (legacy.exists() || java.io.File(legacy.path + ".bak").exists()) {
                runCatching {
                    java.security.KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
                        .deleteEntry("nuvia-pro-evidence-v1")
                    android.util.AtomicFile(legacy).delete()
                }
            }
            val pending = prefs(app).getString(JOURNAL, null)
            if (pending == null) return@execute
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
        val flags = if (Build.VERSION.SDK_INT >= 30) {
            PackageManager.DONT_KILL_APP or PackageManager.SYNCHRONOUS
        } else PackageManager.DONT_KILL_APP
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
    private val message = style.text(owner.getString(R.string.text_choose_the_icon_shown_on_your_home_screen), 13f, style.secondary).apply {
        accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
    }

    fun show() {
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        val root = LinearLayout(owner).apply {
            orientation = LinearLayout.VERTICAL
            background = style.panel(radius = 24)
            setPadding(style.dp(20), style.dp(18), style.dp(20), style.dp(10))
        }
        root.addView(style.text(owner.getString(R.string.text_nuvia_icon), 20f, strong = true).apply { isAccessibilityHeading = true })
        root.addView(message, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = style.dp(12) })
        val screen = owner.resources.configuration
        val count = if (screen.screenWidthDp < 330 || screen.fontScale * style.factor > 1.35f) 2 else 3
        val grid = GridLayout(owner).apply { columnCount = count; useDefaultMargins = false }
        val previewContext = LauncherIcons.previewContext(owner)
        for ((index, icon) in LauncherIcons.available().withIndex()) {
            val cell = LinearLayout(owner).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setPadding(style.dp(3), style.dp(8), style.dp(3), style.dp(8))
                minimumHeight = style.dp(82)
                isFocusable = true
                contentDescription = owner.getString(icon.title)
                addView(ImageView(owner).apply {
                    setImageDrawable(previewContext.getDrawable(icon.icon))
                    importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
                }, LinearLayout.LayoutParams(style.dp(43), style.dp(43)))
                addView(style.text(owner.getString(icon.title), 12f, strong = true).apply {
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
        message.text = owner.getString(R.string.launcher_icon_switching, owner.getString(icon.title))
        LauncherIcons.select(owner, icon) { success ->
            applying = false
            if (!dialog.isShowing) return@select
            if (success) {
                current = icon
                dialog.dismiss()
            }
            redraw()
            message.text = if (success) owner.getString(R.string.text_your_launcher_may_take_a_moment_to_update)
                else owner.getString(R.string.text_the_icon_change_couldn_t_finish_try_again)
        }
    }

    private fun redraw() {
        for ((icon, cell) in cells) {
            val selected = icon == current
            cell.isSelected = selected
            ViewCompat.setStateDescription(cell, if (selected) owner.getString(R.string.text_selected) else null)
            cell.background = style.ripple(if (selected) style.selection else style.raised, 13)
        }
    }
}
