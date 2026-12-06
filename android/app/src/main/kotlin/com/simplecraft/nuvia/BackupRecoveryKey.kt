package com.simplecraft.nuvia

import java.security.MessageDigest
import java.security.SecureRandom

/** A one-archive secret. The first four digest bytes detect transcription errors. */
internal object BackupRecoveryKey {
    private const val PREFIX = "NVR2"
    private const val HEX = "0123456789ABCDEF"
    private const val KEY_BYTES = 32
    private const val CHECK_BYTES = 4

    fun generate(random: SecureRandom = SecureRandom()): CharArray {
        val key = ByteArray(KEY_BYTES).also(random::nextBytes)
        val check = MessageDigest.getInstance("SHA-256").digest(key)
        try {
            val result = CharArray(PREFIX.length + 9 * 9)
            PREFIX.toCharArray().copyInto(result)
            var index = PREFIX.length
            for (i in 0 until KEY_BYTES + CHECK_BYTES) {
                if (i % 4 == 0) result[index++] = '-'
                val byte = (if (i < KEY_BYTES) key[i] else check[i - KEY_BYTES]).toInt() and 255
                result[index++] = HEX[byte ushr 4]
                result[index++] = HEX[byte and 15]
            }
            return result
        } finally {
            key.fill(0)
            check.fill(0)
        }
    }

    fun fingerprint(text: CharArray): ByteArray? {
        val key = decode(text) ?: return null
        return try { MessageDigest.getInstance("SHA-256").digest(key) } finally { key.fill(0) }
    }

    fun decode(text: CharArray): ByteArray? {
        if (text.size !in 76..256) return null
        val raw = ByteArray(KEY_BYTES + CHECK_BYTES)
        var count = 0
        try {
            for (char in text) {
                if (char == '-' || char.isWhitespace()) continue
                if (count < PREFIX.length) {
                    if (char.uppercaseChar() != PREFIX[count++]) return null
                    continue
                }
                val offset = count++ - PREFIX.length
                val nibble = HEX.indexOf(char.uppercaseChar())
                if (nibble < 0 || offset >= raw.size * 2) return null
                val index = offset / 2
                raw[index] = if (offset % 2 == 0) (nibble shl 4).toByte() else (raw[index].toInt() or nibble).toByte()
            }
            if (count != PREFIX.length + raw.size * 2) return null
            val key = raw.copyOf(KEY_BYTES)
            val digest = MessageDigest.getInstance("SHA-256").digest(key)
            var difference = 0
            for (i in 0 until CHECK_BYTES) difference = difference or (digest[i].toInt() xor raw[KEY_BYTES + i].toInt())
            digest.fill(0)
            return if (difference == 0) key else null.also { key.fill(0) }
        } finally { raw.fill(0) }
    }
}
