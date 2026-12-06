package com.simplecraft.nuvia

import android.os.SystemClock
import android.os.Trace
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.analytics.AnalyticsListener

internal enum class MemoryResource(val markBoundaries: Boolean = false) {
    PUBLIC_PHOTO_DECODE, PUBLIC_ZOOM_DECODE, VAULT_PHOTO_DECODE, VAULT_ZOOM_DECODE,
    VAULT_IMAGE_THUMBNAIL, VAULT_VIDEO_THUMBNAIL, VAULT_THUMBNAIL_FALLBACK,
    VAULT_AUTHENTICATED_READER, VAULT_READER_CLEANUP, VAULT_STORAGE_OPERATION,
    PUBLIC_STILL(true), PUBLIC_ANIMATION(true), VAULT_STILL(true), VAULT_ANIMATION(true),
    DISPLAYED_ZOOM_TILES,
    PUBLIC_PLAYER(true), VAULT_PLAYER(true), WALLPAPER_PLAYER(true),
    VIDEO_DECODER, VIDEO_VIEW_BINDING, WALLPAPER_RENDER_OUTPUT,
}

/** Static trace names allow release-build timing without adding media identifiers to system traces. */
internal inline fun traceVideoTeardown(section: String, action: () -> Unit) {
    Trace.beginSection(section)
    try { action() } finally { Trace.endSection() }
}

/** Only counts and app-owned byte estimates, with no media, codec names or credentials. */
internal object MemoryTelemetry {
    private val enabled = BuildConfig.BUILD_TYPE == "profile"
    private val counts = IntArray(MemoryResource.entries.size)
    private val bytes = LongArray(MemoryResource.entries.size)
    @Volatile var recording: ProcessResourceSamples? = null

    fun open(kind: MemoryResource, count: Int = 1, allocatedBytes: Long = 0): Lease? =
        if (enabled) Lease(kind, count, allocatedBytes) else null

    inline fun <T> measure(kind: MemoryResource, action: () -> T): T {
        val lease = open(kind)
        return try { action() } finally { lease?.close() }
    }

    fun readerLimitReached() {
        recording?.mark(SystemClock.elapsedRealtime(), "VAULT_READER_LIMIT_REACHED")
    }

    @Synchronized
    fun snapshot(): Map<String, Any> = buildMap {
        for (kind in MemoryResource.entries) {
            if (counts[kind.ordinal] != 0) put("${kind.name}.count", counts[kind.ordinal])
            if (bytes[kind.ordinal] != 0L) put("${kind.name}.referencedBytes", bytes[kind.ordinal])
        }
    }

    @Synchronized
    private fun change(kind: MemoryResource, count: Int, allocatedBytes: Long) {
        counts[kind.ordinal] += count
        bytes[kind.ordinal] += allocatedBytes
    }

    class Lease internal constructor(
        private val kind: MemoryResource,
        private var count: Int,
        private var allocatedBytes: Long,
    ) : AutoCloseable {
        private var closed = false

        init {
            change(kind, count, allocatedBytes)
            mark("OPEN")
        }

        @Synchronized
        fun update(count: Int, allocatedBytes: Long) {
            if (closed) return
            change(kind, count - this.count, allocatedBytes - this.allocatedBytes)
            this.count = count
            this.allocatedBytes = allocatedBytes
        }

        @Synchronized
        override fun close() {
            if (closed) return
            closed = true
            change(kind, -count, -allocatedBytes)
            mark("CLOSE")
        }

        private fun mark(edge: String) {
            if (kind.markBoundaries) recording?.mark(SystemClock.elapsedRealtime(), "${kind.name}_$edge")
        }
    }
}

/** Callbacks count video decoder lifetimes reported by Media3. Player release ends ownership. */
@UnstableApi
internal class PlayerMemory private constructor(private val owner: MemoryTelemetry.Lease) :
    AnalyticsListener, AutoCloseable {
    private val decoders = MemoryTelemetry.open(MemoryResource.VIDEO_DECODER, count = 0)
    private var active = 0

    override fun onVideoDecoderInitialized(
        eventTime: AnalyticsListener.EventTime, decoderName: String,
        initializedTimestampMs: Long, initializationDurationMs: Long,
    ) {
        decoders?.update(++active, 0)
    }

    override fun onVideoDecoderReleased(eventTime: AnalyticsListener.EventTime, decoderName: String) {
        active = (active - 1).coerceAtLeast(0)
        decoders?.update(active, 0)
    }

    override fun close() {
        decoders?.close()
        owner.close()
    }

    companion object {
        fun attach(player: ExoPlayer, kind: MemoryResource): PlayerMemory? =
            MemoryTelemetry.open(kind)?.let { PlayerMemory(it).also(player::addAnalyticsListener) }
    }
}
