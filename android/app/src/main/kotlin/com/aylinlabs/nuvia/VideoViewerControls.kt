package com.aylinlabs.nuvia

import android.content.Context
import android.content.res.ColorStateList
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView

/** An inset-aware sibling of the pager. Scrub touches stay on this surface. */
internal class VideoViewerControls(
    context: Context,
    private val favorite: ImageButton? = null,
    private val details: ImageButton? = null,
    private val more: ImageButton? = null,
    private val reducedMotion: Boolean,
    onClose: () -> Unit,
    onFullscreen: () -> Unit,
    onPlay: () -> Unit,
    onMute: () -> Unit,
    onSpeed: () -> Unit,
    onOptions: () -> Unit,
    onRotate: () -> Unit,
    onSeek: (Long) -> Unit,
    onScrubbing: () -> Unit
) : FrameLayout(context) {
    private val chrome = ViewerChrome(context)
    private val title = chrome.caption()
    private val header = chrome.top(chrome.button(R.drawable.viewer_close, "Close viewer", onClose),
        listOfNotNull(favorite, details, more).takeIf { it.isNotEmpty() }?.let { chrome.actionStrip(*it.toTypedArray()) }).apply {
        addView(title, LayoutParams(-2, -2, Gravity.TOP or Gravity.START).apply { topMargin = chrome.touchSize + dp(8) })
    }
    private var duration = -1L
    private var showingVideo: Boolean? = null
    private var hitTargetsVisible = false
    var scrubbing = false
        private set
    private val position = timeLabel()
    private val total = timeLabel()
    private val seek = SeekBar(context).apply {
        max = VIDEO_SEEK_STEPS
        contentDescription = "Seek video"
        progressTintList = ColorStateList.valueOf(chrome.accent)
        thumbTintList = ColorStateList.valueOf(chrome.accent)
        progressBackgroundTintList = ColorStateList.valueOf(0xff777c87.toInt())
        setPaddingRelative(dp(10), 0, dp(10), 0)
        setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onStartTrackingTouch(bar: SeekBar) {
                scrubbing = true
                parent.requestDisallowInterceptTouchEvent(true)
                onScrubbing()
            }

            override fun onStopTrackingTouch(bar: SeekBar) {
                scrubbing = false
                parent.requestDisallowInterceptTouchEvent(false)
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
    private val play = chrome.button(R.drawable.viewer_video_play, "Play", onPlay)
    private val mute = chrome.button(R.drawable.viewer_video_volume, "Mute", onMute)
    private val speed = Button(context, null, android.R.attr.borderlessButtonStyle).apply {
        isAllCaps = false
        minWidth = chrome.touchSize
        minimumWidth = chrome.touchSize
        textSize = 14f * chrome.factor
        typeface = NuviaVisualTheme.typeface(context)
        setTextColor(chrome.ink)
        background = chrome.touch()
        maxLines = 1
        setPadding(dp(8), 0, dp(8), 0)
        setOnClickListener { onSpeed() }
    }
    private val options = chrome.button(R.drawable.viewer_video_options, "Video options", onOptions)
    private val fullscreen = chrome.button(R.drawable.viewer_fullscreen, "Fullscreen", onFullscreen)
    private val rotate = chrome.button(R.drawable.viewer_video_rotate, "Rotate video", onRotate)
    val speedAnchor: View get() = if (compact) options else speed
    val optionsAnchor: View get() = options
    var compact = false
        private set
    private val transport = LinearLayout(context).apply {
        gravity = Gravity.CENTER_VERTICAL
        background = chrome.panel(34)
        val edge = chrome.touchSize
        addView(mute, LinearLayout.LayoutParams(edge, edge))
        addView(speed, LinearLayout.LayoutParams(edge, edge))
        addView(play, LinearLayout.LayoutParams(edge, edge).apply { marginEnd = dp(3) })
        addView(rotate, LinearLayout.LayoutParams(edge, edge))
        addView(options, LinearLayout.LayoutParams(edge, edge))
        addView(fullscreen, LinearLayout.LayoutParams(edge, edge))
    }
    private val rail = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER_HORIZONTAL
        addView(LinearLayout(context).apply {
            gravity = Gravity.CENTER_VERTICAL
            background = chrome.panel(32)
            setPadding(dp(12), 0, dp(12), 0)
            addView(position, LinearLayout.LayoutParams(-2, -2))
            addView(seek, LinearLayout.LayoutParams(0, chrome.touchSize, 1f))
            addView(total, LinearLayout.LayoutParams(-2, -2))
        }, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(6) })
        addView(transport, LinearLayout.LayoutParams(-2, -2))
        visibility = GONE
    }

    init {
        play.background = chrome.touch(radius = 40, fill = 0xffdbe0e7.toInt())
        play.imageTintList = ColorStateList.valueOf(0xff1b2028.toInt())
        addView(header, LayoutParams(-1, -2, Gravity.TOP or Gravity.CENTER_HORIZONTAL))
        addView(rail, LayoutParams(-1, -2, Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL).apply { bottomMargin = dp(4) })
        visibility = GONE
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.getSize(widthMeasureSpec) - paddingLeft - paddingRight
        val railWidth = width.coerceIn(0, dp(380))
        val narrow = railWidth < chrome.touchSize * 6 + dp(3)
        if (narrow != compact) {
            compact = narrow
            speed.visibility = if (narrow) GONE else VISIBLE
            fullscreen.visibility = if (narrow) GONE else VISIBLE
        }
        if (rail.layoutParams.width != railWidth) rail.layoutParams.width = railWidth
        super.onMeasure(widthMeasureSpec, heightMeasureSpec)
    }

    fun caption(name: String?, position: String?) {
        val value = listOfNotNull(name, position).joinToString("  ·  ")
        if (title.text.toString() != value) title.text = value
        title.visibility = if (value.isNotEmpty()) VISIBLE else GONE
    }

    fun render(video: VideoUiState?, visible: Boolean, active: Boolean, hasFavorite: Boolean, hasManagement: Boolean = hasFavorite) {
        hitTargetsVisible = visible
        revealViewerChrome(visible, reducedMotion)
        val videoPresent = video != null
        if (showingVideo != videoPresent) {
            showingVideo = videoPresent
            rail.visibility = if (videoPresent) VISIBLE else GONE
        }
        favorite?.visibility = if (hasFavorite) VISIBLE else GONE
        details?.isEnabled = active
        more?.isEnabled = active && hasManagement
        if (!visible || video == null) scrubbing = false
        if (video == null) return
        duration = video.duration
        play.isEnabled = active
        mute.isEnabled = active && video.hasAudio
        speed.isEnabled = active
        options.isEnabled = active
        rotate.isEnabled = active
        androidx.core.view.ViewCompat.setStateDescription(rotate, video.rotation.label)
        seek.isEnabled = active && video.canSeek
        val pause = video.wantsPlayback && !video.ended
        val playLabel = if (pause) "Pause" else if (video.ended) "Replay" else "Play"
        if (play.contentDescription != playLabel) {
            play.setImageResource(if (pause) R.drawable.viewer_video_pause else R.drawable.viewer_video_play)
            play.contentDescription = playLabel
            play.tooltipText = playLabel
            feedback(play, visible)
        }
        val muteLabel = if (video.muted) "Unmute" else "Mute"
        if (mute.contentDescription != muteLabel) {
            mute.setImageResource(if (video.muted) R.drawable.viewer_video_muted else R.drawable.viewer_video_volume)
            mute.contentDescription = muteLabel
            mute.tooltipText = muteLabel
            feedback(mute, visible)
        }
        val speedLabel = videoSpeedLabel(video.speed)
        if (speed.text.toString() != speedLabel) {
            speed.text = speedLabel
            speed.contentDescription = "Playback speed, $speedLabel"
            feedback(speed, visible)
        }
        val durationLabel = videoTime(duration)
        if (total.text.toString() != durationLabel) total.text = durationLabel
        if (!scrubbing) {
            val current = videoTime(video.position)
            if (position.text.toString() != current) position.text = current
            val progress = videoProgress(video.position, duration)
            if (seek.progress != progress) seek.progress = progress
        }
    }

    private fun feedback(view: View, visible: Boolean) {
        if (!visible || reducedMotion || !isAttachedToWindow) return
        view.animate().cancel()
        view.scaleX = .94f
        view.scaleY = .94f
        view.animate().scaleX(1f).scaleY(1f).setDuration(ViewerMotion.TOUCH).start()
    }

    override fun dispatchTouchEvent(event: android.view.MotionEvent): Boolean =
        hitTargetsVisible && super.dispatchTouchEvent(event)

    override fun onDetachedFromWindow() {
        for (view in listOf(play, mute, speed)) {
            view.animate().cancel()
            view.scaleX = 1f
            view.scaleY = 1f
        }
        animate().cancel()
        super.onDetachedFromWindow()
    }

    private fun timeLabel() = chrome.label("", 12f, true).apply {
        setTextColor(chrome.secondary)
        fontFeatureSettings = "tnum"
        maxLines = 1
    }

    private fun dp(value: Int) = chrome.dp(value)
}

internal fun videoSpeedLabel(speed: Float) = speed.toString().removeSuffix(".0") + "×"
