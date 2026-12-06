package com.simplecraft.nuvia

import com.google.crypto.tink.subtle.AesGcmHkdfStreaming
import com.google.crypto.tink.subtle.Hkdf
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.EOFException
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.nio.ByteBuffer
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.UUID
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/** Document-independent public format. Device-specific media identifiers never enter the stream. */
internal object PublicBackupArchive {
    private const val MAGIC = 0x4e504231 // NPB1
    private const val END = 0x4e50454e // NPEN
    private const val HEADER_BYTES = 24
    private const val ROUNDS = 600_000
    const val BUFFER = 64 * 1024
    const val MAX_ROWS = 100_000
    const val MAX_ALBUMS = 8_192
    const val MAX_BYTES = 1L shl 44
    const val MEDIA = 1
    const val FAVORITES = 2
    const val PREFERENCES = 4
    private const val ALL = MEDIA or FAVORITES or PREFERENCES
    private const val MAX_NAME = 255
    private const val MAX_FOLDER = 512
    private const val MAX_MIME = 120
    private const val MAX_PREFERENCES = 48
    private const val MAX_VALUE = 1_024
    private const val MAX_METADATA = 24 * 1024 * 1024
    private val mimePattern = Regex("(image|video)/[A-Za-z0-9][A-Za-z0-9.+_-]*")
    private val preferenceKey = Regex("[A-Za-z][A-Za-z0-9]{0,39}")
    private val blocked = "\\/:*?\"<>|"
    private val random = SecureRandom()

    data class Item(
        val name: String, val folder: String, val mime: String, val taken: Long,
        val size: Long, val media: Boolean, val favorite: Boolean,
    ) {
        val video get() = mime.startsWith("video/")
    }

    data class Manifest(
        val id: UUID, val date: Long, val scope: Int, val albums: List<String>,
        val items: List<Item>, val preferences: Map<String, String>,
    ) {
        val mediaCount get() = items.count(Item::media)
        val favoriteCount get() = items.count(Item::favorite)
        val mediaBytes get() = items.sumOf { if (it.media) it.size else 0 }
    }

    fun nameValid(value: String): Boolean =
        value.isNotBlank() && value != ".." && !value.startsWith('.') &&
            value == value.trim() && value.none { it in blocked || it.isISOControl() || it in '\u202a'..'\u202e' || it in '\u2066'..'\u2069' } &&
            value.toByteArray(Charsets.UTF_8).size <= MAX_NAME

    fun folderValid(folder: String): Boolean {
        val parts = folder.removeSuffix("/").split('/')
        return folder.endsWith('/') && folder.toByteArray(Charsets.UTF_8).size <= MAX_FOLDER &&
            parts.size in 1..8 && parts.all(::nameValid) &&
            (!parts[0].equals("Android", ignoreCase = true) || parts.getOrNull(1).equals("media", ignoreCase = true))
    }

    fun validate(manifest: Manifest) {
        require(manifest.date >= 0 && manifest.scope in 1..ALL)
        require(manifest.items.size <= MAX_ROWS && manifest.albums.size <= MAX_ALBUMS)
        require(manifest.albums.all(::folderValid) && manifest.albums.distinct().size == manifest.albums.size)
        require(manifest.albums.isEmpty() || manifest.scope and MEDIA != 0)
        require(manifest.preferences.isEmpty() || manifest.scope and PREFERENCES != 0)
        require(manifest.preferences.size <= MAX_PREFERENCES)
        require(manifest.preferences.all { (key, value) ->
            preferenceKey.matches(key) && value.toByteArray(Charsets.UTF_8).size <= MAX_VALUE
        })
        val metadata = MetadataBudget()
        manifest.albums.forEach { metadata.record(it) }
        manifest.preferences.forEach { (key, value) -> metadata.record(key); metadata.record(value) }
        var size = 0L
        for (item in manifest.items) {
            require(nameValid(item.name) && folderValid(item.folder))
            metadata.record(item.name)
            metadata.record(item.folder)
            metadata.record(item.mime, overhead = 19)
            require(item.mime.length <= MAX_MIME && mimePattern.matches(item.mime))
            require(item.taken >= 0 && item.size in 1..MAX_BYTES)
            require((item.media || item.favorite) &&
                (!item.media || manifest.scope and MEDIA != 0) &&
                (!item.favorite || manifest.scope and FAVORITES != 0))
            size = Math.addExact(size, item.size)
            require(size <= MAX_BYTES)
        }
    }

