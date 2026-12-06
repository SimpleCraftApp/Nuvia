package com.simplecraft.nuvia

import org.junit.Assert.*
import org.junit.Test

class AdaptivePlaybackTest {
    @Test fun presetFramesKeepTheirRatioInsideLandscapeAndPortraitViewports() {
        val tall = requireNotNull(VideoRatio.presets["9:16"])
        val wide = requireNotNull(VideoRatio.presets["21:9"])
        assertEquals(360 to 640, tall.frame(1280, 640))
        assertEquals(360 to 154, wide.frame(360, 780))
        assertEquals(400 to 300, VideoRatio.presets["4:3"]?.frame(500, 300))
        assertEquals(0 to 300, tall.frame(0, 300))
    }

    @Test fun customRatiosRejectInvalidAndExcessiveInputs() {
        for (invalid in listOf(0.0, -.5, Double.NaN, Double.POSITIVE_INFINITY, 10001.0)) {
            assertNull(VideoRatio.valid(invalid, 1.0))
            assertNull(VideoRatio.valid(1.0, invalid))
        }
        assertNull(VideoRatio.valid(16.0, 1.0))
        assertTrue(requireNotNull(VideoRatio.valid(32.0, 18.0)).matches(requireNotNull(VideoRatio.presets["16:9"])))
    }

    @Test fun wallpaperFramingIsCoverBoundedAndUsesTheSameNormalizedCoordinatesOnResize() {
        val default = WallpaperCrop().bounds(1920, 1080, 1080, 1920)
        assertEquals(1f, default.height, .0001f)
        assertEquals(.31640625f, default.width, .0001f)
        assertEquals((1 - default.width) / 2, default.left, .0001f)
        val edge = WallpaperCrop(2f, 1f, 0f).bounds(1920, 1080, 1080, 1920)
        assertEquals(1f, edge.left + edge.width, .0001f)
        assertEquals(0f, edge.top, .0001f)
        assertEquals(.5f, edge.height, .0001f)
        assertEquals(edge, WallpaperCrop(2f, 1f, 0f).bounds(1920, 1080, 540, 960))
        assertEquals(WallpaperCrop(), WallpaperCrop(Float.NaN, Float.NaN, Float.POSITIVE_INFINITY).normalized())
    }

    @Test fun wallpaperPreviewOwnsTheOnlyDecoderLeaseAndReturnsItWhenHidden() {
        val installed = Any()
        val systemPreview = Any()
        val appPreview = Any()
        val events = mutableListOf<String>()
        fun change(name: String): (Boolean) -> Unit = { events += name + it }
        try {
            WallpaperPlaybackOwner.request(installed, 1, true, change("installed"))
            WallpaperPlaybackOwner.request(systemPreview, 2, true, change("system"))
            WallpaperPlaybackOwner.request(appPreview, 3, true, change("app"))
            WallpaperPlaybackOwner.request(appPreview, 3, false, change("app"))
            WallpaperPlaybackOwner.request(systemPreview, 2, false, change("system"))
            WallpaperPlaybackOwner.request(installed, 1, false, change("installed"))
            assertEquals(listOf("installedtrue", "installedfalse", "systemtrue", "systemfalse",
                "apptrue", "appfalse", "systemtrue", "systemfalse", "installedtrue", "installedfalse"), events)
        } finally {
            WallpaperPlaybackOwner.request(appPreview, 3, false) {}
            WallpaperPlaybackOwner.request(systemPreview, 2, false) {}
            WallpaperPlaybackOwner.request(installed, 1, false) {}
        }
    }

    @Test fun timelineIdentifiesIncompleteSessionsWithoutInventedMilestones() {
        val timing = LaunchTiming("coldProcess", 1L, 250L, "diagnostic-token")
        timing.mark("activityResumed", 320L)
        assertEquals("diagnostic-token", timing.report(350L)["sessionId"])
        assertEquals("recording", timing.report(350L)["status"])
        assertEquals(319L, timing.report(350L)["activityResumedMs"])
        assertNull(timing.report(350L)["galleryContentMs"])
        assertEquals("incomplete", timing.report(130_000L)["status"])
    }

    @Test fun thumbnailCausesRemainFailuresAndAuthenticationIsDistinct() {
        assertEquals(ThumbnailOutcome.SOURCE_IO, ThumbnailOutcome.from(java.io.IOException("not exported")))
        assertEquals(ThumbnailOutcome.AUTHENTICATION, ThumbnailOutcome.from(VaultFailure(VaultFault.CORRUPT)))
        assertEquals(ThumbnailOutcome.READER_BUSY, ThumbnailOutcome.from(VaultFailure(VaultFault.BUSY)))
        assertEquals(ThumbnailOutcome.VIDEO_OPEN, ThumbnailOutcome.from(
            ThumbnailFailure(ThumbnailOutcome.VIDEO_OPEN, IllegalArgumentException("not exported"))))
        assertFalse(ThumbnailOutcome.SOURCE_IO.cancellation)
        assertFalse(ThumbnailOutcome.AUTHENTICATION.cancellation)
        assertTrue(ThumbnailOutcome.SESSION_ENDED.cancellation)
    }
}
