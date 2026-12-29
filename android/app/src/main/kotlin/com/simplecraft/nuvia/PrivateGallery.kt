package com.simplecraft.nuvia

import android.app.Dialog
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.view.Window
import android.view.WindowManager
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import android.graphics.Color
import android.graphics.drawable.Animatable
import android.net.Uri
import android.os.Build
import android.os.CancellationSignal
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import java.lang.ref.WeakReference
import androidx.core.view.doOnNextLayout
import androidx.core.view.doOnPreDraw
import java.util.UUID
import java.util.concurrent.ArrayBlockingQueue
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit

private const val THUMBNAIL_STORAGE_WAIT_MS = 60L
private const val BROWSE_STORAGE_WAIT_MS = 250L

// The Vault viewer owns Media3 track selection and playback of authenticated streams.
@androidx.annotation.OptIn(UnstableApi::class)
internal class PrivateGallery(private val host: VaultActivity, private val service: VaultService,
    private val style: VaultStyle) {
    private val access = service.session.storageAccess()
    private val store = service.storage
    private val transfers = PrivateTransfers(host,store,service.session)
    private val main = Handler(Looper.getMainLooper())
    private val worker = ThreadPoolExecutor(1, 1, 10L, TimeUnit.SECONDS, ArrayBlockingQueue(80)).apply {
        allowCoreThreadTimeOut(true)
    }
    private val imageJobs = LatestViewerJob()
    private val selected = linkedSetOf<UUID>()
    private val selectionBadge = Any()
    private data class Thumbnail(val id: UUID, val viewport: PhotoSize)
    private val cache = object : android.util.LruCache<Thumbnail, Bitmap>(12 * 1024 * 1024) {
        override fun sizeOf(key: Thumbnail, value: Bitmap) = value.allocationByteCount
    }
    private class ThumbnailFlight(val ticket: ThumbnailTelemetry.Ticket?) {
        val cancel = CancellationSignal()
        val targets = linkedSetOf<ThumbnailBinding>()
        val retry = PrivateThumbnailRetry()
        var scheduled: Runnable? = null
        var future: java.util.concurrent.Future<*>? = null
        var mime: String? = null
    }
    private val pendingThumbnails = mutableMapOf<Thumbnail, ThumbnailFlight>()
    private val thumbnailSlots =
        if (host.getSystemService(android.app.ActivityManager::class.java).isLowRamDevice) 1 else 2
    private val thumbnailWorker = ThreadPoolExecutor(
        thumbnailSlots, thumbnailSlots, 10, TimeUnit.SECONDS, ArrayBlockingQueue(32)
    ).apply { allowCoreThreadTimeOut(true) }
    private val activeThumbnailWorkers = java.util.concurrent.atomic.AtomicInteger()
    private class ThumbnailBinding(val id: UUID, image: PrivateThumbnailView) {
        val image = WeakReference(image)
        var key: Thumbnail? = null
        var state = PrivateThumbnailState.AWAITING_LAYOUT
        var sample: PerformanceSample? = null
        var requestedAt = 0L
        var requestGeneration = 0
        var attach: View.OnAttachStateChangeListener? = null
        var layout: View.OnLayoutChangeListener? = null
    }
    private var firstGallerySample: VaultTiming? = null
    private var firstThumbnailSample: VaultTiming? = null
    private var viewerBrowsePage: BrowsePage? = null
    private var closePrivateViewer: (() -> Unit)? = null
    @Volatile private var closed = false
    @Volatile private var version = 0
    private var albums = false
    private var parent: PrivateItem? = null
    private var offset = 0
    private var sort = PrivateSort.NEWEST
    private var search = ""
    private var favoritesOnly = false
    private var grid: PrivateMediaGrid? = null
    private data class GridAnchor(
        val id: UUID, val position: Int, val top: Int, val offset: Int,
        val parent: UUID?, val query: String, val favorites: Boolean, val sort: PrivateSort
    )
    private val gridAnchors = linkedMapOf<Pair<Boolean, UUID?>, GridAnchor>()
    private var returnOffset: Int? = null
    private var navigationDock: PrivateNavigationDock? = null
    private val dockTravel = GalleryDockTravel()
    private var resizeId = 0
    private var previousGridViewport: PhotoSize? = null
    private var albumCounts = emptyMap<UUID, Int>()
    private var viewerMorph: ViewerMorph? = null
    private var rows = emptyList<PrivateItem>()
    private var dialog: Dialog? = null
    private var actionAnchor: WeakReference<View>? = null
    private var gallerySurface: FrameLayout? = null
    private var galleryMenu: AnchoredViewerMenu? = null
    private val searchProtection = Any()
    private var searchField: VaultSearchField? = null
    private var queuedSearch: Runnable? = null
    private var searchTask: java.util.concurrent.Future<*>? = null
    private var searchSignal: CancellationSignal? = null
    private val searchWorker = ThreadPoolExecutor(1, 1, 10L, TimeUnit.SECONDS, ArrayBlockingQueue(1)).apply {
        allowCoreThreadTimeOut(true)
    }
    private data class BrowsePage(val rows: List<PrivateItem>, val counts: Map<UUID, Int>, val offset: Int,
                                  val hasNext: Boolean, val revision: Long)
    private var browseRevision = -1L
    private fun currentPage() = BrowsePage(rows, albumCounts, offset, hasNextPage, browseRevision)
    private var hasNextPage = false
    private var previousPageButton: View? = null
    private var nextPageButton: View? = null
    private var searchBase: BrowsePage? = null
    private var searchBaseQuery = ""
    private val rootPages = mutableMapOf<Boolean, BrowsePage>()
    private var privateDetails: MediaDetailsSheet? = null
    private var player: ExoPlayer? = null
    private var playerView: RotatingVideoSurface? = null
    private var originalViewerOrientation: Int? = null
    private var viewerOverflow: AnchoredViewerMenu? = null
    private var animated: Animatable? = null
    private var viewing: PrivateItem? = null
    private var immersiveRoot: FrameLayout? = null
    private var immersiveWindow: ViewerWindow? = null
    private var viewerLevels: ViewerLevels? = null

    fun onViewerKey(event: android.view.KeyEvent) {
        if (dialog?.isShowing != true && privateDetails == null && viewerOverflow?.showing != true) {
            viewerLevels?.onHardwareKey(event)
        }
    }

    private var cancelViewerCallbacks: (() -> Unit)? = null
    private var detailSignal: CancellationSignal? = null
    private var detailFuture: java.util.concurrent.Future<*>? = null
    private var detailRequest: Runnable? = null
    private var privatePicture: ZoomPicture? = null
    private var playerMemory: PlayerMemory? = null
    private var signal: CancellationSignal? = null
    private var busy = false
    private lateinit var root: LinearLayout
    private lateinit var status: TextView
    private var completionNotice: View? = null
    private var browseHeader: LinearLayout? = null
    private var selectionHeader: LinearLayout? = null
    private var selectionCount: TextView? = null
    private var selectionDelete: View? = null
    private var pagingControls: View? = null
    private fun valid() = !closed && service.session.authorized(access.epoch)
    private fun reset() {
        completionNotice?.let { (it.parent as? android.view.ViewGroup)?.removeView(it) }
        completionNotice = null
        imageJobs.cancel()
        resizeId++
        previousGridViewport = null
        grid?.animate()?.cancel()
        grid?.scaleX = 1f
        grid?.scaleY = 1f
        showDock(immediately = true)
        if (::root.isInitialized) {
            root.animate().cancel()
            root.translationX = 0f
            root.alpha = 1f
        }
        galleryMenu?.dismiss(animated = false)
        cancelSearchQuery()
        searchField?.close(animated = false)
        searchField = null
        searchBase = null
        searchBaseQuery = ""
        viewerOverflow?.dismiss(animated = false)
        viewerOverflow = null
        viewerMorph?.cancel()
        viewerMorph = null
        cancelViewerCallbacks?.invoke()
        cancelViewerCallbacks = null
        viewerLevels?.reset()
        viewerLevels = null
        immersiveRoot?.removeAllViews()
        immersiveRoot = null
        immersiveWindow?.let { it.restore(); style.applySystemBars(host.window) }
        immersiveWindow = null
        cancelPrivateDetail()
        version++
        worker.queue.clear()
        val outcome = if (valid()) ThumbnailOutcome.SUPERSEDED else ThumbnailOutcome.SESSION_ENDED
        pendingThumbnails.keys.toList().forEach { cancelThumbnail(it, outcome) }
        closePrivateViewer = null
        dialog?.dismiss(); dialog = null
        privateDetails?.dismiss(); privateDetails = null
        animated?.stop(); animated = null
        privatePicture?.releaseMedia(); privatePicture = null
        val video = player
        player = null
        try {
            if (video != null) traceVideoTeardown("Nuvia Vault video detach") { playerView?.player = null }
        } finally {
            playerView = null
            try {
                if (video != null) {
                    traceVideoTeardown("Nuvia Vault player release") { video.release() }
                }
            } finally {
                playerMemory?.close()
                playerMemory = null
            }
        }
        originalViewerOrientation?.let { requested ->
            runCatching { if (!host.isInMultiWindowMode) host.requestedOrientation = requested }
        }
        originalViewerOrientation = null
        viewing = null
    }
    fun close() {
        closed = true; signal?.cancel(); reset(); worker.shutdownNow(); cache.evictAll()
        imageJobs.close()
        firstGallerySample = null
        firstThumbnailSample = null
        gridAnchors.clear()
        rootPages.clear()
        searchWorker.shutdownNow()
        thumbnailWorker.shutdownNow()
        viewerBrowsePage = null
        gallerySurface?.removeAllViews()
        gallerySurface = null
        galleryMenu = null
        host.protectPrivatePanel(searchProtection, false)
        returnOffset = null
        navigationDock = null
        albumCounts = emptyMap()
        selected.clear(); rows = emptyList(); parent = null
        search = ""
        grid = null
        browseHeader = null
        selectionHeader = null
        selectionCount = null
        selectionDelete = null
        pagingControls = null
        if (::root.isInitialized) root.removeAllViews()
    }
    private var thumbnailCacheGeneration = 0

    fun trim() {
        thumbnailCacheGeneration++
        cache.evictAll()
    }
    private fun <T> work(task: () -> T, done: (T) -> Unit, failed: (Exception) -> Unit = { error(it) },
                         discarded: (T) -> Unit = {}) {
        val stamp = version
        if (!valid()) return
        try { worker.execute {
            try {
                service.session.withStorageAccess(access) { Unit }
                val value = task()
                main.post { if (stamp == version && valid()) done(value) else discarded(value) }
            } catch (_: OutOfMemoryError) {
                main.post { if (stamp == version && valid()) { trim(); failed(java.io.IOException(host.getString(R.string.text_memory_limit))) } }
            } catch (e: Exception) { main.post { if (stamp == version && valid()) failed(e) } }
        } } catch (_: java.util.concurrent.RejectedExecutionException) {
            if (stamp == version && valid()) failed(VaultFailure(VaultFault.BUSY))
        }
    }
    private fun error(e: Exception) {
        busy = false
        status.text = when ((e as? VaultFailure)?.fault) {
            VaultFault.NO_SPACE -> host.getString(R.string.text_not_enough_storage_free_space_and_retry)
            VaultFault.KEY_UNAVAILABLE, VaultFault.CORRUPT -> host.getString(R.string.text_private_data_is_unavailable_existing_files_have_been)
            VaultFault.CANCELLED -> host.getString(R.string.text_cancelled)
            VaultFault.BUSY -> host.getString(R.string.text_the_vault_is_busy_try_again)
            VaultFault.COMMIT_UNCERTAIN -> host.getString(R.string.text_the_change_may_have_completed_reopen_the_private)
            else -> host.getString(R.string.text_operation_could_not_finish_check_access_and_available)
        }
    }
    private fun layout(title: String, browsing: Boolean = false) {
        browseHeader = null
        selectionHeader = null
        selectionCount = null
        selectionDelete = null
        pagingControls = null
        root = LinearLayout(host).apply {
            orientation = LinearLayout.VERTICAL; setBackgroundColor(style.surface)
            val gutter = style.dp(if (browsing) 12 else NuviaVisualTheme.GUTTER)
            setPadding(gutter, style.dp(8), gutter, style.dp(8))
            androidx.core.view.ViewCompat.setOnApplyWindowInsetsListener(this) { v, insets ->
                val bars = insets.getInsets(androidx.core.view.WindowInsetsCompat.Type.systemBars() or
                    androidx.core.view.WindowInsetsCompat.Type.displayCutout() or
                    androidx.core.view.WindowInsetsCompat.Type.ime())
                v.setPadding(bars.left + gutter, bars.top + style.dp(8), bars.right + gutter, bars.bottom + style.dp(8))
                if (browsing) updateDockPlacement()
                insets
            }
            val nested = browsing && this@PrivateGallery.parent != null
            val header = LinearLayout(host).apply {
                orientation = LinearLayout.VERTICAL
                val titleRow = LinearLayout(host).apply {
                    gravity = Gravity.CENTER_VERTICAL
                    if (nested) addView(action(VaultGlyph.BACK, host.getString(R.string.action_back), onClick = ::up), actionSize())
                    addView(style.text(title, if (browsing) 19f else 24f, strong = true).apply {
                        isAccessibilityHeading = true
                        letterSpacing = -.01f
                        maxLines = 1
                        ellipsize = android.text.TextUtils.TruncateAt.END
                    }, LinearLayout.LayoutParams(0, -2, 1f))
                    if (!nested) addView(action(VaultGlyph.LOCK, host.getString(R.string.text_lock_vault), allowBusy = true,
                        onClick = ::lockVault), actionSize())
                }
                addView(titleRow, LinearLayout.LayoutParams(-1, -2))
                if (browsing) {
                    val actions = LinearLayout(host).apply {
                        gravity = Gravity.END or Gravity.CENTER_VERTICAL
                        addBrowseActions()
                    }
                    addView(actions, LinearLayout.LayoutParams(-1, -2))
                    addOnLayoutChangeListener { view, left, _, right, _, _, _, _, _ ->
                        val inline = right - left >= style.dp(326) &&
                            resources.configuration.fontScale * style.factor <= 1.12f
                        val target = if (inline) titleRow else view as LinearLayout
                        if (actions.parent !== target) {
                            (actions.parent as ViewGroup).removeView(actions)
                            target.addView(actions, LinearLayout.LayoutParams(if (inline) -2 else -1, -2))
                        }
                    }
                }
            }
            addView(header, LinearLayout.LayoutParams(-1, -2))
            if (browsing) addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> updateDockPlacement() }
            if (browsing) browseHeader = header
        }
        status = style.text("", 13f, style.secondary).apply {
            accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
        }
        root.addView(status)
        if (browsing) {
            val surface = FrameLayout(host).apply {
                setBackgroundColor(style.surface)
                addView(root, FrameLayout.LayoutParams(-1, -1))
            }
            gallerySurface = surface
            galleryMenu = AnchoredViewerMenu(host, surface, NuviaVisualTheme.reducedMotion(host)) {}
            host.setAdaptiveContentView(surface)
        } else {
            gallerySurface = null
            galleryMenu = null
            host.setAdaptiveContentView(root)
        }
        root.requestApplyInsets()
    }
    private fun LinearLayout.addBrowseActions() {
        addView(action(VaultGlyph.SEARCH, host.getString(R.string.text_search_private_vault), onClick = ::findMedia), actionSize(4))
        addView(action(VaultGlyph.ADD, host.getString(R.string.text_import_or_create_album), onClick = ::addMenu), actionSize(4))
        addView(action(VaultGlyph.MORE_VERTICAL, host.getString(R.string.text_more_options), onClick = ::more), actionSize(4))
    }

    private fun actionSize(gap: Int = 0) =
        LinearLayout.LayoutParams(style.touch, style.touch).apply { marginStart = style.uiDp(gap) }

    private fun lockVault() {
        val reduced = NuviaVisualTheme.reducedMotion(host)
        host.protectVaultWindow()
        service.session.lock()
        close()
        if (host.isFinishing || reduced) {
            host.finish()
            return
        }
        val cover = FrameLayout(host).apply {
            setBackgroundColor(style.surface)
            val size = style.touch
            addView(VaultGlyph.LOCK.view(host, style.ink).apply {
                importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
                alpha = .65f
                scaleX = .9f
                scaleY = .9f
                animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(130)
                    .withEndAction { host.finish() }
            }, FrameLayout.LayoutParams(size, size, Gravity.CENTER))
        }
        host.setAdaptiveContentView(cover)
    }

    private fun action(icon: VaultGlyph, label: String, allowBusy: Boolean = false,
                       destructive: Boolean = false, onClick: () -> Unit) =
        FrameLayout(host).apply {
            contentDescription = label
            tooltipText = label
            background = style.ripple(if (destructive) style.recessed else style.raised, radius = 10)
            minimumHeight = style.dp(48)
            minimumWidth = style.dp(48)
            isFocusable = true
            addView(icon.view(host, if (destructive) style.error else style.ink,
                if (icon == VaultGlyph.MORE_VERTICAL) 26 else 22).apply {
                if (icon == VaultGlyph.BACK && resources.configuration.layoutDirection == View.LAYOUT_DIRECTION_RTL) {
                    scaleX = -1f
                }
            }, FrameLayout.LayoutParams(-1, -1))
            setOnClickListener {
                if (valid() && (allowBusy || !busy)) {
                    actionAnchor = WeakReference(this)
                    onClick()
                }
            }
        }

    private fun buttons(vararg choices: Pair<String, () -> Unit>): View {
        val strip = LinearLayout(host)
        for ((name, action) in choices) strip.addView(style.button(name) { if (valid() && !busy) action() })
        return HorizontalScrollView(host).apply {
            isHorizontalScrollBarEnabled = false
            addView(strip)
            root.addView(this)
        }
    }
    private data class SheetRow(val title: String, val detail: String?, val icon: VaultGlyph,
                                val cover: UUID? = null, val select: () -> Unit)

    private fun options(title: String, choices: List<Pair<String, () -> Unit>>) =
        sheet(title, choices.map { (label, tap) ->
            val icon = when {
                label.startsWith(host.getString(R.string.text_copy)) -> VaultGlyph.COPY
                label.startsWith(host.getString(R.string.text_move)) -> VaultGlyph.MOVE
                label == host.getString(R.string.copy_create_album) -> VaultGlyph.ADD
                label.startsWith(host.getString(R.string.text_lock)) -> VaultGlyph.LOCK
                label.startsWith(host.getString(R.string.text_sort)) -> VaultGlyph.SORT
                label.contains(host.getString(R.string.text_favorites)) -> VaultGlyph.FAVORITE
                label == host.getString(R.string.vault_move_out_action) ||
                    label.startsWith(host.getString(R.string.text_export)) -> VaultGlyph.UPLOAD
                label.startsWith(host.getString(R.string.text_delete)) || label.startsWith(host.getString(R.string.text_remove_album)) -> VaultGlyph.DELETE
                label.startsWith(host.getString(R.string.text_rename)) -> VaultGlyph.EDIT
                label == host.getString(R.string.text_details) -> VaultGlyph.INFO
                else -> VaultGlyph.CHEVRON
            }
            SheetRow(label, null, icon, select = tap)
        })

    private fun anchoredSheet(title: String, items: List<SheetRow>): Boolean {
        val menu = (if (viewing == null) galleryMenu else viewerOverflow) ?: return false
        val anchor = actionAnchor?.get()?.takeIf(View::isAttachedToWindow) ?: return false
        if (viewing == null) showDock()
        menu.dismiss(animated = false)
        val rows = LinearLayout(host).apply { orientation = LinearLayout.VERTICAL }
        val close = FrameLayout(host).apply {
            contentDescription = host.getString(R.string.copy_close_menu)
            tooltipText = host.getString(R.string.copy_close_menu)
            isFocusable = true
            background = style.ripple(style.recessed, radius = 12)
            addView(VaultGlyph.CLOSE.view(host, style.ink), FrameLayout.LayoutParams(-1, -1))
            setOnClickListener { menu.dismiss() }
        }
        val panel = LinearLayout(host).apply {
            orientation = LinearLayout.VERTICAL
            val inset = style.dp(10)
            setPadding(inset, inset, inset, inset)
            addView(LinearLayout(host).apply {
                gravity = Gravity.CENTER_VERTICAL
                addView(style.text(title, 15f, strong = true).apply {
                    setPaddingRelative(inset, 0, style.dp(6), 0)
                    isAccessibilityHeading = true
                }, LinearLayout.LayoutParams(0, -2, 1f))
                addView(close, LinearLayout.LayoutParams(style.touch, style.touch))
            }, LinearLayout.LayoutParams(-1, -2))
            addView(rows, LinearLayout.LayoutParams(-1, -2))
            for (item in items) {
                val row = style.setting(item.title, item.detail, item.icon) {
                    if (valid() && !busy) {
                        menu.dismiss()
                        item.select()
                    }
                }
                row.minimumHeight = maxOf(style.touch, style.uiDp(49))
                row.background = style.flatRipple(style.raised, 10)
                row.setPaddingRelative(style.dp(7), style.dp(4), style.dp(6), style.dp(4))
                if (item.detail == null) row.removeViewAt(row.childCount - 1)
                item.cover?.let { id ->
                    val cover = PrivateThumbnailView(host).apply {
                        scaleType = ImageView.ScaleType.CENTER_CROP
                        background = style.panel(style.recessed, 8)
                        clipToOutline = true
                        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
                    }
                    row.addView(cover, 0, LinearLayout.LayoutParams(style.dp(34), style.dp(34)))
                    row.removeViewAt(1)
                    loadThumbnail(id, cover)
                }
                rows.addView(row)
            }
        }
        val menuProtection = Any()
        host.protectPrivatePanel(menuProtection, true)
        val shown = menu.showPanel(anchor, ScrollView(host).apply {
            importantForAutofill = View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS
            excludeFromContentCapture()
            addView(panel)
        }, NativeFluidKind.VAULT, fill = style.raised, animateContents = { progress ->
            val closeProgress = ((progress - .14f) / .57f).coerceIn(0f, 1f)
            close.alpha = closeProgress
            close.rotation = (1f - closeProgress) * 62f
            for (index in 0 until minOf(6, rows.childCount)) {
                val row = rows.getChildAt(index)
                val rowProgress = ((progress - (.22f + index * .035f)) / .55f).coerceIn(0f, 1f)
                row.alpha = rowProgress
                row.translationY = style.dp(9) * (1f - rowProgress)
            }
        }, onDismiss = { host.protectPrivatePanel(menuProtection, false) })
        if (shown) {
            NuviaHaptics.perform(host.window.decorView)
            close.requestFocus()
        } else host.protectPrivatePanel(menuProtection, false)
        return shown
    }

    private fun sheet(title: String, rows: List<SheetRow>) {
        if (!valid() || rows.isEmpty()) return
        dialog?.dismiss()
        if (anchoredSheet(title, rows)) return
        val sheet = Dialog(host).apply {
            requestWindowFeature(Window.FEATURE_NO_TITLE)
            setCanceledOnTouchOutside(true)
        }
        dialog = sheet
        val gutter = style.dp(16)
        lateinit var frame: FluidDialogFrame
        val panel = LinearLayout(host).apply {
            orientation = LinearLayout.VERTICAL
            background = GradientDrawable().apply {
                setColor(style.surface)
                cornerRadius = style.dp(20).toFloat()
            }
            setPadding(gutter, style.dp(14), gutter, style.dp(16))
            addView(style.text(title, 21f, strong = true).apply {
                isAccessibilityHeading = true
                setPadding(0, 0, 0, style.dp(10))
            })
            val list = LinearLayout(host).apply {
                orientation = LinearLayout.VERTICAL
                for (row in rows) {
                    val view = style.setting(row.title, row.detail, row.icon) {
                        sheet.dismiss()
                        if (valid() && !busy) row.select()
                    }
                    row.cover?.let { id ->
                        val image = PrivateThumbnailView(host).apply {
                            scaleType = ImageView.ScaleType.CENTER_CROP
                            background = style.panel(style.recessed, 8)
                            clipToOutline = true
                            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
                        }
                        view.addView(image, 0, LinearLayout.LayoutParams(style.dp(34), style.dp(34)))
                        view.removeViewAt(1)
                        loadThumbnail(id, image)
                    }
                    addView(view)
                }
            }
            addView(object : ScrollView(host) {
                override fun onMeasure(width: Int, height: Int) {
                    val cap = (root.height * .62f).toInt().coerceAtLeast(style.dp(40))
                    val bounded = if (MeasureSpec.getMode(height) == MeasureSpec.UNSPECIFIED) cap
                        else minOf(cap, MeasureSpec.getSize(height))
                    super.onMeasure(width, MeasureSpec.makeMeasureSpec(bounded, MeasureSpec.AT_MOST))
                }
            }.apply { addView(list) }, LinearLayout.LayoutParams(-1, -2))
            addView(style.button(host.getString(R.string.action_cancel)) { frame.close(sheet::dismiss) },
                LinearLayout.LayoutParams(-1, -2).apply { topMargin = style.dp(9) })
        }
        frame = FluidDialogFrame(host, panel)
        sheet.setContentView(frame)
        sheet.setOnKeyListener { _, key, event ->
            if (key == android.view.KeyEvent.KEYCODE_BACK && event.action == android.view.KeyEvent.ACTION_UP) {
                frame.close(sheet::dismiss)
                true
            } else false
        }
        sheet.window?.apply {
            addFlags(WindowManager.LayoutParams.FLAG_SECURE or WindowManager.LayoutParams.FLAG_DIM_BEHIND)
            decorView.importantForAutofill = View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS
            decorView.excludeFromContentCapture()
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            setGravity(Gravity.CENTER)
            setDimAmount(.35f)
            setWindowAnimations(0)
        }
        sheet.show()
        sheet.fitAdaptivePane(host, frame, style.dp(504), style.dp(28))
        frame.revealFrom(actionAnchor?.get(), NuviaVisualTheme.reducedMotion(host))
    }
    private fun form(title: String, description: String, label: String, danger: Boolean = false,
                     transferActions: Boolean = false,
                     build: LinearLayout.() -> Unit = {}, accept: () -> Boolean) {
        if (!valid()) return
        dialog?.dismiss()
        val sheet = Dialog(host, if (style.dark) android.R.style.Theme_Material_Dialog_NoActionBar
            else android.R.style.Theme_Material_Light_Dialog_NoActionBar)
        dialog = sheet
        lateinit var frame: FluidDialogFrame
        val layout = LinearLayout(host).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(style.dp(20), style.dp(19), style.dp(20), style.dp(12))
            background = style.flat(style.raised, 20)
            addView(style.text(title, 23f, strong = true).apply { isAccessibilityHeading = true })
            if (description.isNotBlank()) addView(style.text(description, 14f, style.secondary).apply {
                setPadding(0, style.dp(8), 0, style.dp(11))
            })
            build()
            addView(LinearLayout(host).apply {
                orientation = if (resources.configuration.fontScale > 1.25f || danger || root.width < style.dp(360))
                    LinearLayout.VERTICAL else LinearLayout.HORIZONTAL
                gravity = Gravity.END
                addView(style.button(host.getString(R.string.action_cancel)) { frame.close(sheet::dismiss) })
                val spaced = transferActions || label == host.getString(R.string.vault_move_action)
                if (spaced) orientation = LinearLayout.VERTICAL
                addView(style.button(label, emphasized = !danger) {
                    if (valid() && accept()) sheet.dismiss()
                }.apply {
                    if (danger) setTextColor(style.error)
                }, LinearLayout.LayoutParams(-2, -2).apply { if (spaced) topMargin = style.dp(8) })
            }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = style.dp(12) })
        }
        frame = FluidDialogFrame(host, ScrollView(host).apply {
            importantForAutofill = View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS
            excludeFromContentCapture()
            addView(layout)
        })
        sheet.setContentView(frame)
        sheet.window?.apply {
            addFlags(WindowManager.LayoutParams.FLAG_SECURE or WindowManager.LayoutParams.FLAG_DIM_BEHIND)
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE or
                WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN)
            setDimAmount(.48f)
            setWindowAnimations(0)
        }
        sheet.show()
        sheet.fitAdaptivePane(host, frame, style.dp(460), style.dp(32))
        frame.revealFrom(actionAnchor?.get(), NuviaVisualTheme.reducedMotion(host))
    }

    private fun confirm(title: String, message: String, label: String, action: () -> Unit) =
        form(title, message, label, danger = label.startsWith(host.getString(R.string.text_delete)) || label == host.getString(R.string.text_remove_album)) {
            action()
            true
        }

    private fun nameDialog(title: String, initial: String, save: (String) -> Unit) {
        val field = EditText(host).apply {
            setSingleLine()
            typeface = NuviaVisualTheme.typeface(host)
            textSize = 16f * style.factor
            hint = host.getString(R.string.text_album_name)
            setText(initial)
            setSelection(text.length)
            isSaveEnabled = false
            importantForAutofill = View.IMPORTANT_FOR_AUTOFILL_NO
            imeOptions = android.view.inputmethod.EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING or
                android.view.inputmethod.EditorInfo.IME_FLAG_NO_EXTRACT_UI
            filters = arrayOf(android.text.InputFilter.LengthFilter(255))
            background = style.panel(style.recessed, 10)
            setTextColor(style.ink)
            setHintTextColor(style.secondary)
            setPadding(style.dp(12), style.dp(10), style.dp(12), style.dp(10))
            minimumHeight = style.dp(52)
        }
        form(title, host.getString(R.string.text_names_can_contain_up_to_255_characters), host.getString(R.string.text_save),
            build = { addView(field, LinearLayout.LayoutParams(-1, -2)) }) {
            val name = field.text.toString().trim()
            if (name.isBlank() || name.any(Char::isISOControl)) {
                field.error = host.getString(R.string.text_enter_an_album_name)
                false
            } else {
                save(name)
                true
            }
        }
    }
    private fun change(update: (VaultCatalog) -> Unit) {
        busy = true; work({ store.catalog(access,update) }, { busy=false; selected.clear(); load() })
    }
    fun start(unlock: VaultUnlockTrace? = null, after: () -> Unit) {
        val sample = VaultTiming.start()
        firstGallerySample = sample
        firstThumbnailSample = sample
        load(opening = true, unlock = unlock, after = after)
    }

    private fun load(keepGallery: Boolean = false, returning: Boolean = false, opening: Boolean = false,
                     unlock: VaultUnlockTrace? = null, after: () -> Unit = {}) {
        rootPages.clear()
        reset()
        if (!keepGallery || gallerySurface == null) {
            grid = null
            layout(parent?.name ?: host.getString(R.string.copy_private_vault))
        }
        val album = parent?.id
        busy = true
        if (opening) status.text = host.getString(R.string.vault_opening_collection)
        unlock?.mark(UnlockStep.COLLECTION_SURFACE)
        work({
            val query: (VaultCatalog) -> BrowsePage = { catalog -> readPage(catalog, album, albums, offset) }
            if (opening) store.openCollection(access, query)
            else store.catalog(access, CancellationSignal(), BROWSE_STORAGE_WAIT_MS, query)
        }, { page ->
            busy = false
            setPage(page)
            drawGrid()
            unlock?.mark(UnlockStep.COLLECTION_READY)
            unlock?.committed(root, UnlockStep.GALLERY_COMMITTED) { valid() && !busy }
            if (keepGallery && valid() && !NuviaVisualTheme.reducedMotion(host)) gallerySurface?.let { surface ->
                val direction = if (surface.layoutDirection == View.LAYOUT_DIRECTION_RTL) -1 else 1
                root.translationX = style.dp(if (returning) -12 else 16).toFloat() * direction
                root.alpha = .9f
                root.animate().translationX(0f).alpha(1f).setDuration(if (returning) 245L else 300L)
                    .setInterpolator(android.view.animation.PathInterpolator(.23f, .86f, .36f, 1f)).start()
            }
            firstGallerySample?.let { sample ->
                firstGallerySample = null
                root.doOnPreDraw { view ->
                    if (valid()) view.viewTreeObserver.registerFrameCommitCallback {
                        if (valid()) sample.finish(VaultStage.FIRST_GALLERY_FRAME)
                    }
                }
            }
            after()
        }, { failure ->
            error(failure)
            if (opening) buttons(host.getString(R.string.copy_retry) to { start(after = after) }, host.getString(R.string.action_close) to { host.finish() })
        })
    }

    private fun readPage(catalog: VaultCatalog, album: UUID?, showAlbums: Boolean, position: Int,
                         query: String = search, favorites: Boolean = favoritesOnly,
                         order: PrivateSort = sort, cancel: CancellationSignal? = null,
                         seek: VaultPageSeek? = null, expectedRevision: Long? = null): BrowsePage {
        val revision = catalog.browseRevision()
        val current = expectedRevision == null || expectedRevision == revision
        fun at(offset: Int, boundary: VaultPageSeek? = null) = catalog.browsePage(
            album, showAlbums, order, offset, !showAlbums && album == null,
            query, favorites, includeChildAlbums = album != null, cancel = cancel, seek = boundary)
        var actual = if (current) position else 0
        var result = at(actual, seek.takeIf { current })
        if (actual > 0 && result.items.isEmpty()) {
            actual = (actual - VAULT_PAGE_SIZE).coerceAtLeast(0)
            result = at(actual)
            if (actual > 0 && result.items.isEmpty()) {
                actual = 0
                result = at(actual)
            }
        }
        return BrowsePage(result.items, catalog.albumCounts(result.items.filter(PrivateItem::album).map(PrivateItem::id)),
            actual, result.hasNext, revision)
    }

    private fun setPage(page: BrowsePage) {
        rows = page.rows
        albumCounts = page.counts
        offset = page.offset
        hasNextPage = page.hasNext
        browseRevision = page.revision
    }

    private fun turnPage(forward: Boolean) {
        if (!valid() || busy || searchField != null || selected.isNotEmpty() ||
            (if (forward) !hasNextPage else offset == 0)) return
        val target = offset + if (forward) VAULT_PAGE_SIZE else -VAULT_PAGE_SIZE
        val album = parent?.id
        val order = sort
        val showAlbums = albums
        val query = search
        val favorites = favoritesOnly
        val expectedRevision = browseRevision
        val pivot = if (forward) rows.lastOrNull() else rows.firstOrNull()
        // Mixed folders still use their album-first order, whose leading term has no seek index.
        val seek = pivot?.takeIf { album == null || showAlbums || favorites }?.let { VaultPageSeek(it, !forward) }
        busy = true
        updatePaging()
        work({ store.catalog(access) {
            readPage(it, album, showAlbums, target, query, favorites, order, seek = seek,
                expectedRevision = expectedRevision)
        } }, { page ->
            busy = false
            setPage(page)
            drawGrid()
        }, {
            error(it)
            updatePaging()
        })
    }
    private fun rememberGrid() {
        val current = grid ?: return
        val first = current.firstVisiblePosition
        val item = rows.getOrNull(first) ?: return
        val top = current.getChildAt(0)?.top ?: return
        val key = albums to parent?.id
        gridAnchors.remove(key)
        gridAnchors[key] = GridAnchor(item.id, first, top, offset, parent?.id, search, favoritesOnly, sort)
        if (gridAnchors.size > 24) gridAnchors.remove(gridAnchors.keys.first())
    }

    private fun returnToGrid() {
        val page = viewerBrowsePage
        val surface = gallerySurface
        viewerBrowsePage = null
        offset = returnOffset ?: offset
        returnOffset = null
        if (!valid() || page == null || surface == null || grid == null) {
            if (valid()) load()
            return
        }
        reset()
        val changed = rows !== page.rows || albumCounts !== page.counts || offset != page.offset
        setPage(page)
        host.setAdaptiveContentView(surface)
        root.requestApplyInsets()
        if (changed) (grid?.adapter as? BaseAdapter)?.notifyDataSetChanged()
        gridAnchors[albums to parent?.id]?.let { anchor ->
            grid?.setSelectionFromTop(anchor.position.coerceIn(0, rows.lastIndex.coerceAtLeast(0)), anchor.top)
        }
        updateGridStatus()
    }

    private fun drawGrid() {
        val anchor = gridAnchors[albums to parent?.id]?.takeIf {
            it.offset == offset && it.parent == parent?.id && it.query == search &&
                it.favorites == favoritesOnly && it.sort == sort
        }
        layout(parent?.name ?: host.getString(R.string.copy_private_vault), browsing = true)
        selectionHeader = LinearLayout(host).apply {
            visibility = View.GONE
            gravity = Gravity.CENTER_VERTICAL
            background = style.flat(style.selection, 10)
            setPadding(style.dp(6), style.dp(6), style.dp(6), style.dp(6))
            addView(action(VaultGlyph.CLOSE, host.getString(R.string.text_clear_selection), onClick = ::clearSelection), actionSize())
            selectionCount = style.text("", 16f, strong = true).apply {
                setPaddingRelative(style.dp(8), 0, style.dp(4), 0)
                maxLines = 2
                ellipsize = android.text.TextUtils.TruncateAt.END
                accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
            }
            addView(selectionCount, LinearLayout.LayoutParams(0, -2, 1f))
            selectionDelete = action(VaultGlyph.DELETE, host.getString(R.string.text_delete_selected_private_media), destructive = true,
                onClick = ::confirmSelectedDeletion)
            addView(selectionDelete, actionSize(8))
            addView(action(VaultGlyph.MORE_VERTICAL, host.getString(R.string.copy_organize_selection), onClick = ::actions), actionSize(8))
        }.also { root.addView(it, LinearLayout.LayoutParams(-1, -2)) }
        if (!albums && parent == null && search.isBlank() && valid() && host.canShowRecoveryBanner()) {
            root.addView(recoveryBanner())
        }
        val albumsLayout = albums
        val default = if (host.resources.configuration.smallestScreenWidthDp >= 490) 4 else 3
        var preference = GalleryPreferences.privateGridColumns(host, default)
        val grid = PrivateMediaGrid(host).apply {
            numColumns = if (albumsLayout) 2 else preference
            columnsForWidth = { width ->
                if (albumsLayout) privateAlbumColumns(width) else effectivePrivateColumns(width, preference)
            }
            horizontalSpacing = style.dp(if (albumsLayout) 8 else 3)
            verticalSpacing = style.dp(if (albumsLayout) 12 else 3)
            clipToPadding = false
            isHapticFeedbackEnabled = false
            pinchEnabled = !albumsLayout
        }.also { this.grid = it }
        val showFilenames = host.getSharedPreferences("nuvia_preferences", android.content.Context.MODE_PRIVATE)
            .getBoolean("showFilenames", false)
        configureGridInteraction(grid, { preference }) {
            preference = it
            GalleryPreferences.savePrivateGridColumns(host, it)
        }
        grid.setRecyclerListener { view -> (view as? PrivateGridCell)?.let { releaseThumbnail(it.image) } }
        grid.adapter = object : BaseAdapter() {
            override fun getCount() = rows.size
            override fun getItem(i: Int) = rows[i]
            override fun getItemId(i: Int) = rows[i].id.leastSignificantBits
            override fun getView(i: Int, convertView: View?, group: ViewGroup): View {
                val item = getItem(i)
                val cell = convertView as? PrivateGridCell ?: PrivateGridCell(albumsLayout)
                cell.bind(item, showFilenames)
                return cell
            }
        }
        grid.setOnItemClickListener { _, tile, i, _ ->
            if (!valid() || busy) return@setOnItemClickListener
            val v = rows[i]
            if (searchField != null) dismissSearch(restore = false, animated = false)
            if (selected.isNotEmpty()) toggle(v)
            else if (v.album) {
                rememberGrid()
                parent = v
                albums = false
                offset = 0
                search = ""
                favoritesOnly = false
                load(keepGallery = true)
            } else {
                rememberGrid()
                returnOffset = offset
                val cell = tile as PrivateGridCell
                val preview = (cell.image.drawable as? BitmapDrawable)?.bitmap
                view(v, ViewerOrigin.fromTile(cell.cover, style.dp(4).toFloat()), preview)
            }
        }
        grid.setOnItemLongClickListener { _, _, i, _ ->
            if (!valid() || busy) false else {
                if (searchField != null) dismissSearch(restore = false, animated = false)
                toggle(rows[i], entering = selected.isEmpty())
                true
            }
        }
        root.addView(grid,LinearLayout.LayoutParams(-1,0,1f))
        if (anchor != null && rows.isNotEmpty()) {
            val found = rows.indexOfFirst { it.id == anchor.id }
            grid.setSelectionFromTop(if (found >= 0) found else anchor.position.coerceAtMost(rows.lastIndex), anchor.top)
        }
        updateGridStatus()
        pagingControls = pagination()
        updatePaging()
        val dock = navigationDock ?: PrivateNavigationDock(host, style, albums, ::switchTab)
            .also { navigationDock = it }
        (dock.parent as? ViewGroup)?.removeView(dock)
        dock.select(albums)
        root.addView(Space(host), LinearLayout.LayoutParams(-1, dock.barHeight + dock.bottomSpace + style.dp(4)))
        gallerySurface?.addView(dock, FrameLayout.LayoutParams(-2, dock.barHeight, Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL))
        updateDockPlacement()
        showDock(immediately = true)
        updateSelection()
    }

    private fun updateDockPlacement() {
        val dock = navigationDock ?: return
        if (dock.parent !== gallerySurface) return
        val params = dock.layoutParams as? FrameLayout.LayoutParams ?: return
        val available = root.width - root.paddingLeft - root.paddingRight
        if (available <= 0) return
        val width = dock.barWidth(available)
        dock.systemBottom = root.paddingBottom
        val bottom = dock.bottomSpace + dock.systemBottom
        if (params.width != width || params.bottomMargin != bottom) {
            params.width = width
            params.bottomMargin = bottom
            dock.layoutParams = params
        }
    }

    private fun showDock(immediately: Boolean = false) {
        dockTravel.show()
        navigationDock?.setScrollHidden(false, immediately)
    }

    private fun recoveryBanner() = LinearLayout(host).apply {
        orientation = LinearLayout.VERTICAL
        val banner = this
        background = style.flat(style.raised, 16)
        setPadding(style.dp(16), 0, style.dp(8), style.dp(6))
        addView(LinearLayout(host).apply {
            gravity = Gravity.CENTER_VERTICAL
            addView(style.text(host.getString(R.string.orbit_protect_access), 15f, strong = true),
                LinearLayout.LayoutParams(0, -2, 1f))
            addView(action(VaultGlyph.CLOSE, host.getString(R.string.action_close)) {
                if (valid()) {
                    host.dismissRecoveryBanner()
                    banner.visibility = View.GONE
                }
            }, actionSize())
        })
        addView(style.text(host.getString(R.string.orbit_recovery_explanation), 13f, style.secondary))
        addView(style.button(host.getString(R.string.orbit_enable_recovery_short)) {
            if (valid()) host.openRecoverySettings()
        })
    }

    private fun configureGridInteraction(grid: PrivateMediaGrid, preference: () -> Int, save: (Int) -> Unit) {
        var pinch: PrivateGridPinch? = null
        var focusX = 0f
        var focusY = 0f
        var touched = false
        var lastPosition = 0
        var lastTop = 0
        var gestureWidth = 0
        grid.onPinchStart = {
            resizeId++
            pinch = null
            touched = false
            gestureWidth = grid.width
            dockTravel.reset()
        }
        grid.onPinchUpdate = { distance, x, y ->
            focusX = x
            focusY = y
            val active = pinch ?: PrivateGridPinch(distance, preference()).also { pinch = it }
            active.update(distance, 5)
        }
        grid.onPinchEnd = { commit ->
            val active = pinch
            pinch = null
            if (commit && grid.width == gestureWidth && valid() && !busy && searchField == null &&
                active != null && active.columns != preference()) {
                val width = ((grid.width - grid.paddingLeft - grid.paddingRight) /
                    grid.resources.displayMetrics.density).toInt()
                val columns = effectivePrivateColumns(width, active.columns)
                if (columns != grid.numColumns && resizeGrid(grid, columns, focusX, focusY)) save(active.columns)
            }
        }
        grid.setOnScrollListener(object : AbsListView.OnScrollListener {
            override fun onScrollStateChanged(view: AbsListView, state: Int) {
                when (state) {
                    AbsListView.OnScrollListener.SCROLL_STATE_TOUCH_SCROLL -> {
                        touched = !grid.pinching
                        dockTravel.reset()
                    }
                    AbsListView.OnScrollListener.SCROLL_STATE_IDLE -> {
                        touched = false
                        dockTravel.reset()
                    }
                }
            }

            override fun onScroll(view: AbsListView, first: Int, visible: Int, count: Int) {
                for (index in 0 until grid.childCount) {
                    (grid.getChildAt(index) as? PrivateGridCell)?.refreshMissingThumbnail()
                }
                val cell = grid.getChildAt(0)
                val top = cell?.top ?: 0
                val columns = grid.numColumns.coerceAtLeast(1)
                val movedRows = first / columns - lastPosition / columns
                val delta = movedRows * ((cell?.height ?: 0) + grid.verticalSpacing) + lastTop - top
                lastPosition = first
                lastTop = top
                val dock = navigationDock ?: return
                if (!valid() || busy || !touched || grid.pinching || searchField != null ||
                    selected.isNotEmpty() || galleryMenu?.showing == true || dialog?.isShowing == true ||
                    dock.autoHideDisabled ||
                    host.getSystemService(android.view.accessibility.AccessibilityManager::class.java).isTouchExplorationEnabled) return
                val atTop = !grid.canScrollVertically(-1)
                val scrollable = !atTop || grid.canScrollVertically(1)
                dock.setScrollHidden(dockTravel.scroll(delta / grid.resources.displayMetrics.density, atTop, scrollable))
            }
        })
    }

    private fun resizeGrid(grid: PrivateMediaGrid, columns: Int, x: Float, y: Float): Boolean {
        val selectedPosition = grid.pointToPosition(x.toInt(), y.toInt())
        val position = if (selectedPosition == AdapterView.INVALID_POSITION) grid.firstVisiblePosition else selectedPosition
        val itemId = rows.getOrNull(position)?.id ?: return false
        val currentCell = grid.getChildAt(position - grid.firstVisiblePosition) ?: return false
        val oldColumns = grid.numColumns
        val oldWidth = grid.columnWidth
        val within = ((y - currentCell.top) / currentCell.height.coerceAtLeast(1)).coerceIn(0f, 1f)
        val newWidth = ((grid.width - grid.paddingLeft - grid.paddingRight -
            (columns - 1) * grid.horizontalSpacing) / columns).coerceAtLeast(1)
        previousGridViewport = PrivatePhotoSampling.viewport(oldWidth.coerceAtLeast(1), oldWidth.coerceAtLeast(1))
        grid.numColumns = columns
        val itemIndex = rows.indexOfFirst { it.id == itemId }
        if (itemIndex >= 0) grid.setSelectionFromTop(itemIndex, (y - within * newWidth).toInt() - grid.paddingTop)
        val token = ++resizeId
        grid.doOnNextLayout {
            if (!valid() || this.grid !== grid || resizeId != token) return@doOnNextLayout
            rememberGrid()
            if (!NuviaVisualTheme.reducedMotion(host)) {
                grid.animate().cancel()
                grid.pivotX = x
                grid.pivotY = y
                val start = if (columns < oldColumns) .94f else 1.06f
                grid.scaleX = start
                grid.scaleY = start
                grid.animate().scaleX(1f).scaleY(1f).setDuration(NuviaVisualTheme.DOCK_VISIBILITY)
                    .setInterpolator(android.view.animation.PathInterpolator(.2f, .76f, .23f, 1f)).start()
            }
        }
        return true
    }

    private inner class PrivateGridCell(private val albumLayout: Boolean) : LinearLayout(host) {
        val cover = object : FrameLayout(host) {
            override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
                val width = MeasureSpec.getSize(widthMeasureSpec)
                val height = if (albumLayout) (width / 1.22f).toInt() else width
                super.onMeasure(widthMeasureSpec, MeasureSpec.makeMeasureSpec(height, MeasureSpec.EXACTLY))
            }
        }.apply {
            background = style.flat(style.recessed, if (albumLayout) 8 else 4)
            clipToOutline = true
        }
        val image = PrivateThumbnailView(host).apply { scaleType = ImageView.ScaleType.CENTER_CROP }
        private val empty = VaultGlyph.ALBUMS.view(host, style.secondary, 32)
        private val title = style.text("", if (albumLayout) 14f else 12f,
            if (albumLayout) style.ink else Color.WHITE, true).apply {
            maxLines = 1
            ellipsize = android.text.TextUtils.TruncateAt.END
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }
        private val count = if (albumLayout) style.text("", 11f, style.secondary) else null
        private val favorite = ImageView(host).apply {
            setImageResource(R.drawable.viewer_favorite_filled)
            imageTintList = android.content.res.ColorStateList.valueOf(Color.WHITE)
            val inset = style.dp(5)
            setPadding(inset, inset, inset, inset)
            background = style.flat(0xa6000000.toInt(), 14)
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }

        init {
            orientation = VERTICAL
            layoutParams = AbsListView.LayoutParams(-1, -2)
            addView(cover, LayoutParams(-1, -2))
            cover.addView(image, FrameLayout.LayoutParams(-1, -1))
            cover.addView(empty, FrameLayout.LayoutParams(-1, -1, Gravity.CENTER))
            if (albumLayout) {
                addView(LinearLayout(host).apply {
                    orientation = LinearLayout.VERTICAL
                    setPadding(0, style.dp(3), 0, 0)
                    importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
                    addView(title)
                    addView(count)
                }, LayoutParams(-1, -2))
            } else {
                title.setBackgroundColor(0xd9000000.toInt())
                title.setPadding(style.dp(7), style.dp(5), style.dp(7), style.dp(5))
                cover.addView(title, FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM))
            }
            cover.addView(favorite, FrameLayout.LayoutParams(style.dp(24), style.dp(24), Gravity.TOP or Gravity.START)
                .apply { setMargins(style.dp(5), style.dp(5), style.dp(5), style.dp(5)) })
            cover.addView(VaultGlyph.CHECK.view(host, style.onAccent).apply {
                tag = selectionBadge
                background = style.flat(style.accent, 10)
            }, FrameLayout.LayoutParams(style.dp(30), style.dp(30), Gravity.TOP or Gravity.END).apply {
                setMargins(style.dp(4), style.dp(4), style.dp(4), style.dp(4))
            })
        }

        fun bind(item: PrivateItem, showFilenames: Boolean) {
            tag = item.id
            val id = if (item.album) item.cover else item.id
            empty.visibility = if (item.album && id == null) VISIBLE else GONE
            favorite.visibility = if (!item.album && item.favorite) VISIBLE else GONE
            title.text = item.name
            title.visibility = if (albumLayout || showFilenames || item.album) VISIBLE else GONE
            val itemCount = albumCounts[item.id] ?: 0
            count?.text = resources.getQuantityString(R.plurals.private_album_item_count, itemCount, itemCount)
            if (id == null) releaseThumbnail(image)
            else loadThumbnail(id, image, mime = if (item.album) null else item.mime)
            bindSelection(this, item)
        }

        fun refreshMissingThumbnail() {
            if ((image.tag as? ThumbnailBinding)?.key == null) image.refreshThumbnail?.invoke()
        }
    }

    private fun updateGridStatus() {
        status.text = when {
            search.isNotEmpty() -> if (rows.isEmpty()) host.getString(R.string.text_no_matching_items) else host.getString(R.string.text_search_results)
            favoritesOnly && !albums -> if (rows.isEmpty()) host.getString(R.string.text_no_favorites_yet) else host.getString(R.string.text_favorites)
            rows.isEmpty() -> if (albums) host.getString(R.string.text_no_albums_yet) else host.getString(R.string.text_no_private_media_yet)
            else -> ""
        }
        if (rows.isEmpty()) showDock()
        updatePaging()
    }

    private fun updatePaging() {
        pagingControls?.visibility = if (selected.isEmpty() && searchField == null) View.VISIBLE else View.GONE
        previousPageButton?.isEnabled = !busy && offset > 0
        nextPageButton?.isEnabled = !busy && hasNextPage
        previousPageButton?.alpha = if (previousPageButton?.isEnabled == true) 1f else .48f
        nextPageButton?.alpha = if (nextPageButton?.isEnabled == true) 1f else .48f
    }

    private fun pagination(): View {
        fun control(forward: Boolean) = style.button(host.getString(
            if (forward) R.string.text_next_page else R.string.text_previous_page
        ), emphasized = forward) { turnPage(forward) }.apply {
            minHeight = maxOf(style.touch, style.dp(48))
            val color = currentTextColor
            val arrow = VaultGlyph.BACK.drawable(style.dp(18)).mutate().apply {
                colorFilter = android.graphics.PorterDuffColorFilter(color, android.graphics.PorterDuff.Mode.SRC_IN)
            }
            val rtl = resources.configuration.layoutDirection == View.LAYOUT_DIRECTION_RTL
            val icon = if (forward != rtl) android.graphics.drawable.RotateDrawable().apply {
                drawable = arrow
                fromDegrees = 180f
                toDegrees = 180f
                level = 10000
            } else arrow
            setCompoundDrawablesRelativeWithIntrinsicBounds(if (forward) null else icon, null,
                if (forward) icon else null, null)
            compoundDrawablePadding = style.dp(5)
            if (forward) background = style.flatRipple(style.accent, 30)
            else background = style.flatRipple(android.graphics.Color.TRANSPARENT, 12)
            gravity = (if (forward) Gravity.END else Gravity.START) or Gravity.CENTER_VERTICAL
        }
        val previous = control(false).also { previousPageButton = it }
        val next = control(true).also { nextPageButton = it }
        return LinearLayout(host).apply {
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, style.dp(6), 0, style.dp(3))
            addView(FrameLayout(host).apply {
                addView(previous, FrameLayout.LayoutParams(-2, -2, Gravity.START or Gravity.CENTER_VERTICAL))
            }, LinearLayout.LayoutParams(0, -2, 1f))
            addView(FrameLayout(host).apply {
                addView(next, FrameLayout.LayoutParams(-2, -2, Gravity.END or Gravity.CENTER_VERTICAL))
            }, LinearLayout.LayoutParams(0, -2, 1f).apply { marginStart = style.dp(8) })
            root.addView(this, LinearLayout.LayoutParams(-1, -2))
        }
    }

    private fun bindSelection(cell: View, item: PrivateItem) {
        val checked = item.id in selected
        val count = if (item.album) ", ${albumCounts[item.id] ?: 0} items" else ""
        cell.isActivated = checked
        cell.contentDescription = item.name + count +
            (if (!item.album && item.favorite) ", favorite" else "") +
            (if (checked) ", selected" else "")
        cell.findViewWithTag<View>(selectionBadge).visibility = if (checked) View.VISIBLE else View.GONE
    }

    private fun updateSelection() {
        grid?.showFastScroll = selected.isEmpty()
        val selecting = selected.isNotEmpty()
        showDock()
        browseHeader?.visibility = if (selecting) View.GONE else View.VISIBLE
        selectionHeader?.let { header ->
            val entering = selecting && header.visibility != View.VISIBLE
            header.visibility = if (selecting) View.VISIBLE else View.GONE
            if (entering && !NuviaVisualTheme.reducedMotion(host)) {
                header.animate().cancel()
                header.translationY = -style.dp(6).toFloat()
                header.alpha = .72f
                header.animate().translationY(0f).alpha(1f).setDuration(145).start()
            } else if (!selecting) {
                header.animate().cancel()
                header.translationY = 0f
                header.alpha = 1f
            }
        }
        updatePaging()
        navigationDock?.visibility = if (selecting) View.GONE else View.VISIBLE
        selectionCount?.text = host.getString(R.string.vault_selection_count, selected.size)
        selectionDelete?.visibility = if (selecting && rows.none { it.id in selected && it.album })
            View.VISIBLE else View.GONE
        grid?.let { list ->
            for (index in 0 until list.childCount) {
                val item = rows.getOrNull(list.firstVisiblePosition + index) ?: continue
                val cell = list.getChildAt(index)
                if (cell.tag == item.id) bindSelection(cell, item)
            }
        }
    }

    private fun clearSelection() {
        selected.clear()
        updateSelection()
    }

    private fun switchTab(target: Boolean) {
        if (!valid() || busy || (albums == target && parent == null)) return
        if (searchField != null) dismissSearch(restore = true, animated = false)
        rememberGrid()
        NuviaHaptics.perform(host.window.decorView)
        if (parent == null && search.isEmpty() && !favoritesOnly) {
            rootPages[albums] = currentPage()
        }
        rootPages[target]?.let { page ->
            albums = target
            parent = null
            search = ""
            favoritesOnly = false
            setPage(page)
            grid = null
            drawGrid()
            return
        }
        val position = gridAnchors[target to null]?.takeIf {
            target != albums && it.parent == null && it.query.isEmpty() && !it.favorites && it.sort == sort
        }?.offset ?: 0
        busy = true
        navigationDock?.select(target)
        work({
            store.catalog(access, CancellationSignal(), BROWSE_STORAGE_WAIT_MS) { catalog ->
                readPage(catalog, null, target, position, "", false)
            }
        }, { page ->
            busy = false
            albums = target
            parent = null
            search = ""
            favoritesOnly = false
            setPage(page)
            grid = null
            drawGrid()
        }, {
            navigationDock?.select(albums)
            error(it)
        })
    }

    private fun resolveThumbnail(binding: ThumbnailBinding, state: PrivateThumbnailState) {
        binding.state = state
        binding.sample?.privateThumbnailBinding(state)
        binding.sample = null
    }

    private fun disconnectThumbnail(binding: ThumbnailBinding) {
        val key = binding.key
        binding.key = null
        resolveThumbnail(binding, if (valid()) PrivateThumbnailState.SUPERSEDED else PrivateThumbnailState.REVOKED)
        if (key == null) return
        val flight = pendingThumbnails[key] ?: return
        flight.targets.remove(binding)
        if (flight.targets.isEmpty()) cancelThumbnail(key, ThumbnailOutcome.SUPERSEDED)
    }

    private fun releaseThumbnail(image: PrivateThumbnailView) {
        val binding = image.tag as? ThumbnailBinding
        image.tag = null
        image.setImageDrawable(null)
        image.refreshThumbnail = null
        binding ?: return
        binding.attach?.let(image::removeOnAttachStateChangeListener)
        binding.layout?.let(image::removeOnLayoutChangeListener)
        disconnectThumbnail(binding)
    }

    private fun cancelThumbnail(key: Thumbnail, outcome: ThumbnailOutcome) {
        val flight = pendingThumbnails.remove(key) ?: return
        flight.scheduled?.let(main::removeCallbacks)
        flight.cancel.cancel()
        flight.ticket?.cancel(outcome)
        flight.future?.cancel(false)
        (flight.future as? Runnable)?.let(thumbnailWorker::remove)
        flight.targets.forEach { target ->
            target.key = null
            resolveThumbnail(target, if (outcome == ThumbnailOutcome.SESSION_ENDED)
                PrivateThumbnailState.REVOKED else PrivateThumbnailState.SUPERSEDED)
        }
    }

    private fun loadThumbnail(id: UUID, image: PrivateThumbnailView, mime: String? = null) {
        val previous = image.tag as? ThumbnailBinding
        if (previous?.id == id && valid()) {
            if (previous.key == null) image.refreshThumbnail?.invoke()
            return
        }
        releaseThumbnail(image)
        val binding = ThumbnailBinding(id, image)
        image.tag = binding
        fun request() {
            if (image.tag !== binding || !valid() || !image.canRequestThumbnail) return
            val key = Thumbnail(id, PrivatePhotoSampling.viewport(image.width, image.height))
            if (key == binding.key) return
            disconnectThumbnail(binding)
            binding.key = key
            binding.requestGeneration++
            binding.sample = ThumbnailTelemetry.active
            binding.requestedAt = if (binding.sample != null) System.nanoTime() else 0
            binding.sample?.privateThumbnailDemand()
            cache.get(key)?.let {
                ThumbnailTelemetry.hit(privateMedia = true)
                showThumbnail(image, binding, it)
                return
            }
            if (image.drawable == null) previousGridViewport?.let { viewport ->
                cache.get(Thumbnail(id, viewport))?.let(image::setImageBitmap)
            }
            enqueueThumbnail(key, binding, mime)
        }
        fun detach() {
            if (image.tag === binding && (binding.key != null || image.drawable != null)) {
                disconnectThumbnail(binding)
                binding.state = PrivateThumbnailState.AWAITING_LAYOUT
            }
        }
        image.refreshThumbnail = ::request
        binding.layout = View.OnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> request() }
            .also(image::addOnLayoutChangeListener)
        binding.attach = object : View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(v: View) { v.post { request() } }
            override fun onViewDetachedFromWindow(v: View) {
                if (v.tag === binding) {
                    detach()
                    image.setImageDrawable(null)
                }
            }
        }.also(image::addOnAttachStateChangeListener)
        if (!image.isLayoutRequested) request()
        else image.post { request() }
    }

    private fun thumbnailTarget(key: Thumbnail, binding: ThumbnailBinding): PrivateThumbnailView? =
        binding.image.get()?.takeIf { image ->
            image.tag === binding && image.canRequestThumbnail && binding.key == key &&
                key.viewport == PrivatePhotoSampling.viewport(image.width, image.height)
        }

    private fun showThumbnail(image: PrivateThumbnailView, binding: ThumbnailBinding, bitmap: Bitmap) {
        val recording = binding.sample
        val requested = binding.requestedAt
        val generation = binding.requestGeneration
        val assigned = if (recording != null) System.nanoTime() else 0L
        val key = binding.key ?: return
        image.setImageBitmap(bitmap)
        resolveThumbnail(binding, PrivateThumbnailState.READY)
        if (recording == null && firstThumbnailSample == null) return
        image.doOnPreDraw { view ->
            val drawable = image.drawable
            val visible = android.graphics.Rect()
            if (!valid() || binding.requestGeneration != generation || thumbnailTarget(key, binding) !== image ||
                (drawable as? android.graphics.drawable.BitmapDrawable)?.bitmap !== bitmap ||
                !image.getLocalVisibleRect(visible) || !view.isHardwareAccelerated) return@doOnPreDraw
            view.viewTreeObserver.registerFrameCommitCallback {
                if (valid() && binding.requestGeneration == generation &&
                    thumbnailTarget(key, binding) === image && image.drawable === drawable &&
                    image.getLocalVisibleRect(visible)) {
                    val now = if (recording != null) System.nanoTime() else 0L
                    recording?.privateThumbnailVisible(now - requested, now - assigned)
                    firstThumbnailSample?.finish(VaultStage.FIRST_THUMBNAIL)
                    firstThumbnailSample = null
                }
            }
        }
    }

    private fun enqueueThumbnail(key: Thumbnail, binding: ThumbnailBinding, mime: String?) {
        binding.state = PrivateThumbnailState.REQUESTED
        val existing = pendingThumbnails[key]
        if (existing != null) {
            existing.targets.add(binding)
            if (existing.mime == null) existing.mime = mime
            ThumbnailTelemetry.coalesced(privateMedia = true)
            return
        }
        val flight = ThumbnailFlight(ThumbnailTelemetry.miss(privateMedia = true))
        flight.targets.add(binding)
        flight.mime = mime
        pendingThumbnails[key] = flight
        submitThumbnail(key, flight)
    }

    private fun submitThumbnail(key: Thumbnail, flight: ThumbnailFlight) {
        if (pendingThumbnails[key] !== flight || !valid()) return
        val mime = flight.mime
        val cacheGeneration = thumbnailCacheGeneration
        try {
            flight.ticket?.queue(thumbnailWorker.queue.size + 1)
            val submittedAt = if (flight.ticket != null) System.nanoTime() else 0L
            flight.future = thumbnailWorker.submit {
                flight.ticket?.let { it.start(activeThumbnailWorkers.incrementAndGet(), submittedAt) }
                val start = if (flight.ticket != null) System.nanoTime() else 0L
                var outcome = ThumbnailOutcome.NO_PREVIEW
                val bitmap = try {
                    flight.cancel.throwIfCanceled()
                    val catalogMime = mime ?: store.catalog(access, flight.cancel, THUMBNAIL_STORAGE_WAIT_MS) {
                        it.item(key.id)?.mime
                    }
                    if (catalogMime == null) {
                        outcome = ThumbnailOutcome.UNAVAILABLE
                        null
                    } else PrivateDecoder.thumbnail(host, catalogMime, key.viewport, flight.cancel,
                        ImageDecodeTrace.vault("vault_thumbnail", key.id, catalogMime)) {
                        store.reader(access, key.id, flight.cancel, waitMillis = THUMBNAIL_STORAGE_WAIT_MS)
                    }
                } catch (_: OutOfMemoryError) {
                    outcome = ThumbnailOutcome.MEMORY_PRESSURE
                    null
                } catch (error: Exception) {
                    outcome = ThumbnailOutcome.from(error)
                    null
                } finally {
                    if (flight.ticket != null) {
                        activeThumbnailWorkers.decrementAndGet()
                        flight.ticket.decode(System.nanoTime() - start)
                    }
                }
                main.post {
                    if (pendingThumbnails[key] !== flight || flight.cancel.isCanceled || !valid()) {
                        if (pendingThumbnails[key] === flight) cancelThumbnail(key, ThumbnailOutcome.SESSION_ENDED)
                        bitmap?.recycle()
                    } else if (bitmap == null) {
                        if (outcome == ThumbnailOutcome.MEMORY_PRESSURE) trim()
                        retryThumbnail(key, flight, outcome)
                    } else {
                        val targets = flight.targets.mapNotNull { target ->
                            val image = thumbnailTarget(key, target)
                            if (image != null) image to target else {
                                abandonThumbnailTarget(target)
                                null
                            }
                        }
                        if (targets.isEmpty()) {
                            cancelThumbnail(key, ThumbnailOutcome.SUPERSEDED)
                            bitmap.recycle()
                            return@post
                        }
                        pendingThumbnails.remove(key)
                        flight.ticket?.finish(ThumbnailOutcome.COMPLETED)
                        flight.ticket?.retryResult(flight.retry.attempts, success = true)
                        if (cacheGeneration == thumbnailCacheGeneration) cache.put(key, bitmap)
                        for ((image, target) in targets) showThumbnail(image, target, bitmap)
                    }
                }
            }
        } catch (_: java.util.concurrent.RejectedExecutionException) {
            retryThumbnail(key, flight, ThumbnailOutcome.QUEUE_FULL)
        }
    }

    private fun abandonThumbnailTarget(target: ThumbnailBinding) {
        target.key = null
        resolveThumbnail(target, PrivateThumbnailState.SUPERSEDED)
        target.image.get()?.let { image ->
            image.post { if (image.tag === target) image.refreshThumbnail?.invoke() }
        }
    }

    private fun retryThumbnail(key: Thumbnail, flight: ThumbnailFlight, outcome: ThumbnailOutcome) {
        flight.future = null
        val delay = flight.retry.nextDelay(outcome)
        if (delay != null) {
            flight.ticket?.retry(outcome)
            val task = Runnable {
                flight.scheduled = null
                if (pendingThumbnails[key] !== flight) return@Runnable
                if (!valid()) {
                    cancelThumbnail(key, ThumbnailOutcome.SESSION_ENDED)
                    return@Runnable
                }
                flight.targets.removeAll {
                    if (thumbnailTarget(key, it) != null) false
                    else { abandonThumbnailTarget(it); true }
                }
                if (flight.targets.isEmpty()) cancelThumbnail(key, ThumbnailOutcome.SUPERSEDED)
                else submitThumbnail(key, flight)
            }
            flight.scheduled = task
            main.postDelayed(task, delay)
            return
        }
        pendingThumbnails.remove(key)
        flight.ticket?.finish(outcome)
        flight.ticket?.retryResult(flight.retry.attempts, success = false)
        val state = when (outcome) {
            ThumbnailOutcome.SESSION_ENDED -> PrivateThumbnailState.REVOKED
            ThumbnailOutcome.CANCELLED, ThumbnailOutcome.SUPERSEDED -> PrivateThumbnailState.SUPERSEDED
            else -> PrivateThumbnailState.FAILED
        }
        for (target in flight.targets) {
            resolveThumbnail(target, state)
            // A transient exhaustion may be retried on a later visibility or bind event.
            // Keep permanent outcomes bound so they do not decode on every scroll.
            if (outcome == ThumbnailOutcome.STORAGE_BUSY || outcome == ThumbnailOutcome.READER_BUSY ||
                outcome == ThumbnailOutcome.QUEUE_FULL) target.key = null
        }
    }

    private fun preview(id: UUID): Bitmap? = cache.snapshot().entries
        .filter { it.key.id == id }.maxByOrNull { it.value.allocationByteCount }?.value

    private fun toggle(item: PrivateItem, entering: Boolean = false) {
        if (!valid() || busy) return
        if (!selected.remove(item.id) && selected.size < 100) selected.add(item.id)
        NuviaHaptics.perform(host.window.decorView, if (entering) "longPress" else "select")
        updateSelection()
    }

    private fun addMenu() = options(host.getString(R.string.copy_add_to_private_vault),listOf(
        host.getString(R.string.text_copy_photos_or_videos) to {host.pickMedia(parent?.id)},
        host.getString(R.string.text_move_photos_or_videos) to {host.pickMedia(parent?.id, move = true)},
        host.getString(R.string.copy_create_album) to {nameDialog(host.getString(R.string.copy_create_album),""){ n -> change { it.create(n,parent?.id) } }}
    ))
    private fun findMedia() {
        if (!valid() || busy || searchField != null) return
        showDock()
        val anchor = actionAnchor?.get()?.takeIf(View::isAttachedToWindow) ?: return
        val surface = gallerySurface?.takeIf { it.width > style.dp(66) } ?: return
        val header = browseHeader ?: return
        galleryMenu?.dismiss(animated = false)
        rememberGrid()
        searchBase = currentPage()
        searchBaseQuery = search
        host.protectPrivatePanel(searchProtection, true)
        NuviaHaptics.perform(host.window.decorView)
        searchField = VaultSearchField(host, surface, header, anchor, style,
            ::queueSearch, { dismissSearch(restore = true) }, {
                searchField = null
                host.protectPrivatePanel(searchProtection, false)
                updatePaging()
            }).also { it.show(search) }
        updatePaging()
    }

    private fun cancelSearchQuery() {
        queuedSearch?.let(main::removeCallbacks)
        queuedSearch = null
        searchSignal?.cancel()
        searchSignal = null
        searchTask?.cancel(false)
        (searchTask as? Runnable)?.let(searchWorker::remove)
        searchTask = null
    }

    private fun dismissSearch(restore: Boolean, animated: Boolean = true) {
        val field = searchField ?: return
        cancelSearchQuery()
        if (restore && valid()) {
            search = searchBaseQuery
            searchBase?.let { applySearchPage(it, restore = true) }
        }
        searchBase = null
        searchBaseQuery = ""
        field.close(animated)
    }

    private fun queueSearch(text: String) {
        cancelSearchQuery()
        val query = text.trim()
        if (query == search) return
        if (query == searchBaseQuery) {
            search = query
            searchBase?.let { applySearchPage(it, restore = true) }
            return
        }
        val album = parent?.id
        val showAlbums = albums
        val order = sort
        val favorites = favoritesOnly
        val cancel = CancellationSignal()
        searchSignal = cancel
        val request = Runnable {
            if (!valid() || cancel.isCanceled) return@Runnable
            searchTask = searchWorker.submit {
                val response = runCatching {
                    store.catalog(access) { catalog ->
                        readPage(catalog, album, showAlbums, 0, query, favorites, order, cancel)
                    }
                }
                main.post {
                    if (searchSignal === cancel && !cancel.isCanceled && valid() && searchField != null) {
                        searchSignal = null
                        response.onSuccess {
                            search = query
                            applySearchPage(it, restore = false)
                        }.onFailure { status.text = host.getString(R.string.text_search_is_unavailable_try_again) }
                    }
                }
            }
        }
        queuedSearch = request
        main.postDelayed(request, 150)
    }

    private fun applySearchPage(page: BrowsePage, restore: Boolean) {
        setPage(page)
        (grid?.adapter as? BaseAdapter)?.notifyDataSetChanged()
        val anchor = if (restore) gridAnchors[albums to parent?.id] else null
        grid?.setSelectionFromTop(anchor?.position?.coerceIn(0, rows.lastIndex.coerceAtLeast(0)) ?: 0,
            anchor?.top ?: 0)
        updateGridStatus()
    }

    private fun more() = options(host.getString(R.string.copy_private_gallery), buildList {
        add(host.getString(R.string.text_sort) to { options(host.getString(R.string.copy_sort_by), PrivateSort.values().map { choice ->
            choice.name.lowercase().replaceFirstChar { it.uppercase() } to { sort = choice; offset = 0; load() }
        }) })
        add(host.getString(R.string.text_lock_vault) to ::lockVault)
        if (!albums) add((if (favoritesOnly) host.getString(R.string.text_show_all_photos) else host.getString(R.string.text_show_favorites)) to {
            favoritesOnly = !favoritesOnly
            offset = 0
            load()
        })
    })
    private fun actions() {
        val ids=selected.toList()
        val v=rows.firstOrNull { it.id==ids.firstOrNull() }
        if (ids.isEmpty()) return
        val choices= mutableListOf<Pair<String,()->Unit>>()
        choices += host.getString(R.string.text_move_to_album) to { chooseDestination(null,0){ dest -> change { it.move(ids,dest) } } }
        if (rows.none { it.id in ids && it.album }) {
            choices += host.getString(R.string.text_add_to_favorites) to { setSelectedFavorites(ids, true) }
            choices += host.getString(R.string.text_remove_from_favorites) to { setSelectedFavorites(ids, false) }
            choices += host.getString(R.string.vault_move_out_action) to { moveOut(ids) }
            choices += host.getString(R.string.text_export_copies) to {
                sheet(host.getString(R.string.text_export_copies_to), listOf(
                    SheetRow(host.getString(R.string.text_downloads), host.getString(R.string.text_save_in_downloads_nuvia), VaultGlyph.DOWNLOAD) { export(ids, true) },
                    SheetRow(host.getString(R.string.text_gallery_folders), host.getString(R.string.text_save_in_pictures_or_movies_nuvia), VaultGlyph.PHOTOS) { export(ids, false) }
                ))
            }
            choices += host.getString(R.string.vault_delete_permanently_menu) to ::confirmSelectedDeletion
            if(ids.size==1 && v!=null) {
                choices += host.getString(R.string.text_details) to {confirm(v.name,host.getString(R.string.vault_selection_details, v.mime, v.bytes, v.width, v.height, v.duration, java.util.Date(v.added).toString()),"OK"){}}
                if(v.parent!=null) choices += host.getString(R.string.text_use_as_album_cover) to {change { it.cover(v.id) }}
            }
        } else if (ids.size == 1 && v?.album == true) {
            choices += host.getString(R.string.text_rename) to {nameDialog(host.getString(R.string.copy_rename_album),v.name){n->change { it.rename(v.id,n) }}}
            choices += host.getString(R.string.vault_remove_album_only_menu) to {confirm(host.getString(R.string.copy_remove_album),host.getString(R.string.text_all_contents_and_child_albums_move_up_one),host.getString(R.string.text_remove_album)){change{it.dissolve(v.id)}}}
        }
        options(host.getString(R.string.copy_organize_selection),choices)
    }
    private fun setSelectedFavorites(ids: List<UUID>, marked: Boolean) {
        busy = true
        work({ store.catalog(access) { it.setFavorites(ids, marked) } }, { count ->
            busy = false
            selected.clear()
            rememberGrid()
            load {
                if (count > 0) NuviaHaptics.perform(host.window.decorView, "confirm")
                Toast.makeText(host, if (count == 0) host.getString(R.string.text_favorites_are_already_up_to_date)
                    else host.getString(if (marked) R.string.vault_favorites_added else R.string.vault_favorites_removed, count), Toast.LENGTH_SHORT).show()
            }
        })
    }

    private fun confirmSelectedDeletion() {
        val ids = selected.toList()
        if (ids.isEmpty() || rows.any { it.id in ids && it.album }) return
        val title = if (ids.size == 1) host.getString(R.string.copy_delete_private_item) else host.getString(R.string.vault_delete_multiple, ids.size)
        confirm(title, host.getString(R.string.text_this_removes_the_encrypted_copies_only_an_earlier),
            host.getString(R.string.action_delete_permanently)) { delete(ids) }
    }

    private fun chooseDestination(folder: PrivateItem?, page: Int, deliver: (UUID?) -> Unit) {
        work({ store.catalog(access) { it.browsePage(folder?.id, true, PrivateSort.NAME, page) } }, { result ->
            val rows = buildList {
                add(SheetRow(host.getString(R.string.text_move_here), folder?.name ?: host.getString(R.string.copy_private_vault), VaultGlyph.CHECK) { deliver(folder?.id) })
                for (album in result.items) {
                    add(SheetRow(album.name, host.getString(R.string.text_open_album), VaultGlyph.ALBUMS, album.cover) { chooseDestination(album, 0, deliver) })
                }
                if (result.hasNext) add(SheetRow(host.getString(R.string.text_more_albums), null, VaultGlyph.MORE) { chooseDestination(folder, page + VAULT_PAGE_SIZE, deliver) })
                add(SheetRow(host.getString(R.string.copy_create_album), host.getString(R.string.text_make_a_destination_in_this_folder), VaultGlyph.ADD) {
                    nameDialog(host.getString(R.string.copy_create_album), "") { name ->
                        work({ store.catalog(access) { catalog ->
                            requireNotNull(catalog.item(catalog.create(name, folder?.id)))
                        } }, { created -> chooseDestination(created, 0, deliver) })
                    }
                })
            }
            sheet(host.getString(R.string.text_move_to), rows)
        })
    }
    private fun up() {
        val id=parent?.parent
        rememberGrid()
        busy = true
        work({ if (id == null) null else store.catalog(access) { it.item(id) } }, { folder ->
            parent = folder
            albums = folder == null
            val prior = gridAnchors[albums to folder?.id]?.takeIf { it.sort == sort }
            offset = prior?.offset ?: 0
            search = prior?.query.orEmpty()
            favoritesOnly = prior?.favorites ?: false
            selected.clear()
            load(keepGallery = true, returning = true)
        })
    }
    fun back():Boolean {
        if (viewerOverflow?.dismiss() == true || galleryMenu?.dismiss() == true) return true
        if (searchField != null) { dismissSearch(restore = true); return true }
        if(busy) { signal?.cancel(); return true }
        if (privateDetails != null) { privateDetails?.dismiss(); return true }
        if (viewing != null) {
            (closePrivateViewer ?: ::returnToGrid).invoke()
            return true
        }
        if (selected.isNotEmpty()) { clearSelection(); return true }
        if(parent!=null){up();return true}
        return false
    }

    private fun <T> batch(title:String, inputs:List<T>, action:(T,CancellationSignal,(String)->Unit)->Unit,
                          success: String = host.getString(R.string.text_complete), finish:(Boolean)->Unit = {},
                          transferFeedback: Boolean = false,
                          failureMessage: String? = null,
                          settled: (Int, Boolean) -> Unit = { _, _ -> }) {
        reset(); layout(title); busy=true
        val cancel=CancellationSignal(); signal=cancel
        val cancelAction = style.button(host.getString(R.string.action_cancel)) { cancel.cancel() }
        if (transferFeedback) cancelAction.setOnClickListener {
            cancelAction.isEnabled = false
            status.setText(R.string.backup_cancelling)
            cancel.cancel()
        }
        root.addView(cancelAction, LinearLayout.LayoutParams(-1, -2).apply {
            if (transferFeedback) topMargin = style.dp(8)
        })
        val stamp=version
        work({
            val reports=ArrayList<String>()
            var completed = 0
            for ((i,v) in inputs.withIndex()) {
                if(cancel.isCanceled) break
                val prefix=host.getString(R.string.vault_item_progress, i + 1, inputs.size)
                fun progress(text:String) { main.post {
                    if (valid() && version == stamp && (!transferFeedback || !cancel.isCanceled)) {
                        status.text = host.getString(R.string.vault_operation_progress, prefix, text)
                    }
                } }
                progress(title)
                try {
                    action(v, cancel, ::progress)
                    reports.add(host.getString(R.string.vault_operation_progress, prefix, success))
                    completed++
                }
                catch(e:Exception) {
                    val reason=failureMessage ?: when((e as? VaultFailure)?.fault){
                        VaultFault.COMMIT_UNCERTAIN -> "publication uncertain; original kept"
                        VaultFault.NO_SPACE -> "insufficient storage"
                        VaultFault.SOURCE_CHANGED -> "source changed; original kept"
                        VaultFault.ACCESS_DENIED -> "access denied; original kept"
                        VaultFault.UNSUPPORTED, VaultFault.INVALID_RANGE -> "unsupported source"
                        VaultFault.KEY_UNAVAILABLE -> "device key unavailable"
                        VaultFault.CORRUPT -> "integrity check failed"
                        VaultFault.LOCKED -> "vault locked"
                        else -> if(cancel.isCanceled) "cancelled" else if (e is SecurityException) "permission denied; original kept" else "failed"
                    }
                    reports.add(host.getString(R.string.vault_operation_progress, prefix, reason))
                    if(!service.session.authorized(access.epoch)) throw e
                }
            }
            if(reports.size<inputs.size) reports.add(host.getString(R.string.vault_items_unprocessed, inputs.size - reports.size))
            settled(completed, cancel.isCanceled)
            reports.joinToString("\n") to completed
        },{ (report, completed) ->
            busy=false; signal=null; selected.clear()
            if (!cancel.isCanceled) {
                NuviaHaptics.perform(host.window.decorView, if (completed == inputs.size) "confirm" else "error")
            }
            load { confirm(title, report, host.getString(R.string.text_continue)) { finish(cancel.isCanceled) } }
        })
    }
    fun moveNotice(message: String) = confirm(host.getString(R.string.copy_move_to_private_vault), message, host.getString(R.string.text_done)) {}

    fun announceCompletedMove(message: String) {
        if (!valid()) return
        completionNotice?.let { (it.parent as? android.view.ViewGroup)?.removeView(it) }
        val notice = object : LinearLayout(host) {
            private val hide = Runnable {
                if (completionNotice === this) completionNotice = null
                (parent as? android.view.ViewGroup)?.removeView(this)
            }

            override fun onAttachedToWindow() {
                super.onAttachedToWindow()
                val manager = context.getSystemService(android.view.accessibility.AccessibilityManager::class.java)
                val timeout = manager?.getRecommendedTimeoutMillis(3600,
                    android.view.accessibility.AccessibilityManager.FLAG_CONTENT_TEXT or
                        android.view.accessibility.AccessibilityManager.FLAG_CONTENT_ICONS) ?: 3600
                postDelayed(hide, timeout.toLong())
            }

            override fun onDetachedFromWindow() {
                removeCallbacks(hide)
                if (completionNotice === this) completionNotice = null
                super.onDetachedFromWindow()
            }
        }.apply {
            gravity = android.view.Gravity.CENTER_VERTICAL
            accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
            background = android.graphics.drawable.GradientDrawable().apply {
                cornerRadius = style.dp(16).toFloat()
                setColor(NuviaVisualTheme(host).raised)
            }
            setPaddingRelative(style.dp(8), style.dp(4), style.dp(12), style.dp(4))
            addView(VaultCompletionArt(host, VaultCompletionArt.Kind.MOVE),
                LinearLayout.LayoutParams(style.dp(52), style.dp(52)).apply { marginEnd = style.dp(8) })
            addView(style.text(message, 14f, strong = true), LinearLayout.LayoutParams(0, -2, 1f))
        }
        completionNotice = notice
        root.addView(notice, root.indexOfChild(status) + 1, LinearLayout.LayoutParams(-1, -2).apply {
            marginStart = style.dp(12)
            marginEnd = style.dp(12)
            bottomMargin = style.dp(6)
        })
        NuviaHaptics.perform(host.window.decorView, "confirm")
    }

    fun confirmMove(sources: List<String>, album: UUID?, expected: Map<String, Pair<Long?, Long?>>,
                    receipt: VaultTransferReceipt?) {
        if (Build.VERSION.SDK_INT < 30) {
            moveNotice(host.getString(R.string.text_secure_moves_require_android_11_or_later_your))
            return
        }
        val count = host.getString(R.string.vault_move_selection, sources.size)
        confirm(host.getString(R.string.copy_move_to_private_vault_2),
            "$count\n\n" + host.getString(R.string.vault_move_confirmation_recoverable),
            host.getString(R.string.vault_move_action)) {
            host.startMove(sources, album, expected, receipt)
        }
    }

    fun confirmImport(sources:List<String>, album:UUID?, expected:Map<String,Pair<Long?,Long?>>,
                      receipt: VaultTransferReceipt?) {
        form(host.getString(R.string.vault_copy_title_count, sources.size),
            host.getString(R.string.text_nuvia_will_verify_the_encrypted_copies_the_originals),
            host.getString(R.string.text_copy), transferActions = true) {
            receipt?.started(false)
            batch(host.getString(R.string.text_copy_to_private_vault),sources,{ u,c,report ->
                val fp=expected[u]
                try {
                    transfers.copy(access, Uri.parse(u), album, c, fp?.first, fp?.second,
                        published = { receipt?.confirmed(false, u) }) { written, total ->
                        report(if(written==total) host.getString(R.string.vault_verifying_copy) else "${written*100/total.coerceAtLeast(1)}%")
                    }
                } catch (failure: VaultFailure) {
                    if (failure.fault == VaultFault.COMMIT_UNCERTAIN) receipt?.markUncertain(false)
                    throw failure
                }
            }, success = host.getString(R.string.text_encrypted_copy_verified_original_kept), transferFeedback = true, settled = { completed, cancelled ->
                receipt?.settled(false, if (cancelled) "cancelled" else if (completed == sources.size) "complete" else "partial")
            })
            true
        }
    }
    private fun moveOut(ids: List<UUID>) {
        val title = host.getString(R.string.vault_move_out_action)
        confirm(title, host.getString(R.string.vault_move_out_confirmation), host.getString(R.string.text_move)) {
            batch(title, ids, { id, cancel, progress ->
                val item = store.catalog(access, cancel, waitMillis = 750) { requireNotNull(it.item(id)) }
                var next = 0L
                transfers.moveOut(access, item, cancel) { written ->
                    if (written >= next) {
                        progress("${written * 100 / item.bytes.coerceAtLeast(1)}%")
                        next = written + 1024 * 1024
                    }
                }
                main.post { cache.snapshot().keys.filter { it.id == id }.forEach(cache::remove) }
            }, success = host.getString(R.string.vault_move_out_complete), transferFeedback = true,
                failureMessage = host.getString(R.string.vault_move_out_incomplete))
        }
    }

    private fun export(ids:List<UUID>,downloads:Boolean) = confirm(host.getString(R.string.copy_export_unencrypted_copies),
        host.getString(R.string.text_exported_files_will_be_visible_outside_private_vault),host.getString(R.string.text_export)) {
        batch(host.getString(R.string.text_export),ids,{id,c,progress ->
            val item=store.catalog(access){requireNotNull(it.item(id))}
            var next=0L
            transfers.export(access,item,downloads,c){ n ->
                if(n>=next){progress("${n*100/item.bytes.coerceAtLeast(1)}%");next=n+1024*1024}
            }
        })
    }
    private fun delete(ids:List<UUID>) = batch(host.getString(R.string.text_delete_private_copies),ids,{id,c,_ ->
        c.throwIfCanceled()
        store.catalog(access){it.mark(id,"ready","deleting")}
        store.finishDeletion(access,id)
        main.post { cache.snapshot().keys.filter { it.id == id }.forEach(cache::remove) }
    })

    private fun view(item: PrivateItem, origin: ViewerOrigin? = null, tilePreview: Bitmap? = null,
                     verifiedVideo: Boolean = false) {
        if (!valid()) return
        if (viewing == null) viewerBrowsePage = currentPage()
        reset()
        val viewerVersion = version
        viewing = item
        val index = rows.indexOfFirst { it.id == item.id }
        val isVideo = verifiedVideo || item.mime.startsWith("video/")
        val reduced = NuviaVisualTheme.reducedMotion(host)
        val cover = tilePreview ?: preview(item.id)
        val transitionCover = cover?.takeIf { !reduced && it.allocationByteCount <= 3 * 1024 * 1024 }
        val chrome = ViewerChrome(host)
        val viewerWindow = ViewerWindow(host.window).also { immersiveWindow = it }
        var visible = isVideo
        var playbackLocked = false
        var revealUnlock = false
        var marked = item.favorite
        var favoritePending = false
        var closing = false
        var dragging = 0f
        fun active() = valid() && viewerVersion == version && viewing?.id == item.id
        fun adjacent(direction: PageDirection): PrivateItem? {
            val candidates = if (direction == PageDirection.NEXT) (index + 1)..rows.lastIndex else (index - 1) downTo 0
            return candidates.firstNotNullOfOrNull { at -> rows.getOrNull(at)?.takeUnless(PrivateItem::album) }
        }
        fun move(direction: PageDirection) {
            if (!active()) return
            adjacent(direction)?.let { view(it); return }
            val newOffset = offset + if (direction == PageDirection.NEXT) 48 else -48
            if (newOffset < 0 || (direction == PageDirection.NEXT && !hasNextPage)) return
            work({
                store.catalog(access) {
                    it.browsePage(parent?.id, false, sort, newOffset, parent == null, search, favoritesOnly,
                        includeChildAlbums = parent != null)
                }
            }, { page ->
                val next = if (direction == PageDirection.NEXT) page.items.firstOrNull { !it.album }
                    else page.items.lastOrNull { !it.album }
                if (next != null) {
                    offset = newOffset
                    rows = page.items
                    hasNextPage = page.hasNext
                    view(next)
                }
            })
        }

        lateinit var controls: VideoViewerControls
        lateinit var update: () -> Unit
        fun visibility(show: Boolean) {
            if (!active()) return
            visible = show
            viewerWindow.showControls(show)
            update()
        }
        val pager = ViewerPager(host, reduced, { direction ->
            active() && !closing && privateDetails == null && (adjacent(direction) != null ||
                if (direction == PageDirection.NEXT) hasNextPage else offset > 0)
        }, ::move, {
            if (playbackLocked) {
                revealUnlock = !revealUnlock
                update()
            } else visibility(!visible)
        }).apply {
            contentDescription = if (isVideo) host.getString(R.string.text_private_video_viewer) else host.getString(R.string.text_private_photo_viewer)
        }
        val canvas = FrameLayout(host).apply { setBackgroundColor(Color.BLACK) }
        val menu = AnchoredViewerMenu(host, canvas, reduced) { if (active()) update() }
        var usableOrigin = origin
        viewerOverflow = menu
        immersiveRoot = canvas
        val morph = ViewerMorph(canvas).also { viewerMorph = it }
        fun dismiss() {
            if (!active() || closing) return
            imageJobs.cancel()
            viewerLevels?.reset()
            val source = usableOrigin
            if (source != null && transitionCover != null && pager.picture?.zoomed != true &&
                morph.start(source, transitionCover, closing = true, active = ::active,
                    shiftY = pager.dismissOffset, scale = pager.dismissScale, onEnd = ::returnToGrid)) {
                closing = true
                player?.pause()
                controls.visibility = View.INVISIBLE
            } else returnToGrid()
        }
        closePrivateViewer = ::dismiss
        pager.canDismiss = { active() && !closing && !playbackLocked && !morph.playing && privateDetails == null &&
            dialog?.isShowing != true && !menu.showing && !controls.scrubbing }
        var cancelEntrance = false
        pager.onTouchStart = {
            cancelEntrance = true
            if (!closing && morph.playing) {
                morph.cancel()
                update()
            }
            closing
        }
        pager.onDismiss = ::dismiss
        pager.onDismissProgress = { progress ->
            dragging = progress
            if (active() && progress != 0f) controls.alpha = 1f - progress
            else if (active() && canvas.isAttachedToWindow) controls.alpha = 1f
        }
        for (direction in PageDirection.values()) {
            adjacent(direction)?.let { neighbor -> pager.setPreview(direction, preview(neighbor.id)) }
        }
        canvas.addView(pager, FrameLayout.LayoutParams(-1, -1))
        val levels = if (isVideo) ViewerLevels(host, reduced,
            active = { active() && !closing && !playbackLocked && player != null },
            isPlayerMuted = { player?.volume == 0f },
            unmutePlayer = { player?.volume = 1f; update() }).also {
                pager.videoLevels = it
                viewerLevels = it
                canvas.addView(it, FrameLayout.LayoutParams(-1, -1))
            } else null
        fun changeOrientation(mode: ViewerScreen) {
            if (!active() || closing || playbackLocked || player == null || !host.viewerCanRequestOrientation()) return
            if (originalViewerOrientation == null) originalViewerOrientation = host.requestedOrientation
            mode.applyTo(host)
        }
        status = chrome.label(if (isVideo || cover != null) "" else host.getString(R.string.vault_opening_image), 14f).apply {
            gravity = Gravity.CENTER
            accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
        }
        canvas.addView(status, FrameLayout.LayoutParams(-1, -2, Gravity.CENTER))
        fun seekTo(position: Long) {
            if (!active()) return
            player?.let { if (it.isCurrentMediaItemSeekable) it.seekTo(position.coerceIn(0L, it.duration.coerceAtLeast(0))) }
        }
        lateinit var favorite: ImageButton
        favorite = chrome.button(R.drawable.viewer_favorite_outline, host.getString(R.string.text_add_to_favorites)) {
            if (active() && !favoritePending) {
                favoritePending = true
                update()
                work({ store.catalog(access) { catalog ->
                    catalog.favorite(listOf(item.id))
                    requireNotNull(catalog.item(item.id)).favorite
                } }, { value ->
                    marked = value
                    favoritePending = false
                    rootPages.clear()
                    viewerBrowsePage = viewerBrowsePage?.let { page ->
                        page.copy(rows = page.rows.map { if (it.id == item.id) it.copy(favorite = value) else it })
                    }
                    update()
                }, {
                    favoritePending = false
                    update()
                })
            }
        }
        lateinit var details: ImageButton
        details = chrome.button(R.drawable.viewer_media_details, host.getString(R.string.text_media_details)) {
            if (active() && privateDetails == null) {
                player?.pause()
                pager.cancelInteraction()
                val format = MediaDetailsFormat()
                privateDetails = MediaDetailsSheet(host, reduced, onLocationRequest = {}, canCopy = { false },
                    onDismiss = { privateDetails = null; if (active()) update() }, allowCopy = false, secure = true,
                    anchor = details, preview = cover, filename = item.name)
                privateDetails?.render(MediaDetails(listOf(DetailSection(host.getString(R.string.copy_private_vault), buildList {
                    add(DetailValue(host.getString(R.string.text_filename), item.name))
                    format.size(item.bytes)?.let { add(DetailValue(host.getString(R.string.text_file_size), it)) }
                    if (item.width > 0 && item.height > 0) add(DetailValue(host.getString(R.string.text_dimensions), host.getString(R.string.vault_dimensions, item.width, item.height)))
                    if (item.duration > 0) add(DetailValue(host.getString(R.string.text_duration), videoTime(item.duration)))
                    format.timestamp(item.added)?.let { add(DetailValue(host.getString(R.string.text_imported), it)) }
                })), null))
                privateDetails?.show()
                update()
            }
        }
        lateinit var more: ImageButton
        more = chrome.button(R.drawable.viewer_more, host.getString(R.string.text_private_media_actions)) {
            if (active()) {
                pager.cancelInteraction()
                menu.show(more, buildList {
                    add(ViewerMenuAction(host.getString(R.string.text_move_to_album), VaultGlyph.ALBUMS) {
                        if (active()) chooseDestination(null, 0) { destination -> change { it.move(listOf(item.id), destination) } }
                    })
                    if (item.parent != null) add(ViewerMenuAction(host.getString(R.string.text_use_as_album_cover), VaultGlyph.PHOTOS) {
                        if (active()) change { it.cover(item.id) }
                    })
                    add(ViewerMenuAction(host.getString(R.string.vault_move_out_action), VaultGlyph.UPLOAD) {
                        if (active()) moveOut(listOf(item.id))
                    })
                    add(ViewerMenuAction(host.getString(R.string.text_export_copies), VaultGlyph.DOWNLOAD) {
                        if (active()) sheet(host.getString(R.string.text_export_copies_to), listOf(
                            SheetRow(host.getString(R.string.text_downloads), host.getString(R.string.text_save_in_downloads_nuvia), VaultGlyph.DOWNLOAD) { export(listOf(item.id), true) },
                            SheetRow(host.getString(R.string.text_gallery_folders), host.getString(R.string.text_save_in_pictures_or_movies_nuvia), VaultGlyph.PHOTOS) { export(listOf(item.id), false) }
                        ))
                    })
                    add(ViewerMenuAction(host.getString(R.string.action_delete_permanently), VaultGlyph.DELETE, destructive = true) {
                        if (active()) confirm(host.getString(R.string.copy_delete_private_item),
                            host.getString(R.string.text_this_removes_the_encrypted_copy_only_an_earlier), host.getString(R.string.text_delete)) {
                            delete(listOf(item.id))
                        }
                    })
                })
            }
        }
        controls = VideoViewerControls(host, favorite, details, more, reducedMotion = reduced,
            onClose = ::dismiss,
            onPlay = {
                if (active()) player?.let {
                    if (it.playWhenReady && it.playbackState != Player.STATE_ENDED) it.pause()
                    else { if (it.playbackState == Player.STATE_ENDED) it.seekTo(0L); it.play() }
                }
            },
            onMute = {
                if (active()) player?.let {
                    it.volume = if (it.volume == 0f) 1f else 0f
                    levels?.onPlayerMuteChanged()
                    update()
                }
            },
            onSpeed = {
                if (active()) {
                    actionAnchor = WeakReference(controls.speedAnchor)
                    options(host.getString(R.string.copy_playback_speed), videoSpeeds.map { speed ->
                        videoSpeedLabel(speed) to { player?.setPlaybackSpeed(speed); update() }
                    })
                }
            },
            onOptions = {
                if (active()) {
                    actionAnchor = WeakReference(controls.optionsAnchor)
                    pager.cancelInteraction()
                    options(host.getString(R.string.copy_video_options), buildList {
                        if (levels != null) {
                            add("Brightness" to { options(host.getString(R.string.copy_brightness), levels.alternatives(VideoLevel.BRIGHTNESS)) })
                            add(host.getString(R.string.copy_media_volume) to { options(host.getString(R.string.copy_media_volume), levels.alternatives(VideoLevel.VOLUME)) })
                        }
                        if (host.viewerCanRequestOrientation()) {
                            add(host.getString(R.string.text_automatic_orientation) to { changeOrientation(ViewerScreen.AUTOMATIC) })
                        }
                        if (!controls.directTracks) {
                            add(host.getString(R.string.text_audio_tracks) to { privateTracks(C.TRACK_TYPE_AUDIO) })
                            add(host.getString(R.string.text_subtitles) to { privateTracks(C.TRACK_TYPE_TEXT) })
                        }
                        add(host.getString(R.string.text_rotate_picture_90) to { playerView?.let { it.rotate(it.orientation.next()); update() } })
                        if (playerView?.orientation != VideoRotation.ORIGINAL) {
                            add(host.getString(R.string.text_reset_picture_rotation) to { playerView?.rotate(VideoRotation.ORIGINAL); update() })
                        }
                        add(host.getString(R.string.text_hide_controls) to { visibility(false) })
                    })
                }
            },
            onOrientation = { changeOrientation(ViewerScreen.opposite(host.resources.configuration.orientation)) },
            onAspect = {
                val surface = playerView
                if (active() && surface != null) showVideoPresentation(host, menu, controls.aspectAnchor, surface.presentation,
                    protectScreen = true, active = ::active,
                    registerDialog = { alert -> dialog?.dismiss(); dialog = alert }) { surface.resize(it) }
            },
            onRepeat = {
                if (active()) player?.let {
                    it.repeatMode = if (it.repeatMode == Player.REPEAT_MODE_ONE) Player.REPEAT_MODE_OFF else Player.REPEAT_MODE_ONE
                    update()
                }
            },
            onJump = { delta -> player?.let { seekTo(it.currentPosition + delta) }; update() },
            onSeek = { seekTo(it); update() },
            onScrubbing = { update() },
            onPage = { if (!playbackLocked) move(it) },
            onLock = { locked ->
                if (active() && player != null) {
                    playbackLocked = locked
                    revealUnlock = false
                    pager.playbackLocked = locked
                    visibility(!locked)
                    if (locked) pager.announceForAccessibility(host.getString(R.string.text_playback_controls_locked_tap_the_video_to_reveal))
                }
            },
            onAudio = { if (active()) { actionAnchor = WeakReference(controls.optionsAnchor); privateTracks(C.TRACK_TYPE_AUDIO) } },
            onSubtitles = { if (active()) { actionAnchor = WeakReference(controls.optionsAnchor); privateTracks(C.TRACK_TYPE_TEXT) } },
        )
        var subtitleInset: Boolean? = null
        val tick = Runnable { update() }
        fun mayHideControls() = active() && !closing && visible && player?.isPlaying == true &&
            dialog?.isShowing != true && privateDetails == null && !menu.showing &&
            !controls.scrubbing && !controls.hasKeyboardFocus() &&
            !host.getSystemService(android.view.accessibility.AccessibilityManager::class.java).isTouchExplorationEnabled
        val hide = Runnable { if (mayHideControls()) visibility(false) }
        cancelViewerCallbacks = { main.removeCallbacks(tick); main.removeCallbacks(hide) }
        update = {
            main.removeCallbacks(tick)
            if (active() && !closing) {
                val state = player?.let {
                    VideoUiState(it.currentPosition, it.duration, it.isPlaying, it.playWhenReady,
                        it.playbackState == Player.STATE_ENDED, it.playbackState == Player.STATE_BUFFERING,
                        it.isCurrentMediaItemSeekable, it.currentTracks.isTypeSupported(C.TRACK_TYPE_AUDIO),
                        it.volume == 0f, it.playbackParameters.speed, playerView?.orientation ?: VideoRotation.ORIGINAL,
                        it.repeatMode == Player.REPEAT_MODE_ONE)
                }
                controls.render(state, visible && !morph.playing, true, true,
                    locked = playbackLocked, showUnlock = revealUnlock,
                    hasPrevious = adjacent(PageDirection.PREVIOUS) != null || offset > 0,
                    hasNext = adjacent(PageDirection.NEXT) != null || hasNextPage)
                if (dragging > 0f) controls.alpha = 1f - dragging
                favorite.isEnabled = !favoritePending
                if (favorite.isSelected != marked) {
                    favorite.isSelected = marked
                    favorite.contentDescription = if (marked) host.getString(R.string.text_remove_from_favorites) else host.getString(R.string.text_add_to_favorites)
                    favorite.tooltipText = favorite.contentDescription
                    favorite.setImageResource(if (marked) R.drawable.viewer_favorite_filled else R.drawable.viewer_favorite_outline)
                    favorite.imageTintList = android.content.res.ColorStateList.valueOf(if (marked) chrome.accent else chrome.ink)
                }
                if (subtitleInset != visible && playerView != null) {
                    subtitleInset = visible
                    playerView?.subtitles(if (visible) .25f else .08f)
                }
                if (visible && state?.playing == true) main.postDelayed(tick, 200L)
                if (!mayHideControls()) main.removeCallbacks(hide)
                else if (!main.hasCallbacks(hide)) main.postDelayed(hide, 3_200L)
            } else main.removeCallbacks(hide)
        }
        controls.caption(item.name, null)
        canvas.addView(controls, FrameLayout.LayoutParams(-1, -1))
        viewerWindow.configure(canvas, controls, levels)
        canvas.addOnLayoutChangeListener { _, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom ->
            if (oldRight > oldLeft && oldBottom > oldTop &&
                (left != oldLeft || top != oldTop || right != oldRight || bottom != oldBottom)) {
                usableOrigin = null
                cancelEntrance = true
                if (closing) canvas.post { if (active()) returnToGrid() } else {
                    if (!host.viewerCanRequestOrientation()) ViewerScreen.AUTOMATIC.applyTo(host)
                    morph.cancel()
                    pager.cancelInteraction()
                    menu.dismiss(animated = false)
                    update()
                }
            }
        }
        host.setAdaptiveContentView(canvas)
        host.protectVaultWindow()
        canvas.requestApplyInsets()
        visibility(visible)
        var rendererReady = false
        var preview = cover?.let { bitmap ->
            ImageView(host).apply {
                scaleType = ImageView.ScaleType.FIT_CENTER
                setImageBitmap(bitmap)
                importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
                pager.page.addView(this, FrameLayout.LayoutParams(-1, -1))
            }
        }
        fun handoff(bitmap: Bitmap? = null) {
            rendererReady = true
            preview?.let {
                pager.page.removeView(it)
                it.setImageDrawable(null)
            }
            preview = null
            if (!closing && morph.playing) {
                if (bitmap != null) morph.replaceBitmap(bitmap) else {
                    morph.cancel()
                    update()
                }
            }
        }
        if (origin != null && transitionCover != null) {
            canvas.post {
                if (active() && usableOrigin === origin && !rendererReady && !cancelEntrance && !closing &&
                    morph.start(origin, transitionCover, closing = false, active = ::active,
                        onEnd = { if (active()) update() })) update()
            }
        }

        if (isVideo) {
            val factory = DataSource.Factory { PrivateDataSource({ store.reader(access, item.id) }, item.id) }
            val source = ProgressiveMediaSource.Factory(factory).createMediaSource(MediaItem.fromUri("nuvia-private:/${item.id}"))
            val video = ExoPlayer.Builder(host).setLoadControl(localVideoBuffer()).build()
            player = video
            playerMemory = PlayerMemory.attach(video, MemoryResource.VAULT_PLAYER)
            val surface = RotatingVideoSurface(host).apply {
                transparentShutter(preview != null)
                player = video
            }
            playerView = surface
            pager.page.addView(surface, 0, FrameLayout.LayoutParams(-1, -1))
            pager.onVideoDoubleTap = { fraction ->
                val jump = videoJump(fraction)
                if (!active() || jump == 0L) false else { seekTo(video.currentPosition + jump); true }
            }
            video.addListener(object : Player.Listener {
                override fun onEvents(player: Player, events: Player.Events) {
                    if (active()) update()
                }

                override fun onRenderedFirstFrame() {
                    if (active()) handoff()
                }

                override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                    if (active()) {
                        handoff()
                        status.text = host.getString(R.string.vault_video_unavailable)
                    }
                }
            })
            video.setMediaSource(source)
            video.prepare()
            video.playWhenReady = true
            update()
        } else {
            loadViewerImage(item, { active() && !closing }, { frame ->
                val picture = ZoomPicture(host, frame, PhotoZoom(), privateMedia = true) { zoom ->
                    queuePrivateDetail(item.id, zoom, ::active)
                }
                privatePicture = picture
                pager.picture = picture
                pager.page.addView(picture, 0, FrameLayout.LayoutParams(-1, -1))
                handoff(frame.bitmap)
                animated = frame.drawable as? Animatable
                animated?.start()
                status.text = ""
            }, {
                handoff()
                status.text = host.getString(R.string.vault_image_unavailable)
            }, videoDetected = { view(item, origin, tilePreview, verifiedVideo = true) })
        }
    }

    private fun loadViewerImage(item: PrivateItem, active: () -> Boolean, show: (PhotoFrame) -> Unit,
                                failed: () -> Unit, videoDetected: () -> Unit) {
        imageJobs.run { cancel ->
            val frame = try {
                PrivateDecoder.image(host, cancel, ImageDecodeTrace.vault("vault_viewer", item.id, item.mime)) {
                    store.reader(access, item.id, cancel, waitMillis = 250)
                }
            } catch (_: VaultVideoDetected) {
                main.post { if (active() && !cancel.isCanceled) videoDetected() }
                return@run
            } catch (_: OutOfMemoryError) {
                main.post { if (active() && !cancel.isCanceled) { trim(); failed() } }
                return@run
            } catch (_: Exception) {
                main.post { if (active() && !cancel.isCanceled) failed() }
                return@run
            }
            main.post {
                if (active() && !cancel.isCanceled) show(frame) else frame.discardUnpublished()
            }
        }
    }

    private fun cancelPrivateDetail() {
        detailRequest?.let(main::removeCallbacks)
        detailRequest = null
        detailSignal?.cancel()
        detailSignal = null
        detailFuture?.cancel(false)
        (detailFuture as? Runnable)?.let(worker::remove)
        detailFuture = null
    }

    private fun queuePrivateDetail(id: UUID, picture: ZoomPicture, active: () -> Boolean) {
        cancelPrivateDetail()
        val viewport = picture.viewport
        val frame = picture.frame ?: return
        if (!picture.zoomed || viewport == null || !frame.canRefine || frame.raster.pixels >= frame.source.pixels) {
            picture.clearDetail(false)
            return
        }
        val cancel = CancellationSignal()
        detailSignal = cancel
        detailRequest = Runnable {
            detailRequest = null
            if (!active() || cancel.isCanceled) return@Runnable
            val previous = picture.displayedTiles
            try {
                detailFuture = worker.submit {
                    val tiles = try {
                        PrivateDecoder.detail(host, { store.reader(access, id, cancel) }, frame, viewport, cancel, previous)
                    } catch (_: OutOfMemoryError) {
                        main.post { if (active() && !cancel.isCanceled) trim() }
                        null
                    } catch (_: Exception) {
                        null
                    }
                    main.post {
                        if (detailSignal === cancel) {
                            detailFuture = null
                            detailSignal = null
                        }
                        if (active() && !cancel.isCanceled && picture.zoomed) {
                            tiles?.let(picture::showDetail)
                        } else tiles?.discardUnpublished(previous)
                    }
                }
            } catch (_: java.util.concurrent.RejectedExecutionException) {
                detailSignal = null
            }
        }.also { main.postDelayed(it, 140L) }
    }

    private fun privateTracks(type: Int) {
        val video = player ?: return
        val audio = type == C.TRACK_TYPE_AUDIO
        val tracks = buildList {
            for (group in video.currentTracks.groups) {
                if (group.type != type) continue
                for (index in 0 until group.length) {
                    if (group.isTrackSupported(index)) add(TrackSelectionOverride(group.mediaTrackGroup, index))
                }
            }
        }
        val title = if (audio) host.getString(R.string.text_audio_tracks) else host.getString(R.string.text_subtitles)
        if (tracks.isEmpty()) {
            val menu = viewerOverflow ?: return
            val trackPanelProtection = Any()
            host.protectPrivatePanel(trackPanelProtection, true)
            val shown = menu.showPanel(actionAnchor?.get(), ScrollView(host).apply {
                addView(LinearLayout(host).apply {
                    orientation = LinearLayout.VERTICAL
                    setPadding(style.dp(16), style.dp(12), style.dp(16), style.dp(12))
                    addView(style.text(title, 19f, strong = true).apply { isAccessibilityHeading = true })
                    addView(style.text(host.getString(R.string.copy_no_supported_tracks_available), 14f, style.secondary))
                    addView(style.button(host.getString(R.string.action_close), emphasized = true) { menu.dismiss() })
                })
            }, NativeFluidKind.PREFERENCE, fill = style.raised,
                onDismiss = { host.protectPrivatePanel(trackPanelProtection, false) })
            if (!shown) host.protectPrivatePanel(trackPanelProtection, false)
            return
        }
        fun select(track: TrackSelectionOverride?) {
            if (!valid() || player !== video) return
            video.trackSelectionParameters = video.trackSelectionParameters.buildUpon()
                .clearOverridesOfType(type).setTrackTypeDisabled(type, track == null && !audio)
                .apply { if (track != null) setOverrideForType(track) }.build()
        }
        options(title, listOf((if (audio) host.getString(R.string.text_automatic) else host.getString(R.string.text_off)) to { select(null) }) +
            tracks.mapIndexed { position, track ->
                val format = track.mediaTrackGroup.getFormat(track.trackIndices.first())
                (format.label ?: format.language ?: host.getString(R.string.playlist_track_number, position + 1)) to { select(track) }
            })
    }
}
