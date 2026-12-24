package com.simplecraft.nuvia

import java.util.Locale

/** Matches Flutter's shipped catalogs and the Android per-app language list. */
internal object NuviaLocales {
    const val SYSTEM = "system"
    val supportedTags = setOf("en", "hi", "es", "pt-BR", "fr", "it", "de", "ru", "bn", "ta", "id", "ja", "ko", "zh-Hans", "zh-Hant", "ar")

    fun preference(tag: String?): String =
        tag?.let { match(Locale.forLanguageTag(it), supportedTags) } ?: SYSTEM

    fun resolve(preference: String, systemLocales: Iterable<Locale>, available: Set<String> = supportedTags): Locale {
        if (preference in available) return Locale.forLanguageTag(preference)
        for (candidate in systemLocales) {
            val tag = match(candidate, available)
            if (tag != null) return Locale.forLanguageTag(tag)
        }
        return Locale.ENGLISH
    }

    private fun match(candidate: Locale, available: Set<String>): String? {
        val exact = candidate.stripExtensions().toLanguageTag()
        if (exact in available) return exact
        val language = candidate.language.let { if (it == "in") "id" else it }
        val fallback = when (language) {
            "zh" -> if (candidate.script == "Hant" ||
                (candidate.script.isEmpty() && candidate.country in setOf("TW", "HK", "MO"))) "zh-Hant" else "zh-Hans"
            "pt" -> "pt-BR"
            else -> language
        }
        return fallback.takeIf(available::contains)
    }
}
