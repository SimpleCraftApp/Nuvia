package com.aylinlabs.nuvia

import java.util.Locale

/** Matches Flutter's shipped catalogs and the Android per-app language list. */
internal object NuviaLocales {
    const val SYSTEM = "system"
    val supportedTags = setOf("en", "hi", "es", "pt-BR", "fr", "de", "ru", "bn", "ta")

    fun preference(tag: String?): String = tag?.takeIf(supportedTags::contains) ?: SYSTEM

    fun resolve(preference: String, systemLocales: Iterable<Locale>, available: Set<String> = supportedTags): Locale {
        if (preference in available) return Locale.forLanguageTag(preference)
        for (candidate in systemLocales) {
            val exact = candidate.stripExtensions().toLanguageTag()
            if (exact in available) return Locale.forLanguageTag(exact)
            val language = candidate.language.let { if (it == "in") "id" else it }
            val fallback = when (language) {
                "zh" -> if (candidate.script == "Hant" ||
                    (candidate.script.isEmpty() && candidate.country in setOf("TW", "HK", "MO"))) "zh-Hant" else "zh-Hans"
                "pt" -> "pt-BR"
                else -> language
            }
            if (fallback in available) return Locale.forLanguageTag(fallback)
        }
        return Locale.ENGLISH
    }
}