    /** The header supplies a UI hint. Only a complete read verifies contents. */
    fun inspect(source: InputStream): BackupUnlock = unlock(header(DataInputStream(source)))

    fun write(
        destination: OutputStream, secret: CharArray, mode: BackupUnlock, manifest: Manifest,
        check: () -> Unit, source: (Int, Item, OutputStream) -> ByteArray,
    ) {
        validate(manifest)
        require(mode != BackupUnlock.PASSPHRASE || PortableBackup.acceptsPassphrase(secret))
        check()
        val header = ByteBuffer.allocate(HEADER_BYTES).putInt(MAGIC).putInt(mode.version)
            .put(ByteArray(16).also(random::nextBytes)).array()
        val key = derive(secret, mode, header)
        try {
            check()
            destination.write(header)
            DataOutputStream(stream(key).newEncryptingStream(destination, header)).use { out ->
                writeManifest(out, manifest, check)
                for ((index, item) in manifest.items.withIndex()) {
                    check()
                    val body = WriteBody(out, if (item.media) item.size else 0L)
                    val expected = source(index, item, body)
                    try {
                        require(body.remaining == 0L && expected.size == 32)
                        if (item.media) require(MessageDigest.isEqual(expected, body.digest.digest()))
                        out.write(expected)
                    } finally { expected.fill(0) }
                }
                check()
                out.writeInt(END)
            }
        } finally { key.fill(0) }
    }

    fun read(
        source: InputStream, secret: CharArray, check: () -> Unit,
        prepare: (Manifest) -> Unit = {},
        payload: (Int, Item, InputStream) -> Unit = { _, _, _ -> },
        digestRead: (Int, Item, ByteArray) -> Unit = { _, _, _ -> },
    ): Manifest {
        check()
        val raw = DataInputStream(source)
        val header = header(raw)
        val key = derive(secret, unlock(header), header)
        try {
            check()
            DataInputStream(stream(key).newDecryptingStream(raw, header)).use { input ->
                val manifest = readManifest(input, check)
                prepare(manifest)
                val scratch = ByteArray(BUFFER)
                val expected = ByteArray(32)
                try {
                    for ((index, item) in manifest.items.withIndex()) {
                        check()
                        val body = ReadBody(input, if (item.media) item.size else 0L, check)
                        payload(index, item, body)
                        while (body.read(scratch) >= 0) Unit
                        input.readFully(expected)
                        if (item.media && !MessageDigest.isEqual(expected, body.digest.digest()))
                            throw IOException("Archive digest mismatch")
                        digestRead(index, item, expected)
                    }
                    check()
                    if (input.readInt() != END || input.read() != -1) throw IOException("Invalid archive end")
                } finally {
                    scratch.fill(0)
                    expected.fill(0)
                }
                return manifest
            }
        } finally { key.fill(0) }
    }

    private fun header(input: DataInputStream) = ByteArray(HEADER_BYTES).also(input::readFully)

    private fun unlock(header: ByteArray): BackupUnlock = ByteBuffer.wrap(header).run {
        require(int == MAGIC) { "Unsupported public backup version" }
        val mode = int
        requireNotNull(BackupUnlock.entries.firstOrNull { it.version == mode })
    }

    private fun derive(secret: CharArray, mode: BackupUnlock, header: ByteArray): ByteArray {
        val salt = header.copyOfRange(8, HEADER_BYTES)
        if (mode == BackupUnlock.RECOVERY_KEY) {
            val recovery = requireNotNull(BackupRecoveryKey.decode(secret))
            return try {
                Hkdf.computeHkdf("HmacSha256", recovery, salt, "Nuvia/NPB1/recovery".toByteArray(), 32)
            } finally { recovery.fill(0) }
        }
        require(secret.size in 1..256)
        val spec = PBEKeySpec(secret, salt, ROUNDS, 256)
        return try {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        } finally { spec.clearPassword() }
    }

    private fun stream(key: ByteArray) = AesGcmHkdfStreaming(key, "HmacSha256", 32, BUFFER, 0)

