package com.simplecraft.nuvia

import android.content.Context
import android.net.Uri
import android.os.Handler
import android.os.Looper
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.ContentDataSource
import androidx.media3.datasource.DataSource
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.mediacodec.MediaCodecSelector
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import java.util.Locale

/** Local sources need a short read-ahead window. Decoder and GPU buffers are separate. */
@UnstableApi
internal fun localVideoBuffer(wallpaper: Boolean = false): androidx.media3.exoplayer.DefaultLoadControl =
    androidx.media3.exoplayer.DefaultLoadControl.Builder()
        .setBufferDurationsMs(1_500, if (wallpaper) 5_000 else 12_000, 450, 900)
        .setTargetBufferBytes((if (wallpaper) 10 else 24) * 1024 * 1024)
        .setPrioritizeTimeOverSizeThresholds(false)
        .build()

internal data class VideoUiState(
    val position: Long,
    val duration: Long,
    val playing: Boolean,
    val wantsPlayback: Boolean,
    val ended: Boolean,
    val buffering: Boolean,
    val canSeek: Boolean,
    val hasAudio: Boolean,
    val muted: Boolean,
    val speed: Float,
    val rotation: VideoRotation = VideoRotation.ORIGINAL,
    val repeating: Boolean = false
)

internal data class VideoTrack(val key: String, val label: String, val group: Tracks.Group, val index: Int)

