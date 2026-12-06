package com.simplecraft.nuvia

import android.content.ComponentName
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.ApplicationInfo
import android.net.Uri
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PublicPhotoLensTest {
    private val lens = "com.google.ar.lens"
    private val google = "com.google.android.googlequicksearchbox"

    @Test fun acceptsExportedLensImageComponents() {
        assertNotNull(lensComponent(lens, receiver(lens, "com.google.ar.lens.ShareActivity")))
        assertNotNull(lensComponent(google, receiver(google, "com.google.android.apps.gsa.LensShareActivity")))
        assertNotNull(lensComponent(google, receiver(google, "com.google.android.apps.search.lens.entrypoint.ShareActivity")))
    }

    @Test fun excludesOrdinaryImageSharingComponentsAndMissingHandlers() {
        assertNull(lensComponent(google, receiver(google, "com.google.android.apps.SearchActivity")))
        assertNull(lensComponent("com.example.share", receiver("com.example.share", "LensActivity")))
        assertNull(lensComponent(lens, receiver(google, "LensActivity")))
        assertNull(lensComponent(lens, null))
    }

    @Test fun excludesUnavailableOrProtectedComponents() {
        assertNull(lensComponent(lens, receiver(lens).apply { exported = false }))
        assertNull(lensComponent(lens, receiver(lens).apply { enabled = false }))
        assertNull(lensComponent(lens, receiver(lens).apply { permission = "com.google.ACCESS_INTERNAL" }))
        assertNull(lensComponent(lens, receiver(lens).apply { applicationInfo.enabled = false }))
        assertNull(lensComponent(lens, receiver(lens).apply { applicationInfo.flags = ApplicationInfo.FLAG_SUSPENDED }))
    }

    @Suppress("DEPRECATION")
    @Test fun sendsOnlyOneSelectedUriWithTemporaryReadAccess() {
        val photo = Uri.parse("content://media/external/images/media/7")
        val target = ComponentName(lens, "com.google.ar.lens.ShareActivity")
        val intent = lensImageIntent(photo, "image/png", target)
        assertEquals(Intent.ACTION_SEND, intent.action)
        assertEquals("image/png", intent.type)
        assertEquals(target, intent.component)
        assertEquals(photo, intent.getParcelableExtra<Uri>(Intent.EXTRA_STREAM))
        assertEquals(1, intent.clipData!!.itemCount)
        assertEquals(photo, intent.clipData!!.getItemAt(0).uri)
        assertEquals(Intent.FLAG_GRANT_READ_URI_PERMISSION, intent.flags)
    }

    @Test(expected = IllegalArgumentException::class)
    fun refusesFileUris() {
        lensImageIntent(Uri.parse("file:///example.jpg"), "image/jpeg", ComponentName(lens, "ShareActivity"))
    }

    private fun receiver(pkg: String, className: String = "ShareActivity") = ActivityInfo().apply {
        packageName = pkg
        name = className
        exported = true
        enabled = true
        applicationInfo = ApplicationInfo().apply { enabled = true }
    }
}
