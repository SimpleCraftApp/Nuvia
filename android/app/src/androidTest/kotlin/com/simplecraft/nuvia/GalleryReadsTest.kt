package com.simplecraft.nuvia

import android.net.Uri
import android.os.Handler
import android.os.Looper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.util.concurrent.CountDownLatch
import java.util.concurrent.RejectedExecutionException
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class GalleryReadsTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val main = Handler(Looper.getMainLooper())
    private fun onMain(action: () -> Unit) = instrumentation.runOnMainSync(action)
    private fun await(latch: CountDownLatch) = assertTrue(latch.await(10, TimeUnit.SECONDS))

    @Test fun boundedQueueRejectsPromptlyAndCancelledJobsFreeTheirSlots() {
        val reads = GalleryReads(main)
        val started = CountDownLatch(2)
        val release = CountDownLatch(1)
        val drained = CountDownLatch(17)
        val rejected = AtomicInteger()
        val cancelled = AtomicInteger()
        val completed = AtomicInteger()
        val bodies = AtomicInteger()
        val calls = IntArray(1003)
        fun submit(id: Int, read: () -> Int) = reads.submit(id, null, { read() }) { response ->
            calls[id]++
            when {
                response == null -> cancelled.incrementAndGet()
                response.exceptionOrNull() is RejectedExecutionException -> rejected.incrementAndGet()
                else -> {
                    assertEquals(id, response.getOrThrow())
                    completed.incrementAndGet()
                    drained.countDown()
                }
            }
        }

        try {
            onMain {
                repeat(2) { id ->
                    submit(id) {
                        bodies.incrementAndGet()
                        started.countDown()
                        await(release)
                        id
                    }
                }
            }
            await(started)
            onMain {
                for (id in 2 until 1002) submit(id) { bodies.incrementAndGet(); id }
                assertEquals(984, rejected.get())
                assertEquals(2, bodies.get())
                reads.cancel(0)
                reads.cancel(2)
                submit(1002) { bodies.incrementAndGet(); 1002 }
                assertEquals(2, cancelled.get())
            }
            release.countDown()
            // The active cancelled read still exits its worker but cannot publish.
            await(drained)
            onMain {
                assertEquals(17, completed.get())
                assertEquals(18, bodies.get())
                assertTrue(calls.all { it == 1 })
            }
        } finally {
            release.countDown()
            onMain { reads.close() }
        }
    }

    @Test fun equivalentAlbumClientsShareOneReadAndCancelIndependently() {
        val reads = GalleryReads(main)
        val started = CountDownLatch(1)
        val release = CountDownLatch(1)
        val finished = CountDownLatch(2)
        val scans = AtomicInteger()
        try {
            onMain {
                reads.submit(1, "album-full", {
                    scans.incrementAndGet()
                    started.countDown()
                    await(release)
                    it.throwIfCanceled()
                    "full"
                }) { assertNull(it) }
            }
            await(started)
            onMain {
                reads.submit(2, "album-full", { error("duplicate scan") }) {
                    assertEquals("full", it?.getOrThrow())
                    finished.countDown()
                }
                reads.cancel(1)
                reads.submit(3, "album-limited", { scans.incrementAndGet(); "limited" }) {
                    assertEquals("limited", it?.getOrThrow())
                    finished.countDown()
                }
            }
            release.countDown()
            await(finished)
            assertEquals(2, scans.get())
        } finally {
            release.countDown()
            onMain { reads.close() }
        }
    }

    @Test fun canonicalMediaUrisRetainAggregateAndNamedVolumes() {
        assertEquals(MediaKind.IMAGE, GalleryBridge.mediaKind(Uri.parse("content://media/external/images/media/10")))
        assertEquals(MediaKind.VIDEO, GalleryBridge.mediaKind(Uri.parse("content://media/0123-ABCD/video/media/10")))
        val base = "content://media/external_primary/images/media/"
        listOf("-1", "0", "010", "10?limit=1", "10#fragment", "10/", "%31%30").forEach {
            assertNull(it, GalleryBridge.mediaKind(Uri.parse(base + it)))
        }
        assertNull(GalleryBridge.mediaKind(Uri.parse("file:///example.jpg")))
    }
}
