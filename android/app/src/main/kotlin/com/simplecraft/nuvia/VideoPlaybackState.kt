package com.simplecraft.nuvia

import android.os.Bundle
import java.util.Locale
import kotlin.math.roundToLong

internal enum class VideoFit(val label: Int) {
    FIT(R.string.player_fit), CROP(R.string.player_crop), STRETCH(R.string.player_stretch)
}

internal val videoSpeeds = listOf(.5f, .75f, 1f, 1.25f, 1.5f, 2f)

internal data class VideoPlaybackState(
    val position: Long = 0L,
    val speed: Float = 1f,
    val muted: Boolean = false,
    val fit: VideoFit = VideoFit.FIT,
    val audio: String? = null,
    val subtitles: String? = null,
    val rotation: VideoRotation = VideoRotation.ORIGINAL,
    val ratio: VideoRatio? = null,
    val repeating: Boolean? = null,
) {
    fun bundle() = Bundle().apply {
        putLong("position", position)
        putFloat("speed", speed)
        putBoolean("muted", muted)
        putString("fit", fit.name)
        putString("audio", audio)
        putString("subtitles", subtitles)
        putString("rotation", rotation.name)
        ratio?.let { putDouble("ratioWidth", it.width); putDouble("ratioHeight", it.height) }
        repeating?.let { putBoolean("repeating", it) }
    }

    companion object {
        fun restore(bundle: Bundle?): VideoPlaybackState {
            if (bundle == null) return VideoPlaybackState()
            return VideoPlaybackState(
                position = bundle.getLong("position").coerceAtLeast(0),
                speed = bundle.getFloat("speed", 1f).takeIf { it in videoSpeeds } ?: 1f,
                muted = bundle.getBoolean("muted"),
                fit = VideoFit.values().firstOrNull { it.name == bundle.getString("fit") } ?: VideoFit.FIT,
                audio = bundle.getString("audio"),
                subtitles = bundle.getString("subtitles"),
                rotation = VideoRotation.entries.firstOrNull { it.name == bundle.getString("rotation") }
                    ?: VideoRotation.ORIGINAL,
                ratio = VideoRatio.valid(bundle.getDouble("ratioWidth"), bundle.getDouble("ratioHeight")),
                repeating = if (bundle.containsKey("repeating")) bundle.getBoolean("repeating") else null,
            )
        }
    }
}

internal const val VIDEO_SEEK_STEPS = 1000
internal const val VIDEO_JUMP_MS = 10_000L

internal fun videoProgress(position: Long, duration: Long): Int =
    if (duration <= 0) 0 else
        (position.coerceIn(0L, duration).toDouble() * VIDEO_SEEK_STEPS / duration).roundToLong().toInt()

internal fun videoPosition(progress: Int, duration: Long): Long =
    if (duration <= 0) 0L else (progress.coerceIn(0, VIDEO_SEEK_STEPS).toDouble() / VIDEO_SEEK_STEPS * duration).roundToLong()

internal fun videoJump(x: Float): Long = when {
    x >= 0f && x < .43f -> -VIDEO_JUMP_MS
    x > .57f && x <= 1f -> VIDEO_JUMP_MS
    else -> 0L
}

internal fun videoTime(position: Long): String {
    if (position < 0) return "–:––"
    val seconds = position / 1000
    return if (seconds >= 3600) {
        String.format(Locale.getDefault(), "%d:%02d:%02d", seconds / 3600, seconds / 60 % 60, seconds % 60)
    } else String.format(Locale.getDefault(), "%d:%02d", seconds / 60, seconds % 60)
}
