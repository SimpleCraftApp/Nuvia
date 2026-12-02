package com.aylinlabs.nuvia

import java.util.Locale

/** Matches Flutter's shipped catalogs and the Android per-app language list. */
internal object NuviaLocales {
    const val SYSTEM = "system"
    val supportedTags = setOf("en")

    fun preference(tag: String?): String = tag?.takeIf(supportedTags::contains) ?: SYSTEM

    fun resolve(preference: String, systemLocales: Iterable<Locale>): Locale {
        if (preference in supportedTags) return Locale.forLanguageTag(preference)
        val supported = supportedTags.map(Locale::forLanguageTag)
        for (candidate in systemLocales) {
            supported.firstOrNull { it.toLanguageTag() == candidate.stripExtensions().toLanguageTag() }
                ?.let { return it }
            supported.firstOrNull { it.language == candidate.language && it.script.isEmpty() && it.country.isEmpty() }
                ?.let { return it }
        }
        return Locale.ENGLISH
    }
}
