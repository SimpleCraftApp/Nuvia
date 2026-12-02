package com.aylinlabs.nuvia

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.os.Build

internal enum class LibraryAccess(val wire: String) { NONE("none"), LIMITED("limited"), FULL("full") }

internal data class MediaReadAccess(val images: Boolean, val videos: Boolean, val selected: Boolean) {
    fun covers(video: Boolean): Boolean = if (video) videos else images
}

internal fun libraryAccess(images: Boolean, videos: Boolean, selected: Boolean): LibraryAccess = when {
    images && videos -> LibraryAccess.FULL
    images || videos || selected -> LibraryAccess.LIMITED
    else -> LibraryAccess.NONE
}

internal class MediaAccess(private val activity: Activity) {
    private val sdk get() = Build.VERSION.SDK_INT
    private val imagePermission get() = if (sdk >= 33) Manifest.permission.READ_MEDIA_IMAGES else Manifest.permission.READ_EXTERNAL_STORAGE
    private val videoPermission get() = if (sdk >= 33) Manifest.permission.READ_MEDIA_VIDEO else Manifest.permission.READ_EXTERNAL_STORAGE
    private fun granted(permission: String) = activity.checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED
    private val selected get() = sdk >= 34 && granted(Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED)
    val permissions get() = buildList {
        add(imagePermission)
        if (sdk >= 33) add(videoPermission)
        if (sdk >= 34) add(Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED)
    }.toTypedArray()
    fun kinds() = MediaKind.values().filter { selected || granted(if (it.video) videoPermission else imagePermission) }

    fun readAccess() = MediaReadAccess(granted(imagePermission), granted(videoPermission), selected)

    fun status(): Map<String, Any> {
        val mode = libraryAccess(granted(imagePermission), granted(videoPermission), selected)
        val history = activity.getSharedPreferences("nuvia_permissions", Activity.MODE_PRIVATE)
        val settings = mode != LibraryAccess.FULL && !selected && history.getBoolean("asked", false) &&
            permissions.none { activity.shouldShowRequestPermissionRationale(it) } &&
            permissions.any { !granted(it) }
        return mapOf("mode" to mode.wire, "settings" to settings)
    }

    fun rememberRequest() {
        activity.getSharedPreferences("nuvia_permissions", Activity.MODE_PRIVATE)
            .edit().putBoolean("asked", true).apply()
    }
}
