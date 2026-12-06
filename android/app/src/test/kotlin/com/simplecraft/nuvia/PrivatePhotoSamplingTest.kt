package com.simplecraft.nuvia

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PrivatePhotoSamplingTest {
    @Test fun gridAndAlbumBucketsCoverMeasuredPhysicalPixels() {
        val source = PhotoSize(4032, 3024)
        val tile = PrivatePhotoSampling.viewport(361, 361)
        val cover = PrivatePhotoSampling.viewport(524, 425)
        assertEquals(PhotoSize(384, 384), tile)
        assertEquals(PhotoSize(576, 448), cover)
        val grid = PrivatePhotoSampling.thumbnail(source, tile)
        val album = PrivatePhotoSampling.thumbnail(source, cover)
        assertEquals(PhotoSize(512, 384), grid)
        assertTrue(album.width >= 524 && album.height >= 425)
        assertTrue(album.pixels > grid.pixels)
    }

    @Test fun panoramasAndFullscreenDecodeStayBounded() {
        val tile = PrivatePhotoSampling.thumbnail(PhotoSize(48_000, 4_000), PhotoSize(768, 768))
        assertEquals(PhotoSize(1536, 128), tile)
        val still = PrivatePhotoSampling.fullscreen(PhotoSize(4000, 3000), false)
        assertTrue(still.width > 2700 && still.pixels <= 6_005_000)
        assertEquals(PhotoSize(1280, 960), PrivatePhotoSampling.fullscreen(PhotoSize(4000, 3000), true))
    }

    @Test fun smallSourcesAreNeverUpscaledDuringDecode() {
        val source = PhotoSize(192, 64)
        assertEquals(source, PrivatePhotoSampling.thumbnail(source, PhotoSize(384, 384)))
        assertEquals(source, PrivatePhotoSampling.fullscreen(source, false))
    }
}
