package com.aylinlabs.nuvia

import android.app.Activity
import android.app.AlertDialog
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.provider.Settings
import android.widget.Toast

internal object MediaManagementAccess {
    const val TITLE = "Media management access"
    private const val DESCRIPTION = "Allow Nuvia to manage photos and videos without repeated system confirmation prompts.\n\n" +
        "Nuvia will still ask before deleting your media."
    private const val OFFER_SHOWN = "media_management_offer_shown"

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
        continueAction: () -> Unit, cancelAction: () -> Unit
    ): AlertDialog? {
        if (activity.isFinishing || activity.isDestroyed || !authorized() || items.isEmpty() ||
            granted(activity)) return null
        val access = MediaAccess(activity).readAccess()
        if (!items.all { access.covers(it.video) } || settingsIntent(activity) == null) return null
        val prefs = activity.getSharedPreferences("nuvia_permissions", Activity.MODE_PRIVATE)
        if (prefs.getBoolean(OFFER_SHOWN, false)) return null
        val dialog = AlertDialog.Builder(activity)
            .setTitle(TITLE)
            .setMessage("$DESCRIPTION\n\nIf you open Settings, confirm the deletion again when you return.")
            .setPositiveButton("Open Android Settings") { _, _ ->
                val mayOpen = authorized()
                cancelAction()
                if (mayOpen && !openSettings(activity)) {
                    Toast.makeText(activity, "Android media management settings are unavailable.", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Continue without access") { _, _ ->
                if (authorized()) continueAction() else cancelAction()
            }
            .setOnCancelListener { cancelAction() }
            .show()
        prefs.edit().putBoolean(OFFER_SHOWN, true).apply()
        return dialog
    }
}
