package com.simplecraft.nuvia

import android.content.Context
import android.graphics.Color
import android.view.LayoutInflater
import android.widget.FrameLayout
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView

internal enum class VideoRotation(val degrees: Int, val label: String) {
    ORIGINAL(0, "Original orientation"), RIGHT(90, "90°"), INVERTED(180, "180°"), LEFT(270, "270°");

    val swapsAxes get() = this == RIGHT || this == LEFT

    fun next() = entries[(ordinal + 1) % entries.size]
}

/** Only the output surface and its geometry change. Media3 keeps the same playback session. */
@UnstableApi
internal class RotatingVideoSurface(context: Context) : FrameLayout(context) {
    private val original = create(R.layout.viewer_video)
    private var rotated: PlayerView? = null
    private var output = original
    private var bindingMemory: MemoryTelemetry.Lease? = null
    private var subtitlePadding = .08f
    private var transparentShutter = false
    var presentation = VideoPresentation()
        private set
    var orientation = VideoRotation.ORIGINAL
        private set

    var player: Player?
        get() = output.player
        set(value) {
            output.player = value
            if (value == null) {
                bindingMemory?.close()
                bindingMemory = null
            } else if (bindingMemory == null) {
                bindingMemory = MemoryTelemetry.open(MemoryResource.VIDEO_VIEW_BINDING)
            }
        }

    init {
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
        addView(original, LayoutParams(-1, -1))
    }

    private fun create(layout: Int): PlayerView =
        (LayoutInflater.from(context).inflate(layout, this, false) as PlayerView).apply {
            useController = false
            subtitleView?.setUserDefaultStyle()
            subtitleView?.setUserDefaultTextSize()
        }

    fun rotate(value: VideoRotation) {
        if (orientation == value) return
        val target = if (value == VideoRotation.ORIGINAL) original
            else rotated ?: create(R.layout.viewer_video_rotated).also { rotated = it }
        if (target !== output) {
            val previous = output
            output = target
            configure()
            addView(target, LayoutParams(-1, -1))
            val current = previous.player
            if (current != null) PlayerView.switchTargetView(current, previous, target)
            removeView(previous)
        }
        orientation = value
        output.rotation = value.degrees.toFloat()
        requestLayout()
    }

    fun resize(value: VideoFit) = resize(VideoPresentation(value))

    fun resize(value: VideoPresentation) {
        if (presentation == value) return
        presentation = value
        configure()
        requestLayout()
    }

    fun subtitles(fraction: Float) {
        subtitlePadding = fraction
        configure()
    }

    fun transparentShutter(enabled: Boolean) {
        transparentShutter = enabled
        configure()
    }

    private fun configure() {
        output.resizeMode = when (presentation.fit) {
            VideoFit.FIT -> AspectRatioFrameLayout.RESIZE_MODE_FIT
            VideoFit.CROP -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
            VideoFit.STRETCH -> AspectRatioFrameLayout.RESIZE_MODE_FILL
        }
        output.subtitleView?.setBottomPaddingFraction(subtitlePadding)
        output.setShutterBackgroundColor(if (transparentShutter) Color.TRANSPARENT else Color.BLACK)
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        super.onMeasure(widthMeasureSpec, heightMeasureSpec)
        val (frameWidth, frameHeight) = presentation.ratio?.frame(measuredWidth, measuredHeight)
            ?: (measuredWidth to measuredHeight)
        val width = if (orientation.swapsAxes) frameHeight else frameWidth
        val height = if (orientation.swapsAxes) frameWidth else frameHeight
        output.measure(MeasureSpec.makeMeasureSpec(width, MeasureSpec.EXACTLY),
            MeasureSpec.makeMeasureSpec(height, MeasureSpec.EXACTLY))
    }

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        val x = (width - output.measuredWidth) / 2
        val y = (height - output.measuredHeight) / 2
        output.layout(x, y, x + output.measuredWidth, y + output.measuredHeight)
    }
}