/** Owns a single progressive, content-only Media3 session and its rendering surface. Main thread only. */
@UnstableApi
internal class LocalVideoPlayer(
    private val strings: Context,
    initial: VideoPlaybackState,
    repeat: Boolean,
    autoplay: Boolean,
    private val onChanged: () -> Unit,
    private val onFirstFrame: () -> Unit,
    private val onFailure: (String) -> Unit,
    private val onSidecarFailure: () -> Unit = {},
) : AutoCloseable {
    private val unavailable get() = strings.getString(R.string.text_this_item_is_unavailable_or_unsupported_on_this)
    private val main = Handler(Looper.getMainLooper())
    private val app = strings.applicationContext
    val view = RotatingVideoSurface(strings)
    private val launchPlayback = VideoAutoplay(autoplay)
    private val selector = DefaultTrackSelector(app).apply {
        setParameters(buildUponParameters()
            .setExceedRendererCapabilitiesIfNecessary(false)
            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true))
    }
    private val renderers = DefaultRenderersFactory(app)
        .setEnableDecoderFallback(false)
        .setMediaCodecSelector { mime, secure, tunneling ->
            val codecs = MediaCodecSelector.DEFAULT.getDecoderInfos(mime, secure, tunneling)
            if (mime.startsWith("video/")) codecs.sortedByDescending { it.hardwareAccelerated } else codecs
        }
    private val player = ExoPlayer.Builder(app, renderers)
        .setTrackSelector(selector)
        .setLoadControl(localVideoBuffer())
        .setMediaSourceFactory(DefaultMediaSourceFactory(DataSource.Factory { ContentDataSource(app) }))
        .build()
    private val playerMemory = PlayerMemory.attach(player, MemoryResource.PUBLIC_PLAYER)

    private var settings = initial
    private var mediaUri: Uri? = null
    var sidecar: SidecarSubtitle? = null
        private set
    private var selectSidecar = false
    private var resumeAfterPreparation = false
    private var activeDecoder: String? = null
    val decoderName get() = activeDecoder
    private val decoderListener = object : androidx.media3.exoplayer.analytics.AnalyticsListener {
        override fun onVideoDecoderInitialized(
            eventTime: androidx.media3.exoplayer.analytics.AnalyticsListener.EventTime,
            decoderName: String, initializedTimestampMs: Long, initializationDurationMs: Long,
        ) {
            activeDecoder = decoderName
            onChanged()
        }

        override fun onVideoDecoderReleased(
            eventTime: androidx.media3.exoplayer.analytics.AnalyticsListener.EventTime, decoderName: String,
        ) {
            if (activeDecoder == decoderName) activeDecoder = null
        }
    }
    private var foreground = false
    private var started = false
    private var closed = false
    private var failed = false
    private var firstFrame = false
    private var watchdogPending = false
    private var subtitlesAboveControls: Boolean? = null
    private val watchdog = Runnable {
        watchdogPending = false
        if (foreground && !closed && waitingForVideo()) fail(strings.getString(R.string.text_playback_stalled_try_again))
    }
    private val listener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            if (closed || failed) return
            if (player.playbackState == Player.STATE_READY && !player.currentTracks.isEmpty &&
                !player.currentTracks.isTypeSelected(C.TRACK_TYPE_VIDEO)) {
                fail(unavailable)
                return
            }
            if (events.contains(Player.EVENT_TRACKS_CHANGED)) {
                if (selectSidecar) {
                    val chosen = tracks(C.TRACK_TYPE_TEXT).firstOrNull {
                        it.group.getTrackFormat(it.index).id == SidecarSubtitle.TRACK_ID ||
                            it.group.getTrackFormat(it.index).label == sidecar?.name
                    }
                    if (chosen != null) {
                        selectSidecar = false
                        settings = settings.copy(subtitles = chosen.key)
                    }
                }
                applyTracks()
            }
            fulfillAutoplay()
            if (resumeAfterPreparation && foreground && player.playbackState == Player.STATE_READY) {
                resumeAfterPreparation = false
                player.play()
            }
            view.keepScreenOn = foreground && player.playWhenReady &&
                player.playbackState in Player.STATE_BUFFERING..Player.STATE_READY
            updateWatchdog()
            onChanged()
        }

        override fun onRenderedFirstFrame() {
            if (closed || failed) return
            firstFrame = true
            onFirstFrame()
            updateWatchdog()
            onChanged()
        }

        override fun onPlayerError(error: PlaybackException) {
            if (sidecar != null) {
                changeSidecar(null, resumeAfterPreparation || player.playWhenReady)
                onSidecarFailure()
                return
            }
            fail(when (error.errorCode) {
                PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND, PlaybackException.ERROR_CODE_IO_NO_PERMISSION ->
                    strings.getString(R.string.text_this_video_is_no_longer_accessible)
                PlaybackException.ERROR_CODE_DECODER_INIT_FAILED, PlaybackException.ERROR_CODE_DECODING_FAILED ->
                    strings.getString(R.string.text_the_device_could_not_decode_this_video)
                else -> unavailable
            })
        }
    }

    init {
        try {
            player.setHandleAudioBecomingNoisy(true)
            player.repeatMode = if (settings.repeating ?: repeat) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
            player.playWhenReady = false
            applyAudio()
            player.setPlaybackSpeed(settings.speed)
            view.player = player
            resize(VideoPresentation(settings.fit, settings.ratio))
            view.rotate(settings.rotation)
            player.addListener(listener)
            player.addAnalyticsListener(decoderListener)
        } catch (error: Throwable) {
            runCatching { close() }.exceptionOrNull()?.let(error::addSuppressed)
            throw error
        }
    }

    fun open(uri: Uri, externallyAuthorized: Boolean = false, subtitle: SidecarSubtitle? = null) {
        check(!closed && !started)
        require(if (externallyAuthorized) uri.scheme == "content" else GalleryBridge.mediaKind(uri) == MediaKind.VIDEO)
        started = true
        mediaUri = uri
        sidecar = subtitle
        prepare(uri, settings.position)
    }

    fun changeSidecar(subtitle: SidecarSubtitle?, resume: Boolean = player.playWhenReady) {
        val uri = mediaUri ?: return
        if (closed || failed) return
        if (subtitle == sidecar) {
            if (resume) resumeWhenReady()
            return
        }
        val position = snapshot().position
        sidecar = subtitle
        selectSidecar = subtitle != null
        settings = settings.copy(subtitles = null)
        resumeAfterPreparation = resume
        prepare(uri, position)
    }

    private fun prepare(uri: Uri, position: Long) {
        val item = MediaItem.Builder().setUri(uri).setSubtitleConfigurations(
            listOfNotNull(sidecar?.configuration()),
        ).build()
        firstFrame = false
        player.setMediaItem(item, position)
        player.prepare()
        updateWatchdog()
    }

    fun resumeWhenReady() {
        if (!foreground || closed || failed) return
        if (player.playbackState == Player.STATE_READY) player.play()
        else resumeAfterPreparation = true
    }

    val repeating get() = player.repeatMode == Player.REPEAT_MODE_ONE

    fun toggleRepeat() {
        player.repeatMode = if (repeating) Player.REPEAT_MODE_OFF else Player.REPEAT_MODE_ONE
        settings = settings.copy(repeating = repeating)
        onChanged()
    }

    fun setForeground(value: Boolean) {
        if (closed || failed) return
        foreground = value
        if (!value) {
            player.pause()
            view.keepScreenOn = false
        }
        fulfillAutoplay()
        updateWatchdog()
    }

    private fun fulfillAutoplay() {
        if (!closed && !failed && launchPlayback.consume(player.playbackState == Player.STATE_READY, foreground)) {
            player.play()
        }
    }

    fun ui(): VideoUiState {
        val state = player.playbackState
        val duration = player.duration.takeIf { it > 0 } ?: -1L
        return VideoUiState(position = player.currentPosition.coerceAtLeast(0), duration = duration,
            playing = player.isPlaying, wantsPlayback = player.playWhenReady, ended = state == Player.STATE_ENDED,
            buffering = waitingForVideo(), canSeek = duration > 0 && player.isCurrentMediaItemSeekable,
            hasAudio = player.currentTracks.isTypeSupported(C.TRACK_TYPE_AUDIO), muted = settings.muted,
            speed = settings.speed, rotation = settings.rotation, repeating = repeating)
    }

    fun snapshot(): VideoPlaybackState {
        // A completed clip reopens paused at the start so Play can replay it.
        val position = if (player.playbackState == Player.STATE_ENDED) 0L else player.currentPosition.coerceAtLeast(0)
        return settings.copy(position = position)
    }

    fun pauseForDetails() {
        launchPlayback.cancel()
        if (!closed && !failed) player.pause()
    }

    fun togglePlay() {
        if (!foreground || closed || failed) return
        launchPlayback.cancel()
        resumeAfterPreparation = false
        if (player.playWhenReady && player.playbackState != Player.STATE_ENDED) {
            player.pause()
        } else {
            if (player.playbackState == Player.STATE_ENDED) player.seekTo(0)
            player.play()
        }
    }

    fun seek(position: Long): Boolean {
        if (!foreground || closed || failed || !ui().canSeek) return false
        player.seekTo(position.coerceIn(0, player.duration))
        onChanged()
        return true
    }

    fun jump(delta: Long): Boolean {
        val position = player.currentPosition.coerceAtLeast(0)
        val target = if (delta > 0 && position > Long.MAX_VALUE - delta) Long.MAX_VALUE else position + delta
        return seek(target)
    }

    fun speed(value: Float) {
        if (closed || failed || value !in videoSpeeds) return
        settings = settings.copy(speed = value)
        player.setPlaybackSpeed(value)
        onChanged()
    }

    val muted get() = settings.muted

    fun toggleMute() {
        if (closed || failed) return
        settings = settings.copy(muted = !settings.muted)
        applyAudio()
        onChanged()
    }

    private fun applyAudio() {
        if (settings.muted) player.volume = 0f
        // Muted videos do not take audio focus away from another app.
        player.setAudioAttributes(AudioAttributes.DEFAULT, !settings.muted)
        if (!settings.muted) player.volume = 1f
    }

    fun resize(value: VideoPresentation) {
        settings = settings.copy(fit = value.fit, ratio = value.ratio)
        view.resize(value)
        onChanged()
    }

    fun rotate(value: VideoRotation = view.orientation.next()) {
        if (!foreground || closed || failed) return
        settings = settings.copy(rotation = value)
        view.rotate(value)
        onChanged()
    }

    fun placeSubtitles(controlsVisible: Boolean) {
        if (subtitlesAboveControls == controlsVisible) return
        subtitlesAboveControls = controlsVisible
        view.subtitles(if (controlsVisible) .20f else .08f)
    }

    fun tracks(type: Int): List<VideoTrack> = buildList {
        for (group in player.currentTracks.groups) {
            if (group.type != type) continue
            for (index in 0 until group.length) {
                if (!group.isTrackSupported(index)) continue
                val format = group.getTrackFormat(index)
                val name = format.label?.takeIf { it.isNotBlank() }
                    ?: format.language?.takeUnless { it.isBlank() || it == "und" }?.let { language ->
                        Locale.forLanguageTag(language).getDisplayLanguage(Locale.getDefault()).ifBlank { language }
                    }
                val number = size + 1
                val key = if (type == C.TRACK_TYPE_AUDIO) "audio:$number" else "${group.mediaTrackGroup.id}:$index"
                add(VideoTrack(key,
                    if (name == null) strings.getString(R.string.playlist_track_number, number) else "$name · $number", group, index))
            }
        }
    }

    fun selectTrack(type: Int, key: String?) {
        if (closed || failed || (key != null && tracks(type).none { it.key == key })) return
        settings = when (type) {
            C.TRACK_TYPE_AUDIO -> settings.copy(audio = key)
            C.TRACK_TYPE_TEXT -> settings.copy(subtitles = key)
            else -> return
        }
        applyTracks()
        onChanged()
    }

    private fun applyTracks() {
        val audio = settings.audio?.let { key -> tracks(C.TRACK_TYPE_AUDIO).find { it.key == key } }
        val text = settings.subtitles?.let { key -> tracks(C.TRACK_TYPE_TEXT).find { it.key == key } }
        val current = player.trackSelectionParameters
        val replacement = current.buildUpon()
            .clearOverridesOfType(C.TRACK_TYPE_AUDIO)
            .clearOverridesOfType(C.TRACK_TYPE_TEXT)
            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, text == null)
            .apply {
                for (track in listOfNotNull(audio, text)) {
                    setOverrideForType(TrackSelectionOverride(track.group.mediaTrackGroup, track.index))
                }
            }.build()
        if (current != replacement) player.trackSelectionParameters = replacement
    }

    private fun waitingForVideo(): Boolean = started && (player.playbackState == Player.STATE_BUFFERING ||
        (!firstFrame && player.playbackState == Player.STATE_READY))

    private fun updateWatchdog() {
        val waiting = foreground && waitingForVideo() && !closed && !failed
        if (waiting && !watchdogPending) {
            watchdogPending = true
            main.postDelayed(watchdog, 20_000L)
        } else if (!waiting && watchdogPending) {
            watchdogPending = false
            main.removeCallbacks(watchdog)
        }
    }

    private fun fail(message: String) {
        if (closed || failed) return
        failed = true
        launchPlayback.cancel()
        main.removeCallbacks(watchdog)
        onFailure(message)
    }

    override fun close() {
        if (closed) return
        closed = true
        launchPlayback.cancel()
        main.removeCallbacks(watchdog)
        view.keepScreenOn = false
        try {
            player.removeListener(listener)
            player.removeAnalyticsListener(decoderListener)
            traceVideoTeardown("Nuvia public video detach") { view.player = null }
        } finally {
            try {
                traceVideoTeardown("Nuvia public player release") { player.release() }
            } finally { playerMemory?.close() }
        }
    }
}
