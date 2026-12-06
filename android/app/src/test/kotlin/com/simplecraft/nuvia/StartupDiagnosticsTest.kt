package com.simplecraft.nuvia

import org.junit.Assert.*
import org.junit.Test

class StartupDiagnosticsTest {
    @Test fun launchUsesMonotonicOriginsAndKeepsFirstMilestonesOnly() {
        val launch = LaunchTiming("coldProcess", 100L, 200L)
        launch.mark("activityResumed", 240L)
        launch.mark("galleryAuthorized", 241L)
        launch.mark("flutterFirstFrame", 370L)
        launch.mark("galleryContent", 190L)
        assertNull(launch.report()["galleryContentMs"])
        launch.mark("galleryContent", 420L)
        launch.mark("galleryContent", 470L)
        assertEquals(320L, launch.report()["galleryContentMs"])
        assertEquals(270L, launch.report()["flutterFirstFrameMs"])
        assertEquals(100L, launch.report()["activityBeginMs"])
        assertTrue(launch.collecting(430L))
        launch.mark("firstVisibleThumbnail", 500L)
        assertFalse(launch.collecting(520L))
        val expired = LaunchTiming("hotReturn", 100L)
        expired.mark("firstVisibleThumbnail", 121_000L)
        assertNull(expired.report()["firstVisibleThumbnailMs"])
    }

    @Test fun eligibilityStartsAtActivityAndEarlierMilestonesCanArriveAfterThumbnail() {
        val launch = LaunchTiming("coldProcess", 100L, 90_000L)
        assertTrue(launch.collecting(90_003L))
        assertTrue(launch.mark("firstVisibleThumbnail", 90_003L))
        assertTrue(launch.collecting(90_004L))
        assertTrue(launch.mark("galleryAuthorized", 90_005L))
        assertTrue(launch.mark("activityResumed", 90_006L))
        assertTrue(launch.mark("flutterFirstFrame", 90_007L))
        assertTrue(launch.mark("galleryContent", 90_008L))
        assertFalse(launch.collecting(90_010L))
        assertEquals(89_905L, launch.report()["galleryAuthorizedMs"])
    }

    @Test fun resourceCountersExcludeIntervalsThatSpanVisibilityChanges() {
        val usage = ProcessResourceSamples()
        usage.add(1000, 50, 250, 500, true)
        usage.add(2000, 150, 320, 600, true)
        usage.boundary()
        usage.add(3000, 300, 270, 800, false)
        usage.add(5000, 340, 280, 750, false)
        val foreground = usage.report()["foreground"] as Map<*, *>
        val background = usage.report()["background"] as Map<*, *>
        assertEquals(100L, foreground["processCpuTimeMs"])
        assertEquals(10.0, foreground["meanCpuPercentOfOneCore"])
        assertEquals(320L, foreground["peakSampledPssKiB"])
        assertEquals(40L, background["processCpuTimeMs"])
        assertEquals(2.0, background["meanCpuPercentOfOneCore"])
        assertEquals(800L, background["peakSampledManagedHeapBytes"])
    }

    @Test fun boundedTimelineKeepsPeakAndSettledSampleOnTheSameClockAsEvents() {
        val usage = ProcessResourceSamples(startedAt = 10_000)
        usage.add(10_000, 5, 700, 100, true, mapOf("graphicsReportedKiB" to null),
            mapOf("PUBLIC_STILL.count" to 1))
        usage.mark(12_000, "PUBLIC_STILL_CLOSE")
        repeat(600) { usage.add(12_000L + 2000L * it, 10L + it, 400, 50, true) }
        val report = usage.report()
        assertEquals(1, report["discardedSamples"])
        val peak = report["peakPssSample"] as Map<*, *>
        assertEquals(0L, peak["elapsedMs"])
        assertEquals(700L, peak["pssKiB"])
        assertEquals(mapOf("PUBLIC_STILL.count" to 1), peak["appResources"])
        assertEquals(mapOf("graphicsReportedKiB" to null), peak["androidMemory"])
        val last = (report["memoryTimeline"] as List<*>).last() as Map<*, *>
        assertEquals(400L, last["pssKiB"])
        assertEquals(listOf(mapOf("elapsedMs" to 2000L, "event" to "PUBLIC_STILL_CLOSE")),
            report["memoryEvents"])
    }

    @Test fun imageTimingUsesTheSameClockAndLinuxMemoryCountersKeepTheirUnits() {
        val usage = ProcessResourceSamples(startedAt = 1000)
        usage.imageDecode(1100, 1150, 1230, mapOf("scope" to "vault", "encodedBytes" to 80L))
        val decode = (usage.report()["imageDecodes"] as List<*>).single() as Map<*, *>
        assertEquals(100L, decode["startElapsedMs"])
        assertEquals(150L, decode["headerElapsedMs"])
        assertEquals(230L, decode["endElapsedMs"])
        assertEquals(2048L, parseProcessMemoryKiB("RssAnon:\t2048 kB"))
        assertEquals(0L, parseProcessMemoryKiB("VmSwap:       0 kB"))
        assertNull(parseProcessMemoryKiB("RssAnon: unavailable"))
    }

    @Test fun unlockAttemptsUseOneOriginAndPeakOperationSurvivesDecodeRollover() {
        val usage = ProcessResourceSamples(startedAt = 1000)
        val attempt = usage.unlockAttempt(1_100_000_000L)
        attempt.mark(UnlockStep.CHECKING_COMMITTED, 1_115_000_000L)
        attempt.mark(UnlockStep.GALLERY_COMMITTED, 3_300_000_000L)
        val id = java.util.UUID.randomUUID()
        val token = usage.beginVaultDecode(id)
        usage.add(1500, 0, 600, 100, true)
        val decode = mapOf("operation" to token.operation, "sourceToken" to token.source, "decoderRoute" to "image_decoder")
        usage.imageDecode(1400, null, 1600, decode)
        usage.endVaultDecode(token)
        val reopen = usage.beginVaultDecode(id)
        assertEquals(token.source, reopen.source)
        assertNotEquals(token.operation, reopen.operation)
        usage.endVaultDecode(reopen)
        repeat(160) { usage.imageDecode(1700, null, 1800, emptyMap()) }
        val report = usage.report()
        val unlock = (report["vaultUnlocks"] as List<*>).single() as Map<*, *>
        assertEquals(100.0, unlock["submittedElapsedMs"])
        assertEquals(mapOf("CHECKING_COMMITTED" to 15.0, "GALLERY_COMMITTED" to 2200.0),
            unlock["elapsedFromSubmissionMs"])
        val peak = report["peakPssSample"] as Map<*, *>
        assertEquals(listOf(token.operation), peak["vaultDecodeOperations"])
        assertEquals(token.operation, ((report["peakVaultDecodes"] as List<*>).single() as Map<*, *>)["operation"])
        assertFalse(report.toString().contains(id.toString()))
    }
}
