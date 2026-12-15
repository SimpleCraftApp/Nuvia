package com.simplecraft.nuvia

import org.junit.Assert.*
import org.junit.Test

class SimilarPhotosTest {
    @Test fun brightnessShiftIsNotConfusedWithDifferentContentOrFlatColors() {
        fun sample(seed: Int, shift: Int = 0) = PhotoSignature(IntArray(72) {
            (((it * (seed + 13) + seed * 39) % 230) + shift) * 0x010101
        })
        for (i in 0 until 100) {
            val a = sample(i)
            val b = sample(i, 6)
            assertTrue(a.bands().zip(b.bands()).any { it.first == it.second } && a.resembles(b))
            assertFalse(a.resembles(sample(i + 1)))
        }
        val flat = PhotoSignature(IntArray(72))
        assertFalse(flat.resembles(flat))
    }
}
