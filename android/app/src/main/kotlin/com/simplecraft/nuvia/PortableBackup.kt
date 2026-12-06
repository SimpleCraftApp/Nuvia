package com.simplecraft.nuvia

import com.google.crypto.tink.subtle.AesGcmHkdfStreaming
import com.google.crypto.tink.subtle.Hkdf
import java.io.*
import java.nio.ByteBuffer
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.UUID
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

internal enum class BackupUnlock(val version: Int) { PASSPHRASE(1), RECOVERY_KEY(2) }

/** All manifest fields and payloads are inside the authenticated Tink stream. */
internal object PortableBackup {
    const val LIMIT = 16384
    const val MAX_MANIFEST = 8 * 1024 * 1024
    const val ROUNDS = 600_000
    private const val MAGIC = 0x4E564231 // NVB1
    private const val KEY_MAGIC = 0x4E564232 // NVB2
    private const val END = 0x454E4431
    private val random = SecureRandom()

    data class Manifest(val id: UUID, val date: Long, val rows: List<PrivateItem>) {
        var version = 1
            internal set
        var duplicateMedia = 0
            internal set
        val albums = rows.count { it.album }
        val media = rows.size - albums
    }

    private fun id(out: DataOutputStream, value: UUID) {
        out.writeLong(value.mostSignificantBits)
        out.writeLong(value.leastSignificantBits)
    }
    private fun id(input: DataInputStream) = UUID(input.readLong(), input.readLong())
    private fun ref(out: DataOutputStream, value: UUID?) {
        out.writeBoolean(value != null)
        value?.let { id(out, it) }
    }
    private fun ref(input: DataInputStream) = if (flag(input)) id(input) else null
    private fun flag(input: DataInputStream) = when (input.readUnsignedByte()) {
        0 -> false; 1 -> true; else -> throw IOException("Invalid flag")
    }

    fun validate(m: Manifest) {
        require(m.date >= 0 && m.rows.size <= LIMIT)
        val index = m.rows.associateBy { it.id }
        require(index.size == m.rows.size)
        val complete = HashSet<UUID>()
        var total = 0L
        for (v in m.rows) {
            require(v.state == "ready" && (!v.album || (v.bytes == 0L && !v.favorite)))
            require(v.cover == null || (v.album && index[v.cover]?.let { !it.album && it.parent == v.id } == true))
            total = Math.addExact(total, v.bytes)
            require(total <= (1L shl 44))
            var parent = v.parent
            val chain = LinkedHashSet<UUID>()
            while (parent != null) {
                val album = requireNotNull(index[parent])
                require(album.album)
                if (parent in complete) break
                require(chain.add(parent))
                parent = album.parent
            }
            complete.addAll(chain)
        }
    }

    private fun manifestBytes(m: Manifest): ByteArray {
        validate(m)
        val raw = ByteArrayOutputStream()
        DataOutputStream(raw).use { out ->
            id(out, m.id); out.writeLong(m.date); out.writeInt(m.rows.size)
            for (v in m.rows) {
                id(out, v.id); ref(out, v.parent); out.writeUTF(v.name); out.writeUTF(v.mime)
                out.writeLong(v.taken); out.writeLong(v.added); out.writeLong(v.bytes)
                out.writeInt(v.width); out.writeInt(v.height); out.writeLong(v.duration)
                out.writeBoolean(v.favorite); ref(out, v.cover); out.writeByte(v.orientation)
                require(raw.size() <= MAX_MANIFEST)
            }
        }
        return raw.toByteArray()
    }

    private fun manifest(input: DataInputStream): Manifest {
        val size = input.readInt()
        require(size in 28..MAX_MANIFEST)
        val bytes = ByteArray(size)
        try {
            input.readFully(bytes)
            val data = DataInputStream(ByteArrayInputStream(bytes))
            val uuid = id(data); val date = data.readLong(); val count = data.readInt()
            require(count in 0..LIMIT)
            val rows = List(count) {
                PrivateItem(id(data), ref(data), data.readUTF(), data.readUTF(), data.readLong(), data.readLong(),
                    data.readLong(), data.readInt(), data.readInt(), data.readLong(), flag(data), "ready",
                    ref(data), data.readUnsignedByte())
            }
            require(data.read() == -1)
            return Manifest(uuid, date, rows).also(::validate)
        } finally { bytes.fill(0) }
    }

    private fun passphraseKey(pass: CharArray, salt: ByteArray): ByteArray {
        require(pass.size in 1..256)
        val spec = PBEKeySpec(pass, salt, ROUNDS, 256)
        return try { SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded }
            finally { spec.clearPassword() }
    }

    private fun wrap(mode: Int, secret: CharArray, header: ByteArray, key: ByteArray, unlock: BackupUnlock): ByteArray {
        val salt = header.copyOfRange(12, 28)
        val derived = if (unlock == BackupUnlock.PASSPHRASE) passphraseKey(secret, salt) else {
            val recovery = requireNotNull(BackupRecoveryKey.decode(secret))
            try { Hkdf.computeHkdf("HmacSha256", recovery, salt, "Nuvia/NVB2/wrap".toByteArray(Charsets.UTF_8), 32) }
            finally { recovery.fill(0) }
        }
        return try {
            Cipher.getInstance("AES/GCM/NoPadding").run {
                init(mode, SecretKeySpec(derived, "AES"), GCMParameterSpec(128, header, 28, 12))
                updateAAD(header)
                doFinal(key)
            }
        } finally { derived.fill(0) }
    }

