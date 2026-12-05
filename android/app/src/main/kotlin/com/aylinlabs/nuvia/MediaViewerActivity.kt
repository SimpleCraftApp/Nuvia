package com.aylinlabs.nuvia

import android.Manifest
import android.app.Activity
import android.app.ActivityManager
import android.app.AlertDialog
import android.content.ComponentCallbacks2
import android.content.Intent
import android.content.res.Configuration
import android.content.pm.PackageManager
import android.content.res.ColorStateList
import android.database.ContentObserver
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.drawable.AnimatedImageDrawable
import android.graphics.drawable.BitmapDrawable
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
import android.widget.Toast
import io.flutter.plugin.common.MethodChannel
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import kotlin.math.roundToInt

@UnstableApi
open class MediaViewerActivity : androidx.fragment.app.FragmentActivity() {
    protected open val externallyOpened = false

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (!externallyOpened) return
        deactivateViewer()
        if (::viewerRoot.isInitialized) viewerRoot.visibility = View.INVISIBLE
        setIntent(intent)
        recreate()
    }
    override fun attachBaseContext(base: android.content.Context) = super.attachBaseContext(GalleryPreferences.localized(base))

    private val main = Handler(Looper.getMainLooper())
    // Let decoded results drain after teardown so rejected, unpublished bitmaps are disposed.
    private val decoded = Handler(Looper.getMainLooper())
    private val mediaJobs = LatestViewerJob()
    private val externalTypeJobs = LatestViewerJob()
    private var resolvedExternalType: String? = null
    private var resolvingExternalType = false
    private val neighborJobs = LatestViewerJob()
    private val videoNeighborJobs = LatestViewerJob()
    private var viewerScreen = ViewerScreen.AUTOMATIC
    private val previewJobs = LatestViewerJob()
    private val favoriteJobs = LatestViewerJob()
    private val detailJobs = LatestViewerJob()
    private val metadataJobs = LatestViewerJob()
    private val metadata by lazy { MediaDetailsReader(this) }
    private var detailsSheet: MediaDetailsSheet? = null
    private var detailsSnapshot: DetailsSnapshot? = null
    private var requestingPhotoLocation = false
    private var reducedMotion = false
    private val photos by lazy { PhotoDecoder(contentResolver, resources) }
    private data class PhotoSession(val generation: Int, val details: PhotoDetails)
    private var detailSession: PhotoSession? = null // Owned by the detail worker.
    private var detailGeneration = 0
    private var detailRequested = false
    private var detailWorkerStarted = false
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
    private val binMedia by lazy { StorageMedia(this) }
    private var binItem: StorageItem? = null
    private var binConsent = false
    private data class BinRequest(val identity: FavoriteIdentity, val restore: Boolean, val access: MediaReadAccess)
    private var pendingBinRequest: BinRequest? = null
    private var binAccessOffer: AnchoredViewerMenu? = null
    private val inBin get() = launch.bin.isNotEmpty()

    private fun readBinItem(uri: String, signal: CancellationSignal): StorageItem? {
        val identity = launch.bin.firstOrNull { it.uri == uri } ?: return null
        return runCatching { binMedia.currentBin(identity, signal) }.getOrNull()
    }
    private val systemBars by lazy { ViewerWindow(window) }
    private val previews by lazy {
        object : LruCache<String, ViewerPreview>((if (constrainedDevice) 4 else 10) * 1024 * 1024) {
            override fun sizeOf(key: String, value: ViewerPreview) = value.bitmap.allocationByteCount
        }
    }
    private lateinit var launch: ViewerLaunch
    private lateinit var navigation: ViewerNavigation
    private lateinit var pager: ViewerPager
    private lateinit var viewerRoot: FrameLayout
    private val chrome by lazy { ViewerChrome(this) }
    private val publicOcr = lazy { PublicPhotoOcr(this, photos, main) }
    private var ocrOverlay: OcrViewerOverlay? = null
    private val actionWorker = lazy { java.util.concurrent.Executors.newSingleThreadExecutor() }
    private val publicPhotoLens by lazy { PublicPhotoLens(this) }
    private val lensShareOptions by lazy { PublicViewerOptions(this) }
    private var lensHandoffInProgress = false
    private val management = lazy { MediaManagement(this, repository, access, actionWorker.value, main) {
        if (resumed && viewerRunning) loadNeighbors(revalidate = true)
    } }
    private val showFilenames by lazy { getSharedPreferences("nuvia_preferences", MODE_PRIVATE)
        .getBoolean("showFilenames", false) }
    private var currentName: String? = null
    private var playbackLocked = false
    private var showPlaybackUnlock = false
    private var currentPosition: String? = null
    private lateinit var videoControls: VideoViewerControls
    private lateinit var videoLevels: ViewerLevels
    private lateinit var favoriteButton: ImageButton
    private lateinit var detailsButton: ImageButton
    private var favoriteIdentity: FavoriteIdentity? = null
    private var favoriteMarked = false
    private var savingFavorite = false
    private var video: LocalVideoPlayer? = null
    private val subtitleJobs = LatestViewerJob()
    private var subtitleFor: String? = null
    private var subtitle: SidecarSubtitle? = null
    private var subtitleRequestFor: String? = null
    private var selectedSubtitleUri: Uri? = null
    private var subtitlePickerReturned = false
    private var resumeAfterSubtitlePicker = false
    private val viewerOptions by lazy { PublicViewerOptions(this) }
    private var freshVideo = true
    private var videoState = VideoPlaybackState()
    private var videoDialog: AlertDialog? = null
    private var overflow: AnchoredViewerMenu? = null
    private var seekHint: View? = null
    private var animatedImage: AnimatedImageDrawable? = null
    private var resumed = false
    private var observing = false
    private var controlsVisible = false
    private var token = 0
    private var launchPreview: ByteArray? = null
    private var origin: ViewerOrigin? = null
    private var returnCover: Bitmap? = null
    private lateinit var morph: ViewerMorph
    private var closingWithMotion = false
    private var skipEntrance = false
    private var editingPhoto = false
    private var gestureProgress = 0f
    private var presentationReady = false
    private var cover: ImageView? = null
    private var loading: ProgressBar? = null
    private val showLoading = Runnable { loading?.visibility = View.VISIBLE }
    private val preloadNeighbors = Runnable { loadAdjacentPreviews() }
    private val refresh = Runnable {
        if (morph.playing && !closingWithMotion) morph.cancel()
        origin = null
        returnCover = null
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

    private var pendingState: Bundle? = null
    private var viewerRunning = false
    private val appGate by lazy { AppLockGate(this, ::activateViewer, ::deactivateViewer) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        volumeControlStream = android.media.AudioManager.STREAM_MUSIC
        pendingState = savedInstanceState
        onBackPressedDispatcher.addCallback(this, object : androidx.activity.OnBackPressedCallback(true) {
            private var tracking = false

            override fun handleOnBackStarted(backEvent: androidx.activity.BackEventCompat) {
                tracking = ocrOverlay == null && ::pager.isInitialized && pager.canDismiss() &&
                    pager.picture?.zoomed != true && origin != null && returnCover != null
            }

            override fun handleOnBackProgressed(backEvent: androidx.activity.BackEventCompat) {
                if (tracking && resumed && appGate.allowed) pager.previewSystemBack(backEvent.progress)
            }

            override fun handleOnBackCancelled() {
                if (tracking && resumed && appGate.allowed) pager.cancelSystemBack()
                tracking = false
            }

            override fun handleOnBackPressed() {
                tracking = false
                if (appGate.consumeBack() || binAccessOffer?.dismiss() == true ||
                    (management.isInitialized() && management.value.dismissAccessOffer()) || overflow?.dismiss() == true) return
                if (ocrOverlay != null) {
                    if (ocrOverlay?.dismissReader() != true) closeOcr()
                    return
                }
                if (::pager.isInitialized && resumed) closeViewer() else finish()
            }
        })
        appGate.create()
    }

    private fun createViewer(savedInstanceState: Bundle?) {
        val open = if (externallyOpened) ExternalMediaRequest.launch(this, intent, intent.type ?: resolvedExternalType) else ViewerLaunch.read(intent)
        if (open == null) {
            finish()
            return
        }
        launch = open
        val current = if (externallyOpened) open.initial else
            ViewerMedia.restore(savedInstanceState?.getBundle("media"), open.sort) ?: open.initial
        navigation = ViewerNavigation(current)
        subtitleRequestFor = savedInstanceState?.getString("subtitleRequestFor")?.takeIf { it == current.uri }
        resumeAfterSubtitlePicker = subtitleRequestFor != null && savedInstanceState?.getBoolean("subtitlePickerPlaying") == true
        subtitlePickerReturned = subtitleRequestFor != null && savedInstanceState?.getBoolean("subtitlePickerReturned") == true
        selectedSubtitleUri = savedInstanceState?.getString("subtitleCandidate")?.let(Uri::parse)
        val savedVideo = savedInstanceState?.getBundle("video")
            ?.takeIf { !externallyOpened || savedInstanceState.getString("externalUri") == current.uri }
        freshVideo = savedVideo == null
        videoState = if (savedVideo == null) viewerOptions.defaults() else VideoPlaybackState.restore(savedVideo)
        if (savedInstanceState != null) {
            savedZoom = PhotoZoom(savedInstanceState.getDouble("photoZoom", 1.0),
                PhotoPoint(savedInstanceState.getDouble("photoCenterX", .5), savedInstanceState.getDouble("photoCenterY", .5)))
        }
        controlsVisible = savedInstanceState?.getBoolean("controls") ?: current.key.video
        if (current.key.video) {
            viewerScreen = ViewerScreen.entries.firstOrNull { it.name == savedInstanceState?.getString("viewerScreen") }
                ?: ViewerScreen.AUTOMATIC
            viewerScreen.applyTo(this)
        }
        val suppliedPreview = if (externallyOpened) null else ViewerLaunchPreview.take(intent)
        if (savedInstanceState == null && current == open.initial) launchPreview = suppliedPreview
        reducedMotion = NuviaVisualTheme.reducedMotion(this)
        val suppliedOrigin = if (externallyOpened) null else ViewerOrigin.take(intent)
        if (!reducedMotion && savedInstanceState == null && launchPreview != null) origin = suppliedOrigin
        systemBars.configureClose(this, reducedMotion)
        pager = ViewerPager(this, reducedMotion, { detailsSheet == null && navigation.neighbor(it) != null }, ::move) {
            if (playbackLocked) {
                showPlaybackUnlock = !showPlaybackUnlock
                updatePlaybackControls()
            } else setControlsVisible(!controlsVisible)
        }
        pager.onVideoDoubleTap = ::seekOnDoubleTap
        viewerRoot = FrameLayout(this).apply { setBackgroundColor(Color.BLACK) }
        viewerRoot.addView(pager, FrameLayout.LayoutParams(-1, -1))
        morph = ViewerMorph(viewerRoot)
        pager.canDismiss = {
            ocrOverlay == null && resumed && appGate.allowed && !playbackLocked && !closingWithMotion && !morph.playing &&
                detailsSheet == null && videoDialog == null && overflow?.showing != true && !videoControls.scrubbing
        }
        pager.onTouchStart = {
            skipEntrance = true
            if (!closingWithMotion && morph.playing) {
                morph.cancel()
                updatePlaybackControls(resetHide = true)
            }
            closingWithMotion
        }
        pager.onDismiss = ::closeViewer
        pager.onDismissProgress = { progress ->
            gestureProgress = progress
            if (::videoControls.isInitialized) videoControls.alpha = 1f - progress
        }
        overflow = AnchoredViewerMenu(this, viewerRoot, reducedMotion) { updatePlaybackControls(resetHide = true) }
        videoLevels = ViewerLevels(this, reducedMotion, ::canAdjustVideoLevels,
            isPlayerMuted = { video?.muted == true },
            unmutePlayer = { video?.toggleMute(); updatePlaybackControls(resetHide = true) })
        pager.videoLevels = videoLevels
        viewerRoot.addView(videoLevels, FrameLayout.LayoutParams(-1, -1))
        videoControls = createVideoControls()
        viewerRoot.addView(videoControls, FrameLayout.LayoutParams(-1, -1))
        systemBars.configure(viewerRoot, videoControls, videoLevels)
        viewerRoot.addOnLayoutChangeListener { _, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom ->
            if (oldRight > oldLeft && oldBottom > oldTop &&
                (left != oldLeft || top != oldTop || right != oldRight || bottom != oldBottom)) {
                refreshViewerViewport()
            }
        }
        setAdaptiveContentView(viewerRoot)
        viewerRoot.requestApplyInsets()
    }

    override fun onConfigurationChanged(configuration: Configuration) {
        super.onConfigurationChanged(configuration)
        refreshViewerViewport()
    }

    override fun onMultiWindowModeChanged(inMultiWindow: Boolean, configuration: Configuration) {
        super.onMultiWindowModeChanged(inMultiWindow, configuration)
        if (inMultiWindow) ViewerScreen.AUTOMATIC.applyTo(this)
        refreshViewerViewport()
    }

    private fun refreshViewerViewport() {
        if (!::pager.isInitialized) return
        cancelMorph()
        if (isFinishing) return
        if (!viewerCanRequestOrientation()) ViewerScreen.AUTOMATIC.applyTo(this)
        overflow?.dismiss(animated = false)
        pager.cancelInteraction()
        viewerRoot.requestApplyInsets()
        clearSeekHint()
        updatePlaybackControls(resetHide = true)
    }

    private fun closeViewer() {
        if (!resumed || !appGate.allowed || closingWithMotion) return
        videoLevels.reset()
        val source = origin
        val bitmap = (pager.picture?.drawable as? BitmapDrawable)?.bitmap ?: returnCover
        if (source != null && bitmap != null && navigation.current == launch.initial &&
            pager.picture?.zoomed != true && !reducedMotion) {
            if (morph.start(source, bitmap, closing = true,
                    active = { resumed && appGate.allowed && !isFinishing },
                    shiftY = pager.dismissOffset, scale = pager.dismissScale,
                    holdForWindowExit = true, onEnd = ::finish)) {
                closingWithMotion = true
                video?.setForeground(false)
                videoControls.visibility = View.INVISIBLE
                return
            }
        }
        finish()
    }

    private fun cancelMorph() {
        if (!::morph.isInitialized) return
        morph.cancel()
        origin = null
        returnCover = null
        if (closingWithMotion && !isFinishing) finish()
    }

    override fun finish() {
        if (::morph.isInitialized && !closingWithMotion) morph.cancel()
        super.finish()
        if (::pager.isInitialized) systemBars.configureLegacyClose(this, reducedMotion)
    }

    override fun onStart() {
        super.onStart()
        appGate.start()
    }

    private fun activateViewer() {
        if (!appGate.allowed || isFinishing) return
        if (!::pager.isInitialized) {
            if (externallyOpened && intent.type == null && resolvedExternalType == null) {
                resolveExternalType()
                return
            }
            createViewer(pendingState)
            pendingState = null
        }
        if (!::pager.isInitialized) return
        if (!viewerRunning) {
            viewerRunning = true
            work.start()
            if (!externallyOpened) registerObserver()
            renderCurrent()
        }
        resumeViewer()
    }

    private fun resolveExternalType() {
        if (resolvingExternalType) return
        resolvingExternalType = true
        val request = intent
        externalTypeJobs.run { signal ->
            val type = ExternalMediaRequest.resolveType(this, request)
            main.post {
                resolvingExternalType = false
                if (signal.isCanceled || !appGate.allowed || isFinishing || request !== intent) return@post
                if (type == null) finish()
                else {
                    resolvedExternalType = type
                    activateViewer()
                }
            }
        }
    }

    private fun resumeViewer() {
        resumed = true
        if (management.isInitialized()) management.value.visible = true
        systemBars.showControls(controlsVisible)
        video?.setForeground(appGate.allowed)
        animatedImage?.start()
        pager.picture?.let(::queuePhotoDetail)
        schedulePreviews()
        updatePlaybackControls()
        applySelectedSubtitle()
    }

    override fun onResume() {
        super.onResume()
        appGate.resume()
        if (appGate.allowed && !resumed) activateViewer()
    }

    override fun onPause() {
        appGate.pause()
        pauseViewer()
        super.onPause()
    }

    private fun pauseViewer() {
        if (!viewerRunning) return
        resumed = false
        closeOcr(restoreControls = false)
        lensHandoffInProgress = false
        binAccessOffer?.dismiss(animated = false)
        videoLevels.reset()
        overflow?.dismiss(animated = false)
        if (editingPhoto && appGate.allowed) morph.cancel()
        else if (!closingWithMotion || !isFinishing || !appGate.allowed) cancelMorph()
        if (management.isInitialized()) management.value.stop()
        if (!requestingPhotoLocation) dismissMediaDetails()
        detailsSnapshot = null
        rememberVideo()
        rememberZoom()
        releaseDetails()
        cancelPreviews()
        videoNeighborJobs.cancel()
        video?.setForeground(false)
        animatedImage?.stop()
        main.removeCallbacks(tick)
        main.removeCallbacks(hideControls)
        clearSeekHint()
        if (::pager.isInitialized) pager.cancelInteraction()
    }

    override fun onStop() {
        if (!editingPhoto || !appGate.allowed || isFinishing) deactivateViewer()
        appGate.stop()
        super.onStop()
    }

    private fun deactivateViewer() {
        if (!viewerRunning) return
        pauseViewer()
        viewerRunning = false
        work.stop()
        main.removeCallbacks(refresh)
        if (observing) contentResolver.unregisterContentObserver(observer)
        observing = false
        neighborJobs.cancel()
        subtitleJobs.cancel()
        favoriteJobs.cancel()
        if (::pager.isInitialized) {
            releaseCurrent()
            currentName = null
            currentPosition = null
            videoControls.caption(null, null)
            videoControls.revealViewerChrome(false, reducedMotion = true)
            navigation.clearNeighbors()
            updatePreviews()
            previews.evictAll()
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        if (externallyOpened && ::navigation.isInitialized) {
            outState.putString("externalUri", navigation.current.uri)
        }
        if (::navigation.isInitialized) {
            rememberVideo()
            outState.putBundle("media", navigation.current.bundle())
            outState.putBundle("video", videoState.bundle())
            outState.putBoolean("controls", controlsVisible)
            outState.putString("viewerScreen", viewerScreen.name)
            rememberZoom()
            outState.putDouble("photoZoom", savedZoom.scale)
            outState.putDouble("photoCenterX", savedZoom.center.x)
            outState.putDouble("photoCenterY", savedZoom.center.y)
        }
        super.onSaveInstanceState(outState)
    }

    override fun onDestroy() {
        work.stop()
        appGate.destroy()
        if (::morph.isInitialized) morph.cancel()
        if (::pager.isInitialized) releaseCurrent()
        mediaJobs.close()
        neighborJobs.close()
        videoNeighborJobs.close()
        subtitleJobs.close()
        externalTypeJobs.close()
        previewJobs.close()
        favoriteJobs.close()
        metadataJobs.close()
        detailJobs.close(if (detailWorkerStarted) ::closePhotoSession else null)
        if (publicOcr.isInitialized()) publicOcr.value.close()
        if (management.isInitialized()) management.value.close()
        if (actionWorker.isInitialized()) actionWorker.value.shutdownNow()
        main.removeCallbacksAndMessages(null)
        super.onDestroy()
    }

    private fun move(direction: PageDirection) {
        val keepCurrent = !launch.filter.favorites || favoriteMarked
        if (!resumed || detailsSheet != null || ocrOverlay != null) return
        rememberVideo()
        if (!navigation.move(direction, rememberCurrent = keepCurrent)) return
        refreshMovedPage()
    }

    private fun moveVideo(direction: PageDirection) {
        if (!resumed || !appGate.allowed || playbackLocked || externallyOpened || detailsSheet != null) return
        val current = navigation.current
        val pageToken = token
        val media = if (inBin) launch.bin else null
        val reverse = direction == PageDirection.PREVIOUS
        videoNeighborJobs.run { signal ->
            val target = runCatching {
                if (media != null) {
                    val at = media.indexOfFirst { it.uri == current.uri }
                    val adjacent = if (reverse) at - 1 downTo 0 else at + 1 until media.size
                    adjacent.firstNotNullOfOrNull { index ->
                        val item = media.getOrNull(index)?.takeIf { it.video } ?: return@firstNotNullOfOrNull null
                        if (readBinItem(item.uri, signal) == null) null
                        else ViewerMedia.parse(item.uri, item.added ?: 0L, launch.sort)
                    }
                } else repository.page(access.kinds().filter { it.video }, 1, current.key,
                    launch.album, signal, launch.sort, reverse, filter = launch.filter).firstOrNull()?.let {
                    ViewerMedia.parse(it["uri"] as? String ?: return@let null, it["orderValue"], launch.sort)
                }
            }.getOrNull()
            main.post {
                if (!resumed || !appGate.allowed || playbackLocked || signal.isCanceled ||
                    !work.accepts(pageToken) || current != navigation.current) return@post
                if (target == null) feedback(if (reverse) getString(R.string.text_no_previous_video) else getString(R.string.text_no_next_video))
                else {
                    rememberVideo()
                    navigation.select(target)
                    refreshMovedPage()
                }
            }
        }
    }

    private fun refreshMovedPage() {
        freshVideo = true
        videoState = viewerOptions.defaults()
        savedZoom = PhotoZoom()
        if (!navigation.current.key.video && viewerScreen != ViewerScreen.AUTOMATIC) {
            viewerScreen = ViewerScreen.AUTOMATIC
            viewerScreen.applyTo(this)
        }
        if (navigation.current.key.video) {
            controlsVisible = true
            systemBars.showControls(true)
        }
        renderCurrent()
    }

    private fun renderCurrent() {
        videoNeighborJobs.cancel()
        playbackLocked = false
        showPlaybackUnlock = false
        pager.playbackLocked = false
        detailsSnapshot = null
        clearFavoriteState()
        releaseCurrent()
        token = work.newPage()
        val pageToken = token
        val current = navigation.current
        if (subtitleFor != current.uri) {
            subtitleFor = null
            subtitle = null
        }
        if (subtitleRequestFor != current.uri) {
            subtitleRequestFor = null
            selectedSubtitleUri = null
            subtitlePickerReturned = false
            resumeAfterSubtitlePicker = false
        }
        subtitleJobs.cancel()
        if (current != launch.initial) cancelMorph()
        val uri = Uri.parse(current.uri)
        val kind = if (current.key.video) MediaKind.VIDEO else MediaKind.IMAGE
        currentName = null
        currentPosition = null
        pager.contentDescription = if (kind.video) getString(R.string.text_video_viewer) else getString(R.string.text_photo_viewer)
        updatePlaybackControls()
        updatePreviews()
        val initialCover = launchPreview.takeIf { current == launch.initial }
        launchPreview = null
        if (!externallyOpened && kind !in access.kinds()) {
            loadNeighbors()
            unavailable()
            return
        }
        val cached = previews.get(current.uri)
        presentationReady = false
        loading = ProgressBar(this).apply {
            contentDescription = if (kind.video) getString(R.string.text_buffering_video) else getString(R.string.text_loading_photo)
            indeterminateTintList = ColorStateList.valueOf(Color.WHITE)
            visibility = View.GONE
            pager.page.addView(this, FrameLayout.LayoutParams(dp(32), dp(32), Gravity.CENTER))
        }
        cached?.let { showCover(it.bitmap) }
        updateLoading(true)

        val readPosition = !externallyOpened && !inBin && kind.video && freshVideo && viewerOptions.rememberPositions
        if (!externallyOpened && kind.video && !inBin && !readPosition && !showVideo(uri, pageToken)) {
            loadNeighbors()
            return
        }

        val display = resources.displayMetrics
        val viewport = PhotoSize((pager.width.takeIf { it > 0 } ?: display.widthPixels).coerceAtLeast(1),
            (pager.height.takeIf { it > 0 } ?: display.heightPixels).coerceAtLeast(1))
        val baseEdge = if (constrained) 1600 else 2048
        val basePixels = if (constrained) 1_100_000 else 2_200_000
        mediaJobs.run { signal ->
            if (externallyOpened &&
                (!ExternalMediaRequest.readable(this, uri, intent.type ?: resolvedExternalType) || !canRead(uri, signal))) {
                main.post {
                    if (work.accepts(pageToken) && !signal.isCanceled) unavailable()
                }
                return@run
            }
            val trashed = if (inBin) readBinItem(current.uri, signal) else null
            if (inBin && trashed == null) {
                main.post { if (work.accepts(pageToken) && !signal.isCanceled) unavailable(getString(R.string.text_this_item_is_no_longer_in_the_recycle)) }
                return@run
            }
            if (cached == null && initialCover != null) {
                photos.launchPreview(initialCover, signal)?.let { bitmap ->
                    decoded.post {
                        if (!work.accepts(pageToken) || signal.isCanceled) {
                            bitmap.recycle()
                            return@post
                        }
                        if (!presentationReady) showCover(bitmap)
                        val source = origin
                        if (source != null && navigation.current == launch.initial) returnCover = bitmap
                        if (source != null && resumed && !presentationReady) {
                            viewerRoot.post animateOrigin@{
                                if (origin !== source || !work.accepts(pageToken) || !resumed ||
                                    !appGate.allowed || closingWithMotion || skipEntrance) return@animateOrigin
                                if (morph.start(source, bitmap, closing = false,
                                        active = { resumed && appGate.allowed && work.accepts(pageToken) && !isFinishing },
                                        onEnd = { updatePlaybackControls(resetHide = true) })) {
                                    updatePlaybackControls()
                                }
                            }
                        }
                    }
                }
            }
            if (!kind.video && !signal.isCanceled) {
                val reusable = cached?.frame?.takeIf {
                    val target = PhotoSampling.target(it.source, viewport, baseEdge, basePixels)
                    it.raster.width >= target.width && it.raster.height >= target.height && canRead(uri, signal)
                }
                val photo = reusable ?: photos.frame(uri, viewport, baseEdge, basePixels, signal)
                decoded.post {
                    if (!work.accepts(pageToken) || signal.isCanceled) {
                        if (reusable == null) photo?.discardUnpublished()
                        return@post
                    }
                    if (photo == null) {
                        unavailable()
                    } else {
                        val bitmap = photo.bitmap
                        if (!trimmed && photo.canRefine && bitmap != null && bitmap.allocationByteCount <= previews.maxSize() / 2) {
                            previews.put(current.uri, ViewerPreview(bitmap, photo))
                        }
                        showPhoto(photo)
                    }
                }
                if (photo == null) return@run
            }
            if (signal.isCanceled) return@run
            val info = if (inBin || externallyOpened) null else readViewerIdentity(uri, signal, includeName = kind.video || showFilenames)
            val favorite = info?.first
            val externalName = if (externallyOpened && kind.video) runCatching {
                contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null,
                    null, null, signal)?.use { if (it.moveToFirst()) it.getString(0)?.take(120) else null }
            }.getOrNull() else null
            val filename = externalName ?: trashed?.name ?: info?.second
            main.post {
                if (work.accepts(pageToken) && !signal.isCanceled && !savingFavorite) {
                    if ((inBin || externallyOpened) && kind.video && !showVideo(uri, pageToken)) return@post
                    binItem = trashed
                    if (readPosition) {
                        videoState = videoState.copy(position = viewerOptions.position(favorite?.first))
                        if (!showVideo(uri, pageToken)) return@post
                    }
                    currentName = filename
                    showFavoriteState(favorite)
                }
            }
        }
        loadNeighbors()
    }

    private fun showCover(bitmap: Bitmap) {
        val image = cover ?: ImageView(this).apply {
            scaleType = ImageView.ScaleType.FIT_CENTER
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            val index = if (video != null) 1 else 0
            pager.page.addView(this, index, FrameLayout.LayoutParams(-1, -1))
            cover = this
        }
        image.setImageBitmap(bitmap)
        updateLoading(false)
    }

    private fun updateLoading(buffering: Boolean) {
        val progress = loading ?: return
        if (buffering && cover == null) {
            if (progress.visibility != View.VISIBLE && !main.hasCallbacks(showLoading)) main.postDelayed(showLoading, 130)
        } else {
            main.removeCallbacks(showLoading)
            if (progress.visibility != View.GONE) progress.visibility = View.GONE
        }
    }

    private fun markPresentationReady() {
        presentationReady = true
        cover?.let { pager.page.removeView(it) }
        cover = null
        updateLoading(false)
        schedulePreviews()
    }

    private fun readViewerIdentity(uri: Uri, signal: CancellationSignal, includeName: Boolean): Pair<Pair<FavoriteIdentity, Boolean>?, String?>? {
        val identity = try { repository.viewerIdentity(uri, signal, withName = includeName) }
            catch (_: Exception) { null } ?: return null
        val favorite = try { identity.first to favorites.contains(identity.first) }
            catch (_: Exception) { null }
        return favorite to identity.second
    }

    private fun clearFavoriteState() {
        favoriteIdentity = null
        binItem = null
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
                        android.widget.Toast.makeText(this, getString(R.string.text_could_not_update_favorites), android.widget.Toast.LENGTH_SHORT).show()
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
        markPresentationReady()
        loading = null
        pager.page.removeAllViews()
        val picture = ZoomPicture(this, frame, savedZoom, onViewportChanged = {
            queuePhotoDetail(it)
            ocrOverlay?.viewportChanged()
        })
        pager.picture = picture
        pager.onPhotoLongPress = if (!externallyOpened && !inBin && frame.drawable !is AnimatedImageDrawable &&
            !frame.previewOnly && frame.mime in setOf("image/jpeg", "image/png", "image/webp")) {
            { point ->
                val item = favoriteIdentity
                item != null && openOcr(item, point)
            }
        } else null
        pager.page.addView(picture, FrameLayout.LayoutParams(-1, -1))
        animatedImage = frame.drawable as? AnimatedImageDrawable
        if (resumed) animatedImage?.start()
    }

    private fun rememberZoom() {
        pager.picture?.let { savedZoom = it.state }
    }

    private fun queuePhotoDetail(picture: ZoomPicture) {
        main.removeCallbacks(loadDetail)
        val frame = picture.frame ?: return
        val viewport = picture.viewport
        if (!resumed || viewport == null || !picture.zoomed || !frame.canRefine || picture.hasRefinedFrame ||
            !PhotoSampling.needsDetail(frame.source, viewport.scale, frame.raster)) {
            releaseDetails()
            picture.clearDetail(releaseFrame = false)
            return
        }
        // Only the most recent viewport may publish tiles after the gesture settles.
        detailJobs.cancel()
        main.postDelayed(loadDetail, 65)
    }

    private fun refinePhoto() {
        val picture = pager.picture ?: return
        val viewport = picture.viewport ?: return
        val pageToken = token
        if (!resumed || !work.accepts(pageToken)) return
        val generation = detailGeneration
        val uri = Uri.parse(navigation.current.uri)
        val frame = picture.frame ?: return
        val limitMemory = constrained
        val rendererEdge = picture.rendererEdge
        val previous = picture.displayedTiles
        detailRequested = true
        detailWorkerStarted = true
        detailJobs.run { signal ->
            val session = detailSession?.takeIf { it.generation == generation } ?: run {
                closePhotoSession()
                PhotoSession(generation, PhotoDetails(photos, uri, frame)).also { detailSession = it }
            }
            val detail = MemoryTelemetry.measure(MemoryResource.PUBLIC_ZOOM_DECODE) {
                session.details.load(viewport, limitMemory, rendererEdge, previous, signal)
            }
            if (detail != null) decoded.post {
                if (work.accepts(pageToken) && !signal.isCanceled && pager.picture === picture && picture.zoomed) {
                    picture.showDetail(detail)
                } else detail.discardUnpublished(previous)
            }
        }
    }

    private fun releaseDetails() {
        main.removeCallbacks(loadDetail)
        if (!detailRequested) return
        detailRequested = false
        detailGeneration++
        // If another viewport replaces this job, it closes the obsolete session before decoding.
        detailJobs.run { closePhotoSession() }
    }

    private fun closePhotoSession() {
        detailSession?.details?.close()
        detailSession = null
    }

    @Suppress("DEPRECATION")
    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level != ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN && level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW) {
            trimPhotos()
        }
    }

    override fun onLowMemory() {
        super.onLowMemory()
        trimPhotos()
    }

    private fun trimPhotos() {
        trimmed = true
        cancelPreviews()
        releaseDetails()
        previews.evictAll()
        if (::pager.isInitialized) {
            pager.picture?.clearDetail(releaseFrame = true)
            updatePreviews()
        }
    }

    private fun showVideo(uri: Uri, pageToken: Int): Boolean {
        var session: LocalVideoPlayer? = null
        fun current() = session != null && video === session && work.accepts(pageToken)
        try {
            val player = LocalVideoPlayer(this, videoState, viewerOptions.repeat,
                autoplay = freshVideo && !inBin && viewerOptions.autoplay,
                onChanged = {
                    if (current()) {
                        updateLoading(session?.ui()?.buffering == true)
                        updatePlaybackControls()
                    }
                },
                onFirstFrame = {
                    if (current()) markPresentationReady()
                },
                onFailure = { message ->
                    if (current()) {
                        rememberVideo()
                        unavailable(message, retry = true)
                    }
                },
                onSidecarFailure = {
                    if (current()) {
                        subtitle = null
                        if (resumed) feedback(getString(R.string.copy_the_subtitle_couldn_t_be_read_video_resumed_without_it))
                    }
                })
            session = player
            video = player
            previews.trimToSize(minOf(previews.maxSize(), 3 * 1024 * 1024))
            updatePreviews()
            pager.page.addView(player.view, 0, FrameLayout.LayoutParams(-1, -1, Gravity.CENTER))
            player.setForeground(resumed && appGate.allowed)
            player.open(uri, externallyOpened, subtitle)
            applySelectedSubtitle()
            freshVideo = false
            updatePlaybackControls()
            return true
        } catch (_: RuntimeException) {
            unavailable(getString(R.string.text_could_not_start_video_playback), retry = true)
        } catch (_: OutOfMemoryError) {
            unavailable(getString(R.string.text_video_playback_ran_out_of_memory), retry = true)
        }
        return false
    }

    private fun unavailable(message: String = getString(R.string.text_this_item_is_unavailable_or_unsupported_on_this), retry: Boolean = false) {
        cancelMorph()
        currentName = null
        currentPosition = null
        clearFavoriteState()
        releaseCurrent(closeDetails = false)
        detailsSnapshot = null
        metadataJobs.cancel()
        detailsSheet?.unavailable()
        markPresentationReady()
        pager.page.addView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(24), dp(16), dp(24), dp(16))
            addView(TextView(this@MediaViewerActivity).apply {
                text = message
                typeface = NuviaVisualTheme.typeface(context)
                setTextColor(Color.WHITE)
                gravity = Gravity.CENTER
                accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
            }, LinearLayout.LayoutParams(-1, -2))
            if (retry) addView(Button(this@MediaViewerActivity, null, android.R.attr.borderlessButtonStyle).apply {
                text = getString(R.string.text_retry_playback)
                setOnClickListener { if (resumed) renderCurrent() }
            }, LinearLayout.LayoutParams(-2, dp(48)))
        }, FrameLayout.LayoutParams(-1, -2, Gravity.CENTER))
        updatePlaybackControls()
    }

    private fun releaseCurrent(closeDetails: Boolean = true) {
        closeOcr(restoreControls = false)
        videoLevels.reset()
        overflow?.dismiss(animated = false)
        if (closeDetails) dismissMediaDetails()
        cancelPreviews()
        main.removeCallbacks(showLoading)
        loading = null
        cover = null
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
        pager.picture?.releaseMedia()
        pager.picture = null
        pager.onPhotoLongPress = null
        pager.page.removeAllViews()
    }

    private fun rememberVideo() {
        video?.let {
            videoState = it.snapshot()
            viewerOptions.save(favoriteIdentity, videoState.position)
        }
    }

    private fun seekOnDoubleTap(fraction: Float): Boolean {
        val player = video ?: return false
        val delta = videoJump(fraction)
        if (delta == 0L) return false
        if (player.jump(delta)) {
            clearSeekHint()
            val hint = chrome.label(if (delta < 0) "−10 s" else "+10 s", 14f, true).apply {
                setPadding(dp(12), dp(8), dp(12), dp(8))
                background = chrome.panel()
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
        if (externallyOpened) return
        val pivot = navigation.current
        val pageToken = token
        val allowed = access.kinds()
        val currentKind = if (pivot.key.video) MediaKind.VIDEO else MediaKind.IMAGE
        if (revalidate) {
            cancelPreviews()
            navigation.clearNeighbors()
            previews.evictAll()
            updatePreviews()
        }
        neighborJobs.run { signal ->
            if (revalidate && (currentKind !in allowed ||
                    if (inBin) readBinItem(pivot.uri, signal) == null else !canRead(Uri.parse(pivot.uri), signal))) {
                main.post {
                    if (work.accepts(pageToken) && !signal.isCanceled) unavailable()
                }
            }
            val neighbors = try {
                fun read(reverse: Boolean): List<ViewerMedia> =
                    repository.page(
                        allowed, ViewerNavigation.RADIUS + 1, pivot.key, launch.album, signal,
                        launch.sort, reverse, filter = launch.filter
                    )
                        .mapNotNull { row ->
                            val uri = row["uri"] as? String ?: return@mapNotNull null
                            ViewerMedia.parse(uri, row["orderValue"], launch.sort)
                        }
                if (inBin) {
                    val at = launch.bin.indexOfFirst { it.uri == pivot.uri }
                    fun candidates(rows: List<FavoriteIdentity>) = rows.take(ViewerNavigation.RADIUS + 1).mapNotNull { row ->
                        if (readBinItem(row.uri, signal) == null) null
                        else ViewerMedia.parse(row.uri, row.added ?: 0L, launch.sort)
                    }
                    if (at < 0) null else candidates(launch.bin.take(at).asReversed()) to candidates(launch.bin.drop(at + 1))
                } else read(true) to read(false)
            } catch (_: Exception) {
                null
            }
            main.post {
                if (work.accepts(pageToken) && !signal.isCanceled) {
                    if (neighbors == null) navigation.clearNeighbors()
                    else navigation.replaceNeighbors(pivot, neighbors.first, neighbors.second)
                    currentPosition = neighbors?.let { (before, after) ->
                        val count = before.size + after.size + 1
                        if (count > 1 && before.size <= ViewerNavigation.RADIUS && after.size <= ViewerNavigation.RADIUS)
                            "${before.size + 1} / $count" else null
                    }
                    updatePlaybackControls()
                    updatePreviews()
                    schedulePreviews()
                }
            }
        }
    }

    private fun schedulePreviews() {
        if (!resumed || !presentationReady || trimmed || detailsSheet != null) return
        if (!main.hasCallbacks(preloadNeighbors)) main.postDelayed(preloadNeighbors, 80)
    }

    private fun cancelPreviews() {
        main.removeCallbacks(preloadNeighbors)
        previewJobs.cancel()
    }

    private fun loadAdjacentPreviews() {
        val pageToken = token
        if (!resumed || !presentationReady || trimmed || detailsSheet != null || !work.accepts(pageToken)) return
        val items = listOfNotNull(navigation.neighbor(PageDirection.NEXT), navigation.neighbor(PageDirection.PREVIOUS))
            .filter { previews.get(it.uri) == null && (!it.key.video || video == null) }
        if (items.isEmpty()) return
        previewJobs.run { signal ->
            for (item in items) {
                if (signal.isCanceled) break
                val uri = Uri.parse(item.uri)
                val preview = if (item.key.video) photos.thumbnail(uri, signal)
                    else photos.preview(uri, signal) ?: if (!signal.isCanceled) photos.thumbnail(uri, signal) else null
                if (preview != null) decoded.post {
                    if (work.accepts(pageToken) && !signal.isCanceled && previews.get(item.uri) == null) {
                        previews.put(item.uri, preview)
                        updatePreviews()
                    } else preview.bitmap.recycle()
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
        favoriteButton = chrome.button(R.drawable.viewer_favorite_outline, getString(R.string.text_add_to_favorites)) {
            toggleFavorite()
            updatePlaybackControls(resetHide = true)
        }
        detailsButton = chrome.button(R.drawable.viewer_media_details, getString(R.string.text_media_details), ::openMediaDetails)
        lateinit var more: ImageButton
        more = chrome.button(R.drawable.viewer_more, if (inBin) getString(R.string.text_recycle_bin_actions) else getString(R.string.text_media_actions)) {
            showMediaActions(more)
        }
        return VideoViewerControls(this, favoriteButton, detailsButton, more, reducedMotion,
            onClose = ::closeViewer,
            onPlay = { video?.togglePlay(); updatePlaybackControls(resetHide = true) },
            onMute = {
                video?.toggleMute()
                videoLevels.onPlayerMuteChanged()
                updatePlaybackControls(resetHide = true)
            },
            onSpeed = ::showSpeed,
            onOptions = ::showVideoOptions,
            onOrientation = { changeViewerOrientation(ViewerScreen.opposite(resources.configuration.orientation)) },
            onAspect = ::showAspect,
            onRepeat = { video?.toggleRepeat(); updatePlaybackControls(resetHide = true) },
            onJump = { delta -> video?.jump(delta); updatePlaybackControls(resetHide = true) },
            pageKind = "video",
            onSeek = { video?.seek(it); updatePlaybackControls(resetHide = true) },
            onScrubbing = { updatePlaybackControls(resetHide = true) },
            onPage = ::moveVideo,
            onLock = ::setPlaybackLocked,
            onAudio = { video?.let { showTracks(it, C.TRACK_TYPE_AUDIO) } },
            onSubtitles = { video?.let { showTracks(it, C.TRACK_TYPE_TEXT) } },
        )
    }

    private fun showMediaActions(anchor: View) {
        if (!resumed || !appGate.allowed) return
        pager.cancelInteraction()
        if (inBin) {
            val item = binItem ?: return
            if (binConsent || item.identity.uri != navigation.current.uri) return
            overflow?.show(anchor, listOf(
                ViewerMenuAction(getString(R.string.text_restore), VaultGlyph.UPLOAD) { runBinAction(item, restore = true) },
                ViewerMenuAction(getString(R.string.action_delete_permanently), VaultGlyph.DELETE, destructive = true) {
                    confirmBinDeletion(anchor, item)
                }
            ))
            return
        }
        val item = favoriteIdentity ?: return
        if (item.uri != navigation.current.uri) return
        val trash = android.os.Build.VERSION.SDK_INT >= 30
        val destructive = if (trash) getString(R.string.text_move_to_recycle_bin) else getString(R.string.action_delete_permanently)
        overflow?.show(anchor, buildList {
            add(ViewerMenuAction(getString(R.string.text_share), VaultGlyph.SHARE) { runMediaAction(item, MediaAction.share) })
            add(ViewerMenuAction(getString(R.string.text_set_wallpaper), VaultGlyph.PHOTOS) { openWallpaper(item) })
            if (!item.video) {
                val mime = runCatching { contentResolver.getType(Uri.parse(item.uri)) }.getOrNull()
                if (!externallyOpened && pager.picture != null) {
                    add(ViewerMenuAction(getString(R.string.ocr_action), VaultGlyph.SEARCH, afterCollapse = true) {
                        openOcr(item)
                    })
                }
                if (!externallyOpened && !lensHandoffInProgress) {
                    val canOpenLens = mime != null && (!lensShareOptions.sanitizeShare || mime == "image/jpeg") &&
                        publicPhotoLens.available(mime)
                    if (canOpenLens && mime != null) {
                        val page = token
                        add(ViewerMenuAction(getString(R.string.google_lens), VaultGlyph.SEARCH, afterCollapse = true) {
                            openLens(item, mime, page)
                        })
                    } else {
                        add(ViewerMenuAction(getString(R.string.lens_via_sharing), VaultGlyph.SEARCH) { shareForLens(item) })
                    }
                }
                if (mime == "image/jpeg" || mime == "image/png") {
                    add(ViewerMenuAction(getString(R.string.copy_edit_photo), VaultGlyph.EDIT) {
                        if (mayOpenPublicPhoto(item)) {
                            editingPhoto = true
                            PhotoEditorActivity.open(this@MediaViewerActivity, item, PHOTO_EDIT_REQUEST)
                        }
                    })
                }
            }
            add(ViewerMenuAction(destructive, VaultGlyph.DELETE, destructive = true) {
                confirmMediaRemoval(anchor, item, trash)
            })
        })
    }

    private fun mayOpenPublicPhoto(item: FavoriteIdentity) =
        !inBin && !item.video && resumed && appGate.allowed && item.uri == navigation.current.uri &&
            favoriteIdentity == item && GalleryBridge.mediaKind(Uri.parse(item.uri)) == MediaKind.IMAGE

    private fun openOcr(item: FavoriteIdentity, point: PhotoPoint? = null): Boolean {
        val picture = pager.picture ?: return false
        val frame = picture.frame ?: return false
        val page = token
        fun authorized() = !externallyOpened && !isFinishing && !isDestroyed &&
            token == page && pager.picture === picture && mayOpenPublicPhoto(item)
        if (!authorized() || ocrOverlay != null || closingWithMotion || morph.playing) return false
        val hit = point?.let {
            val bounds = picture.ocrImageBounds ?: return false
            if (it.x !in bounds.left..bounds.right || it.y !in bounds.top..bounds.bottom ||
                bounds.left >= bounds.right || bounds.top >= bounds.bottom) return false
            OcrPoint(((it.x - bounds.left) / (bounds.right - bounds.left)).toFloat(),
                ((it.y - bounds.top) / (bounds.bottom - bounds.top)).toFloat())
        }
        if (hit != null) NuviaHaptics.perform(pager, "longPress")
        pager.cancelInteraction()
        val overlay = OcrViewerOverlay(this, picture, chrome, ::authorized, hit) { closeOcr() }
        ocrOverlay = overlay
        pager.page.addView(overlay, FrameLayout.LayoutParams(-1, -1))
        overlay.requestApplyInsets()
        updatePlaybackControls()
        if (frame.drawable is AnimatedImageDrawable || frame.previewOnly) {
            overlay.show(PublicPhotoOcr.Result(PublicPhotoOcr.Status.UNSUPPORTED))
            return true
        }
        publicOcr.value.recognize(Uri.parse(item.uri), ::authorized) {
            if (ocrOverlay === overlay) overlay.show(it)
        }
        return true
    }

    private fun closeOcr(restoreControls: Boolean = true) {
        val overlay = ocrOverlay ?: return
        ocrOverlay = null
        overlay.clear()
        if (publicOcr.isInitialized()) publicOcr.value.cancel()
        if (restoreControls) updatePlaybackControls()
    }

    private fun openLens(item: FavoriteIdentity, mime: String, page: Int) {
        fun authorized() = !externallyOpened && !isFinishing && !isDestroyed && token == page && mayOpenPublicPhoto(item)
        if (lensHandoffInProgress || !authorized()) return
        lensHandoffInProgress = true
        val directShare = DirectPhotoShare(::authorized) { uri ->
            // Recheck the source format before sending even if MediaStore kept the same row ID.
            contentResolver.getType(Uri.parse(item.uri)) == mime && publicPhotoLens.open(uri, mime)
        }
        runMediaAction(item, MediaAction.share, directPhotoShare = directShare)
    }

    private fun shareForLens(item: FavoriteIdentity, directFailed: Boolean = false) {
        if (externallyOpened || !mayOpenPublicPhoto(item)) return
        val explanation = getString(R.string.ui_choose_an_app_that_supports_lens_such_as)
        val message = if (directFailed) getString(R.string.lens_direct_unavailable) + "\n\n" + explanation else explanation
        showViewerDialog(viewerDialog().setTitle(R.string.google_lens)
            .setMessage(message)
            .setNegativeButton(R.string.action_cancel, null)
            .setPositiveButton(getString(R.string.ui_share_image)) { _, _ ->
                if (mayOpenPublicPhoto(item)) runMediaAction(item, MediaAction.share)
            }.create())
    }

    private fun openWallpaper(item: FavoriteIdentity) {
        if (externallyOpened || inBin || !resumed || !appGate.allowed ||
            favoriteIdentity != item || item.uri != navigation.current.uri) return
        try {
            // Release the current decoder before the wallpaper preview opens its own surface.
            if (video != null) deactivateViewer()
            WallpaperPreviewActivity.open(this, item)
        } catch (_: RuntimeException) {
            if (appGate.allowed) activateViewer()
            feedback(getString(R.string.copy_the_wallpaper_preview_couldn_t_open))
        }
    }

    private fun confirmBinDeletion(anchor: View, item: StorageItem) {
        if (!resumed || !appGate.allowed || item.identity.uri != navigation.current.uri) return
        val expiry = item.expires?.takeIf { it > 0 }?.let {
            android.text.format.DateFormat.getMediumDateFormat(this).format(java.util.Date(it * 1000))
        }
        val message = getString(R.string.permanent_deletion_explanation)
        showRemovalConfirmation(anchor, if (expiry == null) message else getString(R.string.deletion_warning_with_expiry, message, expiry),
            trash = false) { runBinAction(item, restore = false, anchor = anchor) }
    }

    private fun runBinAction(item: StorageItem, restore: Boolean, anchor: View? = null) {
        if (android.os.Build.VERSION.SDK_INT < 30 || !resumed || !appGate.allowed || binConsent ||
            item.identity.uri != navigation.current.uri) return
        video?.pauseForDetails()
        val page = token
        val readAccess = access.readAccess()
        favoriteJobs.run { signal ->
            val sender = runCatching {
                require(binMedia.currentBin(item.identity, signal) == item)
                signal.throwIfCanceled()
                val pending = if (restore) MediaStore.createTrashRequest(contentResolver, listOf(item.uri), false)
                    else MediaStore.createDeleteRequest(contentResolver, listOf(item.uri))
                pending.intentSender
            }.getOrNull()
            main.post {
                if (signal.isCanceled || !work.accepts(page) || !resumed || !appGate.allowed ||
                    readAccess != access.readAccess()) return@post
                if (sender != null && !binConsent) {
                    val offer = if (restore) null else MediaManagementAccess.offer(this, listOf(item.identity),
                            authorized = { work.accepts(page) && resumed && appGate.allowed && !binConsent &&
                                item.identity.uri == navigation.current.uri && readAccess == access.readAccess() },
                            continueAction = { runBinAction(item, restore = false) },
                            cancelAction = {}, anchor = anchor, onDismiss = { binAccessOffer = null })
                    if (offer != null) {
                        binAccessOffer = offer
                        return@post
                    }
                    binConsent = true
                    pendingBinRequest = BinRequest(item.identity, restore, readAccess)
                    if (runCatching { startIntentSenderForResult(sender, 814, null, 0, 0, 0) }.isSuccess) return@post
                }
                binConsent = false
                pendingBinRequest = null
                feedback(getString(R.string.copy_this_item_changed_or_android_could_not_open_its_confirmation))
            }
        }
    }

    private fun confirmMediaRemoval(anchor: View, item: FavoriteIdentity, trash: Boolean) {
        val copy = if (trash) getString(R.string.trash_explanation)
            else getString(R.string.permanent_deletion_explanation)
        showRemovalConfirmation(anchor, copy, trash) {
            runMediaAction(item, if (trash) MediaAction.trash else MediaAction.delete, anchor)
        }
    }

    private fun showRemovalConfirmation(anchor: View, copy: String, trash: Boolean, confirm: () -> Unit) {
        if (!resumed || !appGate.allowed) return
        val menu = overflow ?: return
        val preview = (cover?.drawable as? BitmapDrawable)?.bitmap
            ?: (pager.picture?.drawable as? BitmapDrawable)?.bitmap
        val title = if (trash) getString(R.string.confirm_move_to_bin) else getString(R.string.confirm_permanent_deletion)
        val action = if (trash) getString(R.string.action_move_to_bin) else getString(R.string.action_delete_permanently)
        menu.showPanel(anchor, v4Confirmation(this, title, copy, VaultGlyph.DELETE, action,
            destructive = !trash, preview = preview, cancel = { menu.dismiss() }, confirm = {
                if (menu.showing && resumed && appGate.allowed) {
                    menu.dismiss(animated = false)
                    confirm()
                }
            }), NativeFluidKind.PREFERENCE, fill = VaultStyle(this).raised)
    }

    private fun runMediaAction(item: FavoriteIdentity, action: MediaAction, anchor: View? = null,
                               directPhotoShare: DirectPhotoShare? = null) {
        if (!resumed || !appGate.allowed || item.uri != navigation.current.uri) return
        video?.pauseForDetails()
        management.value.visible = true
        management.value.run(token, action, listOf(item), object : MethodChannel.Result {
            override fun success(result: Any?) {
                val outcome = result as? Map<*, *> ?: return
                if (directPhotoShare != null && outcome["status"] != "shared") lensHandoffInProgress = false
                if (!appGate.allowed || isFinishing || directPhotoShare?.authorized?.invoke() == false) return
                if ((outcome["changed"] as? List<*>)?.contains(item.uri) == true && navigation.current.uri == item.uri) {
                    feedback(if (action == MediaAction.trash) getString(R.string.text_moved_to_recycle_bin) else getString(R.string.permanently_deleted))
                    finish()
                } else if (resumed) {
                    when (outcome["status"]) {
                        "shared" -> Unit
                        "directShareUnavailable" -> shareForLens(item, directFailed = true)
                        "cancelled" -> feedback(getString(R.string.copy_no_changes_made))
                        "sanitizeFailed" -> feedback(getString(R.string.copy_this_file_could_not_be_shared_without_location_only_supported))
                        else -> feedback(getString(R.string.copy_android_couldn_t_complete_the_media_action))
                    }
                }
            }

            override fun error(code: String, message: String?, details: Any?) {
                if (directPhotoShare != null) lensHandoffInProgress = false
                if (resumed && appGate.allowed) feedback(getString(R.string.copy_android_couldn_t_complete_the_media_action))
            }

            override fun notImplemented() = Unit
        }, anchor, directPhotoShare)
    }

    private fun feedback(message: String) = Toast.makeText(this, message, Toast.LENGTH_SHORT).show()

    @Deprecated("Receives the existing Android media consent result")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == SUBTITLE_REQUEST) {
            if (subtitleRequestFor != null) {
                selectedSubtitleUri = if (resultCode == Activity.RESULT_OK) data?.data else null
                subtitlePickerReturned = true
                applySelectedSubtitle()
            }
            return
        }
        if (requestCode == PHOTO_EDIT_REQUEST) {
            editingPhoto = false
            return
        }
        if (requestCode == 814) {
            val request = pendingBinRequest ?: return
            pendingBinRequest = null
            if (resultCode != Activity.RESULT_OK) {
                binConsent = false
                if (appGate.allowed) feedback(getString(R.string.copy_no_changes_made))
                return
            }
            actionWorker.value.execute {
                val verified = runCatching {
                    verifyMediaStoreChanges(this, repository, access, request.access, listOf(request.identity),
                        if (request.restore) false else null, CancellationSignal()).isNotEmpty()
                }.getOrDefault(false)
                main.post {
                    binConsent = false
                    if (isDestroyed || isFinishing || !appGate.allowed) return@post
                    if (verified) {
                        feedback(if (request.restore) getString(R.string.restored) else getString(R.string.permanently_deleted))
                        if (request.identity.uri == navigation.current.uri) finish()
                    } else feedback(getString(R.string.copy_android_couldn_t_complete_the_media_action))
                }
            }
            return
        }
        if (management.isInitialized()) management.value.activityResult(requestCode, resultCode)
    }

    private fun setPlaybackLocked(locked: Boolean) {
        if (!resumed || !appGate.allowed || video == null) return
        playbackLocked = locked
        showPlaybackUnlock = false
        pager.playbackLocked = locked
        setControlsVisible(!locked)
        if (locked) pager.announceForAccessibility(getString(R.string.text_playback_controls_locked_tap_the_video_to_reveal))
    }

    private fun setControlsVisible(visible: Boolean) {
        controlsVisible = visible
        systemBars.showControls(visible)
        updatePlaybackControls(resetHide = true)
    }

    private fun mayHideControls(playing: Boolean = video?.ui()?.playing == true): Boolean =
        resumed && controlsVisible && !videoControls.scrubbing && videoDialog == null && detailsSheet == null &&
        overflow?.showing != true && playing && !videoControls.hasFocus() &&
        !getSystemService(AccessibilityManager::class.java).isTouchExplorationEnabled

    private fun updatePlaybackControls(resetHide: Boolean = false) {
        if (closingWithMotion) return
        main.removeCallbacks(tick)
        val player = video
        val state = player?.ui()
        val hasFavorite = favoriteIdentity != null
        val decoder = player?.decoderName?.takeIf { resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE }
        videoControls.caption(currentName, listOfNotNull(currentPosition, decoder).joinToString(" · ").ifEmpty { null })
        videoControls.render(state, controlsVisible && !morph.playing && ocrOverlay == null, resumed, hasFavorite, hasFavorite || binItem != null,
            locked = playbackLocked, showUnlock = showPlaybackUnlock,
            hasPrevious = navigation.neighbor(PageDirection.PREVIOUS) != null,
            hasNext = navigation.neighbor(PageDirection.NEXT) != null, hasDetails = !externallyOpened)
        if (!morph.playing && gestureProgress > 0f) videoControls.alpha = 1f - gestureProgress
        player?.placeSubtitles(controlsVisible && !playbackLocked)
        favoriteButton.isEnabled = resumed && hasFavorite && !savingFavorite
        if (favoriteButton.isSelected != favoriteMarked) {
            favoriteButton.isSelected = favoriteMarked
            favoriteButton.contentDescription = if (favoriteMarked) getString(R.string.text_remove_from_favorites) else getString(R.string.text_add_to_favorites)
            favoriteButton.tooltipText = favoriteButton.contentDescription
            favoriteButton.imageTintList = ColorStateList.valueOf(if (favoriteMarked) chrome.accent else chrome.ink)
            favoriteButton.setImageResource(if (favoriteMarked) R.drawable.viewer_favorite_filled else R.drawable.viewer_favorite_outline)
        }
        val autoHide = mayHideControls(state?.playing == true)
        if (!autoHide || resetHide) main.removeCallbacks(hideControls)
        if (autoHide && !main.hasCallbacks(hideControls)) main.postDelayed(hideControls, 3200L)
        if (resumed && controlsVisible && state?.playing == true) main.postDelayed(tick, 250)
    }

    private fun showSpeed() {
        val player = video ?: return
        showVideoDialog(player, getString(R.string.copy_playback_speed), videoSpeeds.map(::videoSpeedLabel).toTypedArray(),
            videoSpeeds.indexOf(player.ui().speed)) { player.speed(videoSpeeds[it]) }
    }

    private fun canAdjustVideoLevels() =
        resumed && appGate.allowed && !playbackLocked && !closingWithMotion && video != null

    override fun dispatchKeyEvent(event: android.view.KeyEvent): Boolean {
        val handled = super.dispatchKeyEvent(event)
        if (::videoLevels.isInitialized && detailsSheet == null && videoDialog == null && overflow?.showing != true) {
            videoLevels.onHardwareKey(event)
        }
        return handled
    }

    private fun changeViewerOrientation(mode: ViewerScreen) {
        if (!canAdjustVideoLevels() || !viewerCanRequestOrientation()) return
        viewerScreen = mode
        mode.applyTo(this)
    }

    private fun showLevelOptions(player: LocalVideoPlayer, side: VideoLevel) {
        val choices = videoLevels.alternatives(side)
        showVideoDialog(player, if (side == VideoLevel.BRIGHTNESS) getString(R.string.copy_brightness) else getString(R.string.copy_media_volume),
            choices.map { it.first }.toTypedArray()) { choices[it].second() }
    }

    private fun showAspect() {
        val player = video ?: return
        val menu = overflow ?: return
        showVideoPresentation(this, menu, videoControls.aspectAnchor, player.view.presentation,
            appGate.blocking || (window.attributes.flags and android.view.WindowManager.LayoutParams.FLAG_SECURE) != 0,
            active = { resumed && appGate.allowed && video === player && !playbackLocked },
            registerDialog = ::showViewerDialog) { player.resize(it) }
    }

    private fun showVideoOptions() {
        val player = video ?: return
        pager.cancelInteraction()
        val items = buildList<Pair<String, () -> Unit>> {
            add(getString(R.string.copy_brightness) to { showLevelOptions(player, VideoLevel.BRIGHTNESS) })
            add(getString(R.string.copy_media_volume) to { showLevelOptions(player, VideoLevel.VOLUME) })
            if (viewerCanRequestOrientation()) add(getString(R.string.text_automatic_orientation) to { changeViewerOrientation(ViewerScreen.AUTOMATIC) })
            if (!videoControls.directTracks) {
                add(getString(R.string.text_audio_tracks) to { showTracks(player, C.TRACK_TYPE_AUDIO) })
                add(getString(R.string.text_subtitles) to { showTracks(player, C.TRACK_TYPE_TEXT) })
            }
            add(getString(R.string.text_rotate_picture_90) to { player.rotate() })
            if (player.view.orientation != VideoRotation.ORIGINAL) {
                add(getString(R.string.text_reset_picture_rotation) to { player.rotate(VideoRotation.ORIGINAL) })
            }
            add(getString(R.string.text_hide_controls) to { setControlsVisible(false) })
        }
        showVideoDialog(player, getString(R.string.copy_video_options), items.map { it.first }.toTypedArray()) { option ->
            items[option].second()
        }
    }

    private fun showTracks(player: LocalVideoPlayer, type: Int) {
        val audio = type == C.TRACK_TYPE_AUDIO
        val title = if (audio) getString(R.string.text_audio_tracks) else getString(R.string.text_subtitles)
        val tracks = player.tracks(type)
        if (audio && tracks.isEmpty()) {
            showVideoDialog(player, title, emptyArray())
            return
        }
        val saved = player.snapshot()
        val selected = if (audio) saved.audio else saved.subtitles
        val choices = buildList {
            add(if (audio) getString(R.string.text_automatic) else getString(R.string.text_off))
            addAll(tracks.map { it.label })
            if (!audio) {
                add(getString(R.string.text_add_subtitle_file))
                if (player.sidecar != null) add(getString(R.string.text_remove_external_subtitle))
            }
        }
        showVideoDialog(player, title, choices.toTypedArray(), tracks.indexOfFirst { it.key == selected } + 1) {
            when {
                it <= tracks.size -> player.selectTrack(type, tracks.getOrNull(it - 1)?.key)
                it == tracks.size + 1 -> pickSubtitle(player)
                else -> {
                    subtitle = null
                    player.changeSidecar(null)
                }
            }
        }
    }

    private fun pickSubtitle(player: LocalVideoPlayer) {
        if (!resumed || !appGate.allowed || video !== player) return
        subtitleJobs.cancel()
        subtitleRequestFor = navigation.current.uri
        subtitlePickerReturned = false
        resumeAfterSubtitlePicker = player.ui().wantsPlayback
        try {
            startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = "*/*"
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }, SUBTITLE_REQUEST)
        } catch (_: android.content.ActivityNotFoundException) {
            subtitleRequestFor = null
            resumeAfterSubtitlePicker = false
            feedback(getString(R.string.copy_no_file_picker_is_available))
        }
    }

    private fun applySelectedSubtitle() {
        val player = video ?: return
        val item = subtitleRequestFor ?: return
        if (!subtitlePickerReturned || !resumed || !appGate.allowed || navigation.current.uri != item) return
        val candidate = selectedSubtitleUri
        selectedSubtitleUri = null
        val resume = resumeAfterSubtitlePicker
        subtitleRequestFor = null
        subtitlePickerReturned = false
        resumeAfterSubtitlePicker = false
        if (candidate == null) {
            if (resume) player.resumeWhenReady()
            return
        }
        subtitleJobs.run { signal ->
            val validated = SidecarSubtitle.read(contentResolver, candidate, signal, getString(R.string.external_subtitle_label))
            main.post {
                if (signal.isCanceled || !resumed || !appGate.allowed || video !== player || navigation.current.uri != item) return@post
                if (validated != null) {
                    subtitleFor = item
                    subtitle = validated
                    player.changeSidecar(validated, resume || player.ui().wantsPlayback)
                } else {
                    if (resume) player.resumeWhenReady()
                    feedback(getString(R.string.copy_choose_a_readable_srt_vtt_ass_ssa_or_ttml_subtitle))
                }
            }
        }
    }

    private fun showVideoDialog(
        player: LocalVideoPlayer,
        title: String,
        options: Array<String>,
        checked: Int = -1,
        anchor: View? = null,
        choose: (Int) -> Unit = {}
    ) {
        if (!resumed || video !== player) return
        val menu = overflow ?: return
        val theme = NuviaVisualTheme(this)
        val panel = android.widget.LinearLayout(this).apply {
            orientation = android.widget.LinearLayout.VERTICAL
            setPadding(chrome.dp(8), chrome.dp(5), chrome.dp(8), chrome.dp(7))
            addView(chrome.label(title, 16f, true).apply {
                isAccessibilityHeading = true
                setPadding(chrome.dp(8), chrome.dp(8), chrome.dp(8), chrome.dp(8))
            })
            if (options.isEmpty()) addView(chrome.label(getString(R.string.copy_no_supported_tracks_available), 14f).apply {
                setPadding(chrome.dp(8), chrome.dp(8), chrome.dp(8), chrome.dp(12))
            })
            options.forEachIndexed { index, caption ->
                addView(chrome.label(caption, 14f, checked == index).apply {
                    gravity = android.view.Gravity.CENTER_VERTICAL
                    minimumHeight = chrome.touchSize
                    setPadding(chrome.dp(8), chrome.dp(4), chrome.dp(8), chrome.dp(4))
                    background = chrome.touch()
                    isSelected = checked == index
                    isFocusable = true
                    if (isSelected) setTextColor(chrome.accent)
                    setOnClickListener {
                        menu.dismiss()
                        if (resumed && video === player) choose(index)
                    }
                })
            }
        }
        menu.showPanel(
            anchor ?: if (title == getString(R.string.copy_playback_speed)) videoControls.speedAnchor else videoControls.optionsAnchor,
            android.widget.ScrollView(this).apply { addView(panel) },
            NativeFluidKind.BUBBLE,
            fill = theme.raised
        )
    }

    private fun viewerDialog(): AlertDialog.Builder = AlertDialog.Builder(this,
        if (NuviaVisualTheme(this).dark) android.R.style.Theme_Material_Dialog_Alert
        else android.R.style.Theme_Material_Light_Dialog_Alert)

    private fun showViewerDialog(dialog: AlertDialog) {
        videoDialog?.dismiss()
        videoDialog = dialog
        dialog.setOnDismissListener {
            if (videoDialog === dialog) {
                videoDialog = null
                updatePlaybackControls(resetHide = true)
            }
        }
        if (reducedMotion) dialog.window?.setWindowAnimations(0)
        dialog.show()
        dialog.fitAdaptivePane(this, null, chrome.dp(520), chrome.dp(32))
        dialog.window?.decorView?.let { NuviaVisualTheme.applyDialogTypography(it) }
        val theme = NuviaVisualTheme(this)
        dialog.window?.setBackgroundDrawable(chrome.panel(color = theme.raised))
        dialog.getButton(AlertDialog.BUTTON_POSITIVE)?.setTextColor(theme.accent)
        dialog.getButton(AlertDialog.BUTTON_NEGATIVE)?.setTextColor(theme.accent)
        updatePlaybackControls(resetHide = true)
    }

    private fun openMediaDetails() {
        if (!resumed || detailsSheet != null) return
        val item = navigation.current
        pager.cancelInteraction()
        cancelPreviews()
        video?.pauseForDetails()
        videoDialog?.dismiss()
        var opened: MediaDetailsSheet? = null
        val preview = (cover?.drawable as? android.graphics.drawable.BitmapDrawable)?.bitmap
            ?: (pager.picture?.drawable as? android.graphics.drawable.BitmapDrawable)?.bitmap
        val sheet = MediaDetailsSheet(this, reducedMotion, ::requestPhotoLocation,
            anchor = detailsButton, filename = currentName, preview = preview,
            allowCopy = !inBin,
            canCopy = { sensitive -> !inBin && detailsSheet != null && detailsSheet === opened &&
                navigation.current == item && canReadDetails(item) && (!sensitive || hasPhotoLocation()) },
            onDismiss = {
                if (detailsSheet === opened) {
                    detailsSheet = null
                    metadataJobs.cancel()
                    schedulePreviews()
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
        !externallyOpened && (if (item.key.video) MediaKind.VIDEO else MediaKind.IMAGE) in access.kinds()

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
        val location = !inBin && !item.key.video && hasPhotoLocation()
        val previous = detailsSnapshot
        sheet.loading()
        metadataJobs.run { signal ->
            val snapshot = runCatching {
                if (inBin && readBinItem(item.uri, signal) == null) null
                else metadata.read(Uri.parse(item.uri), item.key.video, location, previous, signal, trashed = inBin)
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
                    if (snapshot == null) sheet.unavailable() else sheet.render(if (inBin) snapshot.details.copy(location = null) else snapshot.details)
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
        if (inBin || requestingPhotoLocation || navigation.current.key.video || !resumed) return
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

    private companion object {
        const val SUBTITLE_REQUEST = 815
        const val PHOTO_LOCATION_REQUEST = 810
        const val PHOTO_EDIT_REQUEST = 815
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).roundToInt()


}
