package com.simplecraft.nuvia

import android.app.Activity
import android.graphics.Canvas
import android.graphics.Paint
import android.media.AudioManager
import android.provider.Settings
import android.util.TypedValue
import android.view.KeyEvent
import android.view.View
import android.view.Window
import android.view.WindowManager
import kotlin.math.abs
import kotlin.math.roundToInt

internal enum class VideoLevel { BRIGHTNESS, VOLUME }

internal fun videoLevelForDrag(
    startX: Float, width: Int, dx: Float, dy: Float, slop: Float, edge: Float,
): VideoLevel? {
    if (width <= 0 || startX < edge || startX > width - edge ||
        abs(dy) <= slop || abs(dy) <= abs(dx) * 1.25f) return null
    return when {
        startX < width * .4f -> VideoLevel.BRIGHTNESS
        startX > width * .6f -> VideoLevel.VOLUME
        else -> null
    }
}

internal fun levelAfterDrag(start: Float, delta: Float, height: Int): Float =
    if (height <= 0) start else (start + delta / (height * .65f)).coerceIn(0f, 1f)

/** Owns the window-only brightness override and shows one transient, non-interactive level. */
internal class ViewerLevels(
    private val host: Activity,
    private val reduceMotion: Boolean,
    private val active: () -> Boolean,
    private val isPlayerMuted: () -> Boolean,
    private val unmutePlayer: () -> Unit,
) : View(host) {
    private val audio by lazy { host.getSystemService(AudioManager::class.java) }
    private val chrome = ViewerChrome(host)
    private val panel = chrome.panel(radius = 26)
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = chrome.ink
        textAlign = Paint.Align.CENTER
        typeface = NuviaVisualTheme.typeface(host, 700)
        textSize = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 12f * chrome.factor, resources.displayMetrics)
    }
    private val iconSize = dp(20).roundToInt()
    private val brightnessIcon = VaultGlyph.BRIGHTNESS.drawable(iconSize)
    private val volumeIcon = VaultGlyph.VOLUME.drawable(iconSize)
    private val mutedIcon = VaultGlyph.VOLUME_MUTED.drawable(iconSize)

    private var shown: VideoLevel? = null
    private var level = 0f
    private var adjusting: VideoLevel? = null
    private var start = 0f
    private var dragHeight = 0
    private var lastVolumeRequest: Int? = null
    private var appliedVolume = 0f
    private var hardwareUpdatePending = false
    private var wantsOverlay = false
    private var ownsBrightness = false
    private var volumeKey = KeyEvent.KEYCODE_UNKNOWN
    private val hide = Runnable { setOverlayVisible(false) }
    private val showHardwareVolume = Runnable {
        hardwareUpdatePending = false
        if (active() && isAttachedToWindow && adjusting == null) {
            val volume = systemVolume()
            if (volumeKey == KeyEvent.KEYCODE_VOLUME_UP && volume > 0f && isPlayerMuted()) unmutePlayer()
            show(VideoLevel.VOLUME, if (isPlayerMuted()) 0f else volume)
            hideLater()
        }
    }

    init {
        visibility = INVISIBLE
        alpha = 0f
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        isFocusable = false
    }

    fun beginDrag(side: VideoLevel, viewportHeight: Int): Boolean {
        if (!active() || viewportHeight <= 0) return false
        if (side == VideoLevel.VOLUME && audio.isVolumeFixed) return false
        cancelHardwareUpdate()
        start = if (side == VideoLevel.BRIGHTNESS) brightness() else systemVolume()
        dragHeight = viewportHeight
        lastVolumeRequest = null
        adjusting = side
        show(side, if (side == VideoLevel.VOLUME && isPlayerMuted()) 0f else start)
        NuviaHaptics.perform(this)
        return true
    }

    fun dragBy(delta: Float) {
        val side = adjusting ?: return
        if (!active()) {
            reset()
            return
        }
        change(side, levelAfterDrag(start, delta, dragHeight), delta > 0f)
    }

    fun finishDrag() {
        adjusting = null
        hideLater()
    }

    fun alternatives(side: VideoLevel): List<Pair<String, () -> Unit>> {
        val name = if (side == VideoLevel.BRIGHTNESS) "brightness" else "media volume"
        return buildList {
            add("Increase $name" to { step(side, 1) })
            add("Decrease $name" to { step(side, -1) })
            if (side == VideoLevel.BRIGHTNESS) add(host.getString(R.string.ui_reset_brightness_to_system_default) to {
                if (active()) {
                    restoreBrightness()
                    cancelInteraction()
                }
            })
        }
    }

    private fun step(side: VideoLevel, direction: Int) {
        if (!active()) return
        lastVolumeRequest = null
        val target = if (side == VideoLevel.BRIGHTNESS) brightness() + direction * .1f
            else systemVolume() + direction.toFloat() / maximumVolume().coerceAtLeast(1)
        change(side, target.coerceIn(0f, 1f), direction > 0)
        hideLater()
        NuviaHaptics.perform(this)
    }

    fun onPlayerMuteChanged() {
        if (active() && wantsOverlay && shown == VideoLevel.VOLUME) {
            show(VideoLevel.VOLUME, if (isPlayerMuted()) 0f else systemVolume())
            hideLater()
        }
    }

    fun onHardwareKey(event: KeyEvent) {
        if (!active() || event.action != KeyEvent.ACTION_DOWN || event.keyCode !in
            hardwareVolumeKeys) return
        volumeKey = event.keyCode
        // Let Android handle the key and any safe-volume intervention first.
        if (!hardwareUpdatePending) {
            hardwareUpdatePending = postDelayed(showHardwareVolume, 65L)
        }
    }

    private fun change(side: VideoLevel, target: Float, raising: Boolean) {
        if (side == VideoLevel.BRIGHTNESS) {
            val adjusted = target.coerceAtLeast(.02f)
            if (host.window.attributes.screenBrightness != adjusted) {
                host.window.attributes = host.window.attributes.apply { screenBrightness = adjusted }
                ownsBrightness = true
            }
            show(side, adjusted)
            return
        }

        val stream = AudioManager.STREAM_MUSIC
        val minimum = audio.getStreamMinVolume(stream)
        val requested = (maximumVolume() * target).roundToInt().coerceAtLeast(minimum)
        if (lastVolumeRequest != requested) {
            lastVolumeRequest = requested
            if (!audio.isVolumeFixed && (audio.getStreamVolume(stream) != requested ||
                    (raising && requested > 0 && audio.isStreamMute(stream)))) {
                try {
                    audio.setStreamVolume(stream, requested, 0)
                } catch (_: SecurityException) {
                    // DND or device policy can reject changes. Display the applied level.
                }
            }
            appliedVolume = systemVolume()
        }
        if (raising && appliedVolume > 0f && isPlayerMuted()) unmutePlayer()
        show(side, if (isPlayerMuted()) 0f else appliedVolume)
    }

    private fun maximumVolume() = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC)

    private fun systemVolume(): Float {
        val stream = AudioManager.STREAM_MUSIC
        if (audio.isStreamMute(stream)) return 0f
        return (audio.getStreamVolume(stream).toFloat() / maximumVolume().coerceAtLeast(1)).coerceIn(0f, 1f)
    }

    private fun brightness(): Float {
        val override = host.window.attributes.screenBrightness
        if (override >= 0f) return override
        return (Settings.System.getInt(host.contentResolver, Settings.System.SCREEN_BRIGHTNESS, 128) / 255f)
            .coerceIn(0f, 1f)
    }

    private fun restoreBrightness() {
        if (!ownsBrightness) return
        ownsBrightness = false
        host.window.attributes = host.window.attributes.apply {
            screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
        }
    }

    fun reset() {
        cancelInteraction()
        restoreBrightness()
    }

    fun cancelInteraction() {
        adjusting = null
        removeCallbacks(hide)
        cancelHardwareUpdate()
        setOverlayVisible(false, immediate = true)
        shown = null
    }

    private fun show(side: VideoLevel, value: Float) {
        removeCallbacks(hide)
        if (shown != side || level != value) {
            shown = side
            level = value
            invalidate()
        }
        setOverlayVisible(true)
    }

    private fun cancelHardwareUpdate() {
        removeCallbacks(showHardwareVolume)
        hardwareUpdatePending = false
    }

    private fun setOverlayVisible(show: Boolean, immediate: Boolean = reduceMotion) {
        if (wantsOverlay == show && !immediate) return
        wantsOverlay = show
        animate().withEndAction(null).cancel()
        if (immediate) {
            visibility = if (show) VISIBLE else INVISIBLE
            alpha = if (show) 1f else 0f
            return
        }
        if (show) visibility = VISIBLE
        animate().alpha(if (show) 1f else 0f).setDuration(ViewerMotion.CONTROLS).withEndAction {
            if (!wantsOverlay) visibility = INVISIBLE
        }.start()
    }

    private fun hideLater() {
        removeCallbacks(hide)
        postDelayed(hide, 850L)
    }

    override fun onDetachedFromWindow() {
        reset()
        super.onDetachedFromWindow()
    }

    override fun onDraw(canvas: Canvas) {
        val side = shown ?: return
        val availableHeight = height - paddingTop - paddingBottom
        if (availableHeight < dp(80)) return
        val capsuleWidth = maxOf(dp(42), textPaint.measureText("100%") + dp(12))
        val capsuleHeight = minOf(availableHeight.toFloat(), dp(154))
        val left = if (side == VideoLevel.BRIGHTNESS) paddingLeft.toFloat()
            else width - paddingRight - capsuleWidth
        val right = left + capsuleWidth
        val top = paddingTop + (availableHeight - capsuleHeight) / 2f
        val bottom = top + capsuleHeight
        val center = (left + right) / 2f
        panel.setBounds(left.roundToInt(), top.roundToInt(), right.roundToInt(), bottom.roundToInt())
        panel.draw(canvas)

        val icon = when {
            side == VideoLevel.BRIGHTNESS -> brightnessIcon
            level == 0f -> mutedIcon
            else -> volumeIcon
        }
        val iconLeft = (center - iconSize / 2f).roundToInt()
        val iconTop = (top + dp(10)).roundToInt()
        icon.setBounds(iconLeft, iconTop, iconLeft + iconSize, iconTop + iconSize)
        icon.draw(canvas)

        val trackTop = iconTop + iconSize + dp(10)
        val baseline = bottom - dp(9) - textPaint.descent()
        val trackBottom = baseline + textPaint.ascent() - dp(8)
        val radius = dp(3)
        if (trackBottom > trackTop) {
            paint.color = 0x44777c87
            canvas.drawRoundRect(center - radius, trackTop, center + radius, trackBottom, radius, radius, paint)
            if (level > 0f) {
                paint.color = chrome.accent
                val progress = trackBottom - (trackBottom - trackTop) * level
                canvas.drawRoundRect(center - radius, progress, center + radius, trackBottom, radius, radius, paint)
            }
        }
        canvas.drawText("${(level * 100).roundToInt()}%", center, baseline, textPaint)
    }

    private fun dp(value: Int) = chrome.dp(value).toFloat()

    private companion object {
        val hardwareVolumeKeys = setOf(KeyEvent.KEYCODE_VOLUME_UP, KeyEvent.KEYCODE_VOLUME_DOWN, KeyEvent.KEYCODE_VOLUME_MUTE)
    }
}

// Observe the normal Android dispatch without intercepting hardware volume keys.
internal fun Window.observeViewerKeys(observer: (KeyEvent) -> Unit) {
    val original = callback
    callback = object : Window.Callback by original {
        override fun dispatchKeyEvent(event: KeyEvent): Boolean {
            val handled = original.dispatchKeyEvent(event)
            observer(event)
            return handled
        }
    }
}
