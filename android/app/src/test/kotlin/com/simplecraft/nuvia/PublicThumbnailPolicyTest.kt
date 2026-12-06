package com.simplecraft.nuvia

import org.junit.Assert.*
import org.junit.Test

class PublicThumbnailPolicyTest {
    @Test fun notificationsDeduplicateAndBroadChangesDominateTheWindow() {
        val changes = ThumbnailChanges<Int>(2)
        assertEquals(listOf(1), changes.add(listOf(1, 1)))
        assertTrue(changes.add(listOf(1)).isEmpty())
        assertEquals(listOf(2), changes.add(listOf(2)))
        assertEquals(listOf(null), changes.add(listOf(3)))
        assertTrue(changes.add(listOf(1, null)).isEmpty())
        assertEquals(listOf(null), changes.take())
        assertEquals(listOf(1), changes.add(listOf(1)))
        assertEquals(listOf(null), changes.add(listOf(null)))
    }

    @Test fun expensiveWorkCannotDisplaceVisibleOrdinaryWorkOrOccupyBothSlots() {
        val ordinary = ThumbnailDemand(ThumbnailPriority.VISIBLE, video = false)
        val expensive = ordinary.copy(expensive = true)
        val video = ordinary.copy(video = true)
        val queue = linkedMapOf("large" to expensive, "ordinary" to ordinary, "video" to video)
        assertEquals("ordinary", ThumbnailAdmission.next(queue, emptyList(), 2))
        assertEquals("ordinary", ThumbnailAdmission.next(queue, listOf(expensive), 2))
        assertNull(ThumbnailAdmission.next(mapOf("video" to video), listOf(expensive), 2))
        assertNull(ThumbnailAdmission.next(queue, listOf(expensive), 1))
    }

    @Test fun hugeLogicalWebpHasBoundedFirstFrameAndRejectsBadChunkSizes() {
        val largeLength = 1_219_545_556L
        val fixture = java.util.Base64.getDecoder().decode(
            "UklGRoQAAABXRUJQVlA4WAoAAAACAAAABwAABwAAQU5JTQYAAAAAAAAAAABBTk1GKAAAAAAAAAAAAAcAAAcAAJYAAAJWUDhMDwAAAC8HwAEABxD9j/4HIqL/AQBBTk1GKAAAAAAAAAAAAAcAAAcAAJYAAABWUDhMDwAAAC8HwAEABxDR//4HIqL/AQA=")
        var requested = 0
        fun window(logicalLength: Long) = VaultImageInput.firstWebpFrame(logicalLength) { offset, bytes ->
            requested += bytes.size
            assertTrue(offset < 64)
            val count = minOf(bytes.size, fixture.size - offset.toInt())
            fixture.copyInto(bytes, 0, offset.toInt(), offset.toInt() + count)
            count
        }
        assertEquals(92L, window(largeLength)?.length)
        assertEquals(27, requested)
        assertNull(window(91))
        for (index in 48..51) fixture[index] = 0xff.toByte()
        assertNull(window(largeLength))
        assertTrue(PublicWebpThumbnail.fitsCanvas(4096, 4096))
        assertFalse(PublicWebpThumbnail.fitsCanvas(8192, 8192))
        assertFalse(PublicWebpThumbnail.fitsCanvas(Int.MAX_VALUE, Int.MAX_VALUE))
    }
}
