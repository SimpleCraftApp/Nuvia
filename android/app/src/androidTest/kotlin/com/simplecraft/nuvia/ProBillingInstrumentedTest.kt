package com.simplecraft.nuvia

import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.drawable.AdaptiveIconDrawable
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class ProBillingInstrumentedTest {
    @Test fun offlinePreviewDoesNotOfferCheckoutOrSupporterRewards() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        assertFalse(BuildConfig.PLAY_BILLING_ENABLED)
        assertFalse(BuildConfig.PLAY_BILLING_KEY.isNotEmpty())
        ActivityScenario.launch(MainActivity::class.java).use { activity ->
            activity.onActivity {
                NuviaPro.billing(it).open()
                assertFalse(NuviaPro.billing(it).state.configured)
                assertFalse(NuviaPro.owned())
                assertFalse(GalleryPreferences.save(it, "supporterAccent", -3))
                assertNull(GalleryPreferences.supporterAccent(it))
                assertTrue(LauncherIcons.available().contains(LauncherIcon.Default))
                assertFalse(LauncherIcons.available().any(LauncherIcon::supporter))
            }
        }
        val packageInfo = context.packageManager.getPackageInfo(context.packageName, 4096)
        assertFalse(packageInfo.requestedPermissions.orEmpty().contains("com.android.vending.BILLING"))
    }

    @Test fun actualAdaptiveRewardResourcesRenderInDayAndNight() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val icons = listOf(LauncherIcon.Champagne, LauncherIcon.Bronze, LauncherIcon.RoseChampagne)
        val image = Bitmap.createBitmap(720, 450, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(image)
        val text = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 22f
            textAlign = Paint.Align.CENTER
        }
        for ((row, mode) in listOf(Configuration.UI_MODE_NIGHT_NO, Configuration.UI_MODE_NIGHT_YES).withIndex()) {
            val config = Configuration(context.resources.configuration).apply {
                uiMode = (uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or mode
            }
            val themed = context.createConfigurationContext(config)
            text.color = if (row == 0) 0xff17191d.toInt() else 0xfff5f5f7.toInt()
            val background = Paint().apply { color = if (row == 0) 0xfff4f5f6.toInt() else 0xff111216.toInt() }
            canvas.drawRect(0f, row * 225f, 720f, (row + 1) * 225f, background)
            for ((column, icon) in icons.withIndex()) {
                val drawable = themed.getDrawable(icon.icon) as AdaptiveIconDrawable
                assertNotNull(drawable.foreground)
                assertNotNull(drawable.background)
                if (android.os.Build.VERSION.SDK_INT >= 33) assertNotNull(drawable.monochrome)
                val x = column * 240 + 50
                val y = row * 225 + 20
                drawable.setBounds(x, y, x + 140, y + 140)
                drawable.draw(canvas)
                canvas.drawText(themed.getString(icon.title), x + 70f, y + 179f, text)
                assertNotEquals(background.color, image.getPixel(x + 70, y + 70))
                val alias = context.packageManager.getActivityInfo(icon.component(context), 512)
                assertEquals(icon.icon, alias.icon)
                assertFalse(alias.enabled)
            }
        }
        File(context.cacheDir, "stage66-adaptive-rewards.png").outputStream().use {
            assertTrue(image.compress(Bitmap.CompressFormat.PNG, 100, it))
        }
        image.recycle()
    }
}
