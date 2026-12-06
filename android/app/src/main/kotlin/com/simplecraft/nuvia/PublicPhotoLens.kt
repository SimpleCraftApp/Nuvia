package com.simplecraft.nuvia

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.net.Uri

/** Google publishes no stable third-party Lens image contract. Resolve available image receivers. */
internal class PublicPhotoLens(private val activity: Activity) {
    private fun targets(mime: String): Sequence<ComponentName> {
        if (!mime.startsWith("image/") || mime == "image/*") return emptySequence()
        val manager = activity.packageManager
        return sequenceOf(STANDALONE_LENS, GOOGLE_APP).flatMap { pkg ->
            if (!manager.hasSigningCertificate(pkg, googleReleaseCertificate, PackageManager.CERT_INPUT_SHA256)) {
                emptySequence()
            } else {
                manager.queryIntentActivities(Intent(Intent.ACTION_SEND).setType(mime).setPackage(pkg),
                    PackageManager.MATCH_DEFAULT_ONLY).asSequence().mapNotNull { result ->
                    lensComponent(pkg, result.activityInfo)
                }
            }
        }.distinct()
    }

    fun available(mime: String): Boolean = targets(mime).any()

    fun open(uri: Uri, mime: String): Boolean {
        for (target in targets(mime)) {
            try {
                activity.startActivity(lensImageIntent(uri, mime, target))
                return true
            } catch (_: ActivityNotFoundException) {
                // A package can be removed or disabled between resolution and launch.
            } catch (_: SecurityException) {
                // A grant or the receiver's accessibility may have changed.
                return false
            }
        }
        return false
    }
}

internal fun lensComponent(pkg: String, info: ActivityInfo?): ComponentName? {
    if (info == null || info.packageName != pkg || !info.exported || !info.enabled ||
        !info.permission.isNullOrEmpty() || info.name.isNullOrEmpty()) return null
    val app = info.applicationInfo ?: return null
    if (!app.enabled || app.flags and ApplicationInfo.FLAG_SUSPENDED != 0) return null
    val lensClass = info.name.substringAfterLast('.').contains("lens", ignoreCase = true) ||
        info.name.startsWith("com.google.android.apps.search.lens.")
    if (pkg != STANDALONE_LENS && (pkg != GOOGLE_APP || !lensClass)) return null
    return ComponentName(pkg, info.name)
}

internal fun lensImageIntent(uri: Uri, mime: String, target: ComponentName): Intent {
    require(uri.scheme == "content")
    return mediaShareIntent(listOf(uri), listOf(false)).setType(mime).setComponent(target)
}

private const val STANDALONE_LENS = "com.google.ar.lens"
private const val GOOGLE_APP = "com.google.android.googlequicksearchbox"

// Android's signing-certificate check also recognizes a proven signing lineage.
private val googleReleaseCertificate = "f0fd6c5b410f25cb25c3b53346c8972fae30f8ee7411df910480ad6b2d60db83"
    .chunked(2).map { it.toInt(16).toByte() }.toByteArray()
