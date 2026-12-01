package com.aylinlabs.nuvia

import android.content.Intent
import android.os.Build
import android.os.SystemClock
import io.flutter.embedding.android.FlutterFragmentActivity
import io.flutter.embedding.engine.FlutterEngine
import io.flutter.plugin.common.MethodChannel

class MainActivity : FlutterFragmentActivity() {
    private val gate by lazy {
        AppLockGate(this, { performance?.galleryAuthorized(); gallery?.unlock(); storage?.start() },
            { gallery?.stop(); storage?.stop() })
    }
    private var storage: StorageBridge? = null
    private var gallery: GalleryBridge? = null
    private var privacy: PrivacyBridge? = null
    private var performance: PerformanceDiagnostics? = null
    internal val allowsGalleryForDiagnostics get() = gate.allowed

    override fun attachBaseContext(base: android.content.Context) {
        GalleryPreferences.warmStore(base)
        super.attachBaseContext(GalleryPreferences.localized(base))
    }

    override fun onCreate(savedInstanceState: android.os.Bundle?) {
        val began = if (BuildConfig.BUILD_TYPE == "profile") SystemClock.uptimeMillis() else 0L
        setIntent(launcherIntent())
        super.onCreate(savedInstanceState)
        performance?.activityCreated(began)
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
        if (BuildConfig.BUILD_TYPE == "profile") {
            performance = PerformanceDiagnostics(this, flutterEngine.dartExecutor.binaryMessenger)
        }
        gallery = GalleryBridge(this, flutterEngine.dartExecutor.binaryMessenger) { gate.allowed }
        storage = StorageBridge(this, flutterEngine.dartExecutor.binaryMessenger, { gate.allowed },
            { gallery?.thumbnailBytes() ?: 0 }, { gallery?.trim() },
            { uri, modified, edge -> gallery?.cachedThumbnail(uri, modified, edge) })
        privacy = PrivacyBridge(this, flutterEngine.dartExecutor.binaryMessenger)
        MethodChannel(flutterEngine.dartExecutor.binaryMessenger, "com.aylinlabs.nuvia/platform")
            .setMethodCallHandler { call, result ->
                when (call.method) {
                    "androidApiLevel" -> result.success(Build.VERSION.SDK_INT)
                    "aboutNuvia" -> result.success(AboutNuvia.info(this))
                    "composeFeedback" -> result.success(gate.allowed && AboutNuvia.composeFeedback(this))
                    "loadPreferences" -> result.success(GalleryPreferences.load(this))
                    "hapticFeedback" -> {
                        if (gate.allowed) call.argument<String>("event")?.let {
                            NuviaHaptics.perform(window.decorView, it)
                        }
                        result.success(null)
                    }
                    "savePreference" -> {
                        if (GalleryPreferences.save(this, call.argument<String>("key"), call.argument<Any>("value"))) {
                            result.success(null)
                        } else result.error("invalid_preference", "Unsupported preference", null)
                    }
                    "resetGalleryPreferences" -> {
                        GalleryPreferences.reset(this)
                        result.success(null)
                    }
                    else -> result.notImplemented()
                }
            }
    }

    override fun onStart() {
        performance?.activityStarting(SystemClock.uptimeMillis())
        super.onStart()
        gate.start()
        if (gate.allowed) gallery?.start()
        if (gate.allowed) storage?.start()
    }

    override fun onResume() {
        super.onResume()
        gate.resume()
        performance?.activityResumed()
    }
    override fun onPause() { gate.pause(); super.onPause() }
    override fun onDestroy() { performance?.close(); gate.destroy(); super.onDestroy() }

    @Deprecated("Native navigation while App Lock is showing")
    override fun onBackPressed() { if (!gate.consumeBack()) super.onBackPressed() }

    override fun onStop() {
        storage?.stop()
        gallery?.suspend()
        gate.stop()
        super.onStop()
    }

    @Suppress("DEPRECATION")
    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        when {
            level == android.content.ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN -> gallery?.trimForBackground()
            level >= android.content.ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW -> gallery?.trim()
        }
    }

    override fun onLowMemory() {
        super.onLowMemory()
        gallery?.trim()
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        gallery?.permissionsResult(requestCode)
        storage?.permissionResult(requestCode)
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        gallery?.activityResult(requestCode, resultCode)
        storage?.activityResult(requestCode, resultCode)
        privacy?.activityResult(requestCode)
    }

    override fun cleanUpFlutterEngine(flutterEngine: FlutterEngine) {
        performance?.close()
        performance = null
        storage?.close()
        storage = null
        gallery?.close()
        gallery = null
        privacy?.close()
        privacy = null
        super.cleanUpFlutterEngine(flutterEngine)
    }
}
