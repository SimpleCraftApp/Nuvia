package com.simplecraft.nuvia

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PhotoGeometryTest {
    @Test
    fun exifOrientationMatchesAcrossIndependentDecoderOpens() {
        assertEquals(PhotoOrientation(6), PhotoOrientation(6))
        assertNotEquals(PhotoOrientation(6), PhotoOrientation(8))
    }

    @Test
    fun doubleTapKeepsTheFocalPointAndThenReturnsToFit() {
        val photo = PhotoTransform(PhotoSize(4000, 3000))
        photo.resize(1000, 750)
        val tap = PhotoPoint(650.0, 325.0)
        val focus = photo.imageAt(tap)
        photo.doubleTap(tap)
        assertEquals(4.0, photo.state.scale, .001)
        assertEquals(focus.x, photo.imageAt(tap).x, .001)
        assertEquals(focus.y, photo.imageAt(tap).y, .001)
        photo.doubleTap(tap)
        assertEquals(PhotoZoom(), photo.state)
    }

    @Test
    fun pinchTracksMovingFocusAndPanClampsAtTheImageEdge() {
        val photo = PhotoTransform(PhotoSize(3600, 3600))
        photo.resize(900, 900)
        val before = PhotoPoint(430.0, 450.0)
        val after = PhotoPoint(480.0, 510.0)
        val focus = photo.imageAt(before)
        photo.zoomBy(2.0, before, after)
        assertEquals(focus.x, photo.imageAt(after).x, .001)
        assertEquals(focus.y, photo.imageAt(after).y, .001)
        assertFalse(photo.atLeftEdge)
        photo.pan(20000.0, -20000.0)
        assertTrue(photo.atLeftEdge)
        assertEquals(0.0, photo.bounds.left, .001)
        assertEquals(900.0, photo.bounds.bottom, .001)
        photo.zoomBy(1000.0, after)
        assertEquals(photo.maxZoom, photo.state.scale, .001)
        photo.zoomBy(.0001, before)
        assertEquals(PhotoZoom(), photo.state)
    }

    @Test
    fun rotationAndRecreationKeepTheVisibleImageCenter() {
        val source = PhotoSize(8000, 8000)
        val photo = PhotoTransform(source)
        photo.resize(1200, 2000)
        photo.zoomBy(4.0, PhotoPoint(720.0, 930.0))
        val state = photo.state
        photo.resize(2000, 1200)
        assertEquals(state, photo.state)
        val restored = PhotoTransform(source, state)
        restored.resize(2000, 1200)
        assertEquals(state, restored.state)
        assertEquals(photo.bounds, restored.bounds)
    }

    @Test
    fun qualityAndMemoryDecisionsUseViewportAndBoundedVisibleTiles() {
        val source = PhotoSize(24000, 16000)
        val base = PhotoSampling.target(source, PhotoSize(1080, 2160), 2048, 2_200_000)
        assertEquals(PhotoSize(1080, 720), base)
        assertFalse(PhotoSampling.needsDetail(source, .045, base))
        assertTrue(PhotoSampling.needsDetail(source, .25, base))
        val area = PhotoRect(.47, .46, .53, .54)
        val tiles = photoTiles(source, area, 1.0, 24)
        assertEquals(1, tiles.sample)
        assertTrue(tiles.tiles.size in 1..24)
        assertTrue(tiles.tiles.all { it.left > 0 && it.right < source.width && it.right - it.left <= 384 })
        val constrained = photoTiles(source, area, 1.0, 8)
        assertTrue(constrained.sample > tiles.sample)
        assertTrue(constrained.tiles.size <= 8)

        val zoom = PhotoTransform(source)
        zoom.resize(1080, 2160)
        zoom.zoomBy(1000.0, PhotoPoint(540.0, 1080.0))
        val closeup = photoTiles(source, zoom.visible(), zoom.scale, 24)
        assertTrue(zoom.scale > 1.0)
        assertEquals(1, closeup.sample)

        val panorama = PhotoSampling.target(PhotoSize(80000, 400), PhotoSize(2160, 1080), 2048, 2_200_000)
        assertEquals(PhotoSize(2048, 10), panorama)
    }

    @Test
    fun swappedAndMirroredExifCoordinatesMapToEncodedRegions() {
        val rotation = PhotoOrientation(6)
        assertEquals(PhotoSize(1000, 4000), rotation.orientedSize(PhotoSize(4000, 1000)))
        assertEquals(PhotoPoint(.75, .5), rotation.fromRaw(.5, .25))
        assertEquals(PhotoRect(.25, .25, .5, .75), rotation.rawRect(PhotoRect(.25, .25, .75, .5)))
        val mirrored = PhotoOrientation(7)
        assertEquals(PhotoPoint(.75, .5), mirrored.fromRaw(.5, .25))
        assertEquals(PhotoRect(.5, .25, .75, .75), mirrored.rawRect(PhotoRect(.25, .25, .75, .5)))
    }
}
