package com.simplecraft.nuvia

import java.nio.ByteBuffer
import java.nio.ByteOrder
import org.junit.Assert.*
import org.junit.Test

class VaultImageInputTest {
    @Test fun videoContainersAndIsoImageBrandsRemainDistinct() {
        fun iso(brand: String) = ByteBuffer.allocate(24).putInt(24).put("ftyp".toByteArray())
            .put(brand.toByteArray()).putInt(0).put("isom".toByteArray()).put("mp42".toByteArray()).array()
        assertEquals(VaultEncodedFormat.ISO_MEDIA, VaultImageInput.probe(iso("mp42"), 1_219_545_556).format)
        assertEquals(VaultEncodedFormat.HEIF, VaultImageInput.probe(iso("mif1"), 276_448_478).format)
        assertEquals(VaultEncodedFormat.AVIF, VaultImageInput.probe(iso("avif"), 276_448_478).format)
        assertEquals(VaultEncodedFormat.UNKNOWN, VaultImageInput.probe("not a photo".toByteArray(), 12).format)
    }

    @Test fun animatedPreviewSkipsRemainingEncodedBytesAndRewritesItsRiffExtent() {
        val originalLength = 1_219_545_556L
        val prefix = java.util.Base64.getDecoder().decode(
            "UklGRoQAAABXRUJQVlA4WAoAAAACAAAABwAABwAAQU5JTQYAAAAAAAAAAABBTk1GKAAAAAAAAAAAAAcAAAcAAJYAAAJWUDhMDwAAAC8HwAEABxD9j/4HIqL/AQBBTk1GKAAAAAAAAAAAAAcAAAcAAJYAAABWUDhMDwAAAC8HwAEABxDR//4HIqL/AQA=")
        ByteBuffer.wrap(prefix).order(ByteOrder.LITTLE_ENDIAN).putInt(4, (originalLength - 8).toInt())
        val probe = VaultImageInput.probe(prefix, originalLength)
        assertEquals(originalLength, probe.riffLength)
        val offsets = mutableListOf<Long>()
        fun window() = VaultImageInput.firstWebpFrame(originalLength) { position, out ->
            offsets.add(position)
            prefix.copyInto(out, 0, position.toInt(), position.toInt() + out.size)
            out.size
        }
        val result = requireNotNull(window())
        assertEquals(listOf(12L, 30L, 44L), offsets)
        assertEquals(VaultImageInput.Window(92L, true), result)
        val partial = prefix.copyOfRange(5, 11)
        VaultImageInput.rewriteRiffLength(partial, 5, partial.size, result.length)
        assertArrayEquals(byteArrayOf(0, 0, 0, 'W'.code.toByte(), 'E'.code.toByte(), 'B'.code.toByte()), partial)
        prefix[20] = 0x0a // EXIF may follow the frames, so preserve the original orientation policy.
        assertNull(window())
    }
}
