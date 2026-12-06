package com.simplecraft.nuvia

import android.app.Activity
import android.app.ActivityManager
import android.app.Application
import android.os.Build
import android.os.Bundle
import android.os.Debug
import android.os.Handler
import android.os.HandlerThread
import android.os.Process
import android.os.SystemClock
import android.view.FrameMetrics
import android.view.Window
import io.flutter.plugin.common.BinaryMessenger
import io.flutter.plugin.common.MethodChannel
import kotlin.math.ceil

internal enum class ThumbnailOutcome {
    COMPLETED, DECODE_FAILED, NO_PREVIEW, UNAVAILABLE, UNSUPPORTED, MEMORY_PRESSURE,
    SUPERSEDED, SESSION_ENDED, QUEUE_FULL, CANCELLED,
    SOURCE_IO, INVALID_IMAGE, TRUNCATED_IMAGE, AUTHENTICATION, READER_BUSY, VIDEO_OPEN, VIDEO_FRAME, STORAGE_BUSY;

    val cancellation get() = this in setOf(SUPERSEDED, SESSION_ENDED, QUEUE_FULL, CANCELLED)

    companion object {
        fun from(error: Exception): ThumbnailOutcome = when (error) {
            is android.os.OperationCanceledException -> CANCELLED
            is SecurityException, is java.io.FileNotFoundException -> UNAVAILABLE
            is ThumbnailFailure -> error.outcome
            is android.graphics.ImageDecoder.DecodeException -> when (error.error) {
                android.graphics.ImageDecoder.DecodeException.SOURCE_EXCEPTION -> SOURCE_IO
                android.graphics.ImageDecoder.DecodeException.SOURCE_INCOMPLETE -> TRUNCATED_IMAGE
                android.graphics.ImageDecoder.DecodeException.SOURCE_MALFORMED_DATA -> INVALID_IMAGE
                else -> DECODE_FAILED
            }
            is VaultFailure -> when (error.fault) {
                VaultFault.LOCKED -> SESSION_ENDED
                VaultFault.CANCELLED -> CANCELLED
                VaultFault.MISSING, VaultFault.KEY_UNAVAILABLE, VaultFault.ACCESS_DENIED -> UNAVAILABLE
                VaultFault.UNSUPPORTED -> UNSUPPORTED
                VaultFault.CORRUPT -> AUTHENTICATION
                VaultFault.BUSY -> if (error.storageLockBusy) STORAGE_BUSY else READER_BUSY
                VaultFault.IO -> SOURCE_IO
                else -> DECODE_FAILED
            }
            is java.io.IOException -> SOURCE_IO
            else -> DECODE_FAILED
        }
    }
}

internal class ThumbnailFailure(val outcome: ThumbnailOutcome, cause: Throwable? = null) :
    java.io.IOException(outcome.name, cause)

internal enum class VaultStage {
    AUTH_QUEUE, AUTH_RESULT, CREDENTIAL_READ, CREDENTIAL_KEYSTORE, PBKDF2, CREDENTIAL_COMPARE,
    RETRY_WRITE, PIN_OR_PATTERN, BIOMETRIC_PREPARE, BIOMETRIC_COMPLETE, SESSION_GRANT,
    COLLECTION_KEYSTORE, CATALOG_OPEN, CATALOG_RECOVERY, FIRST_PAGE, FIRST_GALLERY_FRAME, FIRST_THUMBNAIL,
    STORAGE_WAIT, STORAGE_HELD, PIN_RESULT_DELIVERY, AUTH_MAIN_DISPATCH
}

internal class VaultTiming private constructor(private val run: PerformanceSample) {
    private val start = System.nanoTime()
    fun finish(stage: VaultStage, domain: SecurityDomain? = null) = run.vault(stage, domain, System.nanoTime() - start)

    companion object {
        fun start(): VaultTiming? = ThumbnailTelemetry.active?.let(::VaultTiming)

        inline fun <T> measure(stage: VaultStage, action: () -> T): T {
            val timing = start()
            return try { action() } finally { timing?.finish(stage) }
        }
    }
}

internal object ThumbnailTelemetry {
    @Volatile var active: PerformanceSample? = null

