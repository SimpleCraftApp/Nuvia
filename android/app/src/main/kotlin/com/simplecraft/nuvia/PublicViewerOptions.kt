package com.simplecraft.nuvia

import android.content.Context
import java.security.MessageDigest

/** Public gallery preferences only. No private playback positions or vault identifiers enter this store. */
internal class PublicViewerOptions(context: Context) {
    private val options = context.getSharedPreferences("public_viewer_options", Context.MODE_PRIVATE)
    private val positions = context.getSharedPreferences("public_video_bookmarks", Context.MODE_PRIVATE)
    val autoplay get() = options.getBoolean("autoplay", false)
    val repeat get() = options.getBoolean("repeat", false)
    val sanitizeShare get() = options.getBoolean("sanitizeShare", false)
    val rememberPositions get() = options.getBoolean("remember", false)

    fun defaults() = VideoPlaybackState(
        speed = options.getFloat("speed", 1f).takeIf { it in videoSpeeds } ?: 1f,
        muted = options.getBoolean("muted", false),
        fit = if (options.getBoolean("crop", false)) VideoFit.CROP else VideoFit.FIT
    )

    fun values(): Map<String, Any> {
        val state = defaults()
        return mapOf("autoplay" to autoplay, "repeat" to repeat, "muted" to state.muted,
            "speed" to state.speed.toDouble(), "crop" to (state.fit == VideoFit.CROP),
            "remember" to rememberPositions, "sanitizeShare" to sanitizeShare)
    }

    fun set(key: String?, value: Any?): Boolean {
        val edit = options.edit()
        when (key) {
            "speed" -> {
                val speed = (value as? Number)?.toFloat()?.takeIf { it in videoSpeeds } ?: return false
                edit.putFloat(key, speed)
            }
            "autoplay", "repeat", "muted", "crop", "remember", "sanitizeShare" -> {
                if (value !is Boolean) return false
                edit.putBoolean(key, value)
                if (key == "remember" && !value) positions.edit().clear().apply()
            }
            else -> return false
        }
        edit.apply()
        return true
    }

    private fun bookmarkKey(identity: FavoriteIdentity?): String? {
        if (identity == null || (identity.added == null && identity.generation == null)) return null
        val bytes = "${identity.uri}|${identity.added}|${identity.generation}".toByteArray(Charsets.UTF_8)
        return android.util.Base64.encodeToString(MessageDigest.getInstance("SHA-256").digest(bytes),
            android.util.Base64.NO_WRAP or android.util.Base64.URL_SAFE)
    }

    fun position(identity: FavoriteIdentity?): Long {
        if (!rememberPositions) return 0
        val key = bookmarkKey(identity) ?: return 0
        return positions.getLong(key, 0L)
    }

    fun save(identity: FavoriteIdentity?, position: Long) {
        if (!rememberPositions) return
        val key = bookmarkKey(identity) ?: return
        val recent = positions.getString("recent", "").orEmpty().split(' ').filter { it.isNotEmpty() && it != key }
        val ordered = if (position > 0) listOf(key) + recent else recent
        positions.edit().apply {
            if (position > 0) putLong(key, position) else remove(key)
            ordered.drop(100).forEach { remove(it) }
            putString("recent", ordered.take(100).joinToString(" "))
        }.apply()
    }
}
