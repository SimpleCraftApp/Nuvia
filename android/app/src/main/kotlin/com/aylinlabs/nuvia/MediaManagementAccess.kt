package com.aylinlabs.nuvia

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.provider.Settings
import android.view.View
import android.widget.FrameLayout
import android.widget.Toast

internal object MediaManagementAccess {
    const val TITLE = "Media management access"
    private const val DESCRIPTION = "Manage photos and videos without repeated system confirmations. " +
        "Nuvia will still ask before deleting your media."
    private const val OFFER_SHOWN = "media_management_offer_shown"

    internal fun panel(activity: Activity, later: () -> Unit, enable: () -> Unit) =
        v4Confirmation(activity, TITLE, DESCRIPTION, VaultGlyph.SHIELD, "Enable access",
            cancelLabel = "Not now", cancel = later, confirm = enable)

    private fun settingsIntent(activity: Activity): Intent? {
        if (Build.VERSION.SDK_INT < 31) return null
        val intent = Intent(Settings.ACTION_REQUEST_MANAGE_MEDIA, Uri.fromParts("package", activity.packageName, null))
        val info = activity.packageManager.resolveActivity(intent,
            PackageManager.MATCH_DEFAULT_ONLY or PackageManager.MATCH_SYSTEM_ONLY)?.activityInfo ?: return null
        return intent.setClassName(info.packageName, info.name)
    }

    private fun granted(activity: Activity): Boolean = Build.VERSION.SDK_INT >= 31 && MediaStore.canManageMedia(activity)

    fun status(activity: Activity) = mapOf(
        "supported" to (Build.VERSION.SDK_INT >= 31),
        "settingsAvailable" to (settingsIntent(activity) != null),
        "granted" to granted(activity)
    )

    fun openSettings(activity: Activity): Boolean {
        val intent = settingsIntent(activity) ?: return false
        return try {
            activity.startActivity(intent)
            true
        } catch (_: ActivityNotFoundException) {
            false
        } catch (_: SecurityException) {
            false
        }
    }

    /** Called on the UI thread only after Nuvia's confirmation and media validation. */
    fun offer(
        activity: Activity, items: List<FavoriteIdentity>, authorized: () -> Boolean,
        continueAction: () -> Unit, cancelAction: () -> Unit, anchor: View? = null,
        onDismiss: () -> Unit
    ): AnchoredViewerMenu? {
        if (activity.isFinishing || activity.isDestroyed || !authorized() || items.isEmpty() ||
            granted(activity)) return null
        val access = MediaAccess(activity).readAccess()
        if (!items.all { access.covers(it.video) } || settingsIntent(activity) == null) return null
        val prefs = activity.getSharedPreferences("nuvia_permissions", Activity.MODE_PRIVATE)
        if (prefs.getBoolean(OFFER_SHOWN, false)) return null
        val root = activity.findViewById<FrameLayout>(android.R.id.content) ?: return null
        val menu = AnchoredViewerMenu(activity, root, NuviaVisualTheme.reducedMotion(activity)) {}
        var next: (() -> Unit)? = null
        fun choose(action: () -> Unit) {
            if (next != null || !menu.showing) return
            NuviaHaptics.perform(root)
            next = action
            menu.dismiss()
        }
        val panel = panel(activity, later = { choose {
                if (authorized()) continueAction() else cancelAction()
        } }, enable = { choose {
                val mayOpen = authorized()
                cancelAction()
                if (mayOpen && !openSettings(activity)) {
                    Toast.makeText(activity, "Android media management settings are unavailable.", Toast.LENGTH_SHORT).show()
                }
            } })
        if (!menu.showPanel(anchor, panel, NativeFluidKind.PREFERENCE, fill = VaultStyle(activity).raised,
                onDismiss = {
                    onDismiss()
                    (next ?: cancelAction).invoke()
                })) return null
        prefs.edit().putBoolean(OFFER_SHOWN, true).apply()
        return menu
    }
}