    fun hit(privateMedia: Boolean) = active?.update(privateMedia) { hits++ }
    fun coalesced(privateMedia: Boolean) = active?.update(privateMedia) { joined++ }
    fun publicInvalidation(full: Boolean) = active?.update(false) {
        if (full) fullInvalidations++ else targetedInvalidations++
    }
    fun miss(privateMedia: Boolean): Ticket? = active?.let {
        it.update(privateMedia) { misses++ }
        Ticket(it, privateMedia)
    }

    class Ticket(private val run: PerformanceSample, private val privateMedia: Boolean) {
        private val queuedAt = System.nanoTime()
        fun queue(depth: Int) = run.update(privateMedia) { queuePeak = maxOf(queuePeak, depth) }
        fun start(concurrency: Int, submittedAtNanos: Long = queuedAt) = run.update(privateMedia) {
            val now = System.nanoTime()
            queueWait.add(now - queuedAt)
            attemptQueueWait.add(now - submittedAtNanos)
            decodePeak = maxOf(decodePeak, concurrency)
        }
        fun decode(nanos: Long) = run.update(privateMedia) { decodeTime.add(nanos) }
        fun provider(nanos: Long) = run.update(privateMedia) { providerTime.add(nanos) }
        fun webp(event: String) = run.update(privateMedia) {
            webpOutcomes[event] = (webpOutcomes[event] ?: 0) + 1
        }
        fun retry(outcome: ThumbnailOutcome) = run.update(privateMedia) { retryReasons[outcome.ordinal]++ }
        fun retryResult(attempts: Int, success: Boolean) {
            if (attempts > 0) run.update(privateMedia) { if (success) recovered++ else exhausted++ }
        }
        private val finished = java.util.concurrent.atomic.AtomicBoolean()
        fun finish(outcome: ThumbnailOutcome) {
            if (!finished.compareAndSet(false, true)) return
            run.update(privateMedia) {
                outcomes[outcome.ordinal]++
                when {
                    outcome == ThumbnailOutcome.COMPLETED -> {
                        completed++
                        latency.add(System.nanoTime() - queuedAt)
                    }
                    outcome.cancellation -> cancelled++
                    else -> failed++
                }
            }
        }
        fun cancel(outcome: ThumbnailOutcome = ThumbnailOutcome.CANCELLED) = finish(outcome)
    }
}

internal class TimingWindow(private val limit: Int = 2048) {
    private val samples = LongArray(limit)
    private var count = 0L

    fun add(nanos: Long) {
        if (nanos < 0L) return
        samples[(count % limit).toInt()] = nanos
        count++
    }

    fun summary(): Map<String, Any?> {
        val sorted = samples.copyOf(minOf(count, limit.toLong()).toInt()).apply { sort() }
        fun at(percentile: Double): Double? = sorted.takeIf { it.isNotEmpty() }?.let {
            it[(ceil(it.size * percentile).toInt() - 1).coerceIn(it.indices)] / 1_000_000.0
        }
        return mapOf("count" to count, "sampled" to sorted.size,
            "p50Ms" to at(.50), "p95Ms" to at(.95), "p99Ms" to at(.99))
    }
}

/** Only aggregate timings, sizes and counts are stored, with bounded sample windows. */
internal class PerformanceSample {
    class Thumbnails {
        var hits = 0
        var misses = 0
        var joined = 0
        var completed = 0
        var failed = 0
        var cancelled = 0
        val outcomes = IntArray(ThumbnailOutcome.entries.size)
        var queuePeak = 0
        var decodePeak = 0
        val latency = TimingWindow()
        val queueWait = TimingWindow()
        val attemptQueueWait = TimingWindow()
        val decodeTime = TimingWindow()
        val providerTime = TimingWindow()
        val webpOutcomes = linkedMapOf<String, Int>()
        var fullInvalidations = 0
        var targetedInvalidations = 0
        val retryReasons = IntArray(ThumbnailOutcome.entries.size)
        var recovered = 0
        var exhausted = 0
        fun report() = mapOf(
            "cacheHits" to hits, "decodeMisses" to misses, "joinedRequests" to joined,
            "cacheHitPercent" to (hits + misses + joined).takeIf { it > 0 }?.let { 100.0 * hits / it },
            "completed" to completed, "failed" to failed, "cancelled" to cancelled,
            "outcomes" to ThumbnailOutcome.entries.associate { it.name to outcomes[it.ordinal] },
            "peakQueued" to queuePeak, "peakConcurrent" to decodePeak,
            "requestToNativeResult" to latency.summary(), "queueWait" to queueWait.summary(),
            "attemptQueueWait" to attemptQueueWait.summary(),
            "providerTime" to providerTime.summary(), "boundedWebp" to webpOutcomes.toMap(),
            "fullInvalidations" to fullInvalidations, "targetedInvalidations" to targetedInvalidations,
            "decodeWork" to decodeTime.summary(), "automaticRetries" to
                ThumbnailOutcome.entries.filter { retryReasons[it.ordinal] > 0 }.associate { it.name to retryReasons[it.ordinal] },
            "recoveredAfterRetry" to recovered, "unresolvedAfterRetry" to exhausted
        )
    }