    private fun writeManifest(out: DataOutputStream, m: Manifest, check: () -> Unit) {
        out.writeLong(m.id.mostSignificantBits)
        out.writeLong(m.id.leastSignificantBits)
        out.writeLong(m.date)
        out.writeByte(m.scope)
        out.writeInt(m.albums.size)
        for (folder in m.albums) { check(); out.text(folder) }
        out.writeInt(m.preferences.size)
        for ((key, value) in m.preferences) { out.text(key); out.text(value) }
        out.writeInt(m.items.size)
        for (item in m.items) {
            check()
            out.text(item.name)
            out.text(item.folder)
            out.text(item.mime)
            out.writeLong(item.taken)
            out.writeLong(item.size)
            out.writeByte((if (item.media) MEDIA else 0) or (if (item.favorite) FAVORITES else 0))
        }
    }

    private fun readManifest(input: DataInputStream, check: () -> Unit): Manifest {
        val id = UUID(input.readLong(), input.readLong())
        val date = input.readLong()
        val scope = input.readUnsignedByte()
        val budget = MetadataBudget()
        val albums = List(input.count(MAX_ALBUMS)) { check(); input.text(MAX_FOLDER, budget) }
        val preferences = LinkedHashMap<String, String>()
        repeat(input.count(MAX_PREFERENCES)) {
            require(preferences.put(input.text(40, budget), input.text(MAX_VALUE, budget)) == null)
        }
        val items = List(input.count(MAX_ROWS)) {
            check()
            val name = input.text(MAX_NAME, budget)
            val folder = input.text(MAX_FOLDER, budget)
            val mime = input.text(MAX_MIME, budget, overhead = 19)
            val taken = input.readLong()
            val size = input.readLong()
            val flags = input.readUnsignedByte()
            require(flags in 1..3)
            Item(name, folder, mime, taken, size, flags and MEDIA != 0, flags and FAVORITES != 0)
        }
        return Manifest(id, date, scope, albums, items, preferences).also(::validate)
    }

    private fun DataInputStream.count(max: Int): Int = readInt().also { require(it in 0..max) }

    private fun DataOutputStream.text(value: String) {
        val bytes = value.toByteArray(Charsets.UTF_8)
        writeShort(bytes.size)
        write(bytes)
    }

    private fun DataInputStream.text(max: Int, budget: MetadataBudget, overhead: Int = 2): String {
        val size = readUnsignedShort()
        require(size <= max)
        budget.use(size + overhead)
        val bytes = ByteArray(size).also(::readFully)
        return Charsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(bytes)).toString()
    }

    private class MetadataBudget {
        private var remaining = MAX_METADATA
        fun use(bytes: Int) {
            if (bytes > remaining) throw BackupLimit()
            remaining -= bytes
        }
        fun record(value: String, overhead: Int = 2) = use(value.toByteArray(Charsets.UTF_8).size + overhead)
    }

    private class WriteBody(val out: OutputStream, var remaining: Long) : OutputStream() {
        val digest = MessageDigest.getInstance("SHA-256")
        override fun write(value: Int) {
            require(remaining > 0)
            out.write(value)
            digest.update(value.toByte())
            remaining--
        }
        override fun write(bytes: ByteArray, offset: Int, count: Int) {
            require(count.toLong() <= remaining)
            out.write(bytes, offset, count)
            digest.update(bytes, offset, count)
            remaining -= count
        }
    }

    private class ReadBody(
        val input: InputStream, var remaining: Long, val check: () -> Unit,
    ) : InputStream() {
        val digest = MessageDigest.getInstance("SHA-256")
        override fun read(): Int {
            if (remaining == 0L) return -1
            check()
            val value = input.read()
            if (value < 0) throw EOFException()
            digest.update(value.toByte())
            remaining--
            return value
        }
        override fun read(bytes: ByteArray, offset: Int, count: Int): Int {
            if (count == 0) return 0
            if (remaining == 0L) return -1
            check()
            val n = input.read(bytes, offset, minOf(count.toLong(), remaining).toInt())
            if (n < 0) throw EOFException()
            digest.update(bytes, offset, n)
            remaining -= n
            return n
        }
    }
}
