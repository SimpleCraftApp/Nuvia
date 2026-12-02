package com.aylinlabs.nuvia

import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.os.LocaleList
import java.util.Locale

/** Only ordinary gallery and appearance preferences belong in this allowlist. */
internal object GalleryPreferences {
    private const val STORE = "nuvia_preferences"
    private val strings = mapOf(
        "appearance" to listOf("system", "light", "dark", "amoled"),
        "density" to listOf("comfortable", "compact"),
        "gallerySort" to listOf("addedNewest", "addedOldest", "takenNewest", "takenOldest", "nameAscending", "nameDescending", "sizeLargest", "sizeSmallest"),
        "galleryGrouping" to listOf("none", "day", "month", "year"),
        "motion" to listOf("system", "full", "reduced", "minimal"),
        "language" to listOf("system", "en"),
        "startup" to listOf("photos", "albums", "last"),
        "interfaceFont" to listOf("manrope", "system", "googleSans", "roboto", "varelaRound", "fredoka", "plusJakartaSans"),
    )
    private val booleans = mapOf(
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

    fun load(context: Context): Map<String, Any?> {
        val prefs = context.getSharedPreferences(STORE, Context.MODE_PRIVATE)
        val result = mutableMapOf<String, Any?>()
        for ((key, options) in strings) result[key] = prefs.getString(key, options.first())
        for ((key, default) in booleans) result[key] = prefs.getBoolean(key, default)
        for ((key, default) in integers) result[key] = prefs.getInt(key, default)
        result["navigationBar"] = prefs.getString("navigationBar", null)?.let { encoded ->
            runCatching {
                val json = org.json.JSONObject(encoded)
                json.keys().asSequence().associateWith { json.get(it) }
            }.getOrNull()
        }
        if (!prefs.contains("motion") && result["reduceMotion"] == true) result["motion"] = "reduced"
        if (Build.VERSION.SDK_INT >= 33) {
            val locales = context.getSystemService(LocaleManager::class.java)?.applicationLocales
            result["language"] = if (locales == null || locales.isEmpty) "system" else locales[0].language
        }
        result["systemAccent"] = if (Build.VERSION.SDK_INT >= 31)
            context.getColor(android.R.color.system_accent1_500).toLong() and 0xffffffffL else null
        return result
    }

    fun save(context: Context, key: String?, value: Any?): Boolean {
        if (key == null) return false
        val edit = context.getSharedPreferences(STORE, Context.MODE_PRIVATE).edit()
        when {
            key == "navigationBar" && value is Map<*, *> -> {
                val ranges = mapOf("blur" to 0..100, "opacity" to 0..100,
                    "height" to 70..150, "width" to 50..100, "position" to 0..32)
                val choices = mapOf("style" to setOf("tinted", "frosted"),
                    "strength" to setOf("soft", "balanced", "strong"),
                    "color" to setOf("auto", "light", "dark"))
                val allowed = ranges.keys + choices.keys + setOf("roundEnds", "disableAutoHide")
                if (value.keys.any { it !in allowed } || value["roundEnds"] !is Boolean ||
                    ("disableAutoHide" in value && value["disableAutoHide"] !is Boolean) ||
                    ranges.any { (name, range) -> (value[name] as? Int)?.let { it in range } != true } ||
                    choices.any { (name, options) -> options.none { it == value[name] } }) return false
                edit.putString(key, org.json.JSONObject(value).toString())
            }
            value is Boolean && key in booleans -> edit.putBoolean(key, value)
            value is String && strings[key]?.contains(value) == true -> edit.putString(key, value)
            key == "accentRgb" && value is Int && value in -1..0xffffff -> edit.putInt(key, value)
            key == "galleryColumns" && value is Int && value in 2..5 -> edit.putInt(key, value)
            key == "interfaceScale" && value is Int && value in 85..120 && value % 5 == 0 -> edit.putInt(key, value)
            key == "lastTab" && value is Int && value in 0..1 -> edit.putInt(key, value)
            else -> return false
        }
        if (key == "motion") edit.putBoolean("reduceMotion", value == "reduced" || value == "minimal")
        edit.apply()
        if (key == "language") setLanguage(context, value as String)
        return true
    }

    fun reset(context: Context) {
        removeGalleryKeys(context.getSharedPreferences(STORE, Context.MODE_PRIVATE))
        setLanguage(context, "system")
    }

    internal fun removeGalleryKeys(prefs: android.content.SharedPreferences) {
        val editor = prefs.edit()
        (strings.keys + booleans.keys + integers.keys + setOf("navigationBar", "privateGridColumns")).forEach { editor.remove(it) }
        editor.apply()
    }

    private fun setLanguage(context: Context, language: String) {
        if (Build.VERSION.SDK_INT >= 33) {
            val manager = context.getSystemService(LocaleManager::class.java) ?: return
            val locales = if (language == "en") LocaleList(Locale.ENGLISH) else LocaleList.getEmptyLocaleList()
            if (manager.applicationLocales != locales) manager.applicationLocales = locales
        } else {
            Locale.setDefault(if (language == "en") Locale.ENGLISH else android.content.res.Resources.getSystem().configuration.locales[0])
        }
    }

    fun localized(base: Context): Context {
        if (Build.VERSION.SDK_INT >= 33 ||
            base.getSharedPreferences(STORE, Context.MODE_PRIVATE).getString("language", "system") != "en"
        ) return base
        Locale.setDefault(Locale.ENGLISH)
        return base.createConfigurationContext(Configuration(base.resources.configuration).apply { setLocale(Locale.ENGLISH) })
    }
}
