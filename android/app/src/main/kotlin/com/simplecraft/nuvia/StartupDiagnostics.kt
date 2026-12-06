package com.simplecraft.nuvia

/** Window and gallery milestones use Android uptime, with no wall clock or item data. */
internal class LaunchTiming(
    private val kind: String,
    private val beganMs: Long,
    private val activityBeganMs: Long = beganMs,
    private val sessionId: String? = null,
) {
    private val times = linkedMapOf<String, Long>()

    fun collecting(now: Long) = withinWindow(now) &&
        !times.keys.containsAll(requiredMilestones)

    private fun withinWindow(now: Long) = now - activityBeganMs in 0..120_000

    fun mark(name: String, now: Long): Boolean {
        if (!withinWindow(now)) return false
        times.putIfAbsent(name, now - beganMs)
        return true
    }

    fun report(now: Long = activityBeganMs): Map<String, Any?> = mapOf(
        "sessionId" to sessionId,
        "status" to when {
            times.keys.containsAll(requiredMilestones) -> "complete"
            withinWindow(now) -> "recording"
            else -> "incomplete"
        },
        "kind" to kind,
        "origin" to if (kind == "coldProcess") "process uptime start" else "activity callback entry",
        "activityBeginMs" to activityBeganMs - beganMs,
        "activityResumedMs" to times["activityResumed"],
        "flutterFirstFrameMs" to times["flutterFirstFrame"],
        "galleryAuthorizedMs" to times["galleryAuthorized"],
        "galleryContentMs" to times["galleryContent"],
        "firstVisibleThumbnailMs" to times["firstVisibleThumbnail"],
    )

    companion object {
        val flutterMilestones = setOf("flutterFirstFrame", "galleryContent", "firstVisibleThumbnail")
        val requiredMilestones = flutterMilestones + setOf("activityResumed", "galleryAuthorized")
    }
}

/** Samples process CPU time and PSS while the tester explicitly records. */
internal class ProcessResourceSamples(private val startedAt: Long = 0) {
    data class DecodeToken(val operation: Int, val source: Int)
    private data class Point(val time: Long, val cpu: Long, val visible: Boolean)
    private class Window {
        var wall = 0L
        var cpu = 0L
        var count = 0
        var pss = 0L
        var peakPss = 0L
        var heap = 0L
        var peakHeap = 0L

        fun report(): Map<String, Any?> = mapOf(
            "samples" to count, "sampledWallTimeMs" to wall, "processCpuTimeMs" to cpu,
            "meanCpuPercentOfOneCore" to wall.takeIf { it > 0 }?.let { 100.0 * cpu / it },
            "lastPssKiB" to pss.takeIf { count > 0 && it > 0 },
            "peakSampledPssKiB" to peakPss.takeIf { count > 0 && it > 0 },
            "lastManagedHeapBytes" to heap.takeIf { count > 0 },
            "peakSampledManagedHeapBytes" to peakHeap.takeIf { count > 0 },
        )
    }

    private val foreground = Window()
    private val background = Window()
    private var previous: Point? = null
    private val timeline = ArrayDeque<Map<String, Any?>>()
    private val events = ArrayDeque<Map<String, Any>>()
    private val imageDecodes = ArrayDeque<Map<String, Any?>>()
    private val unlocks = ArrayDeque<VaultUnlockTrace>()
    private var nextUnlock = 0
    private val activeVaultDecodes = linkedSetOf<Int>()
    private val vaultSources = linkedMapOf<java.util.UUID, Int>()
    private var nextVaultDecode = 0
    private var nextVaultSource = 0
    private var discardedSamples = 0
    private var discardedEvents = 0
    private var discardedImageDecodes = 0
    private var peakSamplePss = 0L
    private var peakSample: Map<String, Any?>? = null
    private var peakVaultOperations = emptySet<Int>()
    private val peakVaultDecodes = linkedMapOf<Int, Map<String, Any?>>()

