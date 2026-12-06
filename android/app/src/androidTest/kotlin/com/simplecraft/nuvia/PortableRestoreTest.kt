package com.simplecraft.nuvia

import android.os.CancellationSignal
import android.os.SystemClock
import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import java.io.IOException
import java.security.KeyStore
import java.security.MessageDigest
import java.util.UUID
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PortableRestoreTest {
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private val tag = UUID.randomUUID().toString()
    private val sandbox get() = File(context.noBackupFilesDir, "portable-test-$tag")
    private val pass = "disposable offline test phrase".toCharArray()
    private inner class Device(val name: String) {
        val home = File(sandbox, name)
        val alias = "nuvia.fixture.$tag.$name"
        val session = VaultSession().apply { resume(0, false); grant(token()) }
        val access = session.storageAccess()
        val store = VaultStorage(home, session, alias)
        fun <T> catalog(action: (VaultCatalog) -> T) = store.catalog(access, action)
        fun importFixture(v: PrivateItem, file: File, metadata: ByteArray) {
            catalog { it.insert(v.copy(state = "pending")) }
            store.write(access, v.id, file, metadata)
            catalog { it.mark(v.id, "pending", "ready") }
        }
        fun <T> portable(signal: CancellationSignal = CancellationSignal(), work: (VaultBackupFiles) -> T) =
            store.portable(access, signal, work)
    }
    private val source by lazy { Device("source") }
    private val target by lazy { Device("target") }
    private val backup get() = File(sandbox, "transfer.nvb")
    @Before fun prepare() { assertTrue(sandbox.mkdir()) }
    @After fun finish() {
        pass.fill('\u0000')
        val keys = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        for (device in listOf(source,target)) if (keys.containsAlias(device.alias)) keys.deleteEntry(device.alias)
        sandbox.deleteRecursively()
    }

    @Test fun vaultCreationRejectsDifferentValidCiphertextWithTheSameManifest() {
        source.catalog { it.create("Synthetic album", null) }
        val key = BackupRecoveryKey.generate()
        try {
            val error = assertThrows(VaultFailure::class.java) {
                source.portable { files ->
                    files.create(key, backup::outputStream, {
                        val manifest = files.verify(key, backup::inputStream)
                        val substituted = java.io.ByteArrayOutputStream()
                        PortableBackup.write(substituted, key, manifest, unlock = BackupUnlock.RECOVERY_KEY) { _, _ ->
                            error("Synthetic archive should contain only an album")
                        }
                        substituted.toByteArray().inputStream()
                    }, BackupUnlock.RECOVERY_KEY) {}
                }
            }
            assertEquals(VaultFault.IO, error.fault)
            assertEquals("Saved Vault archive differs from the archive written", error.cause?.message)
            assertEquals(0L, source.catalog { it.backupStatus() }.first)
        } finally { key.fill('\u0000') }
    }

    @Test fun legacyNvb1RestoresToSimpleCraftVault() = restoreLegacy(BackupUnlock.PASSPHRASE)

    @Test fun legacyNvb2RestoresToSimpleCraftVault() = restoreLegacy(BackupUnlock.RECOVERY_KEY)

    private fun restoreLegacy(unlock: BackupUnlock) {
        assertEquals("com.simplecraft.nuvia", context.packageName)
        val assets = InstrumentationRegistry.getInstrumentation().context.assets
        val key = if (unlock == BackupUnlock.PASSPHRASE) "Nuvia fixture password 55".toCharArray()
        else assets.open("identity-v55/recovery.txt").bufferedReader().use { it.readText().trim().toCharArray() }
        try {
            assertTrue(target.catalog { it.empty() })
            val archive = { assets.open("identity-v55/vault-v${unlock.version}.nvb") }
            val restored = target.portable { it.restore(key, archive) {} }
            assertEquals(unlock.version, restored.version)
            val album = restored.rows.single { it.album }
            val item = restored.rows.single { !it.album }
            assertEquals("Sample Vault album", album.name)
            assertEquals(album.id, item.parent)
            assertEquals(restored.rows.toSet(), target.catalog { it.backupRows().toSet() })
            val expected = "synthetic-media-v55".toByteArray()
            target.store.reader(target.access, item.id).use { reader ->
                val bytes = ByteArray(expected.size)
                assertEquals(bytes.size, reader.readAt(0L, bytes, 0, bytes.size))
                assertArrayEquals(expected, bytes)
            }
        } finally {
            key.fill('\u0000')
        }
    }

    @Test fun recoveryKeyRestoresOnAnIndependentlyInitializedVault() {
        val backup = File(sandbox, "keyed.nvb")
        val media = File(sandbox, "keyed-source").apply { writeBytes(ByteArray(4200) { (it % 193).toByte() }) }
        val album = source.catalog { it.create("Trip", null) }
        val item = PrivateItem(UUID.randomUUID(), album, "sample.jpg", "image/jpeg", 1, 1, media.length())
        source.importFixture(item, media, byteArrayOf(7, 2))
        source.catalog { it.favorite(listOf(item.id)); it.cover(item.id) }
        val key = BackupRecoveryKey.generate()
        val wrong = BackupRecoveryKey.generate()
        try {
            val exported = source.portable { it.create(key, backup::outputStream, backup::inputStream, BackupUnlock.RECOVERY_KEY) {} }
            assertEquals(2, exported.version)
            assertThrows(Exception::class.java) { target.portable { it.restore(wrong, backup::inputStream) {} } }
            assertTrue(target.catalog { it.empty() })
            val restored = target.portable { it.restore(key, backup::inputStream) {} }
            assertEquals(exported.rows, restored.rows)
            assertArrayEquals(byteArrayOf(7, 2), target.store.metadata(target.access, item.id))
            target.store.reader(target.access, item.id).use { reader ->
                val bytes = ByteArray(media.length().toInt())
                assertEquals(bytes.size, reader.readAt(0L, bytes, 0, bytes.size))
                assertArrayEquals(media.readBytes(), bytes)
            }
            assertFalse(File(source.home, "root.v1").readBytes().contentEquals(File(target.home, "root.v1").readBytes()))
        } finally {
            key.fill('\u0000')
            wrong.fill('\u0000')
        }
    }

    @Test fun portableMediaUsesNewDeviceKeysAndRestoresExactCatalogAndBytes() {
        val parent = source.catalog { it.create("Trip", null) }
        val child = source.catalog { it.create("Photos", parent) }
        source.catalog { it.create("Photos", null) }
        val buffer = ByteArray(VaultContainer.BUFFER) { (it % 193).toByte() }
        val marker = "fixture-private-media-only".toByteArray()
        marker.copyInto(buffer)
        val length = 8L * 1024 * 1024
        for ((mime, blocks) in listOf("image/jpeg" to 1, "video/mp4" to (length / buffer.size).toInt())) {
            val sample = File(sandbox, "synthetic-input")
            sample.outputStream().use { out -> repeat(blocks) { out.write(buffer) } }
            val v = PrivateItem(UUID.randomUUID(), child, "holiday", mime, 5, 9, sample.length(), 90, 60,
                if (mime.startsWith("video")) 123 else 0, state = "ready", orientation = 6)
            source.importFixture(v, sample, marker)
            source.catalog { it.favorite(listOf(v.id)); it.cover(v.id) }
            assertTrue(sample.delete())
        }
        val runtime = Runtime.getRuntime()
        fun heap() = runtime.totalMemory() - runtime.freeMemory()
        val before = heap()
        var high = before
        fun sample(@Suppress("UNUSED_PARAMETER") message: BackupProgress) { high = maxOf(high, heap()) }
        val start = SystemClock.elapsedRealtimeNanos()
        val m = source.portable { it.create(pass, backup::outputStream, backup::inputStream, ::sample) }
        val written = SystemClock.elapsedRealtimeNanos()
        val restored = target.portable { it.restore(pass, backup::inputStream, ::sample) }
        val end = SystemClock.elapsedRealtimeNanos()
        assertEquals(m, restored)
        assertEquals(source.catalog { it.backupRows() }, target.catalog { it.backupRows() })
        assertFalse(source.catalog { it.backupStatus() }.second)
        for (v in m.rows.filterNot { it.album }) {
            assertArrayEquals(marker, target.store.metadata(target.access, v.id))
            target.store.reader(target.access, v.id).use { reader ->
                var offset = 0L
                val read = ByteArray(buffer.size)
                while (offset < v.bytes) {
                    val n = reader.readAt(offset, read, 0, read.size)
                    assertEquals(read.size, n)
                    assertArrayEquals(buffer, read)
                    offset += n
                }
            }
        }
        assertFalse(File(source.home, "root.v1").readBytes().contentEquals(File(target.home,"root.v1").readBytes()))
        val restoredSize = target.home.walkTopDown().filter { it.isFile }.sumOf { it.length() }
        val clearBytes = m.rows.sumOf { it.bytes }
        Log.i("NuviaVaultPerf", "portableBytes=$clearBytes archiveBytes=${backup.length()} storedBytes=$restoredSize " +
            "createAndVerifyNs=${written-start} restoreNs=${end-written} sampledHeapGrowthBytes=${high-before}")
        // Scan every persisted fixture file in bounded blocks, including overlapping marker boundaries.
        val window = ByteArray(65536 + marker.size)
        for (file in sandbox.walkTopDown().filter { it.isFile }) file.inputStream().use { input ->
            var carry = 0
            while (true) {
                val n = input.read(window, carry, 65536)
                if (n < 0) break
                val filled = carry + n
                for (i in 0..filled-marker.size) if (window[i] == marker[0]) {
                    assertFalse(marker.indices.all { j -> window[i+j] == marker[j] })
                }
                carry = minOf(marker.size-1, filled)
                window.copyInto(window, 0, filled-carry, filled)
            }
        }
        source.catalog { it.rename(child, "Changed") }
        assertTrue(source.catalog { it.backupStatus() }.second)
        assertThrows(BackupProblem::class.java) { target.portable { it.restore(pass, backup::inputStream) {} } }
        assertEquals(restored.rows, target.catalog { it.backupRows() })
    }

    @Test fun checkingDoesNotPublishOrCreateHistoryAndRepeatedContentRemainsDistinct() {
        val fixture = File(sandbox, "repeat").apply { writeBytes(ByteArray(4096) { 7 }) }
        val album = source.catalog { it.create("Fixture album", null) }
        val ids = List(2) { UUID.randomUUID() }
        for (id in ids) {
            source.importFixture(PrivateItem(id, album, id.toString(), "image/jpeg", 1, 1, fixture.length()),
                fixture, byteArrayOf(1))
        }
        source.portable { it.create(pass, backup::outputStream, backup::inputStream) {} }
        val history = target.catalog { it.backupStatus() }
        val checked = target.portable { it.verify(pass, backup::inputStream) }
        assertEquals(2, checked.media)
        assertEquals(1, checked.albums)
        assertEquals(1, checked.duplicateMedia)
        assertTrue(target.catalog { it.backupRows() }.isEmpty())
        assertEquals(history, target.catalog { it.backupStatus() })

        val restored = target.portable { it.restore(pass, backup::inputStream) {} }
        assertEquals(checked.media, restored.media)
        assertEquals(checked.albums, restored.albums)
        val after = target.catalog { it.backupRows() }
        assertEquals(ids.toSet(), after.filterNot { it.album }.map { it.id }.toSet())
        assertThrows(BackupProblem::class.java) { target.portable { it.requireRestoreDestination() } }
        assertEquals(after, target.catalog { it.backupRows() })
    }

    @Test fun badPassphraseCancellationLowSpaceAndMissingDestinationCannotPublish() {
        val media = File(sandbox, "fixture").apply { writeBytes(ByteArray(100_000) { 42 }) }
        val id = UUID.randomUUID()
        source.importFixture(PrivateItem(id, null, "item", "video/mp4", 1, 1, media.length()), media, byteArrayOf(1))
        val cancelled = CancellationSignal()
        assertThrows(Exception::class.java) {
            source.portable(cancelled) { f -> f.create(pass, backup::outputStream, backup::inputStream) { cancelled.cancel() } }
        }
        assertThrows(Exception::class.java) {
            source.portable { it.create(pass, backup::outputStream, { throw IOException("provider revoked") }) {} }
        }
        assertEquals(0L, source.catalog { it.backupStatus() }.first)
        source.portable { it.create(pass, backup::outputStream, backup::inputStream) {} }
        assertThrows(Exception::class.java) {
            target.portable { it.restore("wrong".toCharArray(), backup::inputStream) {} }
        }
        val stop = CancellationSignal()
        assertThrows(Exception::class.java) {
            target.portable(stop) { b -> b.restore(pass, backup::inputStream) { stop.cancel() } }
        }
        assertTrue(target.catalog { it.empty() })
        val low = VaultStorage(target.home, target.session, target.alias, available = { 0L })
        assertEquals(VaultFault.NO_SPACE, assertThrows(VaultFailure::class.java) {
            low.portable(target.access, CancellationSignal()) { it.restore(pass, backup::inputStream) {} }
        }.fault)
        java.io.RandomAccessFile(backup, "rw").use { it.setLength(it.length()-1) }
        assertThrows(Exception::class.java) { target.portable { it.restore(pass, backup::inputStream) {} } }
        assertTrue(target.catalog { it.empty() })
        assertFalse(File(target.home, VaultBackupFiles.JOURNAL).exists())
        assertEquals(id, source.catalog { it.backupRows().single().id })
        source.store.verify(source.access, id)
    }

    @Test fun revocationDuringCreateAndRestoreLeavesCommittedVaultIntact() {
        val fixture = File(sandbox, "fixture").apply { writeBytes(ByteArray(65539) { 17 }) }
        val item = PrivateItem(UUID.randomUUID(), null, "sample", "image/jpeg", 1, 2, fixture.length())
        source.importFixture(item, fixture, byteArrayOf(3))
        assertThrows(VaultFailure::class.java) {
            source.portable { files -> files.create(pass, backup::outputStream, backup::inputStream) { source.session.pause() } }
        }
        source.session.resume(0, false)
        source.session.grant(source.session.token())
        val reopened = source.session.storageAccess()
        assertEquals(0L, source.store.catalog(reopened) { it.backupStatus().first })
        source.store.portable(reopened, CancellationSignal()) { it.create(pass, backup::outputStream, backup::inputStream) {} }
        assertThrows(VaultFailure::class.java) {
            target.portable { files -> files.restore(pass, backup::inputStream) { target.session.pause() } }
        }
        target.session.resume(0, false)
        target.session.grant(target.session.token())
        assertTrue(target.store.catalog(target.session.storageAccess()) { it.empty() })
        source.store.verify(reopened, item.id)
    }

    @Test fun interruptedPublicationCleansOnlyOwnedUncommittedObjects() {
        val stored = File(sandbox, "fixture").apply { writeBytes(byteArrayOf(1, 2, 3)) }
        val committed = UUID.randomUUID()
        val abandoned = UUID.randomUUID()
        val unrelated = UUID.randomUUID()
        target.importFixture(PrivateItem(committed, null, "existing", "image/jpeg", 1, 1, 3), stored, byteArrayOf())
        listOf(abandoned, unrelated).forEach { target.store.write(target.access, it, stored, byteArrayOf()) }
        val journal = File(target.home, VaultBackupFiles.JOURNAL).apply { mkdir() }
        for (id in listOf(committed, abandoned, unrelated)) {
            val claim = MessageDigest.getInstance("SHA-256").digest(id.toString().toByteArray())
            File(journal, "$id.claim").writeBytes(claim)
            if (id != unrelated) File(target.home, "objects/$id/restore-owner").writeBytes(claim)
        }
        target.store.verify(target.access, committed)
        target.store.verify(target.access, unrelated)
        assertFalse(File(target.home, "objects/$abandoned").exists())
        assertFalse(journal.exists())
    }

    @Test fun refusesNonemptyAndUnverifiableDestinationsWithoutAlteringPriorBytes() {
        val flags = android.os.ParcelFileDescriptor.MODE_READ_WRITE
        val saved = "synthetic previous backup".toByteArray()
        backup.writeBytes(saved)
        assertThrows(BackupProblem::class.java) {
            emptyBackupOutput(android.os.ParcelFileDescriptor.open(backup, flags)).close()
        }
        assertArrayEquals(saved, backup.readBytes())
        val pipe = android.os.ParcelFileDescriptor.createPipe()
        pipe[0].use { assertThrows(BackupProblem::class.java) { emptyBackupOutput(pipe[1]).close() } }
        val fresh = File(sandbox, "new-document").apply { createNewFile() }
        emptyBackupOutput(android.os.ParcelFileDescriptor.open(fresh, flags)).use { it.write(saved) }
        assertArrayEquals(saved, fresh.readBytes())
    }

    @Test fun orphanedCiphertextStopsBackupBeforeOpeningDestination() {
        val orphan = UUID.randomUUID()
        val fixture = File(sandbox, "fixture").apply { writeBytes(byteArrayOf(1, 2, 3)) }
        source.catalog { assertTrue(it.empty()) }
        source.store.write(source.access, orphan, fixture, byteArrayOf(1))
        var opened = false
        assertThrows(BackupProblem::class.java) {
            source.portable { it.create(pass, { opened = true; backup.outputStream() }, backup::inputStream) {} }
        }
        assertFalse(opened)
        assertFalse(backup.exists())
        assertEquals(0L, source.catalog { it.backupStatus() }.first)
        source.store.verify(source.access, orphan)
    }

    @Test fun recordKdfCostForSyntheticPassphrase() {
        val begin = SystemClock.elapsedRealtimeNanos()
        val spec = javax.crypto.spec.PBEKeySpec(pass, ByteArray(16) { 7 }, PortableBackup.ROUNDS, 256)
        try {
            javax.crypto.SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded.fill(0)
        } finally { spec.clearPassword() }
        Log.i("NuviaVaultPerf", "portableKdfIterations=${PortableBackup.ROUNDS} elapsedNs=${SystemClock.elapsedRealtimeNanos()-begin}")
    }
}
