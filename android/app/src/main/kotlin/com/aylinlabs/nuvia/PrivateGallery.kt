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
import androidx.media3.common.MediaItem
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
    private var detailSignal: CancellationSignal? = null
    private var detailRequest: Runnable? = null
    private var signal: CancellationSignal? = null
    private var busy = false
    private lateinit var root: LinearLayout
    private lateinit var status: TextView
    private fun valid() = !closed && service.session.authorized(access.epoch)
    private fun reset() {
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
        } } catch (_: java.util.concurrent.RejectedExecutionException) { /* Obsolete thumbnail work. */ }
    }
    private fun error(e: Exception) {
        busy = false
        status.text = when ((e as? VaultFailure)?.fault) {
            VaultFault.NO_SPACE -> "Not enough storage. Free space and retry."
            VaultFault.KEY_UNAVAILABLE, VaultFault.CORRUPT -> "Private data is unavailable. Existing files have been kept."
            VaultFault.CANCELLED -> "Cancelled."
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
            window?.addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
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
            if (!image.isAttachedToWindow) return@work null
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
        "Copy photos or videos" to {host.pickMedia(parent?.id,false)},
        "Experimental move…" to {confirm("Experimental original removal","Keep a separate backup. After a verified copy you can request permission to remove eligible MediaStore originals. Verify a portable encrypted backup before removing any original.", "Choose media"){host.pickMedia(parent?.id,true)}},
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
            choices += "Delete permanently…" to { confirm("Delete ${ids.size} private items?","This removes the encrypted copies. There is no vault trash or backup.","Delete"){delete(ids)} }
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
    fun confirmImport(sources:List<String>, album:UUID?, move:Boolean, expected:Map<String,Pair<Long?,Long?>>) {
        confirm("Copy ${sources.size} items to Private Vault?","Originals stay in place. Keep a separate backup. Uninstalling Nuvia or losing the device key can permanently prevent access.","Copy") {
            val originals=mutableListOf<Original>()
            batch("Copy to Private Vault",sources,{ u,c,report ->
                val fp=expected[u]
                transfers.copy(access, Uri.parse(u), album,c,fp?.first,fp?.second){written,total ->
                    report(if(written==total) "Verifying encrypted copy…" else "${written*100/total.coerceAtLeast(1)}%")
                }?.let(originals::add)
            },{
                if(move && originals.isNotEmpty()) confirm("Request access to remove originals?",
                    "Only verified, unchanged MediaStore copies qualify. Android will ask for write access. Other apps, trash and backups may retain copies.",
                    "Request access"){runCatching { host.writeConsent(originals) }.onFailure {status.text="No originals removed."}}
                else if(move) status.text="Originals kept. These sources are ineligible for removal."
            })
        }
    }
    fun confirmRemoval(items:List<Original>) = confirm("Permanently remove ${items.size} originals?",
        "Each original will be checked again against the verified private copy. Removal cannot guarantee physical erasure. Other copies may remain.",
        "Remove originals"){batch("Original removal",items,{ v,c,_ -> transfers.removeOriginal(access,v,c) })}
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

    private fun view(item:PrivateItem) {
        reset(); viewing=item; layout(item.name)
        val index=rows.indexOfFirst {it.id==item.id}
        fun indexFor(d:PageDirection)=index + if(d==PageDirection.NEXT) 1 else -1
        fun move(d:PageDirection) {
            val at=indexFor(d)
            if(at in rows.indices) view(rows[at])
            else {
                val newOffset=offset+if(d==PageDirection.NEXT) 48 else -48
                if(newOffset<0) return
                work({store.catalog(access){it.page(parent?.id,false,sort,newOffset,parent==null)}},{ page ->
                    if(page.isNotEmpty()){offset=newOffset;rows=page;view(if(d==PageDirection.NEXT) page.first() else page.last())}
                })
            }
        }
        val pager=ViewerPager(host,ViewerWindow.reducedMotion(host),{ d ->
            indexFor(d) in rows.indices || if(d==PageDirection.NEXT) rows.size==48 else offset>0
        },::move,{playerView?.let {if(it.isControllerFullyVisible) it.hideController() else it.showController()}})
        pager.setBackgroundColor(Color.BLACK)
        root.addView(pager,LinearLayout.LayoutParams(-1,0,1f))
        if(item.mime.startsWith("video/")) {
            val factory=DataSource.Factory {PrivateDataSource({store.reader(access,item.id)},item.id)}
            val source=ProgressiveMediaSource.Factory(factory).createMediaSource(MediaItem.fromUri("nuvia-private:/${item.id}"))
            val video=ExoPlayer.Builder(host).build()
            player=video
            val surface=PlayerView(host).apply {player=video;setShowSubtitleButton(true)}
            playerView=surface
            pager.page.addView(surface,FrameLayout.LayoutParams(-1,-1))
            video.addListener(object: androidx.media3.common.Player.Listener {
                override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                    if(valid() && viewing==item) status.text="Video unavailable or unsupported on this device."
                }
            })
            video.setMediaSource(source);video.prepare();video.playWhenReady=true
            buttons("Back" to {load()}, "Mute" to {video.volume=if(video.volume==0f) 1f else 0f},
                "Fit / crop" to {surface.resizeMode=if(surface.resizeMode==AspectRatioFrameLayout.RESIZE_MODE_FIT)
                    AspectRatioFrameLayout.RESIZE_MODE_ZOOM else AspectRatioFrameLayout.RESIZE_MODE_FIT})
        } else {
            status.text="Opening image…"
            work({PrivateDecoder.image(host){store.reader(access,item.id)}},{frame ->
                val picture=ZoomPicture(host,frame,PhotoZoom()){ zoom ->
                    detailRequest?.let(main::removeCallbacks); detailSignal?.cancel()
                    val viewport=zoom.viewport
                    if (zoom.zoomed && viewport!=null && frame.canRefine && frame.raster.pixels<frame.source.pixels) {
                        val cancel=CancellationSignal()
                        detailSignal=cancel
                        detailRequest=Runnable {
                            if(valid() && !cancel.isCanceled) work({
                                PrivateDecoder.detail(host,{store.reader(access,item.id)},frame,viewport,cancel)
                            },{ tiles -> if (tiles!=null && !cancel.isCanceled) zoom.showDetail(tiles) },{})
                        }.also { main.postDelayed(it,140L) }
                    } else zoom.clearDetail(false)
                }
                pager.picture=picture; pager.page.addView(picture,FrameLayout.LayoutParams(-1,-1))
                animated=frame.drawable as? Animatable;animated?.start();status.text=""
            },{status.text="Image unavailable or too large for this device."})
            buttons("Back" to {load()})
        }
    }
}
