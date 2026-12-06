package com.simplecraft.nuvia

import android.content.res.Configuration
import android.graphics.Paint
import android.view.View
import androidx.test.platform.app.InstrumentationRegistry
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ScriptResourcesTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val base get() = instrumentation.targetContext

    private fun localized(tag: String) = base.createConfigurationContext(
        Configuration(base.resources.configuration).apply { setLocale(Locale.forLanguageTag(tag)) }
    )

    @Test fun nativeChineseResourcesUseTheRequestedScript() {
        val hans = localized("zh-Hans")
        val hant = localized("zh-Hant")
        assertEquals("私密保险库", hans.getString(R.string.copy_private_vault))
        assertEquals("私密保險庫", hant.getString(R.string.copy_private_vault))
    }

    @Test fun arabicUsesRtlWhilePatternNodesKeepTheirPhysicalOrder() {
        val context = localized("ar")
        assertEquals(View.LAYOUT_DIRECTION_RTL, context.resources.configuration.layoutDirection)
        assertNotEquals(localized("en").getString(R.string.recovery_guidance_body),
            context.getString(R.string.recovery_guidance_body))
        instrumentation.runOnMainSync {
            val pad = VaultPatternPad(context, VaultStyle(context), hideTrail = true) { }
            assertEquals(View.LAYOUT_DIRECTION_LTR, pad.getChildAt(0).layoutDirection)
        }
    }

    @Test fun brandedTypefaceFallsBackForRepresentativeScriptGlyphs() {
        val samples = mapOf("ar" to "ع", "ja" to "あ", "ko" to "글", "zh-Hans" to "设",
            "zh-Hant" to "設", "bn" to "ভ", "ta" to "த", "hi" to "भ")
        for ((tag, glyph) in samples) {
            val paint = Paint().apply {
                typeface = NuviaVisualTheme.typeface(localized(tag), 500)
                textLocale = Locale.forLanguageTag(tag)
            }
            assertTrue("$tag: $glyph", paint.hasGlyph(glyph))
        }
    }
}
