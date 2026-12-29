package com.simplecraft.nuvia

import android.graphics.Bitmap
import android.net.Uri
import android.os.CancellationSignal
import android.os.SystemClock
import androidx.media3.datasource.DataSpec
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import java.io.File
import java.security.KeyStore
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class PrivateGalleryTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val host = instrumentation.targetContext
    private val alias = "nuvia.test.gallery." + UUID.randomUUID()
    private val home = File(host.noBackupFilesDir,alias)
    private val session = VaultSession()
    private val store = VaultStorage(home,session,alias)
    private val access get() = session.storageAccess()
    @Before fun unlock() { session.resume(0,false); session.grant(session.token()) }
    @After fun cleanup() {
        session.lock()
        KeyStore.getInstance("AndroidKeyStore").apply { load(null); deleteEntry(alias) }
        home.deleteRecursively()
    }

    @Test fun encryptedAnimationReaderRemainsAuthorizedUntilDiscardAndRelock() {
        val file = File.createTempFile("nuvia-synthetic-animation", ".gif", host.cacheDir)
        try {
            file.writeBytes(android.util.Base64.decode(
                "R0lGODlhAwADAIEAAP8AAAAAAAAAAAAAACH/C05FVFNDQVBFMi4wAwEAAAAh+QQADAAAACwAAAAAAwADAAAIBwABCBw4MCAAIfkEAQwAAgAsAAAAAAEAAQCB/wAAAP8AAAAAAAAACAQAAwQEADs=",
                android.util.Base64.DEFAULT))
            val id = UUID.randomUUID()
            val token = access
            store.write(token, id, file, byteArrayOf(1))
            for (relock in listOf(false, true)) {
                lateinit var reader: PrivateReader
                val frame = PrivateDecoder.image(host) { store.reader(token, id).also { reader = it } }
                try {
                    assertNotNull(frame.releaseSource)
                    assertEquals(1, reader.readAt(0, ByteArray(1), 0, 1))
                    if (relock) session.lock() else frame.discardUnpublished()
                    assertThrows(java.io.IOException::class.java) { reader.readAt(0, ByteArray(1), 0, 1) }
                } finally {
                    frame.discardUnpublished()
                    reader.close()
                }
            }
        } finally {
            file.delete()
        }
    }

    @Test fun imageLabelCannotSendAnAuthenticatedVideoIntoTheImageDecoder() {
        val file = File.createTempFile("nuvia-synthetic-video-container", ".mkv", host.cacheDir)
        try {
            instrumentation.context.assets.open("nuvia-player-fixture.mkv").use { input ->
                file.outputStream().use { input.copyTo(it) }
            }
            val id = UUID.randomUUID()
            store.write(access, id, file, byteArrayOf(1))
            assertThrows(VaultVideoDetected::class.java) {
                PrivateDecoder.image(host) { store.reader(access, id) }
            }
            val bitmap = PrivateDecoder.thumbnail(host, false, PhotoSize(128, 128)) { store.reader(access, id) }
            requireNotNull(bitmap).recycle()
        } finally {
            file.delete()
        }
    }

    @Test fun oversizedEncryptedWebpThumbnailDecodesOnlyItsFirstFrame() {
        val file = File.createTempFile("nuvia-synthetic-large-animation", ".webp", host.cacheDir)
        try {
            val small = android.util.Base64.decode(
                "UklGRoQAAABXRUJQVlA4WAoAAAACAAAABwAABwAAQU5JTQYAAAAAAAAAAABBTk1GKAAAAAAAAAAAAAcAAAcAAJYAAAJWUDhMDwAAAC8HwAEABxD9j/4HIqL/AQBBTk1GKAAAAAAAAAAAAAcAAAcAAJYAAABWUDhMDwAAAC8HwAEABxDR//4HIqL/AQA=",
                android.util.Base64.DEFAULT)
            val payload = VaultImageInput.MAX_WEBP_THUMBNAIL_BYTES.toInt()
            val length = small.size + 8 + payload
            java.nio.ByteBuffer.wrap(small).order(java.nio.ByteOrder.LITTLE_ENDIAN).putInt(4, length - 8)
            java.io.RandomAccessFile(file, "rw").use { out ->
                out.write(small)
                out.write("JUNK".toByteArray())
                out.write(java.nio.ByteBuffer.allocate(4).order(java.nio.ByteOrder.LITTLE_ENDIAN).putInt(payload).array())
                out.setLength(length.toLong())
            }
            val id = UUID.randomUUID()
            store.write(access, id, file, byteArrayOf(1))
            val thumb = requireNotNull(PrivateDecoder.thumbnail(host, false, PhotoSize(64, 64)) {
                store.reader(access, id)
            })
            try {
                assertEquals(8, thumb.width)
                assertEquals(android.graphics.Color.RED, thumb.getPixel(0, 0))
            } finally {
                thumb.recycle()
            }
        } finally {
            file.delete()
        }
    }

    @Test fun catalogPageLookaheadUsesTheSameFiltersAndNeverReturnsTheExtraRow() {
        store.catalog(access) { db ->
            val parent = db.create("Fixture parent", null)
            var inserted = 0
            for (count in listOf(0, 1, 47, 48, 49, 96, 97)) {
                while (inserted < count) db.create("Fixture ${inserted++}", parent)
                for (offset in listOf(0, 48, 96)) {
                    val page = db.browsePage(parent, true, PrivateSort.NAME, offset, search = "Fixture")
                    assertEquals((count - offset).coerceIn(0, 48), page.items.size)
                    assertEquals(count > offset + 48, page.hasNext)
                    assertEquals(page.items, db.page(parent, true, PrivateSort.NAME, offset, search = "Fixture"))
                }
            }
        }
    }

    @Test fun nestedAlbumsTransactionsAndRecovery() {
        val ids = store.catalog(access) { db ->
            val a=db.create("private canary folder",null)
            val b=db.create("Child",a)
            assertThrows(IllegalArgumentException::class.java){db.move(listOf(a),b)}
            db.rename(b,"Nested")
            assertEquals(listOf(b), db.page(a, false, PrivateSort.NAME, 0, includeChildAlbums = true).map { it.id })
            assertTrue(db.page(a, false, PrivateSort.NAME, 0).isEmpty())
            a to b
        }
        val id=UUID.randomUUID()
        val source=File(home.parent,"synthetic-$alias")
        try {
            source.writeBytes(ByteArray(120000){(it%217).toByte()})
            val row=PrivateItem(id,ids.second,"private canary.jpg","image/jpeg",11,12,source.length())
            store.catalog(access){it.insert(row)}
            store.write(access,id,source,byteArrayOf(1))
            val transfers=PrivateTransfers(host,store,session)
            transfers.recover(access);transfers.recover(access)
            store.catalog(access) {
                assertEquals(row.copy(state="ready"),it.item(id))
                it.favorite(listOf(id));it.cover(id);it.move(listOf(id),ids.first)
                assertNull(it.item(ids.second)?.cover)
                it.dissolve(ids.first)
                assertNull(it.item(id)?.parent); assertNull(it.item(ids.second)?.parent)
                assertTrue(it.page(null,false,PrivateSort.NEWEST,0,true).single().favorite)
                assertEquals(id, it.page(null, false, PrivateSort.NAME, 0, global = true, search = "canary", favorites = true).single().id)
                assertTrue(it.page(null, false, PrivateSort.NAME, 0, global = true, search = "%", favorites = true).isEmpty())
                it.mark(id,"ready","deleting")
            }
            assertFalse(String(File(home,"collection/index").readBytes(),Charsets.ISO_8859_1).contains("private canary"))
            transfers.recover(access);transfers.recover(access)
            assertNull(store.catalog(access){it.item(id)})
            assertFalse(File(home,"objects/$id").exists())
            assertTrue(source.exists())
        } finally {source.delete()}
    }

    @Test fun authenticatedImagesThumbnailsAndMedia3Ranges() {
        val source=File(host.cacheDir,alias)
        try {
            val image=UUID.randomUUID()
            val bitmap=Bitmap.createBitmap(64,32,Bitmap.Config.ARGB_8888).apply{eraseColor(android.graphics.Color.RED)}
            source.outputStream().use {bitmap.compress(Bitmap.CompressFormat.PNG,100,it)}
            store.write(access,image,source,byteArrayOf(1))
            val frame=PrivateDecoder.image(host){store.reader(access,image)}
            assertEquals(64,frame.source.width)
            val detail=PrivateDecoder.detail(host,{store.reader(access,image)},frame,
                PhotoViewport(PhotoRect(0.0,0.0,32.0,16.0),2.0),CancellationSignal())
            assertTrue(requireNotNull(detail).layer.tiles.size in 1..8)
            val thumb=PrivateDecoder.thumbnail(host, false, PhotoSize(128, 128)){store.reader(access,image)}
            assertEquals(32,thumb?.height)
            val video=UUID.randomUUID()
            instrumentation.context.assets.open("nuvia-player-fixture.mkv").use {input->source.outputStream().use{input.copyTo(it)}}
            source.inputStream().use {store.writeDescriptorSource(access,video,it,byteArrayOf(1),CancellationSignal())}
            val uri=Uri.parse("nuvia-private:/$video")
            val token=access
            val data=PrivateDataSource({store.reader(token,video)},video)
            val original=source.readBytes()
            val block=ByteArray(300)
            try {
                data.open(DataSpec.Builder().setUri(uri).setPosition(1234).build())
                assertEquals(300,data.read(block,0,300))
                assertArrayEquals(original.copyOfRange(1234,1534),block)
                session.lock()
                assertThrows(VaultFailure::class.java){data.read(block,0,100)}
            } finally {data.close()}
        } finally {source.delete()}
    }

    @Test fun privatePreviewUsesPhysicalPixelsAndFullscreenReadsTheOriginal() {
        val file = File(host.cacheDir, alias)
        val id = UUID.randomUUID()
        try {
            val synthetic = Bitmap.createBitmap(2400, 1600, Bitmap.Config.ARGB_8888).apply {
                eraseColor(android.graphics.Color.CYAN)
                setPixel(1200, 800, android.graphics.Color.MAGENTA)
            }
            try { file.outputStream().use { synthetic.compress(Bitmap.CompressFormat.PNG, 100, it) } }
            finally { synthetic.recycle() }
            store.write(access, id, file, byteArrayOf(1))
            val viewport = PrivatePhotoSampling.viewport(482, 344)
            val tile = requireNotNull(PrivateDecoder.thumbnail(host, false, viewport) { store.reader(access, id) })
            assertTrue(tile.width >= 482 && tile.height >= 344)
            assertEquals(Bitmap.DENSITY_NONE, tile.density)
            val frame = PrivateDecoder.image(host) { store.reader(access, id) }
            assertEquals(PhotoSize(2400, 1600), frame.raster)
            assertEquals(android.graphics.Color.MAGENTA, frame.bitmap?.getPixel(1200, 800))
            assertTrue(frame.canRefine)
            val storedAccess = access
            session.lock()
            assertThrows(VaultFailure::class.java) {
                store.reader(storedAccess, id)
            }
            tile.recycle()
            frame.bitmap?.recycle()
        } finally { file.delete() }
    }

    @Test fun copyAndExportLeaveOriginalIntactAndRejectStaleSourceIdentity() {
        val resolver=host.contentResolver
        val values=android.content.ContentValues().apply {
            put("_display_name","Nuvia-test-"+UUID.randomUUID()+".png")
            put("mime_type","image/png"); put("is_pending",1)
            put("relative_path","Pictures/Nuvia-instrumentation/")
        }
        val uri=requireNotNull(resolver.insert(android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI,values))
        var exported:Uri?=null
        try {
            val bitmap=Bitmap.createBitmap(80,32,Bitmap.Config.ARGB_8888).apply{eraseColor(android.graphics.Color.BLUE)}
            val bytes=java.io.ByteArrayOutputStream().apply{bitmap.compress(Bitmap.CompressFormat.PNG,100,this)}.toByteArray()
            resolver.openOutputStream(uri)!!.use{it.write(bytes)}
            resolver.update(uri,android.content.ContentValues().apply{put("is_pending",0)},null,null)
            val transfers=PrivateTransfers(host,store,session)
            val cancelled=CancellationSignal().apply{cancel()}
            assertThrows(android.os.OperationCanceledException::class.java){transfers.copy(access,uri,null,cancelled)}
            transfers.copy(access,uri,null,CancellationSignal())
            val item=store.catalog(access){it.page(null,false,PrivateSort.NEWEST,0,true).single()}
            assertEquals(VaultFault.SOURCE_CHANGED,assertThrows(VaultFailure::class.java) {
                transfers.copy(access,uri,null,CancellationSignal(),expectedAdded = -1L)
            }.fault)
            assertThrows(VaultFailure::class.java) {
                transfers.export(access,item,true,CancellationSignal()) { session.pause() }
            }
            resolver.query(android.provider.MediaStore.Downloads.EXTERNAL_CONTENT_URI, arrayOf("_id"),
                "_display_name=?", arrayOf(item.name), null)!!.use { assertFalse(it.moveToFirst()) }
            session.resume(0,false)
            assertTrue(session.grant(session.token()))
            exported=transfers.export(access,item,true,CancellationSignal()){}
            assertArrayEquals(bytes,resolver.openInputStream(exported!!)!!.use{it.readBytes()})
            assertArrayEquals(bytes,resolver.openInputStream(uri)!!.use{it.readBytes()})
            store.verify(access,item.id)
            // No consent request or deletion of any user-owned row occurs in this suite.
        } finally {
            exported?.let{resolver.delete(it,null,null)}
            resolver.delete(uri,null,null)
        }
    }

    @Test fun moveOutPublishesExactBytesBeforeRemovingOnlyTheSelectedVaultItem() {
        val resolver = host.contentResolver
        val collection = android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        val name = "Nuvia-move-test-${UUID.randomUUID()}.png"
        val fixture = requireNotNull(resolver.insert(collection, android.content.ContentValues().apply {
            put("_display_name", name)
            put("mime_type", "image/png")
            put("relative_path", "Pictures/Nuvia-instrumentation/")
            put("is_pending", 1)
        }))
        fun destinations(): List<Uri> =
            requireNotNull(resolver.query(collection, arrayOf("_id"), "_display_name=? AND relative_path=?",
                arrayOf(name, "Pictures/Nuvia/"), null)).use { rows ->
                buildList {
                    while (rows.moveToNext()) add(android.content.ContentUris.withAppendedId(collection, rows.getLong(0)))
                }
            }

        try {
            val image = Bitmap.createBitmap(64, 32, Bitmap.Config.ARGB_8888).apply {
                eraseColor(android.graphics.Color.BLUE)
            }
            val bytes = java.io.ByteArrayOutputStream().use {
                try {
                    check(image.compress(Bitmap.CompressFormat.PNG, 100, it))
                    it.toByteArray()
                } finally { image.recycle() }
            }
            requireNotNull(resolver.openOutputStream(fixture)).use { it.write(bytes) }
            assertEquals(1, resolver.update(fixture, android.content.ContentValues().apply { put("is_pending", 0) }, null, null))
            val transfers = PrivateTransfers(host, store, session)
            val id = transfers.copy(access, fixture, null, CancellationSignal())
            val untouched = transfers.copy(access, fixture, null, CancellationSignal())
            val item = store.catalog(access) { requireNotNull(it.item(id)) }

            val cancel = CancellationSignal()
            assertThrows(android.os.OperationCanceledException::class.java) {
                transfers.moveOut(access, item, cancel) { cancel.cancel() }
            }
            assertTrue(destinations().isEmpty())
            store.verify(access, id)

            assertThrows(VaultFailure::class.java) {
                transfers.moveOut(access, item, CancellationSignal()) { session.lock() }
            }
            assertTrue(destinations().isEmpty())
            session.resume(0, false)
            assertTrue(session.grant(session.token()))
            store.verify(access, id)

            val destination = transfers.moveOut(access, item, CancellationSignal()) {}
            assertEquals(listOf(destination), destinations())
            assertArrayEquals(bytes, requireNotNull(resolver.openInputStream(destination)).use { it.readBytes() })
            assertNull(store.catalog(access) { it.item(id) })
            assertFalse(File(home, "objects/$id").exists())
            store.verify(access, untouched)
            assertArrayEquals(bytes, requireNotNull(resolver.openInputStream(fixture)).use { it.readBytes() })
        } finally {
            for (destination in destinations()) resolver.delete(destination, null, null)
            resolver.delete(fixture, null, null)
        }
    }

    @Test fun undecodablePrivateMediaLeavesOtherObjectsReadable() {
        val file = File(host.cacheDir, alias)
        try {
            val first = UUID.randomUUID()
            val bad = UUID.randomUUID()
            file.writeBytes(byteArrayOf(7, 8, 9))
            store.write(access, first, file, byteArrayOf(1))
            file.writeBytes(ByteArray(97) { 17 })
            store.write(access, bad, file, byteArrayOf(2))
            assertThrows(Exception::class.java) { PrivateDecoder.image(host) { store.reader(access,bad) } }
            val frame = runCatching { PrivateDecoder.thumbnail(host, true, PhotoSize(192, 192)) { store.reader(access,bad) } }.getOrNull()
            assertNull(frame)
            store.verify(access,first)
            assertArrayEquals(byteArrayOf(1), store.metadata(access,first))
        } finally { file.delete() }
    }

    @Test fun media3PreparesTheEncryptedVideoFixture() {
        val id=UUID.randomUUID()
        val source=File(host.cacheDir,alias)
        try {
            instrumentation.context.assets.open("nuvia-player-fixture.mkv").use { input -> source.outputStream().use { input.copyTo(it) } }
            store.write(access,id,source,byteArrayOf(1))
            val token=access
            val ready=java.util.concurrent.CountDownLatch(1)
            var failed=false
            lateinit var player:androidx.media3.exoplayer.ExoPlayer
            instrumentation.runOnMainSync {
                player=androidx.media3.exoplayer.ExoPlayer.Builder(host).build()
                player.addListener(object:androidx.media3.common.Player.Listener {
                    override fun onPlaybackStateChanged(state:Int) { if(state==androidx.media3.common.Player.STATE_READY) ready.countDown() }
                    override fun onPlayerError(error:androidx.media3.common.PlaybackException){failed=true;ready.countDown()}
                })
                val data=androidx.media3.datasource.DataSource.Factory { PrivateDataSource({store.reader(token,id)},id) }
                player.setMediaSource(androidx.media3.exoplayer.source.ProgressiveMediaSource.Factory(data)
                    .createMediaSource(androidx.media3.common.MediaItem.fromUri("nuvia-private:/$id")))
                player.prepare()
            }
            try {
                assertTrue(ready.await(20,java.util.concurrent.TimeUnit.SECONDS));assertFalse(failed)
                instrumentation.runOnMainSync { player.seekTo(200);session.lock();player.stop() }
            } finally { instrumentation.runOnMainSync { player.release() } }
        } finally {source.delete()}
    }

    @Test fun compareShortLivedAndSessionReader() {
        val id=UUID.randomUUID()
        val source=File(host.cacheDir,alias)
        try {
            source.outputStream().use { out -> repeat(64){out.write(ByteArray(65536){i->i.toByte()})} }
            store.write(access,id,source,byteArrayOf(1))
            val buffer=ByteArray(65536)
            val start=SystemClock.elapsedRealtimeNanos()
            repeat(64){assertEquals(65536,store.readAt(access,id,it*65536L,buffer))}
            val middle=SystemClock.elapsedRealtimeNanos()
            val heap=Runtime.getRuntime()
            fun used()=heap.totalMemory()-heap.freeMemory()
            val before=used()
            var high=before
            store.reader(access,id).use {r->repeat(64){
                assertEquals(65536,r.readAt(it*65536L,buffer,0,buffer.size))
                high=maxOf(high,used())
            }}
            android.util.Log.i("NuviaVaultPerf","privateReadBytes=4194304 reopenNs=${middle-start} sessionNs=${SystemClock.elapsedRealtimeNanos()-middle} sampledHeapGrowthBytes=${high-before}")
        } finally {source.delete()}
    }
}
