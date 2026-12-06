package com.simplecraft.nuvia

import android.content.Context
import org.json.JSONObject

/** Public appearance and playback only. The wire keys are independent of storage and UI labels. */
internal object PublicBackupPreferences {
    private val galleryKeys = setOf(
        "appearance", "density", "gallerySort", "galleryGrouping", "motion", "language",
        "startup", "interfaceFont", "hapticFeedback", "dynamicColor", "showFilenames",
        "showDurations", "showAnimatedBadges", "showHeadings", "galleryColumns", "accentRgb",
        "interfaceScale", "navigationBar",
    )
    private val playerKeys = setOf("autoplay", "repeat", "muted", "speed", "crop", "remember")

    fun capture(context: Context): Map<String, String> = buildMap {
        for ((key, value) in GalleryPreferences.load(context)) {
            if (key !in galleryKeys || value == null) continue
            put(key, if (value is Map<*, *>) JSONObject(value).toString() else value.toString())
        }
        for ((key, value) in PublicViewerOptions(context).values()) {
            if (key in playerKeys) put(playerWireKey(key), value.toString())
        }
    }

    fun validate(values: Map<String, String>): Map<String, Any> = values.mapValues { (key, raw) ->
        val value: Any? = when (key) {
            "galleryColumns", "accentRgb", "interfaceScale" -> raw.toIntOrNull()
            "navigationBar" -> JSONObject(raw).let { json ->
                json.keys().asSequence().associateWith { json.get(it) }
            }
            "hapticFeedback", "dynamicColor", "showFilenames", "showDurations",
            "showAnimatedBadges", "showHeadings" -> raw.toBooleanStrictOrNull()
            in galleryKeys -> raw
            playerWireKey("speed") -> raw.toFloatOrNull()?.takeIf { it in videoSpeeds }
            in playerKeys.map(::playerWireKey) -> raw.toBooleanStrictOrNull()
            else -> null
        }
        require(value != null && (key !in galleryKeys || GalleryPreferences.isValid(key, value)))
        value
    }

    fun apply(context: Context, validated: Map<String, Any>, check: () -> Unit, applied: () -> Unit) {
        val player = PublicViewerOptions(context)
        // Locale goes last as Android can recreate visible Activities when it changes.
        for ((key, value) in validated.entries.sortedBy { it.key == "language" }) {
            check()
            val saved = if (key in galleryKeys) GalleryPreferences.save(context, key, value)
                else player.set(key.removePrefix("player").replaceFirstChar(Char::lowercaseChar), value)
            if (!saved) error("Preference could not be saved")
            applied()
        }
    }

    private fun playerWireKey(key: String) = "player" + key.replaceFirstChar(Char::uppercaseChar)
}
