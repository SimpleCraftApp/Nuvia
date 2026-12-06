package com.simplecraft.nuvia

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.SharedPreferences
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.service.wallpaper.WallpaperService
import android.view.SurfaceHolder
import androidx.media3.common.util.UnstableApi

@UnstableApi
class NuviaWallpaperService : WallpaperService() {
    override fun onCreateEngine(): Engine = VideoEngine()

    private inner class VideoEngine : Engine(), SharedPreferences.OnSharedPreferenceChangeListener {
        private val assets by lazy { WallpaperAssets(this@NuviaWallpaperService) }
        private var target: SurfaceHolder? = null
        private var width = 0
        private var height = 0
        private var visible = false
        private var listening = false
        private var owned = false
        private var current: String? = null
        private var failed: String? = null
        private var video: WallpaperVideo? = null
        private val screen = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) = updateOwnership()
        }

        override fun onCreate(surfaceHolder: SurfaceHolder) {
            super.onCreate(surfaceHolder)
            assets.preferences.registerOnSharedPreferenceChangeListener(this)
            val filter = IntentFilter().apply {
                addAction(Intent.ACTION_SCREEN_OFF)
                addAction(Intent.ACTION_SCREEN_ON)
            }
            if (Build.VERSION.SDK_INT >= 33) registerReceiver(screen, filter, Context.RECEIVER_NOT_EXPORTED)
            else @Suppress("UnspecifiedRegisterReceiverFlag") registerReceiver(screen, filter)
            listening = true
            setTouchEventsEnabled(false)
            setOffsetNotificationsEnabled(false)
        }

        override fun onSurfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
            super.onSurfaceChanged(holder, format, width, height)
            target = holder
            this.width = width
            this.height = height
            video?.resize(width, height)
            updateOwnership()
        }

        override fun onVisibilityChanged(visible: Boolean) {
            this.visible = visible
            if (!visible) failed = null
            updateOwnership()
        }

        override fun onSurfaceDestroyed(holder: SurfaceHolder) {
            target = null
            updateOwnership()
            super.onSurfaceDestroyed(holder)
        }

        override fun onSharedPreferenceChanged(preferences: SharedPreferences, key: String?) {
            if (key == null || key == WallpaperAssets.ACTIVE || key == WallpaperAssets.PENDING) {
                failed = null
                if (owned) play()
            }
        }

        private fun updateOwnership() {
            val eligible = visible && target?.surface?.isValid == true &&
                getSystemService(PowerManager::class.java).isInteractive
            WallpaperPlaybackOwner.request(this, if (isPreview) 2 else 1, eligible) { granted ->
                owned = granted
                if (granted) play() else stopVideo()
            }
        }

        private fun play() {
            val surface = target?.surface ?: return
            val asset = assets.read(isPreview) ?: if (isPreview) assets.read(false) else null
            if (asset == null) {
                stopVideo()
                return
            }
            if (asset.id == current || asset.id == failed) return
            stopVideo()
            current = asset.id
            video = WallpaperVideo(this@NuviaWallpaperService, Uri.fromFile(asset.file), surface,
                width, height, asset.crop, ready = {}, failed = {
                    if (current == asset.id) {
                        failed = asset.id
                        stopVideo()
                    }
                })
        }

        private fun stopVideo() {
            current = null
            video?.close()
            video = null
        }

        override fun onDestroy() {
            visible = false
            updateOwnership()
            stopVideo()
            assets.preferences.unregisterOnSharedPreferenceChangeListener(this)
            if (listening) unregisterReceiver(screen)
            listening = false
            super.onDestroy()
        }
    }
}
