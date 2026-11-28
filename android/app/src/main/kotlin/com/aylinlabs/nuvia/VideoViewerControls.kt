package com.aylinlabs.nuvia

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import kotlin.math.roundToInt

/** An inset-aware sibling of the pager. Scrub touches stay on this surface. */
internal class VideoViewerControls(
    context: Context,
    private val favorite: ImageButton,
    private val details: ImageButton,
    onPlay: () -> Unit,
    onMute: () -> Unit,
    onSpeed: () -> Unit,
    onOptions: () -> Unit,
    onSeek: (Long) -> Unit,
    onScrubbing: () -> Unit
) : LinearLayout(context) {
    private var duration = -1L
    private var showingVideo: Boolean? = null
    var scrubbing = false
        private set
    private val position = timeLabel()
    private val total = timeLabel()
    private val seek = SeekBar(context).apply {
        max = VIDEO_SEEK_STEPS
        contentDescription = "Seek video"
        progressTintList = ColorStateList.valueOf(Color.WHITE)
        thumbTintList = ColorStateList.valueOf(Color.WHITE)
        setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onStartTrackingTouch(bar: SeekBar) {
                scrubbing = true
                onScrubbing()
            }

            override fun onStopTrackingTouch(bar: SeekBar) {
                scrubbing = false
                if (isEnabled && duration > 0) onSeek(videoPosition(bar.progress, duration))
                onScrubbing()
            }

            override fun onProgressChanged(bar: SeekBar, progress: Int, fromUser: Boolean) {
                if (fromUser && duration > 0) {
                    val target = videoPosition(progress, duration)
                    position.text = videoTime(target)
                    if (!scrubbing) onSeek(target) // Keyboard and accessibility adjustments.
                }
            }
        })
    }
    private val play = icon(R.drawable.viewer_video_play, "Play", onPlay)
    private val mute = icon(R.drawable.viewer_video_volume, "Mute", onMute)
    private val speed = Button(context, null, android.R.attr.borderlessButtonStyle).apply {
        isAllCaps = false
        minWidth = 0
        minimumWidth = 0
        textSize = 14f
        typeface = NuviaVisualTheme.typeface(context)
        setTextColor(Color.WHITE)
        setPadding(dp(8), 0, dp(8), 0)
        setOnClickListener { onSpeed() }
    }
    private val options = icon(R.drawable.viewer_video_options, "Video options", onOptions)
    private val timeline = LinearLayout(context).apply {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        addView(position, LayoutParams(-2, -2))
        addView(seek, LayoutParams(0, dp(48), 1f))
        addView(total, LayoutParams(-2, -2))
    }

    init {
        orientation = VERTICAL
        visibility = GONE
        addView(timeline, LayoutParams(-1, dp(48)))
        addView(LinearLayout(context).apply {
            gravity = Gravity.END or Gravity.CENTER_VERTICAL
            addView(play, LayoutParams(dp(48), dp(48)))
            addView(mute, LayoutParams(dp(48), dp(48)))
            addView(speed, LayoutParams(dp(52), dp(48)))
            addView(options, LayoutParams(dp(48), dp(48)))
            addView(favorite, LayoutParams(dp(48), dp(48)))
            addView(details, LayoutParams(dp(48), dp(48)))
        }, LayoutParams(-1, dp(48)))
    }

    fun render(video: VideoUiState?, visible: Boolean, active: Boolean, hasFavorite: Boolean) {
        visibility = if (visible) VISIBLE else GONE
        val videoPresent = video != null
        if (showingVideo != videoPresent) {
            showingVideo = videoPresent
            isClickable = videoPresent
            setBackgroundColor(if (videoPresent) 0xD9000000.toInt() else Color.TRANSPARENT)
            val videoVisibility = if (videoPresent) VISIBLE else GONE
            for (control in listOf<View>(timeline, play, mute, speed, options)) control.visibility = videoVisibility
        }
        favorite.visibility = if (hasFavorite) VISIBLE else GONE
        details.isEnabled = active
        if (video == null) {
            scrubbing = false
            return
        }
        duration = video.duration
        play.isEnabled = active
        mute.isEnabled = active && video.hasAudio
        speed.isEnabled = active
        options.isEnabled = active
        seek.isEnabled = active && video.canSeek
        val pause = video.wantsPlayback && !video.ended
        val playLabel = if (pause) "Pause" else if (video.ended) "Replay" else "Play"
        if (play.contentDescription != playLabel) {
            play.setImageResource(if (pause) R.drawable.viewer_video_pause else R.drawable.viewer_video_play)
            play.contentDescription = playLabel
        }
        val muteLabel = if (video.muted) "Unmute" else "Mute"
        if (mute.contentDescription != muteLabel) {
            mute.setImageResource(if (video.muted) R.drawable.viewer_video_muted else R.drawable.viewer_video_volume)
            mute.contentDescription = muteLabel
        }
        val speedLabel = videoSpeedLabel(video.speed)
        if (speed.text.toString() != speedLabel) {
            speed.text = speedLabel
            speed.contentDescription = "Playback speed, $speedLabel"
        }
        val durationLabel = videoTime(duration)
        if (total.text.toString() != durationLabel) total.text = durationLabel
        if (!scrubbing) {
            val current = videoTime(video.position)
            if (position.text.toString() != current) position.text = current
            seek.progress = videoProgress(video.position, duration)
        }
    }

    private fun timeLabel() = TextView(context).apply {
        setTextColor(Color.WHITE)
        typeface = Typeface.MONOSPACE
        textSize = 12f
    }

    private fun icon(resource: Int, label: String, onClick: () -> Unit) = ImageButton(context).apply {
        val background = android.util.TypedValue()
        if (context.theme.resolveAttribute(android.R.attr.selectableItemBackgroundBorderless, background, true)) {
            setBackgroundResource(background.resourceId)
        }
        setImageResource(resource)
        imageTintList = ColorStateList.valueOf(Color.WHITE)
        contentDescription = label
        setOnClickListener { onClick() }
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).roundToInt()
}

internal fun videoSpeedLabel(speed: Float) = speed.toString().removeSuffix(".0") + "×"
