package com.simplecraft.nuvia

import android.os.CancellationSignal
import android.os.Looper
import android.system.ErrnoException
import android.system.Os
import android.system.OsConstants
import java.io.File
import java.io.FileInputStream
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.channels.OverlappingFileLockException
import java.nio.file.Files
import java.nio.file.LinkOption.NOFOLLOW_LINKS
import java.nio.file.StandardCopyOption.ATOMIC_MOVE
import java.security.GeneralSecurityException
import java.util.UUID
import java.util.concurrent.Semaphore

/** Native worker-thread interface. Only opaque object IDs can address stored data. */
internal enum class WritePhase { MEDIA_SYNCED, DESCRIPTOR_SYNCED, VERIFIED }

internal class VaultStorage(
    private val home: File,
    private val session: VaultSession,
    alias: String,
    private val available: (File) -> Long = { it.usableSpace },
    private val afterPhase: (WritePhase) -> Unit = {}
) {
    private val root = VaultRoot(home, alias)
    private companion object {
        // Avoid opening competing descriptors for the same POSIX lock in this process.
        val capacity = Semaphore(1)
    }
    private val objects = File(home, "objects")
    private val staging = File(home, "staging")

    private inner class Operation(val access: VaultSession.StorageAccess, val cancel: CancellationSignal) {
        fun check() = publish { Unit }
        fun <T> publish(action: () -> T): T = session.withStorageAccess(access) {
            if (cancel.isCanceled || Thread.currentThread().isInterrupted) throw VaultFailure(VaultFault.CANCELLED)
            action()
        }
    }

    /** Caller supplies a fresh random transaction/object UUID and a regular, read-only source.
     * Reusing an already committed ID reports ALREADY_EXISTS, including after a lost acknowledgement. */
    fun write(access: VaultSession.StorageAccess, id: UUID, source: File, metadata: ByteArray,
              cancel: CancellationSignal = CancellationSignal()) = run(access, cancel) { op ->
        withRegularSource(source) { writeStream(op, id, it, metadata) }
    }

    fun writeDescriptorSource(access: VaultSession.StorageAccess, id: UUID, input: FileInputStream,
                              metadata: ByteArray, cancel: CancellationSignal,
                              progress: (Long, Long) -> Unit = { _, _ -> }) = run(access, cancel) { op ->
        if (input.channel.position() != 0L) throw VaultFailure(VaultFault.UNSUPPORTED)
        writeStream(op, id, input, metadata, progress)
    }

    /** Keep the pending row, object publication and ready transition under the same vault lock. */
    fun importItem(access: VaultSession.StorageAccess, row: PrivateItem, input: FileInputStream,
                   cancel: CancellationSignal, progress: (Long, Long) -> Unit, recheckSource: () -> Unit) =
        run(access, cancel) { op ->
            require(!row.album && row.state == "pending" && input.channel.position() == 0L)
            if (row.bytes != Os.fstat(input.fd).st_size) throw VaultFailure(VaultFault.SOURCE_CHANGED)
            withRoot(op, true) { master ->
                VaultCatalog.open(home, master, op::check) { commit -> op.publish(commit) }.use { db ->
                    db.insert(row)
                    writeStream(op, row.id, input, byteArrayOf(1), progress, recheckSource)
                    try {
                        db.mark(row.id, "pending", "ready")
                    } catch (failure: Exception) {
                        // The verified bundle is already published and recovery owns the pending row.
                        throw VaultFailure(VaultFault.COMMIT_UNCERTAIN, failure)
                    }
                }
            }
        }

    private fun writeStream(op: Operation, id: UUID, input: FileInputStream, metadata: ByteArray,
                            progress: (Long, Long) -> Unit = { _, _ -> }, recheckSource: () -> Unit = {}) {
        if (metadata.size > VaultContainer.MAX_METADATA) throw VaultFailure(VaultFault.INVALID_RANGE)
        val final = File(objects, id.toString())
        if (final.exists()) throw VaultFailure(VaultFault.ALREADY_EXISTS)
        val stat = Os.fstat(input.fd)
        val length = stat.st_size
        if (!OsConstants.S_ISREG(stat.st_mode) || length !in 0..VaultContainer.MAX_LENGTH) {
            throw VaultFailure(VaultFault.INVALID_RANGE)
        }
        withRoot(op, true) { master ->
            val cipher = VaultContainer.stream(master, id)
            if (available(home) < cipher.expectedCiphertextSize(length) + metadata.size + 16384L) {
                throw VaultFailure(VaultFault.NO_SPACE)
            }
            directory(objects)
            directory(staging)
            val stage = File(staging, id.toString())
            if (stage.exists()) throw VaultFailure(VaultFault.BUSY)
            directory(stage)
            var published = false
            try {
                val media = File(stage, "media")
                val record = File(stage, "descriptor")
                val aad = VaultContainer.aad(id, length)
                var nextUpdate = 0L
                val hash = VaultContainer.write(media, input, length, cipher, aad) {
                    op.check()
                    val at = input.channel.position()
                    if (at >= nextUpdate) { progress(at,length); nextUpdate = at + 1048576L }
                }
                progress(length,length)
                VaultContainer.Descriptor(length, hash, metadata.copyOf()).use { original ->
                    afterPhase(WritePhase.MEDIA_SYNCED)
                    op.check()
                    VaultContainer.writeDescriptor(record, master, id, original)
                    afterPhase(WritePhase.DESCRIPTOR_SYNCED)
                    op.check()
                    VaultContainer.descriptor(record, master, id).use { saved ->
                        if (saved.length != length || !saved.digest.contentEquals(hash) ||
                            !saved.metadata.contentEquals(original.metadata)) throw VaultFailure(VaultFault.CORRUPT)
                        VaultContainer.verify(media, cipher, aad, saved, op::check)
                    }
                }
                val last = Os.fstat(input.fd)
                if (last.st_size != length || last.st_mtim != stat.st_mtim || last.st_ctim != stat.st_ctim)
                    throw VaultFailure(VaultFault.SOURCE_CHANGED)
                recheckSource()
                afterPhase(WritePhase.VERIFIED)
                syncDirectory(stage)
                op.publish {
                    Files.move(stage.toPath(), final.toPath(), ATOMIC_MOVE)
                    published = true
                }
                try {
                    syncDirectory(objects)
                    syncDirectory(staging)
                } catch (failure: Exception) {
                    throw VaultFailure(VaultFault.COMMIT_UNCERTAIN, failure)
                }
            } finally {
                // Only the uncommitted directory belongs to this cleanup. Recovery retries failed cleanup.
                if (!published) runCatching { discard(stage) }
            }
        }
    }

    /** Copies at most 64 KiB into a caller-owned native buffer. The caller clears consumed bytes. */
    fun readAt(access: VaultSession.StorageAccess, id: UUID, offset: Long, destination: ByteArray,
               cancel: CancellationSignal = CancellationSignal()): Int = run(access, cancel) { op ->
        if (offset < 0 || destination.size > VaultContainer.BUFFER) throw VaultFailure(VaultFault.INVALID_RANGE)
        withDescriptor(op, id) { master, item, descriptor ->
            if (offset > descriptor.length) throw VaultFailure(VaultFault.INVALID_RANGE)
            val cipher = VaultContainer.stream(master, id)
            val media = File(item, "media")
            VaultContainer.sizeCheck(media, cipher, descriptor.length)
            val n = minOf(destination.size.toLong(), descriptor.length - offset).toInt()
            val aad = VaultContainer.aad(id, descriptor.length)
            if (descriptor.length == 0L) VaultContainer.verify(media, cipher, aad, descriptor, op::check)
            val scratch = ByteArray(n)
            try {
                if (n > 0) FileInputStream(media).use { file ->
                    cipher.newSeekableDecryptingChannel(file.channel, aad).use { channel ->
                        channel.position(offset)
                        val buffer = ByteBuffer.wrap(scratch)
                        while (buffer.hasRemaining()) {
                            op.check()
                            if (channel.read(buffer) <= 0) throw VaultFailure(VaultFault.CORRUPT)
                        }
                    }
                }
                op.publish { scratch.copyInto(destination); n }
            } finally { scratch.fill(0) }
        }
    }

    fun metadata(access: VaultSession.StorageAccess, id: UUID): ByteArray = run(access, CancellationSignal()) { op ->
        withDescriptor(op, id) { master, item, descriptor ->
            VaultContainer.sizeCheck(File(item, "media"), VaultContainer.stream(master, id), descriptor.length)
            op.publish { descriptor.metadata.copyOf() }
        }
    }

    fun verify(access: VaultSession.StorageAccess, id: UUID, cancel: CancellationSignal = CancellationSignal()) =
        run(access, cancel) { op ->
            withDescriptor(op, id) { master, item, descriptor ->
                VaultContainer.verify(File(item, "media"), VaultContainer.stream(master, id),
                    VaultContainer.aad(id, descriptor.length), descriptor, op::check)
                op.check()
            }
        }

    /** Sweep only recognizable unpublished bundles. Unknown or damaged committed data is preserved. */
    fun recover(access: VaultSession.StorageAccess, cancel: CancellationSignal = CancellationSignal()) =
        run(access, cancel) { op ->
            if (staging.isDirectory) withRoot(op, false) { sweepStaging(op) }
        }

    private fun sweepStaging(op: Operation) {
        Files.newDirectoryStream(staging.toPath()).use { dirs ->
            for (path in dirs) {
                op.check()
                val name = path.fileName.toString()
                if (runCatching { UUID.fromString(name).toString() }.getOrNull() == name &&
                    Files.isDirectory(path, NOFOLLOW_LINKS)) discard(path.toFile())
            }
        }
        syncDirectory(staging)
    }

    fun recoverImports(access: VaultSession.StorageAccess) = openCollection(access) { }

    /** Recover pending entries and read the first page with one authenticated catalog open. */
    fun <T> openCollection(access: VaultSession.StorageAccess, action: (VaultCatalog) -> T): T =
        run(access, CancellationSignal()) { op ->
            val rootTiming = VaultTiming.start()
            withRoot(op, true) { master ->
                rootTiming?.finish(VaultStage.COLLECTION_KEYSTORE)
                val catalogTiming = VaultTiming.start()
                VaultCatalog.open(home, master, op::check) { commit -> op.publish(commit) }.use { db ->
                    catalogTiming?.finish(VaultStage.CATALOG_OPEN)
                    val recoveryTiming = VaultTiming.start()
                    if (staging.isDirectory) sweepStaging(op)
                    while (true) {
                        op.check()
                        val row = db.outstanding() ?: break
                        val bundle = File(objects, row.id.toString())
                        if (row.state == "deleting") {
                            deleteTombstone(op, db, row.id)
                        } else if (Files.notExists(bundle.toPath(), NOFOLLOW_LINKS)) {
                            db.removePending(row.id)
                        } else {
                            VaultContainer.descriptor(File(bundle, "descriptor"), master, row.id).use { d ->
                                if (row.bytes != d.length) throw VaultFailure(VaultFault.CORRUPT)
                                VaultContainer.verify(File(bundle, "media"), VaultContainer.stream(master, row.id),
                                    VaultContainer.aad(row.id, d.length), d, op::check)
                            }
                            db.mark(row.id, "pending", "ready")
                        }
                    }
                    recoveryTiming?.finish(VaultStage.CATALOG_RECOVERY)
                    val pageTiming = VaultTiming.start()
                    val result = action(db)
                    op.check()
                    pageTiming?.finish(VaultStage.FIRST_PAGE)
                    result
                }
            }
        }

    private fun <T> withRegularSource(source: File, action: (FileInputStream) -> T): T {
        // A stale path could become a FIFO. Nonblocking open allows fstat to reject it safely.
        val fd = Os.open(source.path, OsConstants.O_RDONLY or OsConstants.O_NONBLOCK or
            OsConstants.O_NOFOLLOW or OsConstants.O_CLOEXEC, 0)
        try {
            // FileInputStream(FileDescriptor) borrows its descriptor on Android.
            return FileInputStream(fd).use(action)
        } finally { Os.close(fd) }
    }

    fun <T> catalog(access: VaultSession.StorageAccess, action: (VaultCatalog) -> T): T =
        catalog(access, CancellationSignal(), 0, action)

    fun <T> catalog(access: VaultSession.StorageAccess, cancel: CancellationSignal, waitMillis: Long,
                    action: (VaultCatalog) -> T): T =
        run(access, cancel, waitMillis) { op ->
            withRoot(op, true) { master ->
                VaultCatalog.open(home, master, op::check) { commit -> op.publish(commit) }.use { db ->
                    val result = action(db)
                    op.check()
                    result
                }
            }
        }

    fun <T> portable(access: VaultSession.StorageAccess, cancel: CancellationSignal,
                     action: (VaultBackupFiles) -> T): T = run(access, cancel) { op ->
        withRoot(op, true) { master ->
            VaultCatalog.open(home, master, op::check) { commit -> op.publish(commit) }.use { db ->
                val backup = VaultBackupFiles(home, master, db, op::check, available)
                try { action(backup) } catch (failure: Exception) {
                    if (File(home, VaultBackupFiles.JOURNAL).exists()) {
                        try { op.check(); backup.recover() } catch (cleanup: Exception) { failure.addSuppressed(cleanup) }
                    }
                    throw failure
                }
            }
        }
    }

    fun reader(access: VaultSession.StorageAccess, id: UUID, cancel: CancellationSignal = CancellationSignal(),
               waitMillis: Long = 0): PrivateReader = run(access, cancel, waitMillis) { op ->
        withDescriptor(op, id) { master, item, d ->
            val media = File(item, "media")
            val cipher = VaultContainer.stream(master, id)
            VaultContainer.sizeCheck(media, cipher, d.length)
            val file = FileInputStream(media)
            try {
                val channel = cipher.newSeekableDecryptingChannel(file.channel, VaultContainer.aad(id, d.length))
                PrivateReader(channel, d.length, d.digest.copyOf(), session, access)
            } catch (failure: Throwable) { file.close(); throw failure }
        }
    }

    /**
     * Called after a byte-verified public export has been published. Recheck the
     * item under the storage lock before marking it. Once marked, the ordinary
     * deletion recovery path can finish cleanup after interruption or relock.
     */
    fun removeMovedItem(access: VaultSession.StorageAccess, expected: PrivateItem, cancel: CancellationSignal) =
        run(access, cancel, waitMillis = 750) { op ->
            withRoot(op, false) { master ->
                VaultCatalog.open(home, master, op::check) { commit -> op.publish(commit) }.use { db ->
                    if (db.item(expected.id) != expected) throw VaultFailure(VaultFault.SOURCE_CHANGED)
                    db.mark(expected.id, "ready", "deleting")
                    deleteTombstone(op, db, expected.id)
                }
            }
        }

    /** Called only for a previously confirmed catalog tombstone. Repeatable after partial unlink. */
    fun finishDeletion(access: VaultSession.StorageAccess, id: UUID) = run(access, CancellationSignal()) { op ->
        withRoot(op, false) { master ->
            VaultCatalog.open(home, master, op::check) { commit -> op.publish(commit) }.use { db ->
                deleteTombstone(op, db, id)
            }
        }
    }

    private fun deleteTombstone(op: Operation, db: VaultCatalog, id: UUID) {
        check(db.item(id)?.state == "deleting")
        val item = File(objects, id.toString())
        if (!Files.notExists(item.toPath(), NOFOLLOW_LINKS)) {
            op.publish { discard(item) }
            syncDirectory(objects)
        }
        db.removeTombstone(id)
    }

    private fun discard(dir: File) {
        for (name in listOf("media", "descriptor")) Files.deleteIfExists(File(dir, name).toPath())
        Files.deleteIfExists(dir.toPath())
    }

    private fun <T> withDescriptor(op: Operation, id: UUID, action: (ByteArray, File, VaultContainer.Descriptor) -> T): T {
        val item = File(objects, id.toString())
        if (!item.isDirectory) throw VaultFailure(VaultFault.MISSING)
        return withRoot(op, false) { master ->
            VaultContainer.descriptor(File(item, "descriptor"), master, id).use { descriptor ->
                op.check()
                action(master, item, descriptor)
            }
        }
    }

    private fun <T> withRoot(op: Operation, create: Boolean, action: (ByteArray) -> T): T {
        op.check()
        val bytes = root.load(create)
        return try { op.check(); action(bytes) } finally { bytes.fill(0) }
    }

    private fun awaitStorage(op: Operation, waitMillis: Long): Boolean {
        if (waitMillis == 0L) return capacity.tryAcquire()
        val deadline = android.os.SystemClock.elapsedRealtime() + waitMillis
        try {
            while (true) {
                op.check()
                val left = deadline - android.os.SystemClock.elapsedRealtime()
                if (left <= 0L) return false
                if (capacity.tryAcquire(minOf(left, 15L), java.util.concurrent.TimeUnit.MILLISECONDS)) return true
            }
        } catch (e: InterruptedException) {
            Thread.currentThread().interrupt()
            throw VaultFailure(VaultFault.CANCELLED, e)
        }
    }

    private fun <T> run(access: VaultSession.StorageAccess, cancel: CancellationSignal, waitMillis: Long = 0,
                        action: (Operation) -> T): T {
        val op = Operation(access, cancel)
        op.check()
        check(Looper.myLooper() != Looper.getMainLooper()) { "Vault I/O requires a worker thread" }
        val admitted = if (waitMillis > 0) VaultTiming.measure(VaultStage.STORAGE_WAIT) { awaitStorage(op, waitMillis) }
            else capacity.tryAcquire()
        if (!admitted) throw VaultFailure(VaultFault.BUSY, storageLockBusy = true)
        val hold = VaultTiming.start()
        val memory = MemoryTelemetry.open(MemoryResource.VAULT_STORAGE_OPERATION)
        try {
            directory(home)
            // Also serialize separate store instances/processes. Process death releases the OS lock.
            RandomAccessFile(File(home, "operation.lock"), "rw").use { lockFile ->
                val lock = lockFile.channel.tryLock()
                    ?: throw VaultFailure(VaultFault.BUSY, storageLockBusy = true)
                lock.use {
                    op.check()
                    if (File(home, VaultBackupFiles.JOURNAL).exists()) withRoot(op, false) { master ->
                        VaultCatalog.open(home, master, op::check) { commit -> op.publish(commit) }.use { db ->
                            VaultBackupFiles(home, master, db, op::check, available).recover()
                        }
                    }
                    return action(op)
                }
            }
        } catch (failure: VaultFailure) {
            throw failure
        } catch (failure: BackupProblem) {
            throw failure
        } catch (failure: OverlappingFileLockException) {
            throw VaultFailure(VaultFault.BUSY, failure, storageLockBusy = true)
        } catch (failure: SecurityException) {
            throw VaultFailure(VaultFault.ACCESS_DENIED, failure)
        } catch (failure: GeneralSecurityException) {
            throw VaultFailure(VaultFault.CORRUPT, failure)
        } catch (failure: Exception) {
            val causes = generateSequence<Throwable>(failure) { it.cause }
            val fault = when {
                causes.any { it is ErrnoException && it.errno == OsConstants.ENOENT } -> VaultFault.MISSING
                causes.any { it is ErrnoException && it.errno in listOf(OsConstants.EACCES, OsConstants.EPERM) } ->
                    VaultFault.ACCESS_DENIED
                causes.any { it is ErrnoException && it.errno == OsConstants.ENOSPC } -> VaultFault.NO_SPACE
                causes.any { it is GeneralSecurityException } -> VaultFault.CORRUPT
                else -> VaultFault.IO
            }
            throw VaultFailure(fault, failure)
        } finally {
            memory?.close()
            capacity.release()
            hold?.finish(VaultStage.STORAGE_HELD)
        }
    }
}
