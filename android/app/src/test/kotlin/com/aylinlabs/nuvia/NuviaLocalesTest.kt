package com.aylinlabs.nuvia

import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test

class NuviaLocalesTest {
    @Test fun unsupportedAndObsoletePreferencesUseSystem() {
        assertEquals(NuviaLocales.SYSTEM, NuviaLocales.preference(null))
        assertEquals(NuviaLocales.SYSTEM, NuviaLocales.preference("zh-Hant"))
        assertEquals("en", NuviaLocales.preference("en"))
    }

    @Test fun unsupportedSystemLanguagesUseEnglishAndExplicitEnglishWins() {
        val system = listOf(Locale.forLanguageTag("ar-SA"), Locale.JAPANESE)
        assertEquals(Locale.ENGLISH, NuviaLocales.resolve(NuviaLocales.SYSTEM, system))
        assertEquals(Locale.ENGLISH, NuviaLocales.resolve("en", system))
        assertEquals(Locale.ENGLISH, NuviaLocales.resolve(NuviaLocales.SYSTEM, listOf(Locale.UK)))
    }
}