    private val publicGallery = Thumbnails()
    private val privateGallery = Thumbnails()
    private val vaultStages = linkedMapOf<String, TimingWindow>()
    private val privateBindings = IntArray(PrivateThumbnailState.entries.size)
    private val privateVisible = TimingWindow()
    private val privateAssignedToVisible = TimingWindow()
    private var privateDemand = 0
    private val frames = TimingWindow()
    private var deadlineSamples = 0
    private var overDeadline = 0
    private var droppedCallbacks = 0L
    private var refreshMin = Float.POSITIVE_INFINITY
    private var refreshMax = 0f
    private var collecting = true

    @Synchronized fun update(privateMedia: Boolean, record: Thumbnails.() -> Unit) {
        if (collecting) record(if (privateMedia) privateGallery else publicGallery)
    }

    @Synchronized fun vault(stage: VaultStage, domain: SecurityDomain?, nanos: Long) {
        if (collecting) vaultStages.getOrPut(if (domain == null) stage.name else "${domain.name}.${stage.name}") {
            TimingWindow(256)
        }.add(nanos)
    }

    @Synchronized fun privateThumbnailDemand() { if (collecting) privateDemand++ }

    @Synchronized fun privateThumbnailBinding(state: PrivateThumbnailState) { if (collecting) privateBindings[state.ordinal]++ }
    @Synchronized fun privateThumbnailVisible(requestToCommit: Long, assignedToCommit: Long) {
        if (!collecting) return
        privateVisible.add(requestToCommit)
        privateAssignedToVisible.add(assignedToCommit)
    }

    @Synchronized fun frame(total: Long, deadline: Long, dropped: Int) {
        if (!collecting) return
        frames.add(total)
        if (total >= 0 && deadline > 0) {
            deadlineSamples++
            if (total > deadline) overDeadline++
        }
        droppedCallbacks += dropped
    }

    @Synchronized fun display(rate: Float) {
        if (collecting && rate > 0) {
            refreshMin = minOf(refreshMin, rate)
            refreshMax = maxOf(refreshMax, rate)
        }
    }

    @Synchronized fun finish(): Map<String, Any?> {
        collecting = false
        return mapOf(
            "displayRefreshMinHz" to refreshMin.takeIf { it.isFinite() },
            "displayRefreshMaxHz" to refreshMax.takeIf { it > 0 },
            "windowFrameDuration" to frames.summary(), "deadlineSamples" to deadlineSamples,
            "framesOverDeadline" to overDeadline,
            "overDeadlinePercent" to deadlineSamples.takeIf { it > 0 }?.let { 100.0 * overDeadline / it },
            "droppedMetricsCallbacks" to droppedCallbacks,
            "publicThumbnail" to publicGallery.report(), "privateThumbnail" to privateGallery.report(),
            "vaultTiming" to vaultStages.mapValues { it.value.summary() },
            "privateThumbnailBindings" to mapOf("requested" to privateDemand,
                "completedPercent" to privateDemand.takeIf { it > 0 }?.let {
                    100.0 * privateBindings[PrivateThumbnailState.READY.ordinal] / it
                }, "outcomes" to PrivateThumbnailState.entries.associate { it.name to privateBindings[it.ordinal] },
                "requestToVisibleCommit" to privateVisible.summary(),
                "assignmentToVisibleCommit" to privateAssignedToVisible.summary())
        )
    }
}

