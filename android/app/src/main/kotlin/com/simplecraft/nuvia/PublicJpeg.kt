package com.simplecraft.nuvia

import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.io.PushbackInputStream

/** Copies baseline and progressive JPEG codestreams without decoding pixels. APP, COM, thumbnails,
 * XMP, ICC profiles and bytes after EOI are discarded. Only EXIF orientation is reconstructed. */
internal object PublicJpeg {
    fun copy(source: InputStream, destination: OutputStream, orientation: Int, check: () -> Unit = {}) {
        val stream = PushbackInputStream(source.buffered(), 8192)
        val input = DataInputStream(stream)
        val out = DataOutputStream(destination.buffered())
        fun invalid(): Nothing = throw IOException("Unsupported JPEG structure")
        if (input.readUnsignedShort() != 0xffd8) invalid()
        out.writeShort(0xffd8)
        if (orientation in 2..8) {
            out.writeShort(0xffe1)
            out.writeShort(34)
            out.writeBytes("Exif\u0000\u0000MM")
            out.writeShort(42)
            out.writeInt(8)
            out.writeShort(1)
            out.writeShort(0x0112)
            out.writeShort(3)
            out.writeInt(1)
            out.writeShort(orientation)
            out.writeShort(0)
            out.writeInt(0)
        }

        var markerAfterScan: Int? = null
        var hasFrame = false
        var hasScan = false
        val chunk = ByteArray(8192)
        while (true) {
            check()
            val marker = markerAfterScan ?: run {
                if (input.readUnsignedByte() != 255) invalid()
                var b = input.readUnsignedByte()
                while (b == 255) b = input.readUnsignedByte()
                b
            }
            markerAfterScan = null
            if (marker == 0xd9) {
                if (!hasFrame || !hasScan) invalid()
                out.writeShort(0xffd9)
                out.flush()
                return
            }
            val keep = when (marker) {
                0xc0, 0xc2 -> { hasFrame = true; true }
                0xc4, 0xdb, 0xdd -> true
                0xda -> { if (!hasFrame) invalid(); hasScan = true; true }
                in 0xe0..0xef, 0xfe -> false
                else -> invalid()
            }
            val length = input.readUnsignedShort()
            if (length < 2) invalid()
            if (keep) { out.writeShort(0xff00 or marker); out.writeShort(length) }
            var remaining = length - 2
            while (remaining > 0) {
                val n = minOf(remaining, chunk.size)
                input.readFully(chunk, 0, n)
                if (keep) out.write(chunk, 0, n)
                remaining -= n
            }
            if (marker != 0xda) continue
            markerAfterScan = copyEntropy(stream, out, chunk, check)
        }
    }

    /** JPEG scan data escapes literal FF as FF 00 and can contain restart markers. */
    private fun copyEntropy(
        input: PushbackInputStream, out: OutputStream, buffer: ByteArray, check: () -> Unit
    ): Int {
        var pendingMarker = false
        while (true) {
            check()
            val count = input.read(buffer)
            if (count < 0) throw IOException("Incomplete JPEG scan")
            var start = 0
            for (index in 0 until count) {
                val byte = buffer[index].toInt() and 255
                if (pendingMarker) {
                    start = index + 1
                    if (byte == 255) continue
                    pendingMarker = false
                    if (byte == 0 || byte in 0xd0..0xd7) {
                        out.write(255)
                        out.write(byte)
                    } else {
                        input.unread(buffer, start, count - start)
                        return byte
                    }
                } else if (byte == 255) {
                    out.write(buffer, start, index - start)
                    start = index + 1
                    pendingMarker = true
                }
            }
            if (!pendingMarker) out.write(buffer, start, count - start)
        }
    }
}