    @Synchronized fun add(
        now: Long, cpu: Long, pss: Long, heap: Long, visible: Boolean,
        androidMemory: Map<String, Any?> = emptyMap(),
        appResources: Map<String, Any> = emptyMap(),
    ) {
        val window = if (visible) foreground else background
        previous?.let {
            if (it.visible == visible && now > it.time && cpu >= it.cpu) {
                window.wall += now - it.time
                window.cpu += cpu - it.cpu
            }
        }
        previous = Point(now, cpu, visible)
        window.count++
        window.pss = pss
        window.peakPss = maxOf(window.peakPss, pss)
        window.heap = heap
        window.peakHeap = maxOf(window.peakHeap, heap)
        val entry = mapOf(
            "elapsedMs" to now - startedAt,
            "foreground" to visible,
            "pssKiB" to pss.takeIf { it > 0 },
            "managedHeapBytes" to heap,
            "androidMemory" to androidMemory,
            "appResources" to appResources,
            "vaultDecodeOperations" to activeVaultDecodes.toList(),
        )
        if (pss > peakSamplePss) {
            peakSamplePss = pss
            peakSample = entry
            peakVaultOperations = activeVaultDecodes.toSet()
            peakVaultDecodes.keys.retainAll(peakVaultOperations)
        }
        if (timeline.size == 600) {
            timeline.removeFirst()
            discardedSamples++
        }
        timeline.addLast(entry)
    }

    @Synchronized fun mark(now: Long, event: String) {
        if (now < startedAt) return
        if (events.size == 512) {
            events.removeFirst()
            discardedEvents++
        }
        events.addLast(mapOf("elapsedMs" to now - startedAt, "event" to event))
    }

    @Synchronized fun imageDecode(start: Long, header: Long?, end: Long, fields: Map<String, Any?>) {
        if (start < startedAt) return
        if (imageDecodes.size == 160) {
            imageDecodes.removeFirst()
            discardedImageDecodes++
        }
        val decode = fields + mapOf(
            "startElapsedMs" to start - startedAt,
            "headerElapsedMs" to header?.minus(startedAt),
            "endElapsedMs" to end - startedAt,
        )
        imageDecodes.addLast(decode)
        (fields["operation"] as? Int)?.takeIf { it in peakVaultOperations }?.let { peakVaultDecodes[it] = decode }
    }

    @Synchronized fun unlockAttempt(nowNanos: Long): VaultUnlockTrace {
        if (unlocks.size == 32) unlocks.removeFirst()
        return VaultUnlockTrace(++nextUnlock, nowNanos).also(unlocks::addLast)
    }

    @Synchronized fun beginVaultDecode(item: java.util.UUID): DecodeToken {
        val source = vaultSources[item] ?: run {
            if (vaultSources.size == 512) vaultSources.remove(vaultSources.keys.first())
            (++nextVaultSource).also { vaultSources[item] = it }
        }
        return DecodeToken(++nextVaultDecode, source).also { activeVaultDecodes.add(it.operation) }
    }

    @Synchronized fun endVaultDecode(token: DecodeToken) { activeVaultDecodes.remove(token.operation) }

    @Synchronized fun boundary() { previous = null }

    @Synchronized fun report(): Map<String, Any?> =
        mapOf(
            "sampleIntervalMs" to 2000, "foreground" to foreground.report(), "background" to background.report(),
            "memoryTimeline" to timeline.toList(), "memoryEvents" to events.sortedBy { it["elapsedMs"] as Long },
            "discardedSamples" to discardedSamples, "discardedEvents" to discardedEvents,
            "imageDecodes" to imageDecodes.sortedBy { it["startElapsedMs"] as Long },
            "discardedImageDecodes" to discardedImageDecodes,
            "vaultUnlocks" to unlocks.map { it.report(startedAt * 1_000_000) },
            "peakVaultDecodes" to peakVaultDecodes.values.toList(),
            "peakPssSample" to peakSample,
        )
}
