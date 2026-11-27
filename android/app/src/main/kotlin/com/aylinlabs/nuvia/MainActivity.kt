package com.aylinlabs.nuvia

import android.content.Intent
import android.os.Build
import io.flutter.embedding.android.FlutterFragmentActivity
import io.flutter.embedding.engine.FlutterEngine
import io.flutter.plugin.common.MethodChannel

class MainActivity : FlutterFragmentActivity() {
    private val gate by lazy { AppLockGate(this, { gallery?.unlock() }, { gallery?.stop() }) }
    private var gallery: GalleryBridge? = null
    private var privacy: PrivacyBridge? = null

    override fun onCreate(savedInstanceState: android.os.Bundle?) {
        setIntent(launcherIntent())
        super.onCreate(savedInstanceState)
        gate.create()
    }

    // This exported component supports launcher entry only. Engine configuration is app-owned.
    private fun launcherIntent() = Intent(Intent.ACTION_MAIN).setClass(this, MainActivity::class.java)
        .addCategory(Intent.CATEGORY_LAUNCHER)

    override fun onNewIntent(intent: Intent) {
        val launch = launcherIntent()
        setIntent(launch)
        super.onNewIntent(launch)
    }

    override fun configureFlutterEngine(flutterEngine: FlutterEngine) {
        super.configureFlutterEngine(flutterEngine)
        gallery = GalleryBridge(this, flutterEngine.dartExecutor.binaryMessenger) { gate.allowed }
        privacy = PrivacyBridge(this, flutterEngine.dartExecutor.binaryMessenger)
        val prefs = getSharedPreferences("nuvia_preferences", MODE_PRIVATE)
        MethodChannel(flutterEngine.dartExecutor.binaryMessenger, "com.aylinlabs.nuvia/platform")
            .setMethodCallHandler { call, result ->
                when (call.method) {
                    "androidApiLevel" -> result.success(Build.VERSION.SDK_INT)
                    "loadPreferences" -> {
                        val accent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            getColor(android.R.color.system_accent1_500).toLong() and 0xffffffffL
                        } else null
                        result.success(mapOf(
                            "appearance" to prefs.getString("appearance", "system"),
                            "density" to prefs.getString("density", "comfortable"),
                            "reduceMotion" to prefs.getBoolean("reduceMotion", false),
                            "dynamicColor" to prefs.getBoolean("dynamicColor", false),
                            "systemAccent" to accent,
                            "gallerySort" to prefs.getString("gallerySort", "addedNewest"),
                            "galleryGrouping" to prefs.getString("galleryGrouping", "none"),
                            "galleryColumns" to prefs.getInt("galleryColumns", 3)
                        ))
                    }
                    "savePreference" -> {
                        val key = call.argument<String>("key")
                        val value = call.argument<Any>("value")
                        val editor = prefs.edit()
                        when {
                            key in listOf("appearance", "density", "gallerySort", "galleryGrouping") && value is String -> editor.putString(key, value)
                            key == "galleryColumns" && value is Int -> editor.putInt(key, value.coerceIn(2, 5))
                            key in listOf("reduceMotion", "dynamicColor") && value is Boolean -> editor.putBoolean(key, value)
                            else -> { result.error("invalid_preference", "Unsupported preference", null); return@setMethodCallHandler }
                        }
                        editor.apply()
                        result.success(null)
                    }
                    else -> result.notImplemented()
                }
            }
    }

    override fun onStart() {
        super.onStart()
        gate.start()
        if (gate.allowed) gallery?.start()
    }

    override fun onResume() { super.onResume(); gate.resume() }
    override fun onPause() { gate.pause(); super.onPause() }
    override fun onDestroy() { gate.destroy(); super.onDestroy() }

    @Deprecated("Native navigation while App Lock is showing")
    override fun onBackPressed() { if (!gate.consumeBack()) super.onBackPressed() }

    override fun onStop() {
        gallery?.stop()
        gate.stop()
        super.onStop()
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        gallery?.trim()
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        gallery?.permissionsResult(requestCode)
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        gallery?.activityResult(requestCode, resultCode)
        privacy?.activityResult(requestCode)
    }

    override fun cleanUpFlutterEngine(flutterEngine: FlutterEngine) {
        gallery?.close()
        gallery = null
        privacy?.close()
        privacy = null
        super.cleanUpFlutterEngine(flutterEngine)
    }
}
