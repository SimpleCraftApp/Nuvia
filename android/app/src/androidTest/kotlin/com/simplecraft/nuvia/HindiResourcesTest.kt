package com.simplecraft.nuvia

import android.content.res.Configuration
import androidx.test.platform.app.InstrumentationRegistry
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HindiResourcesTest {
    @Test fun hindiResourcesIncludeSecurityCopyAndFormattedCounts() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        fun localized(tag: String) = context.createConfigurationContext(
            Configuration(context.resources.configuration).apply { setLocale(Locale.forLanguageTag(tag)) }
        )
        val en = localized("en")
        val hi = localized("hi")
        assertEquals("hi", hi.resources.configuration.locales[0].language)
        assertNotEquals(en.getString(R.string.recovery_guidance_body),
            hi.getString(R.string.recovery_guidance_body))
        assertTrue(hi.getString(R.string.recovery_guidance_body).any { it in '\u0900'..'\u097f' })
        val count = hi.resources.getQuantityString(R.plurals.private_album_item_count, 4, 4)
        assertTrue(count.contains("आइटम"))
        assertTrue(count.any { it.digitToIntOrNull() == 4 })
    }
}
