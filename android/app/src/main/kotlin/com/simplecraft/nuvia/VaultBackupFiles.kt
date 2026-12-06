package com.simplecraft.nuvia

import java.io.*
import java.nio.file.Files
import java.nio.file.StandardCopyOption.ATOMIC_MOVE
import java.security.MessageDigest
import java.security.SecureRandom
import java.security.DigestInputStream
import java.security.DigestOutputStream
import java.util.UUID

internal class BackupProblem(@androidx.annotation.StringRes val messageResource: Int) : IOException()

internal class BackupProgress(@androidx.annotation.StringRes val resource: Int, vararg val arguments: Any,
                              val completed: Int? = null, val total: Int? = null)

/** The caller owns the vault's exclusive process and file locks throughout each operation. */
internal class VaultBackupFiles(private val home: File, private val root: ByteArray, private val db: VaultCatalog,
                                private val check: () -> Unit, private val available: (File) -> Long) {
    private val objects = File(home, "objects")
    private val journal = File(home, JOURNAL)

    fun create(pass: CharArray, destination: () -> OutputStream, reopen: () -> InputStream,
               progress: (BackupProgress) -> Unit): PortableBackup.Manifest =
        create(pass, destination, reopen, BackupUnlock.PASSPHRASE, progress)

    fun create(pass: CharArray, destination: () -> OutputStream, reopen: () -> InputStream,
               unlock: BackupUnlock,
               progress: (BackupProgress) -> Unit): PortableBackup.Manifest {
        val m = PortableBackup.Manifest(UUID.randomUUID(), System.currentTimeMillis(), db.backupRows())
        PortableBackup.validate(m)
        val expected = m.rows.asSequence().filterNot { it.album }.map { it.id.toString() }.toMutableSet()
        if (!Files.notExists(objects.toPath(), java.nio.file.LinkOption.NOFOLLOW_LINKS)) {
            Files.newDirectoryStream(objects.toPath()).use { entries ->
                for (path in entries) {
                    check()
                    if (!Files.isDirectory(path, java.nio.file.LinkOption.NOFOLLOW_LINKS) ||
                        !expected.remove(path.fileName.toString())) {
                        throw BackupProblem(R.string.ui_the_vault_contains_unindexed_data_its_files_were)
                    }
                }
            }
        }
        if (expected.isNotEmpty()) throw BackupProblem(R.string.ui_cataloged_media_is_missing_backup_stopped)
        var done = 0
        val written = MessageDigest.getInstance("SHA-256")
        progress(BackupProgress(R.string.backup_writing, done, m.media, completed = done, total = m.media))
        destination().use { raw ->
            PortableBackup.write(DigestOutputStream(raw, written), pass, m, check, unlock) { item, out ->
                check()
                var copied = 0L
                var nextReport = 0L
                val dir = File(objects, item.id.toString())
                VaultContainer.descriptor(File(dir, "descriptor"), root, item.id).use { d ->
                    require(d.length == item.bytes)
                    out.writeInt(d.metadata.size); out.write(d.metadata); out.write(d.digest)
                    val cipher = VaultContainer.stream(root, item.id)
                    val media = File(dir, "media")
                    VaultContainer.sizeCheck(media, cipher, d.length)
                    val hash = media.inputStream().use { encrypted ->
                        cipher.newDecryptingStream(encrypted, VaultContainer.aad(item.id, d.length)).use { input ->
                            VaultContainer.transfer(input, d.length, VaultFault.CORRUPT, check) { bytes, n ->
                                out.write(bytes, 0, n)
                                copied += n
                                if (copied >= nextReport) {
                                    progress(BackupProgress(R.string.backup_writing_bytes, done + 1, m.media, copied shr 20))
                                    nextReport = copied + (1 shl 20)
                                }
                            }
                        }
                    }
                    try { require(MessageDigest.isEqual(hash, d.digest)) } finally { hash.fill(0) }
                }
                done++
                progress(BackupProgress(R.string.backup_writing, done, m.media, completed = done, total = m.media))
            }
        }
        check()
        progress(BackupProgress(R.string.backup_verifying))
        val reopened = MessageDigest.getInstance("SHA-256")
        val saved = reopen().use { PortableBackup.read(DigestInputStream(it, reopened), pass, check) }
        if (saved != m || !MessageDigest.isEqual(written.digest(), reopened.digest()))
            throw IOException("Saved Vault archive differs from the archive written")
        check()
        db.backupVerified(System.currentTimeMillis())
        return saved
    }

    fun verify(pass: CharArray, source: () -> InputStream): PortableBackup.Manifest =
        source().use { PortableBackup.read(it, pass, check) }

    fun restore(pass: CharArray, source: () -> InputStream, progress: (BackupProgress) -> Unit): PortableBackup.Manifest {
        requireRestoreDestination()
        var count = 0
        var total = 0
        val m = source().use { raw ->
            PortableBackup.read(raw, pass, check, prepare = { manifest ->
                require(!journal.exists())
                val need = manifest.rows.sumOf { v ->
                    if (v.album) 4096L else VaultContainer.stream(root, v.id).expectedCiphertextSize(v.bytes) + 16384L
                }
                if (available(home) < need) throw VaultFailure(VaultFault.NO_SPACE)
                total = manifest.media
                progress(BackupProgress(R.string.backup_restoring, 0, completed = 0, total = total))
                directory(objects)
                directory(journal)
            }) { v, metadata, digest, input ->
                val name = v.id.toString()
                if (File(objects, name).exists()) throw BackupProblem(R.string.ui_an_object_identity_already_exists_restore_stopped)
                val dir = directory(File(journal, name))
                val claim = ByteArray(32).also(SecureRandom()::nextBytes)
                durableWrite(File(journal, "$name.claim"), claim)
                durableWrite(File(dir, OWNER), claim)
                val cipher = VaultContainer.stream(root, v.id)
                val aad = VaultContainer.aad(v.id, v.bytes)
                val media = File(dir, "media")
                var transferred = 0L
                var nextReport = 0L
                val tracked = object : FilterInputStream(input) {
                    override fun read(b: ByteArray, off: Int, len: Int): Int {
                        val n = super.read(b, off, len)
                        if (n > 0) transferred += n
                        if (transferred >= nextReport) {
                            progress(BackupProgress(R.string.backup_restoring_bytes, count + 1, transferred shr 20))
                            nextReport = transferred + (1 shl 20)
                        }
                        return n
                    }
                }
                val hash = VaultContainer.write(media, tracked, v.bytes, cipher, aad, check)
                try { require(MessageDigest.isEqual(hash, digest)) } finally { hash.fill(0) }
                val descriptor = File(dir, "descriptor")
                VaultContainer.writeDescriptor(descriptor, root, v.id, VaultContainer.Descriptor(v.bytes, digest, metadata))
                VaultContainer.descriptor(descriptor, root, v.id).use { saved ->
                    require(saved.length == v.bytes && saved.digest.contentEquals(digest) && saved.metadata.contentEquals(metadata))
                    VaultContainer.verify(media, cipher, aad, saved, check)
                }
                syncDirectory(dir)
                count++
                progress(BackupProgress(R.string.backup_restoring, count, completed = count, total = total))
            }
        }
        // Only now have the manifest, every digest and the archive's mandatory final tag all passed.
        progress(BackupProgress(R.string.backup_publishing))
        syncDirectory(journal)
        for (v in m.rows) if (!v.album) {
            check()
            val target = File(objects, v.id.toString())
            check(!target.exists())
            Files.move(File(journal, v.id.toString()).toPath(), target.toPath(), ATOMIC_MOVE)
        }
        syncDirectory(objects)
        syncDirectory(journal)
        try {
            db.restore(m)
            recover()
        } catch (failure: Exception) {
            // SQLite or directory sync may have finished before returning an error.
            throw VaultFailure(VaultFault.COMMIT_UNCERTAIN, failure)
        }
        return m
    }

    fun requireRestoreDestination() {
        check()
        fun containsFiles(dir: File) = !Files.notExists(dir.toPath(), java.nio.file.LinkOption.NOFOLLOW_LINKS) &&
            Files.newDirectoryStream(dir.toPath()).use { it.iterator().hasNext() }
        if (!db.empty() || containsFiles(objects) || containsFiles(File(home, "staging")) || journal.exists()) {
            throw BackupProblem(R.string.ui_restore_requires_an_empty_vault_without_pending_transfers)
        }
    }

    /** A claim is synced before a move. A committed SQL row wins after process death.
     * Unknown directories and pre-existing vault objects never become rollback targets. */
    fun recover() {
        if (!journal.isDirectory) throw VaultFailure(VaultFault.CORRUPT)
        Files.newDirectoryStream(journal.toPath()).use { entries ->
            for (entry in entries) {
                check()
                val f = entry.toFile()
                if (!f.name.endsWith(".claim")) continue
                val name = f.name.removeSuffix(".claim")
                require(UUID.fromString(name).toString() == name)
                val target = File(objects, name)
                val marker = File(target, OWNER)
                if (marker.exists()) {
                    require(f.length() == 32L && marker.length() == 32L && marker.readBytes().contentEquals(f.readBytes()))
                    if (db.item(UUID.fromString(name)) == null) {
                        // Leave the owner marker in place until both ciphertext files are gone.
                        Files.deleteIfExists(File(target, "media").toPath())
                        Files.deleteIfExists(File(target, "descriptor").toPath())
                        syncDirectory(target)
                        // Atomically bring the owned directory back under the journal for final cleanup.
                        Files.move(target.toPath(), File(journal, name).toPath(), ATOMIC_MOVE)
                    } else {
                        Files.delete(marker.toPath())
                        syncDirectory(target)
                    }
                    syncDirectory(objects)
                    syncDirectory(journal)
                }
                Files.delete(f.toPath())
            }
        }
        Files.newDirectoryStream(journal.toPath()).use { entries ->
            for (entry in entries) {
                check()
                val dir = entry.toFile()
                require(UUID.fromString(dir.name).toString() == dir.name)
                for (leaf in listOf("media", "descriptor", OWNER)) Files.deleteIfExists(File(dir, leaf).toPath())
                Files.delete(dir.toPath())
            }
        }
        Files.delete(journal.toPath()); syncDirectory(home)
    }

    companion object {
        const val JOURNAL = "portable-restore.v1"
        private const val OWNER = "restore-owner"
    }
}
