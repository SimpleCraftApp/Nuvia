package com.aylinlabs.nuvia

import android.app.Activity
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

internal object ThumbnailTelemetry {
    @Volatile var active: PerformanceSample? = null

    fun hit(privateMedia: Boolean) = active?.update(privateMedia) { hits++ }
    fun coalesced(privateMedia: Boolean) = active?.update(privateMedia) { joined++ }
    fun miss(privateMedia: Boolean): Ticket? = active?.let {
        it.update(privateMedia) { misses++ }
        Ticket(it, privateMedia)
    }

    class Ticket(private val run: PerformanceSample, private val privateMedia: Boolean) {
        private val queuedAt = System.nanoTime()
        fun queue(depth: Int) = run.update(privateMedia) { queuePeak = maxOf(queuePeak, depth) }
        fun start(concurrency: Int) = run.update(privateMedia) {
            queueWait.add(System.nanoTime() - queuedAt)
            decodePeak = maxOf(decodePeak, concurrency)
        }
        fun finish(success: Boolean) = run.update(privateMedia) {
            if (success) {
                completed++
                latency.add(System.nanoTime() - queuedAt)
            } else failed++
        }
        fun cancel() = run.update(privateMedia) { cancelled++ }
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
        var queuePeak = 0
        var decodePeak = 0
        val latency = TimingWindow()
        val queueWait = TimingWindow()
        fun report() = mapOf(
            "cacheHits" to hits, "decodeMisses" to misses, "joinedRequests" to joined,
            "cacheHitPercent" to (hits + misses + joined).takeIf { it > 0 }?.let { 100.0 * hits / it },
            "completed" to completed, "failed" to failed, "cancelled" to cancelled,
            "peakQueued" to queuePeak, "peakConcurrent" to decodePeak,
            "requestToNativeResult" to latency.summary(), "queueWait" to queueWait.summary()
        )
    }

    private val publicGallery = Thumbnails()
    private val privateGallery = Thumbnails()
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
            "publicThumbnail" to publicGallery.report(), "privateThumbnail" to privateGallery.report()
        )
    }
}

internal class PerformanceDiagnostics(owner: Activity, messenger: BinaryMessenger) :
    Application.ActivityLifecycleCallbacks {
    private val activity = owner
    private val channel = MethodChannel(messenger, "com.aylinlabs.nuvia/performance")
    private val launchPrefs = owner.getSharedPreferences("nuvia_profile_diagnostics", Activity.MODE_PRIVATE)
    private var launch: LaunchTiming? = null
    private var launchSequence = 0
    private var firstActivity = true
    private var activityBegan = 0L
    private var activityStarted = false
    private var resources: ProcessResourceSamples? = null
    @Volatile private var resourceHandler: Handler? = null
    @Volatile private var visible = true
    private val sampleResources = object : Runnable {
        override fun run() {
            val handler = resourceHandler ?: return
            val window = resources ?: return
            val markedVisible = visible
            val now = SystemClock.elapsedRealtime()
            val cpu = Process.getElapsedCpuTime()
            val pss = Debug.getPss()
            val runtime = Runtime.getRuntime()
            if (resourceHandler === handler && visible == markedVisible) {
                window.add(now, cpu, pss, runtime.totalMemory() - runtime.freeMemory(), markedVisible)
                handler.postDelayed(this, 2000)
            } else if (resourceHandler === handler) handler.postDelayed(this, 2000)
        }
    }
    private var sample: PerformanceSample? = null
    private var worker: HandlerThread? = null
    private var window: Window? = null
    private var metrics: Window.OnFrameMetricsAvailableListener? = null

    init {
        channel.setMethodCallHandler { call, result ->
            when (call.method) {
                "start" -> { start(); result.success(null) }
                "stop" -> result.success(stop())
                "reset" -> {
                    stop()
                    launch = null
                    launchPrefs.edit().remove(ARMED_KEY).apply()
                    result.success(null)
                }
                "armLaunch" -> {
                    launch = null
                    launchPrefs.edit().putBoolean(ARMED_KEY, true).apply()
                    result.success(launchState())
                }
                "launchState" -> result.success(launchState())
                "markLaunch" -> {
                    val name = call.argument<String>("name")
                    if (call.argument<Int>("sequence") == launchSequence && name in LaunchTiming.flutterMilestones &&
                        (name == "flutterFirstFrame" || (activity as? MainActivity)?.allowsGalleryForDiagnostics == true)) {
                        launch?.mark(requireNotNull(name), SystemClock.uptimeMillis())
                    }
                    result.success(null)
                }
                else -> result.notImplemented()
            }
        }
    }

    fun activityCreated(startedAt: Long) {
        activityBegan = startedAt
        firstActivity = !activityCreatedInProcess
        activityCreatedInProcess = true
    }

    fun activityStarting(startedAt: Long) {
        val firstStart = !activityStarted
        activityStarted = true
        if (!launchPrefs.getBoolean(ARMED_KEY, false)) return
        launchPrefs.edit().remove(ARMED_KEY).apply()
        val kind = when {
            !firstStart -> "hotReturn"
            firstActivity -> "coldProcess"
            else -> "warmActivity"
        }
        val from = when (kind) {
            "coldProcess" -> Process.getStartUptimeMillis().coerceAtMost(activityBegan)
            "warmActivity" -> activityBegan
            else -> startedAt
        }
        launchSequence++
        launch = LaunchTiming(kind, from, if (firstStart) activityBegan else startedAt)
    }

    fun activityResumed() { launch?.mark("activityResumed", SystemClock.uptimeMillis()) }

    private fun launchState() = mapOf(
        "armed" to launchPrefs.getBoolean(ARMED_KEY, false),
        "sequence" to launchSequence,
        "recording" to (launch?.collecting(SystemClock.uptimeMillis()) == true),
        "timing" to launch?.report(),
    )

    private fun start() {
        stop()
        val run = PerformanceSample()
        sample = run
        ThumbnailTelemetry.active = run
        val thread = HandlerThread("Nuvia window metrics").apply { start() }
        worker = thread
        visible = true
        resources = ProcessResourceSamples()
        resourceHandler = Handler(thread.looper).also { it.post(sampleResources) }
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
        detach()
        val handler = resourceHandler
        resourceHandler = null
        handler?.removeCallbacks(sampleResources)
        val usage = resources?.report()
        resources = null
        worker?.quitSafely()
        worker = null
        return previous.finish() + mapOf("processResources" to usage, "startup" to launch?.report())
    }

    fun close() {
        stop()
        channel.setMethodCallHandler(null)
    }

    override fun onActivityResumed(activity: Activity) {
        if (!visible) resources?.boundary()
        visible = true
        sample?.let { attach(activity, it) }
    }
    override fun onActivityPaused(activity: Activity) {
        if (window === activity.window) {
            visible = false
            resources?.boundary()
            detach()
        }
    }
    override fun onActivityCreated(activity: Activity, state: Bundle?) = Unit
    override fun onActivityStarted(activity: Activity) = Unit
    override fun onActivityStopped(activity: Activity) = Unit
    override fun onActivitySaveInstanceState(activity: Activity, state: Bundle) = Unit
    override fun onActivityDestroyed(activity: Activity) = Unit

    private companion object {
        const val ARMED_KEY = "recordNextLaunch"
        var activityCreatedInProcess = false
    }
}
