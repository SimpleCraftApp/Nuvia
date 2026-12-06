package com.simplecraft.nuvia

internal enum class VaultEncodedFormat {
    JPEG, PNG, GIF, WEBP, AVIF, HEIF, ISO_MEDIA, EBML, AVI, UNKNOWN;

    val canContainVideo get() = this == ISO_MEDIA || this == EBML || this == AVI
}

/** Recognizes container signatures. An ambiguous container still needs a verified video track. */
internal object VaultImageInput {
    const val PREFIX_BYTES = 64
    const val MAX_WEBP_THUMBNAIL_BYTES = 16L * 1024 * 1024

    data class Window(val length: Long, val rewriteRiffLength: Boolean = false)
    data class Probe(val format: VaultEncodedFormat, val riffLength: Long? = null)

    fun probe(prefix: ByteArray, fileLength: Long): Probe {
        val format = when {
            prefix.size >= 3 && prefix[0] == 0xff.toByte() && prefix[1] == 0xd8.toByte() &&
                prefix[2] == 0xff.toByte() -> VaultEncodedFormat.JPEG
            prefix.startsWithPng() -> VaultEncodedFormat.PNG
            prefix.matches(0, "GIF87a") || prefix.matches(0, "GIF89a") -> VaultEncodedFormat.GIF
            prefix.matches(0, "RIFF") && prefix.matches(8, "WEBP") ->
                return Probe(VaultEncodedFormat.WEBP, (prefix.littleUInt(4) + 8).takeIf { it in 20..fileLength })
            prefix.matches(0, "RIFF") && prefix.matches(8, "AVI ") -> VaultEncodedFormat.AVI
            prefix.size >= 4 && prefix[0] == 0x1a.toByte() && prefix[1] == 0x45.toByte() &&
                prefix[2] == 0xdf.toByte() && prefix[3] == 0xa3.toByte() -> VaultEncodedFormat.EBML
            prefix.size >= 16 && prefix.matches(4, "ftyp") -> isoFormat(prefix)
            prefix.matches(4, "moov") || prefix.matches(4, "mdat") -> VaultEncodedFormat.ISO_MEDIA
            else -> VaultEncodedFormat.UNKNOWN
        }
        return Probe(format)
    }

    private fun isoFormat(prefix: ByteArray): VaultEncodedFormat {
        val size = prefix.littleUInt(0).let { java.lang.Integer.reverseBytes(it.toInt()).toLong() and 0xffffffffL }
        val brands = buildSet {
            if (size >= 16) {
                add(String(prefix, 8, 4, Charsets.ISO_8859_1))
                for (index in 16 until minOf(size, prefix.size.toLong()).toInt() - 3 step 4) {
                    add(String(prefix, index, 4, Charsets.ISO_8859_1))
                }
            }
        }
        return when {
            "avif" in brands || "avis" in brands -> VaultEncodedFormat.AVIF
            brands.any { it in heifBrands } -> VaultEncodedFormat.HEIF
            else -> VaultEncodedFormat.ISO_MEDIA
        }
    }

    fun firstWebpFrame(length: Long, read: (Long, ByteArray) -> Int): Window? {
        val header = ByteArray(9)
        var offset = 12L
        var animation = false
        repeat(64) {
            if (offset + 8 > minOf(length, MAX_WEBP_THUMBNAIL_BYTES)) return null
            val count = read(offset, header)
            if (count < 8) return null
            val size = header.littleUInt(4)
            val end = offset + 8 + size + (size and 1L)
            if (end > minOf(length, MAX_WEBP_THUMBNAIL_BYTES)) return null
            when {
                offset == 12L -> {
                    // Preserve EXIF orientation and other visible metadata by leaving these sources intact.
                    if (!header.matches(0, "VP8X") || size != 10L || count < 9 ||
                        header[8].toInt() and 0x02 == 0 || header[8].toInt() and 0x0c != 0) return null
                }
                header.matches(0, "ANIM") -> animation = size == 6L
                header.matches(0, "ANMF") -> return Window(end, rewriteRiffLength = true).takeIf { animation && size >= 16 }
            }
            offset = end
        }
        return null
    }

    fun rewriteRiffLength(data: ByteArray, offset: Long, read: Int, length: Long) {
        for (position in maxOf(4L, offset) until minOf(8L, offset + read)) {
            data[(position - offset).toInt()] = ((length - 8) shr ((position - 4).toInt() * 8)).toByte()
        }
    }

    private fun ByteArray.startsWithPng() = size >= 8 && this[0] == 0x89.toByte() &&
        matches(1, "PNG\r\n\u001a\n")

    private fun ByteArray.matches(offset: Int, value: String): Boolean =
        size >= offset + value.length && value.indices.all { this[offset + it] == value[it].code.toByte() }

    private fun ByteArray.littleUInt(offset: Int): Long =
        (0..3).fold(0L) { value, index -> value or ((this[offset + index].toLong() and 255) shl (8 * index)) }

    private val heifBrands = setOf("mif1", "msf1", "heic", "heix", "hevc", "hevx", "heim", "heis")
}
