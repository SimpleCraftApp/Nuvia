package com.simplecraft.nuvia

import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.PushbackInputStream
import java.io.RandomAccessFile
import java.net.URI
import java.security.MessageDigest
import kotlin.math.min

internal enum class CloudArchiveKind(val extension: String) {
    GALLERY("npb"), VAULT("nvb");

    fun remoteName(): String {
        val date = java.time.LocalDate.now(java.time.ZoneOffset.UTC)
        val suffix = java.util.UUID.randomUUID().toString().replace("-", "").take(12)
        return "Nuvia-$date-$suffix.$extension"
    }

    fun acceptsName(name: String): Boolean =
        name.length in 5..255 && name.endsWith(".$extension", ignoreCase = true) &&
            name.none { it.isISOControl() || it == '/' || it == '\\' }

    private fun validateType(input: InputStream): InputStream {
        val stream = PushbackInputStream(input, 4)
        val magic = ByteArray(4)
        java.io.DataInputStream(stream).readFully(magic)
        val actual = fromMagic(String(magic, Charsets.US_ASCII))
        if (actual != null && actual != this) throw WrongBackupType(actual)
        stream.unread(magic)
        return stream
    }

    fun inspect(input: InputStream): BackupUnlock = when (this) {
        GALLERY -> PublicBackupArchive.inspect(validateType(input))
        VAULT -> PortableBackup.inspect(validateType(input))
    }

    companion object {
        fun fromMagic(magic: String): CloudArchiveKind? = when (magic) {
            "NPB1" -> GALLERY
            "NVB1", "NVB2" -> VAULT
            else -> null
        }
    }

    fun authenticate(input: InputStream, secret: CharArray, check: () -> Unit) {
        when (this) {
            GALLERY -> PublicBackupArchive.read(validateType(input), secret, check, prepare = {
                PublicBackupPreferences.validate(it.preferences)
            })
            VAULT -> PortableBackup.read(validateType(input), secret, check)
        }
    }
}

internal data class CloudObject(
    val id: String, val name: String, val size: Long, val revision: String,
    val sha256: String? = null,
)

internal sealed interface CloudUploadAck {
    data class Offset(val next: Long) : CloudUploadAck
    data class Done(val id: String) : CloudUploadAck
}

internal data class CloudDownload(
    val input: InputStream, val status: Int, val range: String?,
)

internal interface CloudDrive {
    fun list(kind: CloudArchiveKind): List<CloudObject>
    fun file(id: String): CloudObject
    fun start(kind: CloudArchiveKind, size: Long): URI
    fun upload(session: URI, offset: Long, size: Long, bytes: ByteArray, count: Int): CloudUploadAck
    fun status(session: URI, size: Long): CloudUploadAck
    fun cancel(session: URI)
    fun <T> read(item: CloudObject, offset: Long, consume: (CloudDownload) -> T): T
}

