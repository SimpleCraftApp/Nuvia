package com.simplecraft.nuvia

import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.os.LocaleList

/** Only ordinary gallery and appearance preferences belong in this allowlist. */
internal object GalleryPreferences {
    private const val STORE = "nuvia_preferences"
    private val mediaTypes = listOf("all", "photos", "videos", "gif", "webp")
    private val strings = mapOf(
        "defaultMediaFilter" to mediaTypes, "lastMediaFilter" to mediaTypes,
        "appearance" to listOf("system", "light", "dark", "amoled"),
        "density" to listOf("comfortable", "compact"),
        "gallerySort" to listOf("addedNewest", "addedOldest", "takenNewest", "takenOldest", "nameAscending", "nameDescending", "sizeLargest", "sizeSmallest"),
        "galleryGrouping" to listOf("none", "day", "month", "year"),
        "motion" to listOf("system", "full", "reduced", "minimal"),
        "language" to listOf(NuviaLocales.SYSTEM) + NuviaLocales.supportedTags,
        "startup" to listOf("photos", "albums", "last"),
        "interfaceFont" to listOf("manrope", "system", "googleSans", "roboto", "varelaRound", "fredoka", "plusJakartaSans"),
    )
    private val booleans = mapOf(
        "rememberMediaFilter" to false, "hidePublicVideos" to false,
        "reduceMotion" to false, "hapticFeedback" to true, "dynamicColor" to false, "showFilenames" to false,
        "showDurations" to true, "showAnimatedBadges" to true, "showHeadings" to true,
    )
    private val integers = mapOf("galleryColumns" to 3, "lastTab" to 0, "accentRgb" to -1, "interfaceScale" to 100)

    fun privateGridColumns(context: Context, fallback: Int): Int =
        context.getSharedPreferences(STORE, Context.MODE_PRIVATE)
            .getInt("privateGridColumns", fallback).coerceIn(2, 5)

    fun savePrivateGridColumns(context: Context, columns: Int) {
        require(columns in 2..5)
        context.getSharedPreferences(STORE, Context.MODE_PRIVATE).edit()
            .putInt("privateGridColumns", columns).apply()
    }

    fun dockAutoHideDisabled(context: Context): Boolean =
        (load(context)["navigationBar"] as? Map<*, *>)?.get("disableAutoHide") == true

    fun hapticsEnabled(context: Context): Boolean =
        context.getSharedPreferences(STORE, Context.MODE_PRIVATE).getBoolean("hapticFeedback", true)

    fun warmStore(context: Context) {
        // Android begins loading the store asynchronously. Reading values
        // still waits for the real persisted preferences before Flutter renders.
        context.getSharedPreferences(STORE, Context.MODE_PRIVATE)
    }

    private const val LEGACY_ACCENT = "supporterAccent"
    internal val metalAccents = mapOf(-3 to 0xead0a0, -4 to 0xe0b596, -5 to 0xe7c3bd)

    // Preserve the original persisted accent IDs across upgrades.
    fun metalAccent(context: Context): Int? =
        context.getSharedPreferences(STORE, Context.MODE_PRIVATE).getInt(LEGACY_ACCENT, 0)
            .takeIf { it in metalAccents }

    fun load(context: Context): Map<String, Any?> {
        val prefs = context.getSharedPreferences(STORE, Context.MODE_PRIVATE)
        val result = mutableMapOf<String, Any?>()
        for ((key, options) in strings) result[key] = prefs.getString(key, options.first())
        for ((key, default) in booleans) result[key] = prefs.getBoolean(key, default)
        for ((key, default) in integers) result[key] = prefs.getInt(key, default)
        result["albumOrder"] = prefs.getString("albumOrder", null)
        result["metalAccent"] = metalAccent(context)
        result["navigationBar"] = prefs.getString("navigationBar", null)?.let { encoded ->
            runCatching {
                val json = org.json.JSONObject(encoded)
                json.keys().asSequence().associateWith { json.get(it) }
            }.getOrNull()
        }
        if (!prefs.contains("motion") && result["reduceMotion"] == true) result["motion"] = "reduced"
        result["language"] = language(context)
        result["systemAccent"] = if (Build.VERSION.SDK_INT >= 31)
            context.getColor(android.R.color.system_accent1_500).toLong() and 0xffffffffL else null
        return result
    }

