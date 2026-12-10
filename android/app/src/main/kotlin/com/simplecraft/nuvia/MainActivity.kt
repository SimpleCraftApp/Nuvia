package com.simplecraft.nuvia

import android.content.Intent
import android.content.res.Configuration
import android.content.res.Resources
import android.os.Build
import android.os.SystemClock
import io.flutter.embedding.android.FlutterFragmentActivity
import io.flutter.embedding.engine.FlutterEngine
import io.flutter.embedding.engine.renderer.FlutterRenderer
import io.flutter.embedding.engine.renderer.FlutterUiDisplayListener
import io.flutter.plugin.common.MethodChannel

class MainActivity : FlutterFragmentActivity() {
    private companion object { const val LOCAL_BACKUP = 769 }
    private val gate by lazy {
        AppLockGate(this, { startup?.mark("galleryAuthorized"); gallery?.unlock(); storage?.start(); publishPro() },
            { gallery?.stop(); storage?.stop() })
    }
    private var backupResult: MethodChannel.Result? = null
    private var storage: StorageBridge? = null
    private var gallery: GalleryBridge? = null
    private var privacy: PrivacyBridge? = null
    private var performance: PerformanceDiagnostics? = null
    private var startup: StartupRecorder? = null
    private val pro by lazy { NuviaPro.billing(applicationContext) }
    private var proChannel: MethodChannel? = null
    private var proResumed = false
    private val proListener: (ProState) -> Unit = { publishPro() }

    internal fun canLaunchProCheckout() =
        proResumed && gate.allowed && hasWindowFocus() && !isFinishing && !isDestroyed

    private fun proState() = pro.state.let {
        mapOf("phase" to it.phase.name, "owned" to it.owned, "price" to it.price, "configured" to it.configured)
    }

    private fun publishPro() {
        if (proChannel != null && gate.allowed && proResumed && !isFinishing && !isDestroyed) {
            proChannel?.invokeMethod("stateChanged", proState())
        }
    }

    private var iconPicker: LauncherIconPicker? = null
    private var launchRenderer: FlutterRenderer? = null
    private var languageResources: Resources? = null
    private val startupUi = object : FlutterUiDisplayListener {
        override fun onFlutterUiDisplayed() { startup?.mark("flutterFirstFrame") }
        override fun onFlutterUiNoLongerDisplayed() = Unit
    }
    internal val allowsGalleryForDiagnostics get() = gate.allowed

    override fun attachBaseContext(base: android.content.Context) {
        GalleryPreferences.warmStore(base)
        super.attachBaseContext(base)
        languageResources = GalleryPreferences.localized(base).resources
    }

    override fun getResources(): Resources = languageResources ?: super.getResources()

    private fun refreshLocaleResources() {
        val previous = languageResources?.configuration?.locales
        languageResources = GalleryPreferences.localized(baseContext).resources
        if (previous != resources.configuration.locales) gate.localeChanged()
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        refreshLocaleResources()
        super.onConfigurationChanged(newConfig)
    }