    private fun unlockFromHeader(header: ByteArray): BackupUnlock = ByteBuffer.wrap(header).run {
        val magic = int
        val suite = int
        val cost = int
        when {
            magic == MAGIC && suite == 1 && cost == ROUNDS -> BackupUnlock.PASSPHRASE
            magic == KEY_MAGIC && suite == 2 && cost == 0 -> BackupUnlock.RECOVERY_KEY
            else -> throw IllegalArgumentException("Unsupported backup format")
        }
    }

    /** Header inspection is a UI hint only. Full read authenticates the complete archive. */
    fun inspect(source: InputStream): BackupUnlock =
        unlockFromHeader(ByteArray(40).also(DataInputStream(source)::readFully))

    private fun stream(key: ByteArray) = AesGcmHkdfStreaming(key, "HmacSha256", 32, VaultContainer.SEGMENT, 0)

    fun acceptsPassphrase(pass: CharArray): Boolean {
        if (pass.size !in 14..256 || pass.count { !it.isWhitespace() } < 14) return false
        var distinct = 0
        for (i in pass.indices) {
            if ((0 until i).any { pass[it] == pass[i] }) continue
            distinct++
            if (distinct == 4) return true
        }
        return false
    }

    fun write(destination: OutputStream, pass: CharArray, m: Manifest, check: () -> Unit = {},
              unlock: BackupUnlock = BackupUnlock.PASSPHRASE,
              payload: (PrivateItem, DataOutputStream) -> Unit) {
        if (unlock == BackupUnlock.PASSPHRASE) require(acceptsPassphrase(pass))
        check()
        val header = ByteBuffer.allocate(40)
            .putInt(if (unlock == BackupUnlock.PASSPHRASE) MAGIC else KEY_MAGIC)
            .putInt(unlock.version).putInt(if (unlock == BackupUnlock.PASSPHRASE) ROUNDS else 0)
            .put(ByteArray(28).also(random::nextBytes)).array()
        val key = ByteArray(32).also(random::nextBytes)
        try {
            val wrapped = wrap(Cipher.ENCRYPT_MODE, pass, header, key, unlock)
            check()
            destination.write(header); destination.write(wrapped)
            DataOutputStream(stream(key).newEncryptingStream(destination, header + wrapped)).use { out ->
                val bytes = manifestBytes(m)
                try { check(); out.writeInt(bytes.size); out.write(bytes) } finally { bytes.fill(0) }
                for (row in m.rows) if (!row.album) payload(row, out)
                check()
                out.writeInt(END)
            }
        } finally { key.fill(0) }
    }

    /** Each consumer must exhaust the bounded media stream. The format owns the digest check. */
    fun read(source: InputStream, pass: CharArray, check: () -> Unit,
             prepare: (Manifest) -> Unit = {},
             payload: (PrivateItem, ByteArray, ByteArray, InputStream) -> Unit = { _, _, _, input -> drain(input) }): Manifest {
        check()
        val raw = DataInputStream(source)
        val header = ByteArray(40).also(raw::readFully)
        val unlock = unlockFromHeader(header)
        val wrapped = ByteArray(48).also(raw::readFully)
        val key = wrap(Cipher.DECRYPT_MODE, pass, header, wrapped, unlock)
        try {
            DataInputStream(stream(key).newDecryptingStream(raw, header + wrapped)).use { data ->
                check()
                val m = manifest(data).also { it.version = unlock.version }
                prepare(m)
                val digests = HashSet<ByteBuffer>()
                for (v in m.rows) if (!v.album) {
                    check()
                    val n = data.readInt()
                    require(n in 0..VaultContainer.MAX_METADATA)
                    val metadata = ByteArray(n)
                    val expected = ByteArray(32)
                    try {
                        data.readFully(metadata); data.readFully(expected)
                        val body = Body(data, v.bytes, check)
                        payload(v, metadata, expected, body)
                        require(body.remaining == 0L && MessageDigest.isEqual(expected, body.hash.digest()))
                        if (!digests.add(ByteBuffer.wrap(expected.copyOf()))) m.duplicateMedia++
                    } finally { metadata.fill(0); expected.fill(0) }
                }
                check()
                require(data.readInt() == END && data.read() == -1)
                return m
            }
        } finally { key.fill(0) }
    }

    private class Body(val source: InputStream, var remaining: Long, val check: () -> Unit) : InputStream() {
        val hash = MessageDigest.getInstance("SHA-256")
        override fun read(): Int {
            val one = ByteArray(1)
            return if (read(one, 0, 1) < 0) -1 else one[0].toInt() and 255
        }
        override fun read(b: ByteArray, off: Int, len: Int): Int {
            check()
            if (len == 0) return 0
            if (remaining == 0L) return -1
            val n = source.read(b, off, minOf(remaining, len.toLong(), VaultContainer.BUFFER.toLong()).toInt())
            if (n <= 0) throw EOFException()
            hash.update(b, off, n)
            remaining -= n
            return n
        }
    }

    fun drain(input: InputStream) {
        val buffer = ByteArray(VaultContainer.BUFFER)
        try { while (input.read(buffer) != -1) { /* Authenticate to EOF. */ } } finally { buffer.fill(0) }
    }
}