    fun isValid(key: String?, value: Any?): Boolean = when {
        key == "albumOrder" -> value is String
        key == "navigationBar" && value is Map<*, *> -> {
            val ranges = mapOf("blur" to 0..100, "opacity" to 0..100,
                "height" to 70..150, "width" to 50..100, "position" to 0..32)
            val choices = mapOf("style" to setOf("tinted", "frosted"),
                "strength" to setOf("soft", "balanced", "strong"),
                "color" to setOf("auto", "light", "dark"))
            val allowed = ranges.keys + choices.keys + setOf("roundEnds", "disableAutoHide")
            value.keys.all { it in allowed } && value["roundEnds"] is Boolean &&
                ("disableAutoHide" !in value || value["disableAutoHide"] is Boolean) &&
                ranges.all { (name, range) -> (value[name] as? Int)?.let { it in range } == true } &&
                choices.all { (name, options) -> options.any { it == value[name] } }
        }
        value is Boolean -> key in booleans
        value is String -> strings[key]?.contains(value) == true
        value is Int -> when (key) {
            "metalAccent" -> value in metalAccents
            "accentRgb" -> value in -1..0xffffff
            "galleryColumns" -> value in 2..5
            "interfaceScale" -> value in 85..120 && value % 5 == 0
            "lastTab" -> value in 0..1
            else -> false
        }
        else -> false
    }

    fun save(context: Context, key: String?, value: Any?): Boolean {
        if (key == null || !isValid(key, value)) return false
        val edit = context.getSharedPreferences(STORE, Context.MODE_PRIVATE).edit()
        if (key == "accentRgb" || key == "dynamicColor" && value == true) edit.remove(LEGACY_ACCENT)
        when (value) {
            is Map<*, *> -> edit.putString(key, org.json.JSONObject(value).toString())
            is Boolean -> edit.putBoolean(key, value)
            is String -> edit.putString(key, value)
            is Int -> edit.putInt(if (key == "metalAccent") LEGACY_ACCENT else key, value)
        }
        if (key == "motion") edit.putBoolean("reduceMotion", value == "reduced" || value == "minimal")
        if (key == "language" && !setLanguage(context, value as String)) return false
        edit.apply()
        return true
    }

    fun reset(context: Context) {
        removeGalleryKeys(context.getSharedPreferences(STORE, Context.MODE_PRIVATE))
        setLanguage(context, NuviaLocales.SYSTEM)
    }

    internal fun removeGalleryKeys(prefs: android.content.SharedPreferences) {
        val editor = prefs.edit()
        (strings.keys + booleans.keys + integers.keys + setOf("albumOrder", "navigationBar", "privateGridColumns", LEGACY_ACCENT)).forEach { editor.remove(it) }
        editor.apply()
    }

    fun language(context: Context): String {
        if (Build.VERSION.SDK_INT >= 33) {
            val locales = context.getSystemService(LocaleManager::class.java)?.applicationLocales
            return NuviaLocales.preference(locales?.get(0)?.toLanguageTag())
        }
        return NuviaLocales.preference(context.getSharedPreferences(STORE, Context.MODE_PRIVATE)
            .getString("language", null))
    }

    private fun setLanguage(context: Context, language: String): Boolean {
        if (Build.VERSION.SDK_INT < 33) return true
        val manager = context.getSystemService(LocaleManager::class.java) ?: return false
        val locales = if (language == NuviaLocales.SYSTEM) LocaleList.getEmptyLocaleList()
            else LocaleList.forLanguageTags(language)
        return runCatching {
            if (manager.applicationLocales != locales) manager.applicationLocales = locales
        }.isSuccess
    }

    fun localized(base: Context): Context {
        val managerLocales = if (Build.VERSION.SDK_INT >= 33)
            base.getSystemService(LocaleManager::class.java)?.systemLocales else null
        val system = managerLocales ?: android.content.res.Resources.getSystem().configuration.locales
        val locale = NuviaLocales.resolve(language(base), (0 until system.size()).map(system::get))
        val config = base.resources.configuration
        if (config.locales.size() == 1 && config.locales[0] == locale) return base
        return base.createConfigurationContext(Configuration().apply { setLocale(locale) })
    }
}
