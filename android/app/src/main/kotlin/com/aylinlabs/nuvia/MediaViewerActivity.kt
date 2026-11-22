package com.aylinlabs.nuvia

import android.app.Activity
import android.graphics.Color
import android.graphics.ImageDecoder
import android.graphics.drawable.AnimatedImageDrawable
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.view.View
import android.widget.Button
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.MediaController
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.VideoView
import java.util.concurrent.Executors
import kotlin.math.max
import kotlin.math.roundToInt

class MediaViewerActivity : Activity() {
    private val decoder = Executors.newSingleThreadExecutor()
    private lateinit var canvas: FrameLayout
    private lateinit var progress: ProgressBar
    private var videoView: VideoView? = null
    private var controls: MediaController? = null
    private var animation: AnimatedImageDrawable? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val uri = intent.data
        val kind = uri?.let { GalleryBridge.mediaKind(it) }
        if (uri == null || kind == null || kind !in MediaAccess(this).kinds()) {
            finish()
            return
        }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.BLACK)
            setOnApplyWindowInsetsListener { view, insets ->
                @Suppress("DEPRECATION")
                view.setPadding(insets.systemWindowInsetLeft, insets.systemWindowInsetTop,
                    insets.systemWindowInsetRight, insets.systemWindowInsetBottom)
                insets
            }
        }
        root.addView(Button(this).apply {
            text = "Back"
            setOnClickListener { finish() }
        })
        canvas = FrameLayout(this)
        root.addView(canvas, LinearLayout.LayoutParams(-1, 0, 1f))
        progress = ProgressBar(this).apply { contentDescription = "Loading media" }
        canvas.addView(progress, FrameLayout.LayoutParams(dp(32), dp(32), Gravity.CENTER))
        setContentView(root)
        if (kind.video) showVideo(uri) else showImage(uri)
    }

    private fun showImage(uri: Uri) {
        val screen = resources.displayMetrics
        val maxEdge = (max(screen.widthPixels, screen.heightPixels) * 1.5).roundToInt().coerceAtMost(3072)
        decoder.execute {
            val drawable = runCatching {
                ImageDecoder.decodeDrawable(ImageDecoder.createSource(contentResolver, uri)) { config, info, _ ->
                    val size = info.size
                    val scale = maxEdge.toDouble() / max(size.width, size.height)
                    if (scale < 1) config.setTargetSize(
                        (size.width * scale).roundToInt().coerceAtLeast(1),
                        (size.height * scale).roundToInt().coerceAtLeast(1)
                    )
                }
            }.getOrNull()
            runOnUiThread {
                if (isFinishing || isDestroyed) return@runOnUiThread
                if (drawable == null) { unavailable(); return@runOnUiThread }
                progress.visibility = View.GONE
                val image = ZoomImage().apply {
                    scaleType = ImageView.ScaleType.FIT_CENTER
                    contentDescription = "Photo"
                    setImageDrawable(drawable)
                }
                canvas.addView(image, FrameLayout.LayoutParams(-1, -1))
                animation = drawable as? AnimatedImageDrawable
                animation?.start()
            }
        }
    }

    private fun showVideo(uri: Uri) {
        val player = VideoView(this).apply { contentDescription = "Video player" }
        videoView = player
        canvas.addView(player, 0, FrameLayout.LayoutParams(-1, -1, Gravity.CENTER))
        val controller = MediaController(this).apply { setAnchorView(player) }
        controls = controller
        player.setMediaController(controller)
        player.setOnErrorListener { _, _, _ -> unavailable(); true }
        player.setOnPreparedListener {
            progress.visibility = View.GONE
            // Render the first frame and let the user choose when to play.
            player.seekTo(1)
            controller.show(0)
        }
        player.setVideoURI(uri)
    }

    private fun unavailable() {
        controls?.hide()
        videoView?.stopPlayback()
        canvas.removeAllViews()
        canvas.addView(TextView(this).apply {
            text = "This item is unavailable or its format is unsupported on this device."
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setPadding(dp(24), dp(16), dp(24), dp(16))
        }, FrameLayout.LayoutParams(-1, -2, Gravity.CENTER))
    }

    override fun onPause() {
        videoView?.pause()
        animation?.stop()
        super.onPause()
    }

    override fun onStop() {
        // Reopen through the gallery after access is rechecked on return.
        finish()
        super.onStop()
    }

    override fun onDestroy() {
        controls?.hide()
        videoView?.stopPlayback()
        animation?.stop()
        decoder.shutdownNow()
        super.onDestroy()
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).roundToInt()

    private inner class ZoomImage : ImageView(this@MediaViewerActivity) {
        private var lastX = 0f
        private var lastY = 0f
        private val pinch = ScaleGestureDetector(context, object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
            override fun onScale(detector: ScaleGestureDetector): Boolean {
                scaleX = (scaleX * detector.scaleFactor).coerceIn(1f, 3f)
                scaleY = scaleX
                clampPosition()
                return true
            }
        })

        override fun performClick(): Boolean {
            super.performClick()
            return true
        }

        override fun onTouchEvent(event: MotionEvent): Boolean {
            pinch.onTouchEvent(event)
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> { lastX = event.rawX; lastY = event.rawY }
                MotionEvent.ACTION_POINTER_UP -> {
                    val remaining = if (event.actionIndex == 0) 1 else 0
                    lastX = event.getRawX(remaining)
                    lastY = event.getRawY(remaining)
                }
                MotionEvent.ACTION_MOVE -> if (event.pointerCount == 1 && !pinch.isInProgress) {
                    translationX += event.rawX - lastX
                    translationY += event.rawY - lastY
                    lastX = event.rawX
                    lastY = event.rawY
                    clampPosition()
                }
                MotionEvent.ACTION_UP -> performClick()
            }
            return true
        }

        private fun clampPosition() {
            val dx = width * (scaleX - 1) / 2
            val dy = height * (scaleY - 1) / 2
            translationX = translationX.coerceIn(-dx, dx)
            translationY = translationY.coerceIn(-dy, dy)
        }
    }
}
