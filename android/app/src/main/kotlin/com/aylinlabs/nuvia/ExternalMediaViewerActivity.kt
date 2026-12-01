package com.aylinlabs.nuvia

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Process
import androidx.media3.common.util.UnstableApi
import java.util.Locale

/** A read-only entry point. Internal gallery extras are never read on this path. */
@UnstableApi
class ExternalMediaViewerActivity : MediaViewerActivity() {
    override val externallyOpened = true
}

internal object ExternalMediaRequest {
    fun launch(context: Context, intent: Intent, type: String? = intent.type): ViewerLaunch? {
        if (intent.action != Intent.ACTION_VIEW) return null
        val uri = intent.data ?: return null
        if (!allowedUri(uri, context.packageName)) return null
        val kind = kind(type, allowWildcard = true) ?: return null
        val item = ViewerMedia(uri.toString(), OrderKey(0L, 0L, kind == "video"))
        return ViewerLaunch(GallerySort.addedNewest, null, item)
    }

    fun allowedUri(uri: Uri, packageName: String): Boolean {
        val authority = uri.authority ?: return false
        return uri.scheme == "content" && uri.isHierarchical && !uri.path.isNullOrBlank() &&
            authority.isNotBlank() && '@' !in authority &&
            !authority.equals(packageName, ignoreCase = true) &&
            !authority.startsWith("$packageName.", ignoreCase = true)
    }

    fun resolveType(context: Context, intent: Intent): String? = runCatching {
        if (intent.action != Intent.ACTION_VIEW) return null
        val uri = intent.data ?: return null
        if (!allowedUri(uri, context.packageName) || !hasReadGrant(context, uri)) return null
        context.contentResolver.getType(uri)?.takeIf { kind(it) != null }
    }.getOrNull()

    fun readable(context: Context, uri: Uri, requestedType: String?): Boolean = runCatching {
        if (!hasReadGrant(context, uri)) return false
        val resolved = context.contentResolver.getType(uri)
        if (resolved == null || resolved == "application/octet-stream") return kind(requestedType) != null
        kind(resolved) != null && kind(resolved) == kind(requestedType, allowWildcard = true)
    }.getOrDefault(false)

    private fun hasReadGrant(context: Context, uri: Uri): Boolean {
        val permission = context.checkUriPermission(uri, Process.myPid(), Process.myUid(),
            Intent.FLAG_GRANT_READ_URI_PERMISSION)
        // MediaStore content may also be readable under existing gallery permissions.
        // The viewer verifies actual readability before invoking a decoder in either case.
        return permission == PackageManager.PERMISSION_GRANTED || uri.authority == "media"
    }

    fun kind(type: String?, allowWildcard: Boolean = false): String? {
        val mime = type?.lowercase(Locale.ROOT) ?: return null
        return when {
            mime in images || (allowWildcard && mime == "image/*") -> "image"
            mime in videos || (allowWildcard && mime == "video/*") -> "video"
            else -> null
        }
    }

    private val images = setOf("image/jpeg", "image/png", "image/gif", "image/webp", "image/bmp",
        "image/x-ms-bmp", "image/heif", "image/heic", "image/avif", "image/x-adobe-dng")
    private val videos = setOf("video/mp4", "video/3gpp", "video/3gpp2", "video/webm", "video/x-matroska",
        "video/quicktime", "video/mpeg", "video/mp2t", "video/avi", "video/x-msvideo", "video/ogg")
}
