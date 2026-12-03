package com.aylinlabs.nuvia

import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test

class NuviaLocalesTest {
    @Test fun stage8c2LocaleTagsMatchTheSettingsChoices() {
        val expected = setOf("en", "hi", "es", "pt-BR", "fr", "de", "ru", "bn", "ta")
        assertEquals(expected, NuviaLocales.supportedTags)
        for (tag in expected) {
            assertEquals(tag, NuviaLocales.resolve(tag, listOf(Locale.UK)).toLanguageTag())
        }
        assertEquals("pt-BR", NuviaLocales.resolve(NuviaLocales.SYSTEM,
            listOf(Locale.forLanguageTag("pt-PT"))).toLanguageTag())
    }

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

    @Test fun explicitHindiAndHindiSystemFallback() {
        assertEquals("hi", NuviaLocales.preference("hi"))
        assertEquals("hi", NuviaLocales.resolve("hi", listOf(Locale.UK)).toLanguageTag())
        assertEquals("hi", NuviaLocales.resolve(NuviaLocales.SYSTEM, listOf(
            Locale.JAPANESE, Locale.forLanguageTag("hi-IN")
        )).toLanguageTag())
    }

    @Test fun regionalAndScriptFallbacksMatchFlutter() {
        val available = setOf("en", "hi", "id", "pt-BR", "zh-Hans", "zh-Hant")
        val cases = mapOf("zh-CN" to "zh-Hans", "zh-TW" to "zh-Hant", "zh-HK" to "zh-Hant",
            "zh-MO" to "zh-Hant", "zh-Hant-CN" to "zh-Hant", "pt-PT" to "pt-BR",
            "id-ID" to "id", "hi-IN" to "hi", "ar" to "en")
        for ((candidate, match) in cases) {
            assertEquals(candidate, match, NuviaLocales.resolve(NuviaLocales.SYSTEM,
                listOf(Locale.forLanguageTag(candidate)), available).toLanguageTag())
        }
    }
}
