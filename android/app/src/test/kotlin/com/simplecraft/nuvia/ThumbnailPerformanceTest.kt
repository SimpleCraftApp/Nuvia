package com.simplecraft.nuvia

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ThumbnailPerformanceTest {
    private val visible = ThumbnailDemand(ThumbnailPriority.VISIBLE, false)
    private val video = ThumbnailDemand(ThumbnailPriority.VISIBLE, true)
    private val ahead = ThumbnailDemand(ThumbnailPriority.AHEAD, false)
    private val nearby = ThumbnailDemand(ThumbnailPriority.NEARBY, false)

    @Test fun visibleMediaOvertakesPrefetchWithFifoWithinPriority() {
        val queued = linkedMapOf("behind" to nearby, "ahead" to ahead, "first" to visible, "second" to visible)
        assertEquals("first", ThumbnailAdmission.next(queued, listOf(ahead), 2))
        assertEquals("behind", ThumbnailAdmission.replaceFor(queued, ThumbnailPriority.VISIBLE))
        queued.remove("first")
        assertEquals("second", ThumbnailAdmission.next(queued, emptyList(), 2))
        assertNull(ThumbnailAdmission.replaceFor(mapOf("visible" to visible), ThumbnailPriority.VISIBLE))
    }

    @Test fun prefetchAndVideoCannotFillBothWorkers() {
        assertNull(ThumbnailAdmission.next(mapOf("prefetch" to nearby), listOf(ahead), 2))
        assertNull(ThumbnailAdmission.next(mapOf("video" to video), listOf(video), 2))
        assertEquals("photo", ThumbnailAdmission.next(linkedMapOf("video" to video, "photo" to visible), listOf(video), 2))
        assertNull(ThumbnailAdmission.next(mapOf("photo" to visible), listOf(video), 1))
    }

    @Test fun itemNotificationTargetsOnlyMatchingMediaAcrossCollectionAliases() {
        val image = ThumbnailMediaIdentity.fromPath("media", listOf("external_primary", "images", "media", "42"))!!
        val sameFile = ThumbnailMediaIdentity.fromPath("media", listOf("external", "file", "42"))!!
        assertTrue(image.matches(sameFile))
        assertFalse(image.matches(ThumbnailMediaIdentity("card", 42)))
        assertFalse(image.matches(ThumbnailMediaIdentity("external_primary", 43)))
        assertNull(ThumbnailMediaIdentity.fromPath("media", listOf("external", "images", "media")))
        assertNull(ThumbnailMediaIdentity.fromPath("other", listOf("external", "file", "42")))
    }

    @Test fun aThumbnailTicketRecordsOnlyItsFirstTerminalOutcome() {
        val sample = PerformanceSample()
        val stale = ThumbnailTelemetry.Ticket(sample, privateMedia = true)
        stale.cancel(ThumbnailOutcome.SUPERSEDED)
        stale.finish(ThumbnailOutcome.COMPLETED)
        val missing = ThumbnailTelemetry.Ticket(sample, privateMedia = true)
        missing.finish(ThumbnailOutcome.from(VaultFailure(VaultFault.MISSING)))
        missing.cancel(ThumbnailOutcome.SESSION_ENDED)
        val report = sample.finish()["privateThumbnail"] as Map<*, *>
        assertEquals(0, report["completed"])
        assertEquals(1, report["failed"])
        assertEquals(1, report["cancelled"])
        val outcomes = report["outcomes"] as Map<*, *>
        assertEquals(1, outcomes["SUPERSEDED"])
        assertEquals(1, outcomes["UNAVAILABLE"])
        assertEquals(0, outcomes["SESSION_ENDED"])
    }

    @Test fun aggregateDiagnosticsExcludeUnsupportedDeadlinesAndLateResults() {
        val sample = PerformanceSample()
        sample.frame(9_000_000, -1, 2)
        sample.frame(11_000_000, 10_000_000, 0)
        sample.frame(8_000_000, 10_000_000, 0)
        sample.update(privateMedia = true) { hits++ }
        val report = sample.finish()
        sample.update(privateMedia = true) { hits++ }
        assertEquals(report, sample.finish())
        assertEquals(50.0, report["overDeadlinePercent"])
        assertEquals(2L, report["droppedMetricsCallbacks"])
        assertEquals(1, (report["privateThumbnail"] as Map<*, *>)["cacheHits"])
    }
}
