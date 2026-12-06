package com.simplecraft.nuvia

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.os.SystemClock
import org.json.JSONObject
import java.util.UUID
import java.util.concurrent.Executors

/**
 * Owned by the Android activity from entry, before the Flutter engine or its channel is configured.
 * Reports stay attached to the arm token that opened them, even when the engine is replaced.
 */
internal class StartupRecorder(
    context: Context,
    private val activityBegan: Long,
    private val now: () -> Long = SystemClock::uptimeMillis,
) {
    private val prefs = context.getSharedPreferences("nuvia_profile_diagnostics", Context.MODE_PRIVATE)
    private val firstActivity = !hasCreatedActivity
    private var enteredStart = false
    private var sequence = 0
    private var active: LaunchTiming? = null
    private var token: String? = null
    private val main = Handler(Looper.getMainLooper())

    init {
        hasCreatedActivity = true
        consume(initial = true, event = activityBegan)
    }

    fun start() {
        if (enteredStart) consume(initial = false, event = now())
        else if (active == null) consume(initial = true, event = activityBegan)
        enteredStart = true
    }

    fun mark(name: String, session: String? = token): Boolean {
        if (session == null || session != token) return false
        val capture = active ?: return false
        val time = now()
        if (!capture.mark(name, time)) return false
        persist(capture, time)
        return true
    }

    fun state(): Map<String, Any?> = mapOf(
        "armed" to (prefs.getString(ARM, null) != null || prefs.getBoolean(LEGACY_ARM, false)),
        "sequence" to sequence,
        "sessionId" to token,
        "recording" to (active?.collecting(now()) == true),
        "timing" to report(),
    )

    fun report(): Map<String, Any?>? {
        active?.let { return it.report(now()) }
        val encoded = prefs.getString(TIMING, null) ?: return null
        return runCatching {
            val json = JSONObject(encoded)
            val previous = json.keys().asSequence().associateWith { key ->
                json.get(key).takeUnless { it == JSONObject.NULL }
            }.toMutableMap()
            previous["status"] = when (previous["status"]) {
                null -> "legacy"
                "recording" -> "interrupted"
                else -> previous["status"]
            }
            previous
        }.getOrNull()
    }

    fun arm(done: (Boolean) -> Unit) {
        val id = UUID.randomUUID().toString()
        active = null
        token = null
        sequence++
        val editor = prefs.edit().putString(ARM, id).remove(LEGACY_ARM).remove(TIMING)
        persistence.execute {
            val written = editor.commit()
            main.post { done(written) }
        }
    }

    fun reset() {
        active = null
        token = null
        sequence++
        prefs.edit().remove(ARM).remove(LEGACY_ARM).remove(TIMING).apply()
    }

    private fun consume(initial: Boolean, event: Long) {
        val id = prefs.getString(ARM, null)
            ?: if (prefs.getBoolean(LEGACY_ARM, false)) UUID.randomUUID().toString() else return
        val kind = if (!initial) "hotReturn" else if (firstActivity) "coldProcess" else "warmActivity"
        val processStart = if (kind == "coldProcess") Process.getStartUptimeMillis() else event
        val origin = processStart.takeIf { it > 0 && it <= event } ?: event
        val timing = LaunchTiming(kind, origin, event, id)
        active = timing
        token = id
        sequence++
        val editor = prefs.edit().remove(ARM).remove(LEGACY_ARM)
        persist(timing, event, editor)
    }

    private fun persist(capture: LaunchTiming, time: Long,
                        edit: android.content.SharedPreferences.Editor = prefs.edit()) {
        val json = JSONObject()
        capture.report(time).forEach { (key, value) -> json.put(key, value ?: JSONObject.NULL) }
        edit.putString(TIMING, json.toString()).apply()
    }

    private companion object {
        const val TIMING = "latestLaunchTiming"
        const val LEGACY_ARM = "recordNextLaunch"
        const val ARM = "nextLaunchSession"
        var hasCreatedActivity = false
        val persistence = Executors.newSingleThreadExecutor()
    }
}
