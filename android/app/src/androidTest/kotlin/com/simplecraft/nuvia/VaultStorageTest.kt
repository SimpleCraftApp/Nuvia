package com.simplecraft.nuvia

import android.os.CancellationSignal
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.io.IOException
import java.security.KeyStore
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class VaultStorageTest {
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private val tag = UUID.randomUUID().toString()
    private val alias = "nuvia.test.storage.$tag"
    private val authAlias = "nuvia.test.auth.$tag"
    private val sandbox get() = File(context.noBackupFilesDir, "storage-test-$tag")
    private val home get() = File(sandbox, "vault")
    private val source get() = File(sandbox, "synthetic")
    private val id = UUID.randomUUID()
    private val meta = "IMG-test.webp/album/GPS".toByteArray()
    private val session = VaultSession()
    private val store get() = VaultStorage(home, session, alias)
    private fun grant(): VaultSession.StorageAccess {
        session.resume(0, false)
        assertTrue(session.grant(session.token()))
        return session.storageAccess()
    }

    @Before fun prepare() {
        assertTrue(sandbox.mkdir())
        source.writeBytes(ByteArray(VaultContainer.SEGMENT * 2 + 18) { (it % 197).toByte() })
    }
    @After fun clean() {
        val keys = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        for (name in listOf(alias, authAlias)) if (keys.containsAlias(name)) keys.deleteEntry(name)
        sandbox.deleteRecursively()
    }
    private fun fault(expected: VaultFault, action: () -> Unit) {
        assertEquals(expected, assertThrows(VaultFailure::class.java) { action() }.fault)
    }

    @Test fun vaultSeekPagesMatchOffsetForTiesAndEverySort() {
        val access = grant()
        val album = UUID.randomUUID()
        val child = UUID.randomUUID()
        val items = List(106) { i ->
            PrivateItem(UUID(0, i.toLong() + 1), album, if (i % 2 == 0) "Same" else "same",
                "image/jpeg", i.toLong() % 3, 0, i.toLong() % 4, state = "ready")
        }
        store.catalog(access) { catalog ->
            catalog.transaction {
                catalog.insert(PrivateItem(album, null, "Fixture", "album", 0, 0, 0, state = "ready"))
                catalog.insert(PrivateItem(child, album, "Z folder", "album", 0, 0, 0, state = "ready"))
                items.forEach(catalog::insert)
            }
            assertEquals(105, catalog.setFavorites(items.dropLast(1).map { it.id }, true))
        }
        val revision = store.catalog(access) { catalog ->
            for (sort in PrivateSort.entries) {
                fun page(offset: Int = 0, seek: VaultPageSeek? = null) =
                    catalog.browsePage(album, false, sort, offset, search = "same", favorites = true, seek = seek)
                val first = page()
                val second = page(seek = VaultPageSeek(first.items.last(), backwards = false))
                val third = page(seek = VaultPageSeek(second.items.last(), backwards = false))
                assertEquals(page(48), second)
                assertEquals(page(96), third)
                assertEquals(second, page(seek = VaultPageSeek(third.items.first(), backwards = true)))
                assertEquals(first, page(seek = VaultPageSeek(second.items.first(), backwards = true)))
                assertEquals(105, (first.items + second.items + third.items).map { it.id }.toSet().size)
                assertFalse(third.hasNext)
                assertEquals(child, catalog.browsePage(album, false, sort, 0,
                    includeChildAlbums = true).items.first().id)
            }
            catalog.browseRevision()
        }
        store.catalog(access) { catalog ->
            catalog.cache(items.first().id, ByteArray(8))
            assertEquals(revision, catalog.browseRevision())
            catalog.rename(album, "Changed")
        }
        store.catalog(access) { catalog -> assertEquals(revision + 1, catalog.browseRevision()) }
    }

    @Test fun sequentialImageThumbnailDecodesReturnTheirReaderSlot() {
        val access = grant()
        val bitmap = android.graphics.Bitmap.createBitmap(64, 64, android.graphics.Bitmap.Config.ARGB_8888)
        try {
            source.outputStream().use {
                assertTrue(bitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG, 90, it))
            }
        } finally {
            bitmap.recycle()
        }
        store.write(access, id, source, meta)
        val held = mutableListOf<PrivateReader>()
        try {
            repeat(7) { held.add(store.reader(access, id)) }
            repeat(12) {
                val decoded = PrivateDecoder.thumbnail(context, false, PhotoSize(32, 32)) {
                    store.reader(access, id)
                }
                requireNotNull(decoded).recycle()
            }
            store.reader(access, id).use {
                fault(VaultFault.BUSY) { store.reader(access, id).close() }
            }
        } finally {
            held.forEach(PrivateReader::close)
        }
    }

    @Test fun androidRoundTripSeekCredentialContinuityAndDeviceKeyLoss() {
        val records = AndroidVaultRecords(context, SecurityDomain.PRIVATE_VAULT, File(sandbox, "auth"), authAlias)
        val engine = VaultEngine(records, { VaultClock(1, 0) }, session)
        session.resume(0, false)
        val token = session.token()
        assertEquals(VaultOutcome.ACCEPTED, engine.setCredential(VaultMethod.PIN6, "903612".toCharArray(), token).outcome)
        assertTrue(session.grant(token))
        var access = session.storageAccess()
        val original = source.readBytes()
        store.write(access, id, source, meta)
        val before = File(home, "root.v1").readBytes()
        store.verify(access, id)
        assertArrayEquals(meta, store.metadata(access, id))
        val saved = File(home, "objects/$id/descriptor")
        assertFalse(String(saved.readBytes(), Charsets.ISO_8859_1).contains("IMG-test"))
        val reconstructed = ByteArray(original.size)
        val buffer = ByteArray(VaultContainer.BUFFER)
        var offset = 0
        while (offset < original.size) {
            val n = store.readAt(access, id, offset.toLong(), buffer)
            assertTrue(n > 0)
            buffer.copyInto(reconstructed, offset, 0, n)
            offset += n
        }
        assertArrayEquals(original, reconstructed)
        assertEquals(0, store.readAt(access, id, offset.toLong(), buffer))
        fault(VaultFault.INVALID_RANGE) { store.readAt(access, id, Long.MAX_VALUE, buffer) }
        fault(VaultFault.ALREADY_EXISTS) { store.write(access, id, source, meta) }
        assertEquals(VaultOutcome.ACCEPTED, engine.verify("903612".toCharArray(), token).outcome)
        assertEquals(VaultOutcome.ACCEPTED, engine.setCredential(VaultMethod.PATTERN, "0125".toCharArray(), token).outcome)
        session.lock()
        fault(VaultFault.LOCKED) { store.readAt(access, id, 0, buffer) }
        session.resume(2, false)
        assertEquals(VaultOutcome.WRONG, engine.verify("903612".toCharArray(), session.token()).outcome)
        assertEquals(VaultOutcome.ACCEPTED, engine.verify("0125".toCharArray(), session.token()).outcome)
        session.grant(session.token())
        fault(VaultFault.LOCKED) { store.metadata(access, id) }
        access = session.storageAccess()
        assertArrayEquals(before, File(home, "root.v1").readBytes())
        store.verify(access, id)
        KeyStore.getInstance("AndroidKeyStore").apply { load(null); deleteEntry(alias) }
        fault(VaultFault.KEY_UNAVAILABLE) { store.verify(access, id) }
        assertTrue(saved.exists())
        assertArrayEquals(original, source.readBytes())
    }

    @Test fun interruptedTransactionsAndConcurrentAccessNeverPublishPartialData() {
        val access = grant()
        val original = source.readBytes()
        fault(VaultFault.NO_SPACE) { VaultStorage(home, session, alias, available = { 0L }).write(access, id, source, meta) }
        for (phase in WritePhase.values()) {
            val interrupted = VaultStorage(home, session, alias, afterPhase = {
                if (phase == it) {
                    fault(VaultFault.BUSY) { store.recover(access) }
                    throw IOException("simulated I/O failure")
                }
            })
            fault(VaultFault.IO) { interrupted.write(access, id, source, meta) }
            fault(VaultFault.MISSING) { store.verify(access, id) }
        }
        val signal = CancellationSignal()
        val cancelled = VaultStorage(home, session, alias, afterPhase = { signal.cancel() })
        fault(VaultFault.CANCELLED) { cancelled.write(access, id, source, meta, signal) }
        val revoked = VaultStorage(home, session, alias, afterPhase = {
            if (it == WritePhase.VERIFIED) { session.pause(); session.lock() }
        })
        fault(VaultFault.LOCKED) { revoked.write(access, id, source, meta) }
        fault(VaultFault.LOCKED) { session.storageAccess() }
        val fresh = grant()
        val appLock = VaultSession(SecurityDomain.APP_LOCK)
        appLock.resume(0, false)
        appLock.grant(appLock.token())
        fault(VaultFault.LOCKED) { appLock.storageAccess() }
        fault(VaultFault.LOCKED) { store.recover(VaultSession.StorageAccess(appLock, appLock.token())) }
        store.write(fresh, id, source, meta)
        // Recreate filesystem states that a killed process can leave before directory publication.
        for (files in listOf(emptyList(), listOf("media"), listOf("media", "descriptor"))) {
            val pending = File(home, "staging/" + UUID.randomUUID())
            assertTrue(pending.mkdir())
            for (name in files) File(home, "objects/$id/$name").copyTo(File(pending, name))
            store.recover(fresh)
            assertFalse(pending.exists())
        }
        store.recover(fresh)
        store.verify(fresh, id)
        assertArrayEquals(original, source.readBytes())
    }

    @Test fun recoveryCannotRemoveAnActiveImportOrPromoteDamagedCommittedData() {
        val access = grant()
        val row = PrivateItem(id, null, "fixture", "image/jpeg", 1, 2, source.length())
        val importer = VaultStorage(home, session, alias, afterPhase = {
            if (it == WritePhase.VERIFIED) fault(VaultFault.BUSY) { store.recoverImports(access) }
        })
        source.inputStream().use { importer.importItem(access, row, it, CancellationSignal(), { _, _ -> }, {}) }
        assertEquals(row.copy(state = "ready"), store.catalog(access) { it.item(id) })
        store.reader(access, id).use { reader ->
            val scratch = ByteArray(8) { 7 }
            assertEquals(-1, reader.readAt(Long.MAX_VALUE, scratch, 0, 1))
            assertThrows(IOException::class.java) { reader.readAt(0, scratch, Int.MAX_VALUE, 2) }
            assertArrayEquals(ByteArray(8) { 7 }, scratch)
        }
        val pending = UUID.randomUUID()
        store.catalog(access) { it.insert(row.copy(id = pending)) }
        store.write(access, pending, source, meta)
        val descriptor = File(home, "objects/$pending/descriptor")
        descriptor.writeBytes(byteArrayOf(1))
        repeat(2) {
            assertThrows(VaultFailure::class.java) { store.recoverImports(access) }
            assertEquals("pending", store.catalog(access) { it.item(pending) }?.state)
            assertTrue(File(home, "objects/$pending/media").isFile)
        }
        store.verify(access, id)
    }

    @Test fun missingCatalogWithRemainingJournalIsPreserved() {
        val access = grant()
        store.catalog(access) { assertTrue(it.empty()) }
        val dir = File(home, "collection")
        assertTrue(File(dir, "index").delete())
        assertTrue(File(dir, "v1").delete())
        val journal = File(dir, "index-journal").apply { writeBytes(meta) }
        fault(VaultFault.CORRUPT) { store.catalog(access) { it.empty() } }
        assertArrayEquals(meta, journal.readBytes())
        assertFalse(File(dir, "index").exists())
    }

    @Test fun interruptedRootInstallRecoveryAndRepeatedReadsReleaseDescriptors() {
        val access = grant()
        store.write(access, id, source, meta)
        val record = File(home, "root.v1")
        val pending = File(home, "root.pending")
        // Missing committed hierarchy in a populated store must never trigger reinitialization.
        assertTrue(record.renameTo(pending))
        fault(VaultFault.KEY_UNAVAILABLE) { store.verify(access, id) }
        assertTrue(pending.renameTo(record))
        val bytes = record.readBytes()
        record.writeBytes(bytes.copyOf().apply { this[lastIndex] = (this[lastIndex].toInt() xor 1).toByte() })
        fault(VaultFault.KEY_UNAVAILABLE) { store.verify(access, id) }
        record.writeBytes(bytes)

        val buffer = ByteArray(512)
        for (i in 0 until 16) {
            assertEquals(buffer.size, store.readAt(access, id, i * 8192L, buffer))
            val descriptors = File("/proc/self/fd").listFiles() ?: error("Cannot inspect test descriptors")
            assertTrue(descriptors.none {
                runCatching { android.system.Os.readlink(it.path).startsWith(home.path + "/") }.getOrDefault(false)
            })
        }
        fault(VaultFault.MISSING) { store.write(access, UUID.randomUUID(), File(sandbox, "missing"), meta) }
    }

    @Test fun malformedRecordsBadRangesAndMissingFilesFailWithoutPlaintextDelivery() {
        val access = grant()
        store.write(access, id, source, meta)
        val descriptor = File(home, "objects/$id/descriptor")
        val bytes = descriptor.readBytes()
        for (i in listOf(0, 3, bytes.lastIndex)) {
            descriptor.writeBytes(bytes.copyOf().apply { this[i] = (this[i].toInt() xor 1).toByte() })
            fault(if (i == 3) VaultFault.UNSUPPORTED else VaultFault.CORRUPT) { store.metadata(access, id) }
        }
        descriptor.writeBytes(bytes)
        val media = File(home, "objects/$id/media")
        val sentinel = ByteArray(200) { 7 }
        java.io.RandomAccessFile(media, "rw").use {
            it.seek(VaultContainer.SEGMENT.toLong() - 1)
            val previous = it.read()
            it.seek(it.filePointer - 1)
            it.write(previous xor 1)
        }
        assertThrows(VaultFailure::class.java) { store.readAt(access, id, 0, sentinel) }
        assertArrayEquals(ByteArray(200) { 7 }, sentinel)
        assertTrue(media.delete())
        fault(VaultFault.CORRUPT) { store.verify(access, id) }
        assertTrue(descriptor.exists())
    }
}
