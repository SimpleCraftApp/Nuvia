package com.aylinlabs.nuvia

import android.app.AlertDialog
import android.graphics.Bitmap
import android.graphics.BitmapFactory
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
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import java.io.ByteArrayOutputStream
import java.util.UUID
import java.util.concurrent.ArrayBlockingQueue
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit

@UnstableApi
internal class PrivateGallery(private val host: VaultActivity, private val service: VaultService,
    private val style: VaultStyle, private val settings: () -> Unit) {
    private val access = service.session.storageAccess()
    private val store = service.storage
    private val transfers = PrivateTransfers(host,store,service.session)
    private val main = Handler(Looper.getMainLooper())
    private val worker = ThreadPoolExecutor(1,1,10,TimeUnit.SECONDS,ArrayBlockingQueue(80))
    private val selected = linkedSetOf<UUID>()
    private val cache = object : android.util.LruCache<UUID,Bitmap>(4*1024*1024) {
        override fun sizeOf(key: UUID,value: Bitmap) = value.allocationByteCount
    }
    private var closed = false
    private var version = 0
    private var albums = false
    private var parent: PrivateItem? = null
    private var offset = 0
    private var sort = PrivateSort.NEWEST
    private var rows = emptyList<PrivateItem>()
    private var dialog: AlertDialog? = null
    private var player: ExoPlayer? = null
    private var playerView: PlayerView? = null
    private var animated: Animatable? = null
    private var viewing: PrivateItem? = null
    private var immersiveRoot: FrameLayout? = null
    private var immersiveWindow: ViewerWindow? = null
    private var cancelViewerCallbacks: (() -> Unit)? = null
    private var detailSignal: CancellationSignal? = null
    private var detailRequest: Runnable? = null
    private var signal: CancellationSignal? = null
    private var busy = false
    private lateinit var root: LinearLayout
    private lateinit var status: TextView
    private fun valid() = !closed && service.session.authorized(access.epoch)
    private fun reset() {
        cancelViewerCallbacks?.invoke()
        cancelViewerCallbacks = null
        immersiveRoot?.removeAllViews()
        immersiveRoot = null
        immersiveWindow?.let { it.restore(); style.applySystemBars(host.window) }
        immersiveWindow = null
        detailRequest?.let(main::removeCallbacks); detailRequest=null
        detailSignal?.cancel(); detailSignal=null
        version++
        worker.queue.clear()
        dialog?.dismiss(); dialog = null
        animated?.stop(); animated = null
        playerView?.player = null; playerView = null
        player?.release(); player = null
        viewing = null
    }
    fun close() {
        closed = true; signal?.cancel(); reset(); worker.shutdownNow(); cache.evictAll()
        selected.clear(); rows = emptyList(); parent = null
        if (::root.isInitialized) root.removeAllViews()
    }
    fun trim() = cache.evictAll()
    private fun <T> work(task: () -> T, done: (T) -> Unit, failed: (Exception) -> Unit = { error(it) }) {
        val stamp = version
        if (!valid()) return
        try { worker.execute {
            try {
                service.session.withStorageAccess(access) { Unit }
                val value = task()
                main.post { if (stamp == version && valid()) done(value) }
            } catch (_: OutOfMemoryError) {
                main.post { if (stamp == version && valid()) { trim(); failed(java.io.IOException("Memory limit")) } }
            } catch (e: Exception) { main.post { if (stamp == version && valid()) failed(e) } }
        } } catch (_: java.util.concurrent.RejectedExecutionException) {
            if (stamp == version && valid()) failed(VaultFailure(VaultFault.BUSY))
        }
    }
    private fun error(e: Exception) {
        busy = false
        status.text = when ((e as? VaultFailure)?.fault) {
            VaultFault.NO_SPACE -> "Not enough storage. Free space and retry."
            VaultFault.KEY_UNAVAILABLE, VaultFault.CORRUPT -> "Private data is unavailable. Existing files have been kept."
            VaultFault.CANCELLED -> "Cancelled."
            VaultFault.BUSY -> "The vault is busy. Try again."
            VaultFault.COMMIT_UNCERTAIN -> "The change may have completed. Reopen the private gallery before retrying."
            else -> "Operation could not finish. Check access and available storage."
        }
    }
    private fun layout(title: String) {
        root = LinearLayout(host).apply {
            orientation = LinearLayout.VERTICAL; setBackgroundColor(style.surface)
            setPadding(style.dp(10),style.dp(8),style.dp(10),style.dp(8))
            if (Build.VERSION.SDK_INT >= 30) setOnApplyWindowInsetsListener { v,insets ->
                val bars=insets.getInsets(android.view.WindowInsets.Type.systemBars() or android.view.WindowInsets.Type.displayCutout())
                v.setPadding(bars.left+style.dp(10),bars.top+style.dp(8),bars.right+style.dp(10),bars.bottom+style.dp(8))
                insets
            }
            addView(style.text(title,22f,strong=true))
        }
        status = style.text("",13f,style.secondary)
        root.addView(status)
        host.setContentView(root)
    }
    private fun buttons(vararg choices: Pair<String, () -> Unit>) {
        val strip = LinearLayout(host)
        for ((name,action) in choices) strip.addView(style.button(name) { if (valid() && !busy) action() })
        root.addView(HorizontalScrollView(host).apply { isHorizontalScrollBarEnabled=false; addView(strip) })
    }
    private fun show(builder: AlertDialog.Builder) {
        dialog?.dismiss()
        dialog = builder.create().apply {
            window?.let { w ->
                w.addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
                w.decorView.importantForAutofill = View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS
                w.decorView.importantForContentCapture = View.IMPORTANT_FOR_CONTENT_CAPTURE_NO_EXCLUDE_DESCENDANTS
            }
            show(); window?.addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
        }
    }
    private fun options(title: String, choices: List<Pair<String, () -> Unit>>) =
        show(AlertDialog.Builder(host).setTitle(title).setItems(choices.map { it.first }.toTypedArray()) { _,i ->
            if (valid()) choices[i].second()
        }.setNegativeButton("Cancel",null))
    private fun confirm(title: String, message: String, label: String, action: () -> Unit) =
        show(AlertDialog.Builder(host).setTitle(title).setMessage(message).setPositiveButton(label) { _,_ -> if(valid()) action() }
            .setNegativeButton("Cancel",null))
    private fun nameDialog(title: String, initial: String, save: (String) -> Unit) {
        val field = EditText(host).apply {
            setSingleLine(); setText(initial); selectAll(); isSaveEnabled=false
            importantForAutofill = View.IMPORTANT_FOR_AUTOFILL_NO
            imeOptions = imeOptions or android.view.inputmethod.EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING
            filters = arrayOf(android.text.InputFilter.LengthFilter(255))
        }
        show(AlertDialog.Builder(host).setTitle(title).setView(field).setPositiveButton("Save") { _,_ ->
            val name = field.text.toString().trim(); if (valid() && name.isNotBlank()) save(name)
        }.setNegativeButton("Cancel",null))
    }
    private fun change(update: (VaultCatalog) -> Unit) {
        busy = true; work({ store.catalog(access,update) }, { busy=false; selected.clear(); load() })
    }
    fun start(after: () -> Unit) {
        layout("Private Vault"); status.text = "Opening encrypted collection…"; busy = true
        work({ transfers.recover(access) }, { busy=false; load(after) }, {
            error(it); buttons("Retry" to { start(after) }, "Close" to { host.finish() })
        })
    }
    private fun load(after: () -> Unit = {}) {
        reset(); layout(parent?.name ?: "Private Vault")
        val album = parent?.id
        busy = true
        work({ store.catalog(access) { it.page(album,albums,sort,offset,!albums && album==null) } }, {
            busy=false; rows=it; drawGrid(); after()
        })
    }
    private fun drawGrid() {
        layout(parent?.name ?: "Private Vault")
        if (selected.isEmpty()) {
            buttons("Photos" to { albums=false; offset=0; load() }, "Albums" to { albums=true; offset=0; load() },
                "Add" to ::addMenu, "Options" to ::more)
            if (parent!=null) buttons("Up one album" to ::up)
        } else buttons("${selected.size} selected" to {}, "Actions" to ::actions, "Clear" to { selected.clear(); drawGrid() })
        val grid = GridView(host).apply {
            numColumns = if (albums) 2 else 3
            horizontalSpacing=style.dp(3); verticalSpacing=style.dp(3)
        }
        grid.adapter = object : BaseAdapter() {
            override fun getCount()=rows.size
            override fun getItem(i:Int)=rows[i]
            override fun getItemId(i:Int)=rows[i].id.leastSignificantBits
            override fun getView(i:Int, convertView: View?, group: ViewGroup): View {
                val v = getItem(i)
                val cell = FrameLayout(host)
                cell.layoutParams = AbsListView.LayoutParams(-1, style.dp(if (albums) 126 else 106))
                val image = ImageView(host).apply { scaleType=ImageView.ScaleType.CENTER_CROP }
                cell.addView(image,FrameLayout.LayoutParams(-1,-1))
                val id = if (v.album) v.cover else v.id
                if (id != null) {
                    val cached=cache.get(id)
                    if (cached!=null) image.setImageBitmap(cached)
                    else image.post { if (image.isAttachedToWindow && valid()) thumb(id,image) }
                }
                val day = if (!v.album && sort in listOf(PrivateSort.NEWEST, PrivateSort.OLDEST))
                    java.text.DateFormat.getDateInstance(java.text.DateFormat.MEDIUM).format(java.util.Date(v.taken)) else ""
                val prefix = if (v.id in selected) "✓ " else if (v.favorite) "★ " else ""
                val label = style.text(prefix + v.name,12f,Color.WHITE,true).apply {
                    setBackgroundColor(0xA6000000.toInt()); maxLines=1; ellipsize=android.text.TextUtils.TruncateAt.END
                }
                cell.addView(label,FrameLayout.LayoutParams(-1,-2,Gravity.BOTTOM))
                val previousDay = if (i > 0 && day.isNotEmpty())
                    java.text.DateFormat.getDateInstance(java.text.DateFormat.MEDIUM).format(java.util.Date(rows[i-1].taken)) else ""
                if (day.isNotEmpty() && day != previousDay) {
                    cell.addView(style.text(day,11f,Color.WHITE,true).apply { setBackgroundColor(0xA6000000.toInt()) })
                }
                return cell
            }
        }
        grid.setOnItemClickListener { _,_,i,_ ->
            val v=rows[i]
            if (selected.isNotEmpty()) toggle(v) else if (v.album) { parent=v; albums=false; offset=0; load() } else view(v)
        }
        grid.setOnItemLongClickListener { _,_,i,_ -> toggle(rows[i]); true }
        root.addView(grid,LinearLayout.LayoutParams(-1,0,1f))
        if (rows.isEmpty()) status.text = if (albums) "No albums on this page." else "No media on this page."
        if(offset>0 || rows.size==48) buttons("Previous page" to { if(offset>=48){offset-=48; load()} },
            "Next page" to { if(rows.size==48){offset+=48; load()} })
    }
    private fun thumb(id: UUID, image: ImageView) {
        work({
            val bytes=store.catalog(access) { it.thumb(id) }
            if(bytes!=null) try { BitmapFactory.decodeByteArray(bytes,0,bytes.size) } finally { bytes.fill(0) }
            else {
                val v=store.catalog(access){ it.item(id) } ?: return@work null
                val bitmap=PrivateDecoder.thumbnail(host,v.mime.startsWith("video/")){store.reader(access,id)}
                if(bitmap!=null) {
                    val out=ByteArrayOutputStream()
                    if(bitmap.compress(Bitmap.CompressFormat.JPEG,80,out) && out.size()<=131072) {
                        val data=out.toByteArray()
                        try {store.catalog(access){it.cache(id,data)}} finally {data.fill(0)}
                    }
                }
                bitmap
            }
        }, { if(it!=null){cache.put(id,it); if(image.isAttachedToWindow) image.setImageBitmap(it)} }, {})
    }
    private fun toggle(v:PrivateItem) {
        if(!selected.remove(v.id) && selected.size<100) selected.add(v.id)
        drawGrid()
    }
    private fun addMenu() = options("Add to Private Vault",listOf(
        "Copy photos or videos" to {host.pickMedia(parent?.id)},
        "Create album" to {nameDialog("Create album",""){ n -> change { it.create(n,parent?.id) } }}
    ))
    private fun more() = options("Private gallery",listOf(
        "Sort" to {options("Sort by",PrivateSort.values().map { s -> s.name.lowercase().replaceFirstChar { it.uppercase() } to {sort=s;offset=0;load()} })},
        "Privacy settings" to settings, "Lock vault" to {host.finish()}
    ))
    private fun actions() {
        val ids=selected.toList()
        val v=rows.firstOrNull { it.id==ids.first() }
        val choices= mutableListOf<Pair<String,()->Unit>>()
        choices += "Move to album" to { chooseDestination(null,0){ dest -> change { it.move(ids,dest) } } }
        if(!albums){
            choices += "Toggle favorite" to {change { it.favorite(ids) }}
            choices += "Export…" to {options("Export unencrypted copies to", listOf(
                "Downloads/Nuvia" to {export(ids,true)}, "Pictures or Movies/Nuvia" to {export(ids,false)}))}
            choices += "Delete permanently…" to { confirm("Delete ${ids.size} private items?","This removes the encrypted copies. Only an earlier verified backup can restore these private copies.","Delete"){delete(ids)} }
            if(ids.size==1 && v!=null) {
                choices += "Details" to {confirm(v.name,"${v.mime} · ${v.bytes} bytes\n${v.width} × ${v.height} · ${v.duration} ms\nImported ${java.util.Date(v.added)}","OK"){}}
                if(v.parent!=null) choices += "Use as album cover" to {change { it.cover(v.id) }}
            }
        } else if(ids.size==1 && v!=null) {
            choices += "Rename" to {nameDialog("Rename album",v.name){n->change { it.rename(v.id,n) }}}
            choices += "Remove album only…" to {confirm("Remove album?","All contents and child albums move up one level.","Remove album"){change{it.dissolve(v.id)}}}
        }
        options("Selection actions",choices)
    }
    private fun chooseDestination(folder: PrivateItem?, page:Int, deliver:(UUID?)->Unit) {
        work({store.catalog(access){it.page(folder?.id,true,PrivateSort.NAME,page)}},{
            val choices=mutableListOf<Pair<String,()->Unit>>("Choose this location" to {deliver(folder?.id)})
            for(v in it) choices += v.name to {chooseDestination(v,0,deliver)}
            if(it.size==48) choices += "More albums…" to {chooseDestination(folder,page+48,deliver)}
            options(folder?.name ?: "Vault root",choices)
        })
    }
    private fun up() {
        val id=parent?.parent
        work({ if(id==null) null else store.catalog(access){it.item(id)} },{parent=it;albums=true;offset=0;selected.clear();load()})
    }
    fun back():Boolean {
        if(busy) { signal?.cancel(); return true }
        if(viewing!=null){load();return true}
        if(selected.isNotEmpty()){selected.clear();drawGrid();return true}
        if(parent!=null){up();return true}
        return false
    }

    private fun <T> batch(title:String, inputs:List<T>, action:(T,CancellationSignal,(String)->Unit)->Unit,
                          finish:()->Unit = {}) {
        reset(); layout(title); busy=true
        val cancel=CancellationSignal(); signal=cancel
        root.addView(style.button("Cancel"){cancel.cancel()})
        val stamp=version
        work({
            val reports=ArrayList<String>()
            for ((i,v) in inputs.withIndex()) {
                if(cancel.isCanceled) break
                val prefix="Item ${i+1} of ${inputs.size}"
                fun progress(text:String) { main.post { if(valid() && version==stamp) status.text="$prefix · $text" } }
                progress(title)
                try { action(v,cancel,::progress); reports.add("$prefix · complete") }
                catch(e:Exception) {
                    val reason=when((e as? VaultFailure)?.fault){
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
                    reports.add("$prefix · $reason")
                    if(!service.session.authorized(access.epoch)) throw e
                }
            }
            if(reports.size<inputs.size) reports.add("${inputs.size-reports.size} unprocessed")
            reports.joinToString("\n")
        },{ report ->
            busy=false; signal=null; selected.clear()
            load { confirm(title,report,"Continue",finish) }
        })
    }
    fun confirmImport(sources:List<String>, album:UUID?, expected:Map<String,Pair<Long?,Long?>>) {
        confirm("Copy ${sources.size} items to Private Vault?","Originals stay in place. Keep a separate backup. Uninstalling Nuvia or losing the device key can permanently prevent access.","Copy") {
            batch("Copy to Private Vault",sources,{ u,c,report ->
                val fp=expected[u]
                transfers.copy(access, Uri.parse(u), album,c,fp?.first,fp?.second){written,total ->
                    report(if(written==total) "Verifying encrypted copy…" else "${written*100/total.coerceAtLeast(1)}%")
                }
            })
        }
    }
    private fun export(ids:List<UUID>,downloads:Boolean) = confirm("Export unencrypted copies?",
        "Exported files will be visible outside Private Vault. Encrypted originals stay here.","Export") {
        batch("Export",ids,{id,c,progress ->
            val item=store.catalog(access){requireNotNull(it.item(id))}
            var next=0L
            transfers.export(access,item,downloads,c){ n ->
                if(n>=next){progress("${n*100/item.bytes.coerceAtLeast(1)}%");next=n+1024*1024}
            }
        })
    }
    private fun delete(ids:List<UUID>) = batch("Delete private copies",ids,{id,c,_ ->
        c.throwIfCanceled()
        store.catalog(access){it.mark(id,"ready","deleting")}
        store.finishDeletion(access,id)
        main.post { cache.remove(id) }
    })

    private fun view(item: PrivateItem) {
        if (!valid()) return
        reset()
        viewing = item
        val index = rows.indexOfFirst { it.id == item.id }
        val isVideo = item.mime.startsWith("video/")
        val reduced = NuviaVisualTheme.reducedMotion(host)
        val chrome = ViewerChrome(host)
        val viewerWindow = ViewerWindow(host.window).also { immersiveWindow = it }
        var visible = isVideo
        fun active() = valid() && viewing?.id == item.id
        fun indexFor(direction: PageDirection) = index + if (direction == PageDirection.NEXT) 1 else -1
        fun move(direction: PageDirection) {
            if (!active()) return
            val at = indexFor(direction)
            if (at in rows.indices) {
                view(rows[at])
            } else {
                val newOffset = offset + if (direction == PageDirection.NEXT) 48 else -48
                if (newOffset < 0) return
                work({ store.catalog(access) { it.page(parent?.id, false, sort, newOffset, parent == null) } }, { page ->
                    if (page.isNotEmpty()) {
                        offset = newOffset
                        rows = page
                        view(if (direction == PageDirection.NEXT) page.first() else page.last())
                    }
                })
            }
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
            active() && (indexFor(direction) in rows.indices ||
                if (direction == PageDirection.NEXT) rows.size == 48 else offset > 0)
        }, ::move, { visibility(!visible) }).apply {
            contentDescription = if (isVideo) "Private video viewer" else "Private photo viewer"
        }
        val canvas = FrameLayout(host).apply { setBackgroundColor(Color.BLACK) }
        immersiveRoot = canvas
        canvas.addView(pager, FrameLayout.LayoutParams(-1, -1))
        status = chrome.label(if (isVideo) "" else "Opening image…", 14f).apply {
            gravity = Gravity.CENTER
            accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
        }
        canvas.addView(status, FrameLayout.LayoutParams(-1, -2, Gravity.CENTER))
        fun seekTo(position: Long) {
            if (!active()) return
            player?.let { if (it.isCurrentMediaItemSeekable) it.seekTo(position.coerceIn(0L, it.duration.coerceAtLeast(0))) }
        }
        controls = VideoViewerControls(host, reducedMotion = reduced,
            onClose = { if (active()) load() },
            onFullscreen = { visibility(false) },
            onPlay = {
                if (active()) player?.let {
                    if (it.playWhenReady && it.playbackState != Player.STATE_ENDED) it.pause()
                    else { if (it.playbackState == Player.STATE_ENDED) it.seekTo(0L); it.play() }
                }
            },
            onMute = { if (active()) player?.let { it.volume = if (it.volume == 0f) 1f else 0f; update() } },
            onSpeed = {
                if (active()) options("Playback speed", videoSpeeds.map { speed ->
                    videoSpeedLabel(speed) to { player?.setPlaybackSpeed(speed); update() }
                })
            },
            onOptions = {
                if (active()) options("Video options", listOf(
                    "Aspect ratio" to { privateAspect() },
                    "Audio tracks" to { privateTracks(C.TRACK_TYPE_AUDIO) },
                    "Subtitles" to { privateTracks(C.TRACK_TYPE_TEXT) }
                ))
            },
            onSeek = { seekTo(it); update() },
            onScrubbing = { update() }
        )
        var subtitleInset: Boolean? = null
        val tick = Runnable { update() }
        val hide = Runnable {
            if (dialog?.isShowing != true && !controls.scrubbing && player?.isPlaying == true) visibility(false)
        }
        cancelViewerCallbacks = { main.removeCallbacks(tick); main.removeCallbacks(hide) }
        update = {
            main.removeCallbacks(tick)
            if (active()) {
                val state = player?.let {
                    VideoUiState(it.currentPosition, it.duration, it.isPlaying, it.playWhenReady,
                        it.playbackState == Player.STATE_ENDED, it.playbackState == Player.STATE_BUFFERING,
                        it.isCurrentMediaItemSeekable, it.currentTracks.isTypeSupported(C.TRACK_TYPE_AUDIO),
                        it.volume == 0f, it.playbackParameters.speed)
                }
                controls.render(state, visible, true, false)
                if (subtitleInset != visible && playerView != null) {
                    subtitleInset = visible
                    playerView?.subtitleView?.setBottomPaddingFraction(if (visible) .25f else .08f)
                }
                if (visible && state?.playing == true) {
                    main.postDelayed(tick, 200L)
                    if (!controls.scrubbing && dialog?.isShowing != true && !main.hasCallbacks(hide) &&
                        !host.getSystemService(android.view.accessibility.AccessibilityManager::class.java).isTouchExplorationEnabled) {
                        main.postDelayed(hide, 3_200L)
                    }
                } else main.removeCallbacks(hide)
            }
        }
        controls.caption(item.name, null)
        canvas.addView(controls, FrameLayout.LayoutParams(-1, -1))
        viewerWindow.configure(canvas, controls)
        host.setContentView(canvas)
        canvas.requestApplyInsets()
        visibility(visible)

        if (isVideo) {
            val factory = DataSource.Factory { PrivateDataSource({ store.reader(access, item.id) }, item.id) }
            val source = ProgressiveMediaSource.Factory(factory).createMediaSource(MediaItem.fromUri("nuvia-private:/${item.id}"))
            val video = ExoPlayer.Builder(host).build()
            player = video
            val surface = PlayerView(host).apply { player = video; useController = false }
            playerView = surface
            pager.page.addView(surface, FrameLayout.LayoutParams(-1, -1))
            pager.onVideoDoubleTap = { fraction ->
                val jump = videoJump(fraction)
                if (!active() || jump == 0L) false else { seekTo(video.currentPosition + jump); true }
            }
            video.addListener(object : Player.Listener {
                override fun onEvents(player: Player, events: Player.Events) {
                    if (active()) update()
                }

                override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                    if (active()) status.text = "Video unavailable or unsupported on this device."
                }
            })
            video.setMediaSource(source)
            video.prepare()
            video.playWhenReady = true
            update()
        } else {
            work({ PrivateDecoder.image(host) { store.reader(access, item.id) } }, { frame ->
                val picture = ZoomPicture(host, frame, PhotoZoom()) { zoom ->
                    detailRequest?.let(main::removeCallbacks)
                    detailSignal?.cancel()
                    val viewport = zoom.viewport
                    if (zoom.zoomed && viewport != null && frame.canRefine && frame.raster.pixels < frame.source.pixels) {
                        val cancel = CancellationSignal()
                        detailSignal = cancel
                        detailRequest = Runnable {
                            if (active() && !cancel.isCanceled) work({
                                PrivateDecoder.detail(host, { store.reader(access, item.id) }, frame, viewport, cancel)
                            }, { tiles -> if (tiles != null && !cancel.isCanceled) zoom.showDetail(tiles) }, {})
                        }.also { main.postDelayed(it, 140L) }
                    } else zoom.clearDetail(false)
                }
                pager.picture = picture
                pager.page.addView(picture, FrameLayout.LayoutParams(-1, -1))
                animated = frame.drawable as? Animatable
                animated?.start()
                status.text = ""
            }, { status.text = "Image unavailable or too large for this device." })
        }
    }

    private fun privateAspect() {
        options("Aspect ratio", VideoFit.values().map { mode -> mode.label to {
            playerView?.resizeMode = if (mode == VideoFit.FIT) AspectRatioFrameLayout.RESIZE_MODE_FIT
                else AspectRatioFrameLayout.RESIZE_MODE_ZOOM
        } })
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
        val title = if (audio) "Audio tracks" else "Subtitles"
        if (tracks.isEmpty()) {
            show(AlertDialog.Builder(host).setTitle(title).setMessage("No supported tracks available.")
                .setPositiveButton("OK", null))
            return
        }
        fun select(track: TrackSelectionOverride?) {
            if (!valid() || player !== video) return
            video.trackSelectionParameters = video.trackSelectionParameters.buildUpon()
                .clearOverridesOfType(type).setTrackTypeDisabled(type, track == null && !audio)
                .apply { if (track != null) setOverrideForType(track) }.build()
        }
        options(title, listOf((if (audio) "Automatic" else "Off") to { select(null) }) +
            tracks.mapIndexed { position, track ->
                val format = track.mediaTrackGroup.getFormat(track.trackIndices.first())
                (format.label ?: format.language ?: "Track ${position + 1}") to { select(track) }
            })
    }
}
