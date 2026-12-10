package com.simplecraft.nuvia

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import android.net.Uri
import java.io.ByteArrayOutputStream

internal object AboutNuvia {
    private const val SUPPORT = "simplecraftsupport@gmail.com"
    private const val PRIVACY_POLICY = "https://simplecraft.simplecraftsupport.workers.dev/nuvia/privacy/"

    fun info(activity: Activity): Map<String, Any> {
        @Suppress("DEPRECATION")
        val info = activity.packageManager.getPackageInfo(activity.packageName, 0)
        val icon = requireNotNull(LauncherIcons.previewContext(activity).getDrawable(LauncherIcon.Default.icon))
        return mapOf("version" to info.versionName.orEmpty(), "build" to info.longVersionCode,
            "icon" to iconBytes(icon), "support" to SUPPORT, "privacyPolicy" to PRIVACY_POLICY)
    }

    fun iconBytes(icon: Drawable): ByteArray {
        val image = Bitmap.createBitmap(96, 96, Bitmap.Config.ARGB_8888)
        return try {
            icon.setBounds(0, 0, image.width, image.height)
            icon.draw(Canvas(image))
            ByteArrayOutputStream().use { bytes ->
                image.compress(Bitmap.CompressFormat.PNG, 100, bytes)
                bytes.toByteArray()
            }
        } finally {
            image.recycle()
        }
    }

    fun composeFeedback(activity: Activity): Boolean {
        val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:$SUPPORT"))
        return try {
            activity.startActivity(intent)
            true
        } catch (_: ActivityNotFoundException) {
            false
        }
    }

    fun openPlayListing(activity: Activity): Boolean {
        val storefront = Uri.parse("market://details?id=com.simplecraft.nuvia")
        val browser = Uri.parse("https://play.google.com/store/apps/details?id=com.simplecraft.nuvia")
        return launchListing(activity, storefront, "com.android.vending") || launchListing(activity, browser)
    }

    private fun launchListing(activity: Activity, uri: Uri, packageName: String? = null): Boolean = try {
        activity.startActivity(Intent(Intent.ACTION_VIEW, uri).setPackage(packageName)
            .addCategory(Intent.CATEGORY_BROWSABLE))
        true
    } catch (_: ActivityNotFoundException) {
        false
    } catch (_: SecurityException) {
        false
    }

    fun openPrivacyPolicy(activity: Activity): Boolean {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(PRIVACY_POLICY)).addCategory(Intent.CATEGORY_BROWSABLE)
        return try {
            activity.startActivity(intent)
            true
        } catch (_: ActivityNotFoundException) {
            false
        } catch (_: SecurityException) {
            false
        }
    }
}