/** Coordinates resumable transfers over authenticated provider-specific APIs. */
internal class CloudBackupTransfer(private val drive: CloudDrive, private val check: () -> Unit,
                                   private val pause: (Int) -> Unit = ::pauseCloud,
                                   private val openOutput: (File) -> FileOutputStream = { it.outputStream() }) {
    fun upload(kind: CloudArchiveKind, file: File, expected: ByteArray,
               progress: (Long, Long) -> Unit, verifying: () -> Unit): CloudObject {
        val size = file.length()
        require(size in 1..MAX_ARCHIVE)
        check()
        val session = drive.start(kind, size)
        var finished = false
        try {
            RandomAccessFile(file, "r").use { input ->
                val bytes = ByteArray(UPLOAD_CHUNK)
                try {
                    var position = 0L
                    var attempts = 0
                    while (position < size) {
                        check()
                        val n = min(bytes.size.toLong(), size - position).toInt()
                        input.seek(position)
                        input.readFully(bytes, 0, n)
                        val ack = try {
                            drive.upload(session, position, size, bytes, n)
                        } catch (error: IOException) {
                            check()
                            if (error is CloudHttpFailure && !error.retryable && error.status != 416) throw error
                            if (++attempts > MAX_RETRIES) throw error
                            pause(attempts)
                            retry { drive.status(session, size) }
                        }
                        when (ack) {
                            is CloudUploadAck.Done -> {
                                if (position + n != size) throw IOException("Server reported completion early")
                                finished = true
                                progress(size, size)
                                verifying()
                                val item = retry { drive.file(ack.id) }
                                if (item.size != size || !kind.acceptsName(item.name)) throw IOException("Unexpected upload metadata")
                                val remote = item.sha256?.let(::parseSha256)
                                    ?: download(item, null, progress)
                                if (!MessageDigest.isEqual(expected, remote)) throw IOException("Cloud checksum mismatch")
                                return item
                            }
                            is CloudUploadAck.Offset -> {
                                if (ack.next !in position..(position + n) || ack.next >= size)
                                    throw IOException("Invalid upload acknowledgement")
                                if (ack.next == position) {
                                    if (++attempts > MAX_RETRIES) throw IOException("Upload did not advance")
                                    pause(attempts)
                                } else {
                                    position = ack.next
                                    attempts = 0
                                    progress(position, size)
                                }
                            }
                        }
                    }
                } finally { bytes.fill(0) }
            }
            throw IOException("Upload did not finish")
        } finally {
            if (!finished) runCatching { drive.cancel(session) }
        }
    }

    /** Saves only encrypted bytes and verifies that the provider revision is stable. */
    fun download(item: CloudObject, target: File?, progress: (Long, Long) -> Unit): ByteArray {
        require(item.size in 1..MAX_ARCHIVE && item.revision.isNotBlank())
        val hash = MessageDigest.getInstance("SHA-256")
        val buffer = ByteArray(IO_CHUNK)
        var offset = 0L
        var attempts = 0
        try {
            target?.let(openOutput).use { output ->
                while (offset < item.size) {
                    check()
                    val start = offset
                    try {
                        drive.read(item, start) { reply ->
                            val expectedEnd = when (reply.status) {
                                200 -> if (start == 0L) item.size else throw CloudDownloadRejected("Range ignored after retry")
                                206 -> CloudRanges.download(reply.range, start, item.size)
                                else -> throw CloudDownloadRejected("Unexpected download response")
                            }
                            while (offset < expectedEnd) {
                                check()
                                val n = reply.input.read(buffer, 0, minOf(buffer.size.toLong(), expectedEnd - offset).toInt())
                                if (n <= 0) throw IOException("Cloud download ended early")
                                try {
                                    output?.write(buffer, 0, n)
                                } catch (failure: IOException) {
                                    // A failed write may already have appended bytes to the scratch file.
                                    throw CloudDownloadRejected("Could not write encrypted scratch file", failure)
                                }
                                hash.update(buffer, 0, n)
                                offset += n
                                progress(offset, item.size)
                            }
                            if (reply.input.read() != -1)
                                throw CloudDownloadRejected("Cloud download exceeded the byte range")
                        }
                        if (offset <= start) throw IOException("Cloud download did not advance")
                        attempts = 0
                    } catch (error: IOException) {
                        check()
                        if (offset >= item.size || error is CloudDownloadRejected ||
                            error is CloudHttpFailure && !error.retryable || ++attempts > MAX_RETRIES)
                            throw error
                        pause(attempts)
                    }
                }
                output?.fd?.sync()
            }
            val after = retry { drive.file(item.id) }
            if (after.revision != item.revision || after.size != item.size)
                throw IOException("Cloud archive changed during download")
            return hash.digest().also { digest ->
                if (item.sha256 != null && !MessageDigest.isEqual(digest, parseSha256(item.sha256)))
                    throw IOException("Downloaded archive checksum mismatch")
            }
        } finally { buffer.fill(0) }
    }

    private fun <T> retry(call: () -> T): T {
        var attempts = 0
        while (true) {
            check()
            try { return call() }
            catch (failure: IOException) {
                check()
                if (failure is CloudHttpFailure && !failure.retryable || ++attempts > MAX_RETRIES) throw failure
                pause(attempts)
            }
        }
    }

    companion object {
        const val IO_CHUNK = 64 * 1024
        const val UPLOAD_CHUNK = 1280 * 1024 // common multiple of 256 KiB and 320 KiB
        const val MAX_ARCHIVE = (1L shl 44) + (1L shl 34)
        private const val MAX_RETRIES = 3

        fun parseSha256(value: String): ByteArray {
            if (value.length != 64 || !value.all { it.digitToIntOrNull(16) != null })
                throw IOException("Invalid provider checksum")
            return ByteArray(32) { value.substring(it * 2, it * 2 + 2).toInt(16).toByte() }
        }
    }
}

internal object CloudRanges {
    fun googleOffset(value: String?): Long {
        if (value == null) return 0
        val last = Regex("""bytes=0-([0-9]{1,17})""").matchEntire(value)?.groupValues?.get(1)?.toLongOrNull()
            ?: throw IOException("Invalid Google range")
        return last + 1
    }

    fun microsoftOffset(value: String): Long =
        Regex("""([0-9]{1,17})-(?:[0-9]{1,17})?""").matchEntire(value)?.groupValues?.get(1)?.toLongOrNull()
            ?: throw IOException("Invalid OneDrive range")

    fun download(value: String?, offset: Long, total: Long): Long {
        val parts = value?.let { Regex("""bytes ([0-9]{1,17})-([0-9]{1,17})/([0-9]{1,17})""").matchEntire(it) }
            ?.groupValues ?: throw CloudDownloadRejected("Missing download range")
        val first = parts[1].toLong()
        val last = parts[2].toLong()
        if (first != offset || parts[3].toLong() != total || last !in offset until total)
            throw CloudDownloadRejected("Mismatched download range")
        return last + 1
    }
}

internal fun pauseCloud(attempt: Int) = Thread.sleep(300L shl (attempt - 1).coerceIn(0, 3))

internal class CloudArchiveRejected : IOException()

private class CloudDownloadRejected(message: String, cause: IOException? = null) : IOException(message, cause)

internal class CloudTransferCancelled : IOException()

internal fun <T> cloudTransferResult(result: Result<T>, cancelled: Boolean): Result<T> =
    if (cancelled) Result.failure(CloudTransferCancelled()) else result

internal class WrongBackupType(val actual: CloudArchiveKind) : IOException()

internal val CloudArchiveKind.wrongTitle get() =
    if (this == CloudArchiveKind.VAULT) R.string.backup_wrong_vault else R.string.backup_wrong_gallery

internal val CloudArchiveKind.wrongBody get() =
    if (this == CloudArchiveKind.VAULT) R.string.backup_use_vault else R.string.backup_use_gallery

internal val CloudArchiveKind.backupTitle get() =
    if (this == CloudArchiveKind.VAULT) R.string.backup_vault_title else R.string.public_backup_title
