package com.aylinlabs.nuvia

import android.Manifest
import android.animation.ValueAnimator
import android.app.Activity
import android.app.ActivityManager
import android.app.AlertDialog
import android.content.ComponentCallbacks2
import android.content.pm.PackageManager
import android.content.res.ColorStateList
import android.database.ContentObserver
import android.graphics.Color
import android.graphics.drawable.AnimatedImageDrawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.net.Uri
import android.os.Bundle
import android.os.CancellationSignal
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.util.LruCache
import android.view.Gravity
import android.view.View
import android.view.accessibility.AccessibilityManager
import android.widget.Button
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import java.util.concurrent.Future
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

@UnstableApi
class MediaViewerActivity : Activity() {
    private val main = Handler(Looper.getMainLooper())
    private val mediaJobs = LatestJob()
    private val neighborJobs = LatestJob()
    private val favoriteJobs = LatestJob()
    private val detailJobs = LatestJob()
    private val metadataJobs = LatestJob()
    private val metadata by lazy { MediaDetailsReader(contentResolver) }
    private var detailsSheet: MediaDetailsSheet? = null
    private var detailsSnapshot: DetailsSnapshot? = null
    private var requestingPhotoLocation = false
    private var reducedMotion = false
    private val photos by lazy { PhotoDecoder(contentResolver, resources) }
    private var detailSession: PhotoDetails? = null
    private var savedZoom = PhotoZoom()
    private var trimmed = false
    private val constrainedDevice by lazy {
        val manager = getSystemService(ActivityManager::class.java)
        manager.isLowRamDevice || manager.memoryClass < 192
    }
    private val constrained get() = constrainedDevice || trimmed
    private val loadDetail = Runnable { refinePhoto() }
    private val work = ViewerWork()
    private val favorites by lazy { FavoriteStore.get(this) }
    private val repository by lazy { MediaRepository(contentResolver, favorites) }
    private val access by lazy { MediaAccess(this) }
    private val systemBars by lazy { ViewerWindow(window) }
    private val previews by lazy {
        object : LruCache<String, ViewerPreview>((if (constrainedDevice) 4 else 10) * 1024 * 1024) {
            override fun sizeOf(key: String, value: ViewerPreview) = value.bitmap.allocationByteCount
        }
    }
    private lateinit var launch: ViewerLaunch
    private lateinit var navigation: ViewerNavigation
    private lateinit var pager: ViewerPager
    private lateinit var videoControls: VideoViewerControls
    private lateinit var favoriteButton: ImageButton
    private var favoriteIdentity: FavoriteIdentity? = null
    private var favoriteMarked = false
    private var savingFavorite = false
    private var video: LocalVideoPlayer? = null
    private var videoState = VideoPlaybackState()
    private var videoDialog: AlertDialog? = null
    private var seekHint: View? = null
    private var animatedImage: AnimatedImageDrawable? = null
    private var resumed = false
    private var observing = false
    private var controlsVisible = false
    private var token = 0
    private val refresh = Runnable {
        detailsSnapshot = null
        detailsSheet?.let(::loadMediaDetails)
        loadNeighbors(revalidate = true)
    }
    private val tick = Runnable { updatePlaybackControls() }
    private val hideControls = Runnable { if (mayHideControls()) setControlsVisible(false) }
    private val hideSeekHint = Runnable { clearSeekHint() }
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
        videoState = VideoPlaybackState.restore(savedInstanceState?.getBundle("video"))
        if (savedInstanceState != null) {
            savedZoom = PhotoZoom(savedInstanceState.getDouble("photoZoom", 1.0),
                PhotoPoint(savedInstanceState.getDouble("photoCenterX", .5), savedInstanceState.getDouble("photoCenterY", .5)))
        }
        controlsVisible = savedInstanceState?.getBoolean("controls") ?: current.key.video
        reducedMotion = getSharedPreferences("nuvia_preferences", MODE_PRIVATE).getBoolean("reduceMotion", false) ||
            !ValueAnimator.areAnimatorsEnabled()
        pager = ViewerPager(this, reducedMotion, { detailsSheet == null && navigation.neighbor(it) != null }, ::move) {
            setControlsVisible(!controlsVisible)
        }
        pager.onVideoDoubleTap = ::seekOnDoubleTap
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
        video?.setForeground(true)
        animatedImage?.start()
        pager.picture?.let(::queuePhotoDetail)
        updatePlaybackControls()
    }

    override fun onPause() {
        resumed = false
        if (!requestingPhotoLocation) dismissMediaDetails()
        detailsSnapshot = null
        rememberVideo()
        rememberZoom()
        main.removeCallbacks(loadDetail)
        detailJobs.cancel()
        video?.setForeground(false)
        animatedImage?.stop()
        main.removeCallbacks(tick)
        main.removeCallbacks(hideControls)
        clearSeekHint()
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
            rememberVideo()
            outState.putBundle("media", navigation.current.bundle())
            outState.putBundle("video", videoState.bundle())
            outState.putBoolean("controls", controlsVisible)
            rememberZoom()
            outState.putDouble("photoZoom", savedZoom.scale)
            outState.putDouble("photoCenterX", savedZoom.center.x)
            outState.putDouble("photoCenterY", savedZoom.center.y)
        }
        super.onSaveInstanceState(outState)
    }

    override fun onDestroy() {
        if (::pager.isInitialized) releaseCurrent()
        mediaJobs.close()
        neighborJobs.close()
        favoriteJobs.close()
        metadataJobs.close()
        releaseDetails()
        detailJobs.close()
        main.removeCallbacksAndMessages(null)
        super.onDestroy()
    }

    private fun move(direction: PageDirection) {
        val keepCurrent = !launch.filter.favorites || favoriteMarked
        if (!resumed || detailsSheet != null || !navigation.move(direction, rememberCurrent = keepCurrent)) return
        videoState = VideoPlaybackState()
        savedZoom = PhotoZoom()
        if (navigation.current.key.video) {
            controlsVisible = true
            systemBars.showControls(true)
        }
        renderCurrent()
    }

    private fun renderCurrent() {
        detailsSnapshot = null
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
        if (kind !in access.kinds()) {
            loadNeighbors()
            unavailable()
            return
        }
        val cached = previews.get(current.uri)
        val preview = cached?.let {
            ImageView(this).apply {
                scaleType = ImageView.ScaleType.FIT_CENTER
                setImageBitmap(it.bitmap)
                pager.page.addView(this, FrameLayout.LayoutParams(-1, -1))
            }
        }
        val progress = ProgressBar(this).apply {
            contentDescription = "Loading media"
            indeterminateTintList = ColorStateList.valueOf(Color.WHITE)
        }
        if (preview == null) pager.page.addView(progress, FrameLayout.LayoutParams(dp(32), dp(32), Gravity.CENTER))
        val display = resources.displayMetrics
        val viewport = PhotoSize((pager.width.takeIf { it > 0 } ?: display.widthPixels).coerceAtLeast(1),
            (pager.height.takeIf { it > 0 } ?: display.heightPixels).coerceAtLeast(1))
        val baseEdge = if (constrained) 1600 else 2048
        val basePixels = if (constrained) 1_100_000 else 2_200_000
        mediaJobs.run { signal ->
            val photo = if (kind.video || signal.isCanceled) null else {
                val reusable = cached?.frame?.takeIf {
                    val target = PhotoSampling.target(it.source, viewport, baseEdge, basePixels)
                    it.raster.width >= target.width && it.raster.height >= target.height && canRead(uri, signal)
                }
                reusable ?: photos.frame(uri, viewport, baseEdge, basePixels, signal)
            }
            val available = kind.video || photo != null
            val favorite = if (signal.isCanceled) null else readFavorite(uri, signal)
            main.post {
                if (work.accepts(pageToken) && !signal.isCanceled) {
                    when {
                        !available -> unavailable()
                        kind.video -> showVideo(uri, pageToken, progress, preview)
                        photo != null -> {
                            val bitmap = photo.bitmap
                            if (photo.canRefine && bitmap != null && bitmap.allocationByteCount <= previews.maxSize() / 2) {
                                previews.put(current.uri, ViewerPreview(bitmap, photo))
                            }
                            showPhoto(photo)
                        }
                    }
                    showFavoriteState(favorite)
                }
            }
        }
        loadNeighbors()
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

    private fun canRead(uri: Uri, signal: CancellationSignal): Boolean = try {
        contentResolver.openAssetFileDescriptor(uri, "r", signal)?.use { true } ?: false
    } catch (_: Exception) {
        false
    }

    private fun showPhoto(frame: PhotoFrame) {
        pager.page.removeAllViews()
        val picture = ZoomPicture(this, frame, savedZoom, ::queuePhotoDetail)
        pager.picture = picture
        pager.page.addView(picture, FrameLayout.LayoutParams(-1, -1))
        animatedImage = frame.drawable as? AnimatedImageDrawable
        if (resumed) animatedImage?.start()
    }

    private fun rememberZoom() {
        pager.picture?.let { savedZoom = it.state }
    }

    private fun queuePhotoDetail(picture: ZoomPicture) {
        main.removeCallbacks(loadDetail)
        val frame = picture.frame
        val viewport = picture.viewport
        if (!resumed || viewport == null || !picture.zoomed || !frame.canRefine ||
            !PhotoSampling.needsDetail(frame.source, viewport.scale, frame.raster)) {
            releaseDetails()
            picture.clearDetail(releaseFrame = false)
            return
        }
        // Keep pinch and pan synchronous. Refine the latest viewport after a brief quiet period.
        main.postDelayed(loadDetail, 65)
    }

    private fun refinePhoto() {
        val picture = pager.picture ?: return
        val viewport = picture.viewport ?: return
        val pageToken = token
        if (!resumed || !work.accepts(pageToken)) return
        val session = detailSession ?: PhotoDetails(photos, Uri.parse(navigation.current.uri), picture.frame)
            .also { detailSession = it }
        val limitMemory = constrained
        val rendererEdge = picture.rendererEdge
        detailJobs.run { signal ->
            val detail = session.load(viewport, limitMemory, rendererEdge, signal)
            if (detail != null && !signal.isCanceled) main.post {
                if (work.accepts(pageToken) && !signal.isCanceled && pager.picture === picture && picture.zoomed) {
                    picture.showDetail(detail)
                }
            }
        }
    }

    private fun releaseDetails() {
        main.removeCallbacks(loadDetail)
        detailJobs.cancel()
        val old = detailSession
        detailSession = null
        if (old != null) detailJobs.afterCurrent { old.close() }
    }

    @Suppress("DEPRECATION")
    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW) trimPhotos()
    }

    override fun onLowMemory() {
        super.onLowMemory()
        trimPhotos()
    }

    private fun trimPhotos() {
        trimmed = true
        neighborJobs.cancel()
        releaseDetails()
        previews.evictAll()
        if (::pager.isInitialized) {
            pager.picture?.clearDetail(releaseFrame = true)
            updatePreviews()
        }
    }

    private fun showVideo(uri: Uri, pageToken: Int, progress: View, preview: ImageView?) {
        var session: LocalVideoPlayer? = null
        fun current() = session != null && video === session && work.accepts(pageToken)
        try {
            val player = LocalVideoPlayer(this, videoState,
                onChanged = {
                    if (current()) {
                        progress.visibility = if (session?.ui()?.buffering == true) View.VISIBLE else View.GONE
                        updatePlaybackControls()
                    }
                },
                onFirstFrame = {
                    if (current() && preview != null) pager.page.removeView(preview)
                },
                onFailure = { message ->
                    if (current()) {
                        rememberVideo()
                        unavailable(message, retry = true)
                    }
                })
            session = player
            video = player
            pager.page.addView(player.view, 0, FrameLayout.LayoutParams(-1, -1, Gravity.CENTER))
            if (progress.parent == null) {
                pager.page.addView(progress, FrameLayout.LayoutParams(dp(32), dp(32), Gravity.CENTER))
            }
            progress.contentDescription = "Buffering video"
            player.setForeground(resumed)
            player.open(uri)
            updatePlaybackControls()
        } catch (_: RuntimeException) {
            unavailable("Could not start video playback.", retry = true)
        } catch (_: OutOfMemoryError) {
            unavailable("Video playback ran out of memory.", retry = true)
        }
    }

    private fun unavailable(message: String = VIDEO_UNAVAILABLE, retry: Boolean = false) {
        clearFavoriteState()
        releaseCurrent(closeDetails = false)
        detailsSnapshot = null
        metadataJobs.cancel()
        detailsSheet?.unavailable()
        pager.page.addView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(24), dp(16), dp(24), dp(16))
            addView(TextView(this@MediaViewerActivity).apply {
                text = message
                setTextColor(Color.WHITE)
                gravity = Gravity.CENTER
                accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
            }, LinearLayout.LayoutParams(-1, -2))
            if (retry) addView(Button(this@MediaViewerActivity, null, android.R.attr.borderlessButtonStyle).apply {
                text = "Retry playback"
                setOnClickListener { if (resumed) renderCurrent() }
            }, LinearLayout.LayoutParams(-2, dp(48)))
        }, FrameLayout.LayoutParams(-1, -2, Gravity.CENTER))
        updatePlaybackControls()
    }

    private fun releaseCurrent(closeDetails: Boolean = true) {
        if (closeDetails) dismissMediaDetails()
        main.removeCallbacks(tick)
        main.removeCallbacks(hideControls)
        clearSeekHint()
        mediaJobs.cancel()
        releaseDetails()
        animatedImage?.stop()
        animatedImage = null
        videoDialog?.setOnDismissListener(null)
        videoDialog?.dismiss()
        videoDialog = null
        val player = video
        video = null
        player?.close()
        pager.picture?.setImageDrawable(null)
        pager.picture = null
        pager.page.removeAllViews()
    }

    private fun rememberVideo() {
        video?.let { videoState = it.snapshot() }
    }

    private fun seekOnDoubleTap(fraction: Float): Boolean {
        val player = video ?: return false
        val delta = videoJump(fraction)
        if (delta == 0L) return false
        if (player.jump(delta)) {
            clearSeekHint()
            val hint = TextView(this).apply {
                text = if (delta < 0) "−10 s" else "+10 s"
                setTextColor(Color.WHITE)
                setPadding(dp(12), dp(8), dp(12), dp(8))
                setBackgroundColor(0xB0000000.toInt())
                importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            }
            val side = if (delta < 0) Gravity.LEFT else Gravity.RIGHT
            pager.page.addView(hint, FrameLayout.LayoutParams(-2, -2, Gravity.CENTER_VERTICAL or side).apply {
                leftMargin = dp(32)
                rightMargin = dp(32)
            })
            seekHint = hint
            main.postDelayed(hideSeekHint, 650L)
            updatePlaybackControls(resetHide = true)
        }
        return true
    }

    private fun clearSeekHint() {
        main.removeCallbacks(hideSeekHint)
        seekHint?.let { pager.page.removeView(it) }
        seekHint = null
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
                    if (previews.get(item.uri) != null) continue
                    val uri = Uri.parse(item.uri)
                    val preview = if (item.key.video) photos.thumbnail(uri, signal)
                        else photos.preview(uri, signal) ?: photos.thumbnail(uri, signal)
                    if (preview != null) main.post {
                        if (work.accepts(pageToken) && !signal.isCanceled && previews.get(item.uri) == null) {
                            previews.put(item.uri, preview)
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
            pager.setPreview(direction, item?.let { previews.get(it.uri)?.bitmap })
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

    private fun createVideoControls(): VideoViewerControls {
        favoriteButton = ImageButton(this).apply {
            val circle = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(0xB0000000.toInt())
            }
            background = RippleDrawable(ColorStateList.valueOf(0x44FFFFFF), circle, null)
            setImageResource(R.drawable.viewer_favorite_outline)
            imageTintList = ColorStateList.valueOf(Color.WHITE)
            contentDescription = "Add to Favorites"
            setOnClickListener {
                toggleFavorite()
                updatePlaybackControls(resetHide = true)
            }
        }
        val information = ImageButton(this).apply {
            val circle = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(0xB0000000.toInt())
            }
            background = RippleDrawable(ColorStateList.valueOf(0x44FFFFFF), circle, null)
            setImageResource(R.drawable.viewer_media_details)
            imageTintList = ColorStateList.valueOf(Color.WHITE)
            contentDescription = "Media details"
            setOnClickListener { openMediaDetails() }
        }
        return VideoViewerControls(this, favoriteButton, information,
            onPlay = { video?.togglePlay(); updatePlaybackControls(resetHide = true) },
            onMute = { video?.toggleMute(); updatePlaybackControls(resetHide = true) },
            onSpeed = ::showSpeed,
            onOptions = ::showVideoOptions,
            onSeek = { video?.seek(it); updatePlaybackControls(resetHide = true) },
            onScrubbing = { updatePlaybackControls(resetHide = true) }
        )
    }

    private fun setControlsVisible(visible: Boolean) {
        controlsVisible = visible
        systemBars.showControls(visible)
        updatePlaybackControls(resetHide = true)
    }

    private fun mayHideControls(): Boolean = resumed && controlsVisible && !videoControls.scrubbing &&
        videoDialog == null && detailsSheet == null && video?.ui()?.playing == true &&
        !getSystemService(AccessibilityManager::class.java).isTouchExplorationEnabled

    private fun updatePlaybackControls(resetHide: Boolean = false) {
        main.removeCallbacks(tick)
        val player = video
        val state = player?.ui()
        val hasFavorite = favoriteIdentity != null
        videoControls.render(state, controlsVisible, resumed, hasFavorite)
        player?.placeSubtitles(controlsVisible)
        favoriteButton.isEnabled = resumed && hasFavorite && !savingFavorite
        if (favoriteButton.isSelected != favoriteMarked) {
            favoriteButton.isSelected = favoriteMarked
            favoriteButton.contentDescription = if (favoriteMarked) "Remove from Favorites" else "Add to Favorites"
            favoriteButton.setImageResource(if (favoriteMarked) R.drawable.viewer_favorite_filled else R.drawable.viewer_favorite_outline)
        }
        val autoHide = mayHideControls()
        if (!autoHide || resetHide) main.removeCallbacks(hideControls)
        if (autoHide && !main.hasCallbacks(hideControls)) main.postDelayed(hideControls, 3200L)
        if (resumed && controlsVisible && state?.playing == true) main.postDelayed(tick, 250)
    }

    private fun showSpeed() {
        val player = video ?: return
        showVideoDialog(player, "Playback speed", videoSpeeds.map(::videoSpeedLabel).toTypedArray(),
            videoSpeeds.indexOf(player.ui().speed)) { player.speed(videoSpeeds[it]) }
    }

    private fun showVideoOptions() {
        val player = video ?: return
        showVideoDialog(player, "Video options", arrayOf("Aspect ratio", "Audio tracks", "Subtitles")) { option ->
            when (option) {
                0 -> {
                    val modes = VideoFit.values()
                    showVideoDialog(player, "Aspect ratio", modes.map { it.label }.toTypedArray(),
                        modes.indexOf(player.snapshot().fit)) { player.resize(modes[it]) }
                }
                1 -> showTracks(player, C.TRACK_TYPE_AUDIO)
                2 -> showTracks(player, C.TRACK_TYPE_TEXT)
            }
        }
    }

    private fun showTracks(player: LocalVideoPlayer, type: Int) {
        val audio = type == C.TRACK_TYPE_AUDIO
        val title = if (audio) "Audio tracks" else "Subtitles"
        val tracks = player.tracks(type)
        if (tracks.isEmpty()) {
            showVideoDialog(player, title, emptyArray())
            return
        }
        val saved = player.snapshot()
        val selected = if (audio) saved.audio else saved.subtitles
        val choices = (listOf(if (audio) "Automatic" else "Off") + tracks.map { it.label }).toTypedArray()
        showVideoDialog(player, title, choices, tracks.indexOfFirst { it.key == selected } + 1) {
            player.selectTrack(type, tracks.getOrNull(it - 1)?.key)
        }
    }

    private fun showVideoDialog(
        player: LocalVideoPlayer,
        title: String,
        options: Array<String>,
        checked: Int = -1,
        choose: (Int) -> Unit = {}
    ) {
        if (!resumed || video !== player) return
        val builder = AlertDialog.Builder(this).setTitle(title)
        val select = android.content.DialogInterface.OnClickListener { dialog, index ->
            dialog.dismiss()
            if (resumed && video === player) choose(index)
        }
        when {
            options.isEmpty() -> builder.setMessage("No supported tracks available.").setPositiveButton("OK", null)
            checked >= 0 -> builder.setSingleChoiceItems(options, checked, select).setNegativeButton("Cancel", null)
            else -> builder.setItems(options, select)
        }
        videoDialog?.dismiss()
        val dialog = builder.create()
        videoDialog = dialog
        dialog.setOnDismissListener {
            if (videoDialog === dialog) {
                videoDialog = null
                updatePlaybackControls(resetHide = true)
            }
        }
        dialog.show()
        updatePlaybackControls(resetHide = true)
    }

    private fun openMediaDetails() {
        if (!resumed || detailsSheet != null) return
        val item = navigation.current
        pager.cancelInteraction()
        video?.pauseForDetails()
        videoDialog?.dismiss()
        var opened: MediaDetailsSheet? = null
        val sheet = MediaDetailsSheet(this, reducedMotion, ::requestPhotoLocation,
            canCopy = { sensitive -> detailsSheet != null && detailsSheet === opened &&
                navigation.current == item && canReadDetails(item) && (!sensitive || hasPhotoLocation()) },
            onDismiss = {
                if (detailsSheet === opened) {
                    detailsSheet = null
                    metadataJobs.cancel()
                    updatePlaybackControls(resetHide = true)
                }
            })
        opened = sheet
        detailsSheet = sheet
        sheet.loading()
        sheet.show()
        loadMediaDetails(sheet)
        updatePlaybackControls(resetHide = true)
    }

    private fun canReadDetails(item: ViewerMedia): Boolean =
        (if (item.key.video) MediaKind.VIDEO else MediaKind.IMAGE) in access.kinds()

    private fun hasPhotoLocation(): Boolean =
        checkSelfPermission(Manifest.permission.ACCESS_MEDIA_LOCATION) == PackageManager.PERMISSION_GRANTED

    private fun loadMediaDetails(sheet: MediaDetailsSheet) {
        val item = navigation.current
        if (!canReadDetails(item)) {
            metadataJobs.cancel()
            detailsSnapshot = null
            sheet.unavailable()
            return
        }
        val pageToken = token
        val location = !item.key.video && hasPhotoLocation()
        val previous = detailsSnapshot
        sheet.loading()
        metadataJobs.run { signal ->
            val snapshot = runCatching {
                metadata.read(Uri.parse(item.uri), item.key.video, location, previous, signal)
            }.getOrNull()
            main.post {
                if (signal.isCanceled || detailsSheet !== sheet || !work.accepts(pageToken) || navigation.current != item) {
                    return@post
                }
                if (!canReadDetails(item)) {
                    detailsSnapshot = null
                    sheet.unavailable()
                } else if (location && !hasPhotoLocation()) {
                    detailsSnapshot = null
                    loadMediaDetails(sheet)
                } else {
                    detailsSnapshot = snapshot
                    if (snapshot == null) sheet.unavailable() else sheet.render(snapshot.details)
                }
            }
        }
    }

    private fun dismissMediaDetails() {
        metadataJobs.cancel()
        val sheet = detailsSheet
        detailsSheet = null
        sheet?.dismiss()
    }

    private fun requestPhotoLocation() {
        val sheet = detailsSheet ?: return
        if (requestingPhotoLocation || navigation.current.key.video || !resumed) return
        if (hasPhotoLocation()) {
            loadMediaDetails(sheet)
            return
        }
        requestingPhotoLocation = true
        requestPermissions(arrayOf(Manifest.permission.ACCESS_MEDIA_LOCATION), PHOTO_LOCATION_REQUEST)
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode != PHOTO_LOCATION_REQUEST) return
        requestingPhotoLocation = false
        detailsSnapshot = null
        detailsSheet?.let(::loadMediaDetails)
    }

    private companion object { const val PHOTO_LOCATION_REQUEST = 810 }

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

        fun afterCurrent(action: () -> Unit) {
            executor.execute(action)
        }

        fun close() {
            cancel()
            executor.shutdown()
        }
    }
}
