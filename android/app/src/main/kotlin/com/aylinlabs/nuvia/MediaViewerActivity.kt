package com.aylinlabs.nuvia

import android.animation.ValueAnimator
import android.app.Activity
import android.content.res.ColorStateList
import android.database.ContentObserver
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.ImageDecoder
import android.graphics.drawable.AnimatedImageDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.net.Uri
import android.os.Bundle
import android.os.CancellationSignal
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.util.LruCache
import android.util.Size
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.widget.Button
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.SeekBar
import android.widget.TextView
import android.widget.VideoView
import java.util.concurrent.Future
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

class MediaViewerActivity : Activity() {
    private val main = Handler(Looper.getMainLooper())
    private val mediaJobs = LatestJob()
    private val neighborJobs = LatestJob()
    private val favoriteJobs = LatestJob()
    private val work = ViewerWork()
    private val favorites by lazy { FavoriteStore.get(this) }
    private val repository by lazy { MediaRepository(contentResolver, favorites) }
    private val access by lazy { MediaAccess(this) }
    private val systemBars by lazy { ViewerWindow(window) }
    private val previews = object : LruCache<String, Bitmap>(6 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap) = value.allocationByteCount
    }
    private lateinit var launch: ViewerLaunch
    private lateinit var navigation: ViewerNavigation
    private lateinit var pager: ViewerPager
    private lateinit var videoControls: LinearLayout
    private lateinit var play: Button
    private lateinit var seek: SeekBar
    private lateinit var favoriteButton: ImageButton
    private var favoriteIdentity: FavoriteIdentity? = null
    private var favoriteMarked = false
    private var savingFavorite = false
    private var video: VideoView? = null
    private var animatedImage: AnimatedImageDrawable? = null
    private var prepared = false
    private var resumed = false
    private var observing = false
    private var scrubbing = false
    private var controlsVisible = false
    private var seekPosition = 0
    private var token = 0
    private val refresh = Runnable { loadNeighbors(revalidate = true) }
    private val tick = Runnable { updatePlaybackControls() }
    private val observer = object : ContentObserver(main) {
        override fun onChange(selfChange: Boolean) {
            main.removeCallbacks(refresh)
            main.postDelayed(refresh, 200)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val open = ViewerLaunch.read(intent)
        if (open == null) {
            finish()
            return
        }
        launch = open
        val current = ViewerMedia.restore(savedInstanceState?.getBundle("media"), open.sort) ?: open.initial
        navigation = ViewerNavigation(current)
        seekPosition = savedInstanceState?.getInt("seek") ?: 0
        controlsVisible = savedInstanceState?.getBoolean("controls") ?: current.key.video
        val reduced = getSharedPreferences("nuvia_preferences", MODE_PRIVATE).getBoolean("reduceMotion", false) ||
            !ValueAnimator.areAnimatorsEnabled()
        pager = ViewerPager(this, reduced, { navigation.neighbor(it) != null }, ::move) {
            controlsVisible = !controlsVisible
            systemBars.showControls(controlsVisible)
            updatePlaybackControls()
        }
        val root = FrameLayout(this).apply { setBackgroundColor(Color.BLACK) }
        root.addView(pager, FrameLayout.LayoutParams(-1, -1))
        videoControls = createVideoControls()
        root.addView(videoControls, FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM))
        systemBars.configure(root, videoControls)
        setContentView(root)
        root.requestApplyInsets()
    }

    override fun onStart() {
        super.onStart()
        if (!::pager.isInitialized) return
        work.start()
        registerObserver()
        renderCurrent()
    }

    override fun onResume() {
        super.onResume()
        resumed = true
        if (!::pager.isInitialized) return
        systemBars.showControls(controlsVisible)
        animatedImage?.start()
        updatePlaybackControls()
    }

    override fun onPause() {
        resumed = false
        rememberPlaybackPosition()
        video?.pause()
        animatedImage?.stop()
        main.removeCallbacks(tick)
        if (::pager.isInitialized) pager.cancelInteraction()
        super.onPause()
    }

    override fun onStop() {
        work.stop()
        main.removeCallbacks(refresh)
        if (observing) contentResolver.unregisterContentObserver(observer)
        observing = false
        neighborJobs.cancel()
        favoriteJobs.cancel()
        if (::pager.isInitialized) {
            releaseCurrent()
            navigation.clearNeighbors()
            updatePreviews()
            previews.evictAll()
        }
        super.onStop()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        if (::navigation.isInitialized) {
            rememberPlaybackPosition()
            outState.putBundle("media", navigation.current.bundle())
            outState.putInt("seek", seekPosition)
            outState.putBoolean("controls", controlsVisible)
        }
        super.onSaveInstanceState(outState)
    }

    override fun onDestroy() {
        mediaJobs.close()
        neighborJobs.close()
        favoriteJobs.close()
        main.removeCallbacksAndMessages(null)
        super.onDestroy()
    }

    private fun move(direction: PageDirection) {
        val keepCurrent = !launch.filter.favorites || favoriteMarked
        if (!resumed || !navigation.move(direction, rememberCurrent = keepCurrent)) return
        seekPosition = 0
        if (navigation.current.key.video) {
            controlsVisible = true
            systemBars.showControls(true)
        }
        renderCurrent()
    }

    private fun renderCurrent() {
        clearFavoriteState()
        releaseCurrent()
        token = work.newPage()
        val pageToken = token
        val current = navigation.current
        val uri = Uri.parse(current.uri)
        val kind = if (current.key.video) MediaKind.VIDEO else MediaKind.IMAGE
        pager.contentDescription = if (kind.video) "Video viewer" else "Photo viewer"
        updatePlaybackControls()
        updatePreviews()
        loadNeighbors()
        if (kind !in access.kinds()) {
            unavailable()
            return
        }
        val preview = previews.get(current.uri)?.let { bitmap ->
            ImageView(this).apply {
                scaleType = ImageView.ScaleType.FIT_CENTER
                setImageBitmap(bitmap)
                pager.page.addView(this, FrameLayout.LayoutParams(-1, -1))
            }
        }
        val progress = ProgressBar(this).apply {
            contentDescription = "Loading media"
            indeterminateTintList = ColorStateList.valueOf(Color.WHITE)
        }
        pager.page.addView(progress, FrameLayout.LayoutParams(dp(32), dp(32), Gravity.CENTER))
        val display = resources.displayMetrics
        val maxEdge = (maxOf(display.widthPixels, display.heightPixels) * 1.5f).roundToInt().coerceIn(1, 3072)
        mediaJobs.run { signal ->
            val favorite = readFavorite(uri, signal)
            val drawable = if (kind.video) null else decodeImage(uri, maxEdge, signal)
            val available = if (kind.video) canRead(uri, signal) else drawable != null
            main.post {
                if (work.accepts(pageToken) && !signal.isCanceled) {
                    when {
                        !available -> unavailable()
                        kind.video -> showVideo(uri, pageToken, progress, preview)
                        drawable != null -> showPhoto(drawable)
                        else -> Unit
                    }
                    showFavoriteState(favorite)
                }
            }
        }
    }

    private fun readFavorite(uri: Uri, signal: CancellationSignal): Pair<FavoriteIdentity, Boolean>? = try {
        repository.favoriteIdentity(uri, signal)?.let { it to favorites.contains(it) }
    } catch (_: Exception) {
        null
    }

    private fun clearFavoriteState() {
        favoriteIdentity = null
        favoriteMarked = false
        savingFavorite = false
    }

    private fun showFavoriteState(state: Pair<FavoriteIdentity, Boolean>?) {
        favoriteIdentity = state?.first
        favoriteMarked = state?.second == true
        updatePlaybackControls()
    }

    private fun toggleFavorite() {
        val identity = favoriteIdentity ?: return
        if (!resumed || savingFavorite || access.kinds().none { it.video == identity.video }) return
        val pageToken = token
        val marked = !favoriteMarked
        savingFavorite = true
        updatePlaybackControls()
        favoriteJobs.run { signal ->
            val saved = try {
                val current = repository.favoriteIdentity(Uri.parse(identity.uri), signal)
                if (!signal.isCanceled && current == identity) {
                    favorites.set(identity, marked)
                    true
                } else {
                    false
                }
            } catch (_: Exception) {
                false
            }
            main.post {
                if (work.accepts(pageToken) && !signal.isCanceled) {
                    savingFavorite = false
                    if (saved) {
                        showFavoriteState(identity to marked)
                        if (launch.filter.favorites) loadNeighbors()
                    } else {
                        android.widget.Toast.makeText(this, "Could not update Favorites", android.widget.Toast.LENGTH_SHORT).show()
                        updatePlaybackControls()
                    }
                }
            }
        }
    }

    private fun decodeImage(uri: Uri, maxEdge: Int, signal: CancellationSignal): Drawable? = try {
        signal.throwIfCanceled()
        ImageDecoder.decodeDrawable(ImageDecoder.createSource(contentResolver, uri)) { config, info, _ ->
            signal.throwIfCanceled()
            val size = info.size
            val scale = maxEdge.toDouble() / maxOf(size.width, size.height)
            if (scale < 1) {
                config.setTargetSize(
                    (size.width * scale).roundToInt().coerceAtLeast(1),
                    (size.height * scale).roundToInt().coerceAtLeast(1)
                )
            }
        }
    } catch (_: Exception) {
        null
    }

    private fun canRead(uri: Uri, signal: CancellationSignal): Boolean = try {
        contentResolver.openAssetFileDescriptor(uri, "r", signal)?.use { true } ?: false
    } catch (_: Exception) {
        false
    }

    private fun showPhoto(drawable: Drawable) {
        pager.page.removeAllViews()
        val picture = ZoomPicture(this).apply { setImageDrawable(drawable) }
        pager.picture = picture
        pager.page.addView(picture, FrameLayout.LayoutParams(-1, -1))
        animatedImage = drawable as? AnimatedImageDrawable
        if (resumed) animatedImage?.start()
    }

    private fun showVideo(uri: Uri, pageToken: Int, progress: View, preview: ImageView?) {
        val player = object : VideoView(this) {
            override fun onTouchEvent(event: MotionEvent): Boolean = false
        }.apply { importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO }
        video = player
        pager.page.addView(player, 0, FrameLayout.LayoutParams(-1, -1, Gravity.CENTER))
        player.setOnPreparedListener {
            if (video === player && work.accepts(pageToken)) {
                prepared = true
                if (preview != null) pager.page.removeView(preview)
                pager.page.removeView(progress)
                player.seekTo(seekPosition.coerceIn(1, player.duration.coerceAtLeast(1)))
                updatePlaybackControls()
            }
        }
        player.setOnCompletionListener { updatePlaybackControls() }
        player.setOnErrorListener { _, _, _ ->
            if (video === player && work.accepts(pageToken)) unavailable()
            true
        }
        player.setVideoURI(uri)
    }

    private fun unavailable() {
        clearFavoriteState()
        releaseCurrent()
        pager.page.addView(TextView(this).apply {
            text = "This item is unavailable or unsupported on this device."
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setPadding(dp(24), dp(16), dp(24), dp(16))
            accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
        }, FrameLayout.LayoutParams(-1, -2, Gravity.CENTER))
        updatePlaybackControls()
    }

    private fun releaseCurrent() {
        main.removeCallbacks(tick)
        mediaJobs.cancel()
        animatedImage?.stop()
        animatedImage = null
        video?.apply {
            setOnPreparedListener(null)
            setOnCompletionListener(null)
            setOnErrorListener(null)
            stopPlayback()
        }
        video = null
        prepared = false
        scrubbing = false
        pager.picture = null
        pager.page.removeAllViews()
    }

    private fun rememberPlaybackPosition() {
        if (prepared && !scrubbing) seekPosition = video?.currentPosition ?: seekPosition
    }

    private fun loadNeighbors(revalidate: Boolean = false) {
        val pivot = navigation.current
        val pageToken = token
        val allowed = access.kinds()
        val currentKind = if (pivot.key.video) MediaKind.VIDEO else MediaKind.IMAGE
        if (revalidate) {
            navigation.clearNeighbors()
            previews.evictAll()
            updatePreviews()
        }
        neighborJobs.run { signal ->
            if (revalidate && (currentKind !in allowed || !canRead(Uri.parse(pivot.uri), signal))) {
                main.post {
                    if (work.accepts(pageToken) && !signal.isCanceled) unavailable()
                }
            }
            val neighbors = try {
                fun read(reverse: Boolean): List<ViewerMedia> =
                    repository.page(
                        allowed, ViewerNavigation.RADIUS, pivot.key, launch.album, signal,
                        launch.sort, reverse, filter = launch.filter
                    )
                        .mapNotNull { row ->
                            val uri = row["uri"] as? String ?: return@mapNotNull null
                            ViewerMedia.parse(uri, row["orderValue"], launch.sort)
                        }
                read(true) to read(false)
            } catch (_: Exception) {
                null
            }
            main.post {
                if (work.accepts(pageToken) && !signal.isCanceled) {
                    if (neighbors == null) navigation.clearNeighbors()
                    else navigation.replaceNeighbors(pivot, neighbors.first, neighbors.second)
                    updatePreviews()
                }
            }
            if (neighbors != null) {
                for (item in listOfNotNull(neighbors.first.firstOrNull(), neighbors.second.firstOrNull())) {
                    if (signal.isCanceled) break
                    val bitmap = previews.get(item.uri) ?: try {
                        contentResolver.loadThumbnail(Uri.parse(item.uri), Size(512, 512), signal)
                    } catch (_: Exception) {
                        null
                    }
                    if (bitmap != null) main.post {
                        if (work.accepts(pageToken) && !signal.isCanceled) {
                            previews.put(item.uri, bitmap)
                            updatePreviews()
                        }
                    }
                }
            }
        }
    }

    private fun updatePreviews() {
        for (direction in PageDirection.values()) {
            val item = navigation.neighbor(direction)
            pager.setPreview(direction, item?.let { previews.get(it.uri) })
        }
    }

    private fun registerObserver() {
        try {
            for (kind in MediaKind.values()) {
                contentResolver.registerContentObserver(kind.collection(MediaStore.VOLUME_EXTERNAL), true, observer)
            }
            contentResolver.registerContentObserver(MediaStore.Files.getContentUri(MediaStore.VOLUME_EXTERNAL), true, observer)
            observing = true
        } catch (_: SecurityException) {
            contentResolver.unregisterContentObserver(observer)
        }
    }

    private fun createVideoControls() = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.END or Gravity.CENTER_VERTICAL
        visibility = View.GONE
        play = Button(this@MediaViewerActivity).apply {
            text = "Play"
            setOnClickListener {
                val player = video ?: return@setOnClickListener
                if (!prepared || !resumed) return@setOnClickListener
                if (player.isPlaying) player.pause() else player.start()
                updatePlaybackControls()
            }
        }
        seek = SeekBar(this@MediaViewerActivity).apply {
            contentDescription = "Seek video"
            progressTintList = ColorStateList.valueOf(Color.WHITE)
            thumbTintList = ColorStateList.valueOf(Color.WHITE)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onStartTrackingTouch(bar: SeekBar) { scrubbing = true }
                override fun onStopTrackingTouch(bar: SeekBar) {
                    scrubbing = false
                    updatePlaybackControls()
                }

                override fun onProgressChanged(bar: SeekBar, progress: Int, fromUser: Boolean) {
                    if (fromUser && prepared) {
                        seekPosition = progress
                        video?.seekTo(progress)
                    }
                }
            })
        }
        addView(play, LinearLayout.LayoutParams(-2, dp(48)))
        addView(seek, LinearLayout.LayoutParams(0, dp(48), 1f))
        favoriteButton = ImageButton(this@MediaViewerActivity).apply {
            val circle = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(0xB0000000.toInt())
            }
            background = RippleDrawable(ColorStateList.valueOf(0x44FFFFFF), circle, null)
            setImageResource(R.drawable.viewer_favorite_outline)
            imageTintList = ColorStateList.valueOf(Color.WHITE)
            contentDescription = "Add to Favorites"
            setOnClickListener { toggleFavorite() }
        }
        addView(favoriteButton, LinearLayout.LayoutParams(dp(48), dp(48)))
    }

    private fun updatePlaybackControls() {
        main.removeCallbacks(tick)
        val player = video
        val active = prepared && resumed && player != null
        val hasFavorite = favoriteIdentity != null
        videoControls.visibility = if (controlsVisible && (prepared || hasFavorite)) View.VISIBLE else View.GONE
        videoControls.setBackgroundColor(if (prepared) 0xD9000000.toInt() else Color.TRANSPARENT)
        play.visibility = if (prepared) View.VISIBLE else View.GONE
        seek.visibility = if (prepared) View.VISIBLE else View.GONE
        favoriteButton.visibility = if (hasFavorite) View.VISIBLE else View.GONE
        favoriteButton.isEnabled = resumed && hasFavorite && !savingFavorite
        if (favoriteButton.isSelected != favoriteMarked) {
            favoriteButton.isSelected = favoriteMarked
            favoriteButton.contentDescription = if (favoriteMarked) "Remove from Favorites" else "Add to Favorites"
            favoriteButton.setImageResource(if (favoriteMarked) R.drawable.viewer_favorite_filled else R.drawable.viewer_favorite_outline)
        }
        play.isEnabled = active
        seek.isEnabled = active
        play.text = if (player?.isPlaying == true) "Pause" else "Play"
        if (prepared && player != null && !scrubbing) {
            seek.max = player.duration.coerceAtLeast(1)
            seek.progress = player.currentPosition
        }
        if (active && controlsVisible && player?.isPlaying == true) main.postDelayed(tick, 250)
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).roundToInt()

    /** One pending job per worker, with stale results discarded even if decoding is already running. */
    private class LatestJob {
        private val executor = ThreadPoolExecutor(1, 1, 0L, TimeUnit.MILLISECONDS, LinkedBlockingQueue())
        private var signal: CancellationSignal? = null
        private var task: Future<*>? = null

        fun run(action: (CancellationSignal) -> Unit) {
            cancel()
            val next = CancellationSignal()
            signal = next
            task = executor.submit { action(next) }
        }

        fun cancel() {
            signal?.cancel()
            signal = null
            task?.cancel(false)
            task = null
            executor.purge()
        }

        fun close() {
            cancel()
            executor.shutdownNow()
        }
    }
}
