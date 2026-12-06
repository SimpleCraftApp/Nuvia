package com.simplecraft.nuvia

import android.app.Activity
import android.app.WallpaperManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.net.Uri
import android.os.Bundle
import android.os.CancellationSignal
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.view.SurfaceHolder
import android.view.SurfaceView
import android.view.View
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.fragment.app.FragmentActivity
import androidx.media3.common.util.UnstableApi
import java.util.concurrent.Executors

@androidx.annotation.OptIn(UnstableApi::class)
class WallpaperPreviewActivity : FragmentActivity() {
    private val gate by lazy { AppLockGate(this, ::authorize, ::conceal) }
    private val chrome by lazy { ViewerChrome(this) }
    private val style by lazy { VaultStyle(this) }
    private val assets by lazy { WallpaperAssets(this) }
    private val manager by lazy { WallpaperManager.getInstance(this) }
    private val thread = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())
    private var input: WallpaperInput? = null
    private var pendingId: String? = null
    private var alreadyNuviaWallpaper = false
    private var job: CancellationSignal? = null
    private var ready = false
    @Volatile private var authorized = false
    private var result: Boolean? = null
    private var crop = WallpaperCrop()
    private var bounds = 1 to 1
    private var output: SurfaceHolder? = null
    private var player: WallpaperVideo? = null
    private var videoSize = 1 to 1
    private var destination = WallpaperManager.FLAG_SYSTEM
    private lateinit var canvas: FrameLayout
    private lateinit var preview: FramedPhoto
    private lateinit var gestures: View
    private lateinit var panel: ScrollView
    private lateinit var apply: Button
    private lateinit var status: TextView
    private lateinit var toolbar: FrameLayout
    private lateinit var close: TextView

    override fun attachBaseContext(base: Context) = super.attachBaseContext(GalleryPreferences.localized(base))

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        input = readInput(intent)
        if (input == null) {
            finish()
            return
        }
        crop = WallpaperCrop(state?.getFloat("zoom", 1f) ?: 1f,
            state?.getFloat("cropX", .5f) ?: .5f, state?.getFloat("cropY", .5f) ?: .5f).normalized()
        pendingId = state?.getString("pendingWallpaper")
        alreadyNuviaWallpaper = state?.getBoolean("alreadyNuviaWallpaper") == true
        destination = state?.getInt("wallpaperDestination", WallpaperManager.FLAG_SYSTEM) ?: WallpaperManager.FLAG_SYSTEM
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = false
        }
        build()
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() { if (!gate.consumeBack()) finish() }
        })
        gate.create()
    }

    private fun build() {
        val movie = input?.video == true
        canvas = FrameLayout(this).apply { setBackgroundColor(Color.BLACK) }
        preview = FramedPhoto(this) { crop }
        if (movie) {
            canvas.addView(SurfaceView(this).apply {
                holder.addCallback(object : SurfaceHolder.Callback {
                    override fun surfaceCreated(holder: SurfaceHolder) { output = holder; updateVideo() }
                    override fun surfaceChanged(holder: SurfaceHolder, format: Int, w: Int, h: Int) {
                        output = holder
                        bounds = w to h
                        player?.resize(w, h)
                        updateVideo()
                    }
                    override fun surfaceDestroyed(holder: SurfaceHolder) { output = null; updateVideo() }
                })
            }, FrameLayout.LayoutParams(-1, -1))
        } else {
            canvas.addView(preview, FrameLayout.LayoutParams(-1, -1))
        }
        gestures = View(this).apply {
            contentDescription = if (movie) getString(R.string.text_video_wallpaper_preview) else getString(R.string.text_photo_wallpaper_preview)
            isFocusable = true
            val detector = ScaleGestureDetector(this@WallpaperPreviewActivity,
                object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
                    override fun onScale(detector: ScaleGestureDetector): Boolean {
                        zoom(detector.scaleFactor, detector.focusX, detector.focusY)
                        return true
                    }
                })
            var x = 0f
            var y = 0f
            setOnTouchListener { _, event ->
                detector.onTouchEvent(event)
                if (event.actionMasked == MotionEvent.ACTION_MOVE && event.pointerCount == 1 && !detector.isInProgress) {
                    pan(event.x - x, event.y - y)
                }
                val index = if (event.actionMasked == MotionEvent.ACTION_POINTER_UP && event.actionIndex == 0) 1 else 0
                x = event.getX(index)
                y = event.getY(index)
                if (event.actionMasked == MotionEvent.ACTION_UP) performClick()
                true
            }
            setOnClickListener {}
            val actions = mapOf<String, () -> Unit>(
                getString(R.string.text_zoom_in) to { zoom(1.25f) }, getString(R.string.text_zoom_out) to { zoom(.8f) },
                getString(R.string.text_pan_left) to { pan(-width * .12f, 0f) }, getString(R.string.text_pan_right) to { pan(width * .12f, 0f) },
                getString(R.string.text_pan_up) to { pan(0f, -height * .12f) }, getString(R.string.text_pan_down) to { pan(0f, height * .12f) },
                getString(R.string.text_reset_framing) to { changeCrop(WallpaperCrop()) }
            )
            actions.forEach { (label, action) ->
                ViewCompat.addAccessibilityAction(this, label) { _, _ -> action(); true }
            }
        }
        canvas.addView(gestures, FrameLayout.LayoutParams(-1, -1))

        val header = LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            val edge = chrome.touchSize
            addView(chrome.button(R.drawable.viewer_close, getString(R.string.text_close_wallpaper_preview), ::finish),
                LinearLayout.LayoutParams(edge, edge))
            addView(chrome.label(getString(R.string.text_set_wallpaper), 19f, true).apply { isAccessibilityHeading = true },
                LinearLayout.LayoutParams(0, -2, 1f).apply { marginStart = chrome.dp(4) })
            addView(chrome.button(R.drawable.viewer_video_rotate, getString(R.string.text_reset_framing)) { changeCrop(WallpaperCrop()) },
                LinearLayout.LayoutParams(edge, edge))
        }
        toolbar = FrameLayout(this).apply {
            background = android.graphics.drawable.GradientDrawable(android.graphics.drawable.GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(0xda000000.toInt(), Color.TRANSPARENT))
            addView(header, FrameLayout.LayoutParams(-1, -2))
        }
        canvas.addView(toolbar, FrameLayout.LayoutParams(-1, -2, Gravity.TOP))

        val choices = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(style.dp(14), style.dp(14), style.dp(14), style.dp(10))
        }
        choices.addView(chrome.label(if (movie) getString(R.string.text_live_wallpaper) else getString(R.string.text_wallpaper_destination), 17f, true)
            .apply { isAccessibilityHeading = true })
        if (movie) {
            choices.addView(chrome.label(getString(R.string.text_android_shows_the_available_screens_before_you_apply), 13f)
                .apply { setTextColor(chrome.secondary); setPadding(0, chrome.dp(6), 0, chrome.dp(6)) })
        } else {
            val rows = listOf(
                Destination(WallpaperManager.FLAG_SYSTEM, getString(R.string.text_home_screen), getString(R.string.text_behind_your_apps), VaultGlyph.PHOTOS),
                Destination(WallpaperManager.FLAG_LOCK, getString(R.string.text_lock_screen), getString(R.string.text_when_your_phone_is_locked), VaultGlyph.LOCK),
                Destination(WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK,
                    getString(R.string.text_home_and_lock_screens), getString(R.string.text_the_same_crop_on_both_screens), VaultGlyph.COPY),
            )
            val radios = linkedMapOf<Int, RadioButton>()
            rows.forEach { option ->
                val radio = RadioButton(this).apply {
                    text = option.title + "\n" + option.description
                    contentDescription = option.title + ". " + option.description
                    textSize = 13f * chrome.factor
                    typeface = NuviaVisualTheme.typeface(this@WallpaperPreviewActivity, 600)
                    setTextColor(chrome.ink)
                    buttonTintList = android.content.res.ColorStateList.valueOf(chrome.accent)
                    val icon = option.glyph.drawable(chrome.dp(20)).also {
                        it.setTint(chrome.secondary)
                        it.setBounds(0, 0, chrome.dp(20), chrome.dp(20))
                    }
                    setCompoundDrawablesRelative(icon, null, null, null)
                    compoundDrawablePadding = chrome.dp(8)
                    minHeight = chrome.touchSize
                    gravity = Gravity.CENTER_VERTICAL
                    background = chrome.touch(12)
                    isChecked = destination == option.flag
                    setOnClickListener {
                        destination = option.flag
                        radios.forEach { (flag, choice) -> choice.isChecked = flag == destination }
                    }
                }
                radios[option.flag] = radio
                choices.addView(radio, LinearLayout.LayoutParams(-1, -2))
            }
        }
        status = chrome.label(getString(R.string.text_loading_preview), 13f).apply {
            setTextColor(chrome.secondary)
            accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
        }
        choices.addView(status)
        val actions = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        close = style.button(getString(R.string.action_cancel)) { finish() }
        apply = style.button(if (movie) getString(R.string.text_continue) else getString(R.string.text_apply_wallpaper), emphasized = true, click = ::applyWallpaper)
        apply.isEnabled = false
        actions.addView(close, LinearLayout.LayoutParams(0, -2, 1f).apply { marginEnd = style.dp(8) })
        actions.addView(apply, LinearLayout.LayoutParams(0, -2, 2f))
        choices.addView(actions, LinearLayout.LayoutParams(-1, -2).apply { topMargin = style.dp(8) })
        panel = ScrollView(this).apply {
            if (!NuviaVisualTheme.reducedMotion(this@WallpaperPreviewActivity)) {
                alpha = .9f
                translationY = chrome.dp(10).toFloat()
            }
            background = chrome.panel(22)
            addView(choices)
            isFillViewport = false
        }
        canvas.addView(panel, FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL))
        ViewCompat.setOnApplyWindowInsetsListener(canvas) { _, insets ->
            val safe = insets.getInsetsIgnoringVisibility(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
            toolbar.setPadding(safe.left, safe.top + style.dp(3), safe.right, 0)
            sizePanel(canvas.width, canvas.height, safe)
            insets
        }
        canvas.addOnLayoutChangeListener { _, left, top, right, bottom, oldL, oldT, oldR, oldB ->
            if (right - left != oldR - oldL || bottom - top != oldB - oldT) {
                bounds = (right - left).coerceAtLeast(1) to (bottom - top).coerceAtLeast(1)
                val safe = ViewCompat.getRootWindowInsets(canvas)?.getInsetsIgnoringVisibility(
                    WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
                sizePanel(right - left, bottom - top, safe)
            }
        }
        setAdaptiveContentView(canvas)
    }

    private fun sizePanel(width: Int, height: Int, safe: androidx.core.graphics.Insets?) {
        if (width < 1 || height < 1) return
        val wide = width > height * 1.25f
        val params = panel.layoutParams as FrameLayout.LayoutParams
        val sideSpace = style.dp(12)
        val available = width - (safe?.left ?: 0) - (safe?.right ?: 0) - sideSpace * 2
        val target = FrameLayout.LayoutParams(minOf(available, style.dp(if (wide) 350 else 420)).coerceAtLeast(1),
            -2, Gravity.BOTTOM or (if (wide) Gravity.END else Gravity.CENTER_HORIZONTAL)).apply {
            marginEnd = sideSpace + (if (wide) safe?.right ?: 0 else 0)
            bottomMargin = sideSpace + (safe?.bottom ?: 0)
        }
        if (params.width != target.width || params.gravity != target.gravity ||
            params.bottomMargin != target.bottomMargin) panel.layoutParams = target
        val limit = (height - (safe?.top ?: 0) - (safe?.bottom ?: 0) - chrome.touchSize - style.dp(24)).coerceAtLeast(1)
        panel.post {
            if (panel.measuredHeight > limit && panel.layoutParams.height != limit) {
                panel.layoutParams = (panel.layoutParams as FrameLayout.LayoutParams).apply { this.height = limit }
            }
        }
    }

    private fun authorize() {
        if (isFinishing || authorized) return
        authorized = true
        canvas.visibility = View.VISIBLE
        if (pendingId != null) return
        val current = input ?: return
        val signal = CancellationSignal().also { job = it }
        status.text = getString(R.string.text_loading_preview)
        thread.execute {
            val prepared = runCatching {
                check(current.canRead(this, signal))
                if (current.video) WallpaperAssets.videoDimensions(this, current.uri) else wallpaperBitmap(this, current.uri)
            }.getOrNull()
            main.post {
                if (!authorized || job !== signal || signal.isCanceled || isFinishing) {
                    (prepared as? Bitmap)?.recycle()
                    return@post
                }
                job = null
                if (prepared is Bitmap) {
                    preview.bitmap = prepared
                    shown()
                } else if (prepared is Pair<*, *>) {
                    videoSize = (prepared.first as Int) to (prepared.second as Int)
                    updateVideo()
                } else showFailure(getString(R.string.text_the_media_couldn_t_be_opened_for_wallpaper))
            }
        }
    }

    private fun shown() {
        ready = true
        status.visibility = View.GONE
        apply.isEnabled = true
        if (!NuviaVisualTheme.reducedMotion(this) && panel.alpha < 1f) {
            panel.animate().alpha(1f).translationY(0f).setDuration(ViewerMotion.CONTROLS).start()
        }
    }

    private fun showFailure(message: String) {
        ready = false
        status.visibility = View.VISIBLE
        status.text = message
        apply.isEnabled = false
    }

    private fun conceal() {
        if (!::canvas.isInitialized) return
        authorized = false
        job?.cancel()
        job = null
        ready = false
        apply.isEnabled = false
        canvas.visibility = View.INVISIBLE
        preview.bitmap = null
        videoSize = 1 to 1
        updateVideo()
    }

    private fun updateVideo() {
        val current = input ?: return
        val surface = output?.surface
        val eligible = authorized && current.video && videoSize != (1 to 1) && pendingId == null &&
            job == null && surface?.isValid == true
        WallpaperPlaybackOwner.request(this, 3, eligible) { granted ->
            if (granted && player == null && surface != null) {
                player = WallpaperVideo(this, current.uri, surface, bounds.first, bounds.second, crop,
                    ready = { if (authorized && job == null && pendingId == null) shown() },
                    failed = {
                        showFailure(getString(R.string.text_this_video_format_couldn_t_play_as_wallpaper))
                        videoSize = 1 to 1
                        updateVideo()
                    })
            } else if (!granted) {
                player?.close()
                player = null
            }
        }
    }

    private fun dimensions(): Pair<Int, Int> = preview.bitmap?.let { it.width to it.height } ?: videoSize

    private fun pan(dx: Float, dy: Float) {
        if (!authorized || !ready || job != null) return
        val (w, h) = dimensions()
        val region = crop.bounds(w, h, bounds.first, bounds.second)
        changeCrop(crop.copy(x = region.left + region.width / 2 - dx / bounds.first * region.width,
            y = region.top + region.height / 2 - dy / bounds.second * region.height))
    }

    private fun zoom(scale: Float, focusX: Float = bounds.first / 2f, focusY: Float = bounds.second / 2f) {
        if (!authorized || !ready || job != null) return
        val (w, h) = dimensions()
        val region = crop.bounds(w, h, bounds.first, bounds.second)
        val next = crop.copy(zoom = (crop.zoom * scale).coerceIn(1f, WallpaperCrop.MAX_ZOOM))
        val size = next.bounds(w, h, bounds.first, bounds.second)
        val x = (focusX / bounds.first).coerceIn(0f, 1f)
        val y = (focusY / bounds.second).coerceIn(0f, 1f)
        changeCrop(next.copy(x = region.left + region.width * x + size.width * (.5f - x),
            y = region.top + region.height * y + size.height * (.5f - y)))
    }

    private fun changeCrop(value: WallpaperCrop) {
        if (!authorized || job != null) return
        crop = value.normalized()
        preview.invalidate()
        player?.frame(crop)
    }

    private fun applyWallpaper() {
        val current = input ?: return
        if (!authorized || !gate.allowed || !ready || job != null) return
        if (!manager.isWallpaperSupported || !manager.isSetWallpaperAllowed) {
            showFailure(getString(R.string.text_android_doesn_t_allow_wallpaper_changes_here))
            return
        }
        val frame = crop
        val flags = destination
        val (w, h) = bounds
        val signal = CancellationSignal().also { job = it }
        apply.isEnabled = false
        close.isEnabled = false
        status.visibility = View.VISIBLE
        status.text = if (current.video) getString(R.string.text_preparing_video) else getString(R.string.text_applying_wallpaper)
        if (current.video) updateVideo()
        thread.execute {
            val outcome = runCatching {
                check(authorized && current.canRead(this, signal)) { "The media is no longer available." }
                if (current.video) assets.stage(current, frame, signal)
                else {
                    val bitmap = wallpaperBitmap(this, current.uri, frame, w, h)
                    try {
                        signal.throwIfCanceled()
                        check(authorized && current.canRead(this, signal)) { "The photo is no longer available." }
                        check(manager.setBitmap(bitmap, null, false, flags) > 0) { "Android couldn’t apply this wallpaper." }
                    } finally { bitmap.recycle() }
                    ""
                }
            }
            main.post {
                val id = outcome.getOrNull()?.takeIf(String::isNotEmpty)
                if (!authorized || job !== signal || signal.isCanceled || isFinishing) {
                    if (id != null && !thread.isShutdown) thread.execute { assets.finish(id, false) }
                    return@post
                }
                job = null
                close.isEnabled = true
                if (id != null) confirmVideo(id)
                else if (outcome.isSuccess) {
                    Toast.makeText(this, getString(R.string.text_wallpaper_applied), Toast.LENGTH_SHORT).show()
                    finish()
                } else {
                    val problem = outcome.exceptionOrNull() as? VideoWallpaperProblem
                    status.text = getString(problem?.messageResource ?: R.string.text_couldn_t_apply_the_wallpaper_check_access_and)
                    apply.isEnabled = ready
                    updateVideo()
                }
            }
        }
    }

    private fun confirmVideo(id: String) {
        pendingId = id
        alreadyNuviaWallpaper = nuviaWallpaperInstalled()
        updateVideo()
        try {
            @Suppress("DEPRECATION")
            startActivityForResult(Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER)
                .putExtra(WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT,
                    ComponentName(this, NuviaWallpaperService::class.java)), CONFIRM_VIDEO)
        } catch (_: RuntimeException) {
            pendingId = null
            thread.execute { assets.finish(id, false) }
            status.text = getString(R.string.text_this_device_doesn_t_provide_a_live_wallpaper)
            ready = false
            apply.isEnabled = false
        }
    }

    @Deprecated("Receives Android's live wallpaper confirmation result")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != CONFIRM_VIDEO) return
        val id = pendingId ?: return
        pendingId = null
        val confirmed = resultCode == Activity.RESULT_OK || (!alreadyNuviaWallpaper && nuviaWallpaperInstalled())
        thread.execute {
            val saved = assets.finish(id, confirmed)
            main.post {
                result = confirmed && saved
                showConfirmation()
            }
        }
    }

    private fun nuviaWallpaperInstalled(): Boolean {
        val component = ComponentName(this, NuviaWallpaperService::class.java)
        return runCatching {
            if (android.os.Build.VERSION.SDK_INT >= 34) {
                manager.getWallpaperInfo(WallpaperManager.FLAG_SYSTEM)?.component == component ||
                    manager.getWallpaperInfo(WallpaperManager.FLAG_LOCK)?.component == component
            } else manager.wallpaperInfo?.component == component
        }.getOrDefault(false)
    }

    private fun showConfirmation() {
        val applied = result ?: return
        if (!authorized || isFinishing) return
        result = null
        if (applied) {
            Toast.makeText(this, getString(R.string.text_live_wallpaper_applied), Toast.LENGTH_SHORT).show()
            finish()
        } else {
            status.visibility = View.VISIBLE
            status.text = getString(R.string.text_live_wallpaper_wasn_t_applied)
        }
    }

    override fun onStart() { super.onStart(); if (input != null) gate.start() }
    override fun onResume() { super.onResume(); if (input != null) { gate.resume(); if (gate.allowed) authorize(); showConfirmation() } }
    override fun onPause() { if (input != null) { conceal(); gate.pause() }; super.onPause() }
    override fun onStop() { if (input != null) gate.stop(); super.onStop() }
    override fun onDestroy() {
        if (input != null) {
            conceal()
            gate.destroy()
        }
        thread.shutdown()
        super.onDestroy()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putFloat("zoom", crop.zoom)
        outState.putFloat("cropX", crop.x)
        outState.putFloat("cropY", crop.y)
        outState.putString("pendingWallpaper", pendingId)
        outState.putBoolean("alreadyNuviaWallpaper", alreadyNuviaWallpaper)
        outState.putInt("wallpaperDestination", destination)
        super.onSaveInstanceState(outState)
    }

    private data class Destination(val flag: Int, val title: String, val description: String, val glyph: VaultGlyph)

    private class FramedPhoto(context: Context, private val crop: () -> WallpaperCrop) : View(context) {
        var bitmap: Bitmap? = null
            set(value) { field = value; invalidate() }
        private val paint = Paint(Paint.FILTER_BITMAP_FLAG)
        private val source = Rect()
        private val destination = RectF()
        override fun onDraw(canvas: Canvas) {
            val image = bitmap ?: return
            val region = crop().bounds(image.width, image.height, width, height)
            source.set((region.left * image.width).toInt(), (region.top * image.height).toInt(),
                ((region.left + region.width) * image.width).toInt().coerceAtMost(image.width),
                ((region.top + region.height) * image.height).toInt().coerceAtMost(image.height))
            destination.set(0f, 0f, width.toFloat(), height.toFloat())
            canvas.drawBitmap(image, source, destination, paint)
        }
    }

    internal companion object {
        private const val CONFIRM_VIDEO = 1_104

        fun open(context: Context, identity: FavoriteIdentity) = context.startActivity(
            Intent(context, WallpaperPreviewActivity::class.java).setData(Uri.parse(identity.uri)).apply {
                putExtra("added", identity.added ?: -1L)
                putExtra("generation", identity.generation ?: -1L)
            }
        )

        fun readInput(intent: Intent): WallpaperInput? {
            val uri = intent.data ?: return null
            val kind = GalleryBridge.mediaKind(uri) ?: return null
            return WallpaperInput(FavoriteIdentity(uri.toString(),
                intent.getLongExtra("added", -1L).takeIf { it >= 0 },
                intent.getLongExtra("generation", -1L).takeIf { it >= 0 }), kind.video)
        }
    }
}