    override fun onCreate(savedInstanceState: android.os.Bundle?) {
        if (BuildConfig.BUILD_TYPE == "profile") startup = StartupRecorder(this, SystemClock.uptimeMillis())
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
        startup?.let {
            performance?.close()
            performance = PerformanceDiagnostics(this, flutterEngine.dartExecutor.binaryMessenger, it)
            launchRenderer?.removeIsDisplayingFlutterUiListener(startupUi)
            launchRenderer = flutterEngine.renderer
            launchRenderer?.addIsDisplayingFlutterUiListener(startupUi)
        }
        gallery = GalleryBridge(this, flutterEngine.dartExecutor.binaryMessenger) { gate.allowed }
        storage = StorageBridge(this, flutterEngine.dartExecutor.binaryMessenger, { gate.allowed },
            { gallery?.thumbnailBytes() ?: 0 }, { gallery?.trim() },
            { uri, modified, edge -> gallery?.cachedThumbnail(uri, modified, edge) })
        privacy = PrivacyBridge(this, flutterEngine.dartExecutor.binaryMessenger)
        proChannel?.setMethodCallHandler(null)
        proChannel = MethodChannel(flutterEngine.dartExecutor.binaryMessenger, "com.simplecraft.nuvia/pro")
            .also { channel -> channel.setMethodCallHandler { call, result ->
                if (!gate.allowed || !proResumed || isFinishing) {
                    result.success(null)
                } else when (call.method) {
                    "state" -> result.success(proState())
                    "open" -> { pro.open(); result.success(proState()) }
                    "restore" -> { if (canLaunchProCheckout()) pro.restore(); result.success(null) }
                    "purchase" -> {
                        if (canLaunchProCheckout()) pro.purchase(this, call.argument<String>("price"))
                        result.success(null)
                    }
                    else -> result.notImplemented()
                }
            } }
        pro.add(proListener)
        MethodChannel(flutterEngine.dartExecutor.binaryMessenger, "com.simplecraft.nuvia/platform")
            .setMethodCallHandler { call, result ->
                when (call.method) {
                    "androidApiLevel" -> result.success(Build.VERSION.SDK_INT)
                    "aboutNuvia" -> result.success(AboutNuvia.info(this))
                    "openPlayListing" -> result.success(gate.allowed && !isFinishing && AboutNuvia.openPlayListing(this))
                    "openPrivacyPolicy" -> result.success(gate.allowed && !isFinishing && AboutNuvia.openPrivacyPolicy(this))
                    "composeFeedback" -> result.success(gate.allowed && AboutNuvia.composeFeedback(this))
                    "openLauncherIconPicker" -> {
                        if (gate.allowed && !isFinishing) {
                            iconPicker?.dismiss()
                            iconPicker = LauncherIconPicker(this).also { it.show() }
                            result.success(true)
                        } else result.success(false)
                    }
                    "launcherIconChoices" -> {
                        if (!gate.allowed || isFinishing) result.success(null)
                        else result.success(LauncherIcons.choices(LauncherIcons.previewContext(this)))
                    }
                    "setLauncherIcon" -> {
                        val value = call.argument<String>("id")
                        val icon = LauncherIcon.entries.firstOrNull { it.name == value }
                        if (!gate.allowed || isFinishing || icon == null || !icon.available(NuviaPro.owned())) result.success(false)
                        else if (LauncherIcons.selected(this) == icon) result.success(true)
                        else LauncherIcons.select(this, icon) { result.success(it) }
                    }
                    "openLocalBackup" -> {
                        if (!gate.allowed || isFinishing || !hasWindowFocus() || backupResult != null) {
                            result.success(false)
                        } else {
                            try {
                                backupResult = result
                                startActivityForResult(Intent(this, PublicBackupActivity::class.java), LOCAL_BACKUP)
                            } catch (_: RuntimeException) {
                                backupResult = null
                                result.success(false)
                            }
                        }
                    }
                    "loadPreferences" -> result.success(GalleryPreferences.load(this))
                    "languagePreference" -> result.success(GalleryPreferences.language(this))
                    "hapticFeedback" -> {
                        if (gate.allowed) call.argument<String>("event")?.let {
                            NuviaHaptics.perform(window.decorView, it)
                        }
                        result.success(null)
                    }
                    "savePreference" -> {
                        val key = call.argument<String>("key")
                        if ((key != "supporterAccent" || gate.allowed) && GalleryPreferences.save(this, key, call.argument<Any>("value"))) {
                            if (key == "language") refreshLocaleResources()
                            result.success(null)
                        } else result.error("invalid_preference", "Unsupported preference", null)
                    }
                    "resetGalleryPreferences" -> {
                        GalleryPreferences.reset(this)
                        refreshLocaleResources()
                        result.success(null)
                    }
                    else -> result.notImplemented()
                }
            }
    }

    override fun onStart() {
        startup?.start()
        super.onStart()
        gate.start()
        if (gate.allowed) gallery?.start()
        if (gate.allowed) storage?.start()
    }

    override fun onResume() {
        startup?.mark("activityResumed")
        super.onResume()
        refreshLocaleResources()
        gate.resume()
        proResumed = true
        pro.foreground(true)
        publishPro()
        if (gate.allowed) startup?.mark("galleryAuthorized")
    }
    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) gate.windowFocused()
    }

    override fun onPause() {
        proResumed = false
        pro.foreground(false)
        iconPicker?.dismiss()
        iconPicker = null
        gate.pause()
        super.onPause()
    }
    override fun onDestroy() {
        pro.remove(proListener)
        proChannel?.setMethodCallHandler(null)
        proChannel = null
        launchRenderer?.removeIsDisplayingFlutterUiListener(startupUi)
        launchRenderer = null
        performance?.close()
        gate.destroy()
        super.onDestroy()
    }

    @Deprecated("Native navigation while App Lock is showing")
    override fun onBackPressed() {
        if (gate.consumeBack() || gallery?.dismissAccessOffer() == true || storage?.dismissAccessOffer() == true) return
        super.onBackPressed()
    }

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
        gallery?.activityResult(requestCode, resultCode, data)
        storage?.activityResult(requestCode, resultCode)
        privacy?.activityResult(requestCode, data)
        if (requestCode == LOCAL_BACKUP) {
            val changed = resultCode == RESULT_OK
            if (changed) {
                gallery?.backupRestored()
                refreshLocaleResources()
            }
            val reply = backupResult
            backupResult = null
            reply?.success(changed)
        }
    }

    override fun cleanUpFlutterEngine(flutterEngine: FlutterEngine) {
        pro.remove(proListener)
        proChannel?.setMethodCallHandler(null)
        proChannel = null
        MethodChannel(flutterEngine.dartExecutor.binaryMessenger, "com.simplecraft.nuvia/platform")
            .setMethodCallHandler(null)
        performance?.close()
        performance = null
        storage?.close()
        storage = null
        backupResult?.success(false)
        backupResult = null
        gallery?.close()
        gallery = null
        privacy?.close()
        privacy = null
        super.cleanUpFlutterEngine(flutterEngine)
    }
}
