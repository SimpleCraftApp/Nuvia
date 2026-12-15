package com.simplecraft.nuvia

import android.content.res.Configuration
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.VectorDrawable
import android.os.Build
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.util.Locale
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class VeilIconResourcesTest {
    @Test fun allAliasesAndChannelPreviewsResolveToVeilInDayAndNight() {
        val app = InstrumentationRegistry.getInstrumentation().targetContext
        val icons = LauncherIcon.entries
        for (mode in listOf(Configuration.UI_MODE_NIGHT_NO, Configuration.UI_MODE_NIGHT_YES)) {
            val configuration = Configuration(app.resources.configuration).apply {
                uiMode = (uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or mode
            }
            val context = app.createConfigurationContext(configuration)
            val response = LauncherIcons.choices(context)
            val choices = response["choices"] as List<*>
            assertEquals(14, icons.size)
            val permitted = icons.filter { !it.supporter || NuviaPro.owned() }
            assertEquals(permitted.map { it.name }, choices.map { (it as Map<*, *>)["id"] })
            assertEquals(if (NuviaPro.owned()) 14 else 11, choices.size)
            assertEquals(LauncherIcons.selected(app).name, response["selected"])
            val images = mutableMapOf<LauncherIcon, ByteArray>()
            for (icon in icons) {
                val alias = app.packageManager.getActivityInfo(icon.component(app), PackageManager.MATCH_DISABLED_COMPONENTS)
                assertEquals(icon.name, icon.icon, alias.iconResource)
                val adaptive = context.getDrawable(icon.icon) as AdaptiveIconDrawable
                assertTrue(icon.name, adaptive.foreground is VectorDrawable)
                if (Build.VERSION.SDK_INT >= 33) assertTrue(icon.name, adaptive.monochrome is VectorDrawable)
                val rendered = AboutNuvia.iconBytes(adaptive)
                val choice = choices.map { it as Map<*, *> }.singleOrNull { it["id"] == icon.name }
                if (icon in permitted) {
                    assertArrayEquals(rendered, requireNotNull(choice)["art"] as ByteArray)
                } else assertNull(choice)
                val art = rendered
                images[icon] = art
                val bitmap = requireNotNull(BitmapFactory.decodeByteArray(art, 0, art.size))
                try {
                    assertEquals(96, bitmap.width)
                    assertEquals(96, bitmap.height)
                    val pixels = IntArray(bitmap.width * bitmap.height)
                    bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
                    val color = when (icon) {
                        LauncherIcon.Default -> "mint"
                        LauncherIcon.RoseChampagne -> "rose_champagne"
                        else -> icon.name.lowercase(Locale.ROOT)
                    }
                    for (part in listOf("background", "left", "right")) {
                        val resource = context.resources.getIdentifier("nuvia_veil_${color}_$part", "color", app.packageName)
                        assertTrue("${icon.name} missing $part in mode $mode", context.getColor(resource) in pixels)
                    }
                } finally {
                    bitmap.recycle()
                }
            }
            assertArrayEquals(images.getValue(LauncherIcon.Default), images.getValue(LauncherIcon.Mint))
        }
    }
}