internal class PerformanceDiagnostics(owner: Activity, messenger: BinaryMessenger, private val startup: StartupRecorder) :
    Application.ActivityLifecycleCallbacks {
    private val activity = owner
    private val channel = MethodChannel(messenger, "com.simplecraft.nuvia/performance")
    @Volatile private var resources: ProcessResourceSamples? = null
    @Volatile private var resourceHandler: Handler? = null
    @Volatile private var visible = true
    private val startedActivities = mutableSetOf<Activity>()
    private var deviceMemory: Map<String, Any>? = null
    private val sampleResources = object : Runnable {
        override fun run() {
            val handler = resourceHandler ?: return
            val window = resources ?: return
            val markedVisible = visible
            val now = SystemClock.elapsedRealtime()
            val cpu = Process.getElapsedCpuTime()
            val appResources = MemoryTelemetry.snapshot()
            val memory = Debug.MemoryInfo()
            Debug.getMemoryInfo(memory)
            val proc = readAnonymousMemory()
            val androidMemory = mapOf(
                "dalvikPssKiB" to memory.dalvikPss.takeIf { it > 0 },
                "nativePssKiB" to memory.nativePss.takeIf { it > 0 },
                "otherPssKiB" to memory.otherPss.takeIf { it > 0 },
                "javaHeapPrivateKiB" to memory.getMemoryStat("summary.java-heap")?.toLongOrNull(),
                "nativeHeapPrivateKiB" to memory.getMemoryStat("summary.native-heap")?.toLongOrNull(),
                "graphicsReportedKiB" to memory.getMemoryStat("summary.graphics")?.toLongOrNull()?.takeIf { it > 0 },
                "nativeAllocatorBytes" to Debug.getNativeHeapAllocatedSize(),
                "anonymousRssKiB" to proc.first,
                "processSwapKiB" to proc.second,
                "anonymousRssPlusProcessSwapKiB" to
                    proc.first?.let { anon -> proc.second?.let { anon + it } },
            )
            val runtime = Runtime.getRuntime()
            if (resourceHandler === handler && visible == markedVisible) {
                window.add(
                    now, cpu, memory.totalPss.toLong(), runtime.totalMemory() - runtime.freeMemory(),
                    markedVisible, androidMemory, appResources,
                )
                handler.postDelayed(this, 2000)
            } else if (resourceHandler === handler) handler.postDelayed(this, 2000)
        }
    }
    private var sample: PerformanceSample? = null
    private var worker: HandlerThread? = null
    private var samplingWorker: HandlerThread? = null
    private var window: Window? = null
    private var metrics: Window.OnFrameMetricsAvailableListener? = null

    init {
        channel.setMethodCallHandler { call, result ->
            when (call.method) {
                "start" -> { start(); result.success(null) }
                "stop" -> result.success(stop())
                "reset" -> { stop(); startup.reset(); result.success(null) }
                "armLaunch" -> startup.arm { written ->
                    if (written) result.success(startup.state())
                    else result.error("arm_failed", "Could not persist launch recording", null)
                }
                "launchState" -> result.success(startup.state())
                "markLaunch" -> {
                    val name = call.argument<String>("name")
                    val accepted = name in LaunchTiming.flutterMilestones &&
                        (name == "flutterFirstFrame" || (activity as? MainActivity)?.allowsGalleryForDiagnostics == true) &&
                        startup.mark(requireNotNull(name), call.argument<String>("sessionId"))
                    result.success(accepted)
                }
                else -> result.notImplemented()
            }
        }
    }

    private fun start() {
        stop()
        val run = PerformanceSample()
        sample = run
        ThumbnailTelemetry.active = run
        val thread = HandlerThread("Nuvia window metrics").apply { start() }
        worker = thread
        visible = true
        startedActivities.add(activity)
        val manager = activity.getSystemService(ActivityManager::class.java)
        val info = ActivityManager.MemoryInfo().also(manager::getMemoryInfo)
        deviceMemory = mapOf("totalRamBytes" to info.totalMem, "memoryClassMiB" to manager.memoryClass,
            "largeMemoryClassMiB" to manager.largeMemoryClass, "lowRamDevice" to manager.isLowRamDevice)
        resources = ProcessResourceSamples(SystemClock.elapsedRealtime()).also { MemoryTelemetry.recording = it }
        val sampler = HandlerThread("Nuvia process samples", Process.THREAD_PRIORITY_BACKGROUND).apply { start() }
        samplingWorker = sampler
        resourceHandler = Handler(sampler.looper).also { it.post(sampleResources) }
        activity.application.registerActivityLifecycleCallbacks(this)
        attach(activity, run)
    }

    @Suppress("DEPRECATION")
    private fun attach(owner: Activity, run: PerformanceSample) {
        val handler = worker?.let { Handler(it.looper) } ?: return
        detach()
        val display = owner.windowManager.defaultDisplay
        run.display(display.refreshRate)
        var nextRefreshSample = 0L
        val listener = Window.OnFrameMetricsAvailableListener { _, frame, dropped ->
            val now = android.os.SystemClock.uptimeMillis()
            if (now >= nextRefreshSample) {
                run.display(display.refreshRate)
                nextRefreshSample = now + 1000
            }
            run.frame(frame.getMetric(FrameMetrics.TOTAL_DURATION),
                if (Build.VERSION.SDK_INT >= 31) frame.getMetric(FrameMetrics.DEADLINE) else -1, dropped)
        }
        window = owner.window
        metrics = listener
        owner.window.addOnFrameMetricsAvailableListener(listener, handler)
    }

    private fun detach() {
        metrics?.let { window?.removeOnFrameMetricsAvailableListener(it) }
        window = null
        metrics = null
    }

    private fun stop(): Map<String, Any?>? {
        val previous = sample ?: return null
        sample = null
        if (ThumbnailTelemetry.active === previous) ThumbnailTelemetry.active = null
        activity.application.unregisterActivityLifecycleCallbacks(this)
        startedActivities.clear()
        detach()
        val handler = resourceHandler
        resourceHandler = null
        handler?.removeCallbacks(sampleResources)
        if (MemoryTelemetry.recording === resources) MemoryTelemetry.recording = null
        val usage = resources?.report()
        resources = null
        worker?.quitSafely()
        worker = null
        samplingWorker?.quitSafely()
        samplingWorker = null
        return previous.finish() + mapOf(
            "versionCode" to BuildConfig.VERSION_CODE, "versionName" to BuildConfig.VERSION_NAME,
            "processResources" to usage, "deviceMemory" to deviceMemory, "startup" to startup.report(),
        )
    }

    fun close() {
        stop()
        channel.setMethodCallHandler(null)
    }

    override fun onActivityResumed(activity: Activity) {
        markActivity(activity, "RESUMED")
        sample?.let { attach(activity, it) }
    }
    override fun onActivityPaused(activity: Activity) {
        if (window === activity.window) {
            markActivity(activity, "PAUSED")
            detach()
        }
    }

    private fun markActivity(activity: Activity, edge: String) {
        val surface = when (activity) {
            is MainActivity -> "GALLERY"
            is MediaViewerActivity -> "PUBLIC_VIEWER"
            is VaultActivity -> "VAULT"
            is WallpaperPreviewActivity -> "WALLPAPER_PREVIEW"
            else -> "OTHER_ACTIVITY"
        }
        resources?.mark(SystemClock.elapsedRealtime(), "${surface}_$edge")
    }
    override fun onActivityCreated(activity: Activity, state: Bundle?) = Unit
    override fun onActivityStarted(activity: Activity) {
        startedActivities.add(activity)
        updateVisibility()
    }
    override fun onActivityStopped(activity: Activity) {
        startedActivities.remove(activity)
        updateVisibility()
    }

    private fun updateVisibility() {
        val next = startedActivities.isNotEmpty()
        if (visible == next) return
        resources?.boundary()
        visible = next
        resources?.mark(SystemClock.elapsedRealtime(), if (next) "APP_VISIBLE" else "APP_BACKGROUND")
    }
    override fun onActivitySaveInstanceState(activity: Activity, state: Bundle) = Unit
    override fun onActivityDestroyed(activity: Activity) = Unit

}

/** Linux process counters may be absent on a particular Android build. */
private fun readAnonymousMemory(): Pair<Long?, Long?> {
    return try {
        java.io.File("/proc/self/status").bufferedReader().use { reader ->
            var anon: Long? = null
            var swap: Long? = null
            for (line in reader.lineSequence()) {
                when {
                    line.startsWith("RssAnon:") -> anon = parseProcessMemoryKiB(line)
                    line.startsWith("VmSwap:") -> swap = parseProcessMemoryKiB(line)
                }
                if (anon != null && swap != null) break
            }
            anon to swap
        }
    } catch (_: java.io.IOException) {
        null to null
    } catch (_: SecurityException) {
        null to null
    }
}

internal fun parseProcessMemoryKiB(line: String): Long? {
    val parts = line.substringAfter(':').trim().split(Regex("\\s+"))
    return if (parts.size == 2 && parts[1] == "kB") parts[0].toLongOrNull()?.takeIf { it >= 0 } else null
}
