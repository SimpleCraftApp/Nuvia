package com.simplecraft.nuvia

import org.junit.Assert.assertEquals
import org.junit.Test

class PhotoEditGeometryTest {
    @Test fun cropTargetsTheSamePixelsAfterFourRotations() {
        val start = EditCrop(.125f, .25f, .5f, .875f)
        val rotated = start.source(-1)
        assertEquals(EditCrop(.125f, .125f, .75f, .5f), rotated)
        assertEquals(start, rotated.source(1))
        assertEquals(start, rotated.source(-1).source(-1).source(-1))
    }

    @Test fun smallCropStaysAtOriginalResolutionAndLargeCropIsBounded() {
        assertEquals(1, editSample(PhotoTile(500, 500, 3500, 2500)))
        assertEquals(4, editSample(PhotoTile(0, 0, 12000, 8000)))
    }

    @Test fun centeredRatioAndMovingStayInsideSource() {
        val crop = EditCrop.centered(1f, 2f)
        assertEquals(EditCrop(.25f, 0f, .75f, 1f), crop)
        assertEquals(EditCrop(.5f, 0f, 1f, 1f), crop.move(2f, -.5f))
    }
}
