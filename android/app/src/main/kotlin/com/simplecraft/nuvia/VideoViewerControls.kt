package com.simplecraft.nuvia

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.text.TextUtils
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.widget.Button
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView

/** Resizes chrome around the same player and rendering surface. */
internal class VideoViewerControls(
    context: Context,
    private val favorite: ImageButton? = null,
    private val details: ImageButton? = null,
    private val more: ImageButton? = null,
    private val reducedMotion: Boolean,
    onClose: () -> Unit,
    onPlay: () -> Unit,
    onMute: () -> Unit,
    onSpeed: () -> Unit,
    onOptions: () -> Unit,
    onOrientation: () -> Unit,
    onSeek: (Long) -> Unit,
    onScrubbing: () -> Unit,
    onPage: (PageDirection) -> Unit = {},
    onLock: (Boolean) -> Unit = {},
    onAudio: (() -> Unit)? = null,
    onSubtitles: (() -> Unit)? = null,
    onAspect: () -> Unit = {},
    onRepeat: () -> Unit = {},
    onJump: (Long) -> Unit = {},
    pageKind: String = "media",
) : FrameLayout(context) {
    private val chrome = ViewerChrome(context)
    private val title = chrome.label("", 15f, true).apply {
        maxLines = 1
        ellipsize = TextUtils.TruncateAt.END
    }
    private val info = chrome.label("", 12f).apply {
        setTextColor(chrome.secondary)
        maxLines = 1
        ellipsize = TextUtils.TruncateAt.END
    }

    private fun glyphButton(glyph: VaultGlyph, label: String, action: () -> Unit) =
        chrome.button(R.drawable.viewer_more, label, action).apply {
            setImageDrawable(glyph.drawable(dp(20)))
            if (glyph == VaultGlyph.BACK && resources.configuration.layoutDirection == LAYOUT_DIRECTION_RTL) {
                scaleX = -1f
            }
        }

    private val audio = onAudio?.let { chrome.button(R.drawable.viewer_video_volume, context.getString(R.string.text_audio_tracks), it) }
    private val subtitles = onSubtitles?.let { glyphButton(VaultGlyph.SUBTITLES, context.getString(R.string.text_subtitles), it) }
    private val header = LinearLayout(context).apply {
        gravity = Gravity.CENTER_VERTICAL
        setPadding(dp(2), dp(3), dp(2), dp(9))
        background = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, intArrayOf(0xe6000000.toInt(), 0x84000000.toInt(), Color.TRANSPARENT))
        addView(glyphButton(VaultGlyph.BACK, context.getString(R.string.text_close_viewer), onClose), LinearLayout.LayoutParams(chrome.touchSize, chrome.touchSize))
        addView(LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPaddingRelative(dp(4), 0, dp(6), 0)
            addView(title)
            addView(info)
        }, LinearLayout.LayoutParams(0, -2, 1f))
        for (button in listOfNotNull(favorite, details, audio, subtitles, more)) {
            addView(button, LinearLayout.LayoutParams(chrome.touchSize, chrome.touchSize))
        }
    }
    private var duration = -1L
    private var videoPresent = false
    private var hitTargetsVisible = false
    var scrubbing = false
        private set
    private val position = timeLabel()
    private val total = timeLabel()
    private var seekCancelled = false
    private val seek = SeekBar(context).apply {
        max = VIDEO_SEEK_STEPS
        contentDescription = context.getString(R.string.text_seek_video)
        progressTintList = ColorStateList.valueOf(chrome.accent)
        thumbTintList = ColorStateList.valueOf(chrome.accent)
        progressBackgroundTintList = ColorStateList.valueOf(0xff777c87.toInt())
        setPaddingRelative(dp(10), 0, dp(10), 0)
        setOnTouchListener { _, event ->
            if (event.actionMasked == MotionEvent.ACTION_DOWN) seekCancelled = false
            if (event.actionMasked == MotionEvent.ACTION_CANCEL) seekCancelled = true
            false
        }
        setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onStartTrackingTouch(bar: SeekBar) {
                scrubbing = true
                parent.requestDisallowInterceptTouchEvent(true)
                onScrubbing()
            }

            override fun onStopTrackingTouch(bar: SeekBar) {
                scrubbing = false
                parent.requestDisallowInterceptTouchEvent(false)
                if (!seekCancelled && isEnabled && duration > 0) onSeek(videoPosition(bar.progress, duration))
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
    private val play = chrome.button(R.drawable.viewer_video_play, context.getString(R.string.text_play), onPlay)
    private val mute = chrome.button(R.drawable.viewer_video_volume, context.getString(R.string.text_mute), onMute)
    private val speed = Button(context, null, android.R.attr.borderlessButtonStyle).apply {
        isAllCaps = false
        minWidth = chrome.touchSize
        minimumWidth = chrome.touchSize
        textSize = 14f * chrome.factor
        typeface = NuviaVisualTheme.typeface(context, 700)
        setTextColor(chrome.ink)
        background = chrome.touch()
        maxLines = 1
        setPadding(dp(4), 0, dp(4), 0)
        setOnClickListener { onSpeed() }
    }
    private val lock = glyphButton(VaultGlyph.LOCK, context.getString(R.string.text_lock_playback_controls)) { onLock(true) }
    private val unlock = PlaybackUnlock(context, chrome, reducedMotion) { onLock(false) }.apply { visibility = GONE }
    private val previous = glyphButton(VaultGlyph.PREVIOUS, context.getString(if (pageKind == "video") R.string.previous_video else R.string.previous_media)) { onPage(PageDirection.PREVIOUS) }
    private val next = glyphButton(VaultGlyph.NEXT, context.getString(if (pageKind == "video") R.string.next_video else R.string.next_media)) { onPage(PageDirection.NEXT) }
    private val rewind = glyphButton(VaultGlyph.REWIND, context.getString(R.string.text_rewind_10_seconds)) { onJump(-VIDEO_JUMP_MS) }
    private val forward = glyphButton(VaultGlyph.FORWARD, context.getString(R.string.text_forward_10_seconds)) { onJump(VIDEO_JUMP_MS) }
    private val aspect = glyphButton(VaultGlyph.ASPECT, context.getString(R.string.text_aspect_ratio), onAspect)
    private val repeat = glyphButton(VaultGlyph.REPEAT, context.getString(R.string.text_repeat_video), onRepeat)
    private val orientation = glyphButton(VaultGlyph.SCREEN_LANDSCAPE, context.getString(R.string.text_switch_to_landscape), onOrientation)
    private var orientationTarget: ViewerScreen? = null

    private fun updateOrientationAction() {
        val target = ViewerScreen.opposite(resources.configuration.orientation)
        val enabled = (context as? android.app.Activity)?.viewerCanRequestOrientation() != false
        if (orientationTarget != target) {
            orientationTarget = target
            val glyph = if (target == ViewerScreen.PORTRAIT) VaultGlyph.SCREEN_PORTRAIT else VaultGlyph.SCREEN_LANDSCAPE
            orientation.setImageDrawable(glyph.drawable(dp(20)))
            orientation.contentDescription = context.getString(target.actionLabel)
            orientation.tooltipText = context.getString(target.actionLabel)
        }
        orientation.visibility = if (enabled) VISIBLE else GONE
    }
    private val options = chrome.button(R.drawable.viewer_video_options, context.getString(R.string.copy_video_options), onOptions)
    val speedAnchor: View get() = speed
    val optionsAnchor: View get() = options
    val aspectAnchor: View get() = aspect
    var directTracks = false
        private set

    private val centerTransport = LinearLayout(context).apply {
        layoutDirection = LAYOUT_DIRECTION_LTR
        gravity = Gravity.CENTER
        val edge = chrome.touchSize
        val emphasis = edge + dp(5)
        addView(previous, LinearLayout.LayoutParams(edge, edge))
        addView(rewind, LinearLayout.LayoutParams(edge, edge))
        addView(play, LinearLayout.LayoutParams(emphasis, emphasis).apply {
            marginStart = dp(3)
            marginEnd = dp(3)
        })
        addView(forward, LinearLayout.LayoutParams(edge, edge))
        addView(next, LinearLayout.LayoutParams(edge, edge))
    }

    private val transportScroll = android.widget.HorizontalScrollView(context).apply {
        // The initial photo render has videoPresent == false, so no transition runs.
        visibility = GONE
        layoutDirection = LAYOUT_DIRECTION_LTR
        isHorizontalScrollBarEnabled = false
        overScrollMode = OVER_SCROLL_NEVER
        addView(centerTransport, FrameLayout.LayoutParams(-2, -2))
    }

    private val tools = object : FrameLayout(context) {
        private val items = listOf(mute, speed, aspect, repeat, lock, orientation, options)
        var spread = false
        init { items.forEach { addView(it, LayoutParams(chrome.touchSize, chrome.touchSize)) } }

        override fun onMeasure(widthSpec: Int, heightSpec: Int) {
            val width = MeasureSpec.getSize(widthSpec)
            val edge = chrome.touchSize
            val shown = items.filter { it.visibility != GONE }
            val columns = (width / edge).coerceIn(1, items.size)
            val rows = (shown.size + columns - 1) / columns
            val match = MeasureSpec.makeMeasureSpec(edge, MeasureSpec.EXACTLY)
            shown.forEach { it.measure(match, match) }
            setMeasuredDimension(width, rows * edge)
        }

        override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
            val edge = chrome.touchSize
            val shown = items.filter { it.visibility != GONE }
            val columns = (width / edge).coerceIn(1, shown.size.coerceAtLeast(1))
            shown.forEachIndexed { index, tool ->
                val row = index / columns
                val col = index % columns
                val count = minOf(columns, shown.size - row * columns)
                val start = (width - count * edge) / 2
                val logical = if (spread && columns == shown.size && index >= 3)
                    width - (shown.size - index) * edge else if (spread && columns == shown.size) col * edge
                    else start + col * edge
                val x = if (layoutDirection == LAYOUT_DIRECTION_RTL) width - logical - edge else logical
                tool.layout(x, row * edge, x + edge, (row + 1) * edge)
            }
        }
    }

    private val rail = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(10), dp(12), dp(10), dp(6))
        background = GradientDrawable(GradientDrawable.Orientation.BOTTOM_TOP, intArrayOf(0xec000000.toInt(), 0xb4000000.toInt(), Color.TRANSPARENT))
        addView(tools, LinearLayout.LayoutParams(-1, -2))
        addView(LinearLayout(context).apply {
            // Seek time always increases from the elapsed label on the left.
            layoutDirection = LAYOUT_DIRECTION_LTR
            gravity = Gravity.CENTER_VERTICAL
            addView(position, LinearLayout.LayoutParams(-2, -2))
            addView(seek, LinearLayout.LayoutParams(0, chrome.touchSize, 1f))
            addView(total, LinearLayout.LayoutParams(-2, -2))
        }, LinearLayout.LayoutParams(-1, -2))
        visibility = GONE
    }

    init {
        play.background = chrome.touch(radius = 36, fill = 0xffdbe0e7.toInt())
        play.imageTintList = ColorStateList.valueOf(0xff1b2028.toInt())
        addView(header, LayoutParams(-1, -2, Gravity.TOP))
        addView(rail, LayoutParams(-1, -2, Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL))
        addView(transportScroll, LayoutParams(-2, -2, Gravity.CENTER))
        addView(unlock, LayoutParams(dp(248), chrome.touchSize + dp(8), Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL)
            .apply { bottomMargin = dp(20) })
        visibility = GONE
    }

    override fun onConfigurationChanged(newConfig: android.content.res.Configuration) {
        super.onConfigurationChanged(newConfig)
        updateOrientationAction()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        updateOrientationAction()
        val width = (MeasureSpec.getSize(widthMeasureSpec) - paddingLeft - paddingRight).coerceAtLeast(0)
        val height = MeasureSpec.getSize(heightMeasureSpec) - paddingTop - paddingBottom
        val landscape = width > height && width >= dp(430)
        directTracks = landscape && width >= chrome.touchSize * 6 + dp(130)
        audio?.visibility = if (directTracks && videoPresent) VISIBLE else GONE
        subtitles?.visibility = if (directTracks && videoPresent) VISIBLE else GONE
        val compactTransport = width < chrome.touchSize * 5 + dp(11)
        previous.visibility = if (compactTransport && !previous.isEnabled) GONE else VISIBLE
        next.visibility = if (compactTransport && !next.isEnabled) GONE else VISIBLE
        val gaps = if (compactTransport) 0 else dp(3)
        val minimumEdge = (48 * resources.displayMetrics.density).toInt()
        val buttonEdge = if (compactTransport) (width / 5).coerceIn(minimumEdge, chrome.touchSize) else chrome.touchSize
        for (button in listOf(previous, rewind, forward, next)) {
            button.layoutParams.width = buttonEdge
            button.layoutParams.height = buttonEdge
        }
        (play.layoutParams as LinearLayout.LayoutParams).apply {
            this.width = buttonEdge + if (compactTransport) 0 else dp(5)
            this.height = this.width
            marginStart = gaps
            marginEnd = gaps
        }
        tools.spread = landscape
        rail.layoutParams.width = width.coerceAtMost(dp(1050))
        unlock.layoutParams.width = width.coerceAtMost(dp(248))
        super.onMeasure(widthMeasureSpec, heightMeasureSpec)
        val slots = transportScroll.layoutParams as LayoutParams
        slots.gravity = if (landscape || height < dp(520)) Gravity.CENTER else Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
        slots.bottomMargin = if (slots.gravity == Gravity.CENTER) 0 else rail.measuredHeight + dp(18)
    }

    fun caption(name: String?, position: String?) {
        if (title.text.toString() != name.orEmpty()) title.text = name.orEmpty()
        title.visibility = if (name.isNullOrEmpty()) GONE else VISIBLE
        if (info.text.toString() != position.orEmpty()) info.text = position.orEmpty()
        info.visibility = if (position.isNullOrEmpty()) GONE else VISIBLE
    }

    fun render(
        video: VideoUiState?, visible: Boolean, active: Boolean, hasFavorite: Boolean,
        hasManagement: Boolean = hasFavorite, locked: Boolean = false, showUnlock: Boolean = false,
        hasPrevious: Boolean = false, hasNext: Boolean = false, hasDetails: Boolean = true,
    ) {
        val ordinary = visible && !locked
        val unlocking = active && video != null && locked && showUnlock
        hitTargetsVisible = ordinary || unlocking
        val unlockVisibility = if (unlocking) VISIBLE else GONE
        if (unlock.visibility != unlockVisibility) {
            unlock.reset(animate = false)
            unlock.visibility = unlockVisibility
        }
        header.visibility = if (locked) GONE else VISIBLE
        val present = video != null && !locked
        if (videoPresent != present) {
            videoPresent = present
            rail.visibility = if (present) VISIBLE else GONE
            transportScroll.visibility = if (present) VISIBLE else GONE
            requestLayout()
        }
        revealViewerChrome(ordinary || unlocking, reducedMotion)
        previous.isEnabled = present && active && hasPrevious
        next.isEnabled = present && active && hasNext
        lock.isEnabled = active
        details?.visibility = if (hasDetails) VISIBLE else GONE
        favorite?.visibility = if (hasFavorite) VISIBLE else GONE
        details?.isEnabled = active
        more?.visibility = if (hasManagement) VISIBLE else GONE
        more?.isEnabled = active && hasManagement
        if (!ordinary || video == null) scrubbing = false
        if (video == null) return
        duration = video.duration
        play.isEnabled = active
        mute.isEnabled = active && video.hasAudio
        speed.isEnabled = active
        options.isEnabled = active
        orientation.isEnabled = active
        updateOrientationAction()
        aspect.isEnabled = active
        repeat.isEnabled = active
        rewind.isEnabled = active && video.canSeek
        forward.isEnabled = active && video.canSeek
        seek.isEnabled = active && video.canSeek
        if (repeat.isSelected != video.repeating) {
            repeat.isSelected = video.repeating
            repeat.imageTintList = ColorStateList.valueOf(if (video.repeating) chrome.accent else chrome.ink)
            androidx.core.view.ViewCompat.setStateDescription(repeat, if (video.repeating) context.getString(R.string.text_on) else context.getString(R.string.text_off))
        }
        val pause = video.wantsPlayback && !video.ended
        val playLabel = if (pause) context.getString(R.string.text_pause) else if (video.ended) context.getString(R.string.text_replay) else context.getString(R.string.text_play)
        if (play.contentDescription != playLabel) {
            play.setImageResource(if (pause) R.drawable.viewer_video_pause else R.drawable.viewer_video_play)
            play.contentDescription = playLabel
            play.tooltipText = playLabel
            feedback(play, visible)
        }
        val muteLabel = if (video.muted) context.getString(R.string.text_unmute) else context.getString(R.string.text_mute)
        if (mute.contentDescription != muteLabel) {
            mute.setImageResource(if (video.muted) R.drawable.viewer_video_muted else R.drawable.viewer_video_volume)
            mute.contentDescription = muteLabel
            mute.tooltipText = muteLabel
            feedback(mute, visible)
        }
        val speedLabel = videoSpeedLabel(video.speed)
        if (speed.text.toString() != speedLabel) {
            speed.text = speedLabel
            speed.contentDescription = context.getString(R.string.playback_speed_description, speedLabel)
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

    fun hasKeyboardFocus(): Boolean = !isInTouchMode && hasFocus()

    override fun dispatchTouchEvent(event: android.view.MotionEvent): Boolean =
        hitTargetsVisible && super.dispatchTouchEvent(event)

    override fun onDetachedFromWindow() {
        for (view in listOf(play, mute, speed, repeat)) {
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
