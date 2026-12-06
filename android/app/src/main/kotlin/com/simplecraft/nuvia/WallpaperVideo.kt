package com.simplecraft.nuvia

import android.content.Context
import android.graphics.SurfaceTexture
import android.net.Uri
import android.opengl.EGL14
import android.opengl.EGLConfig
import android.opengl.GLES11Ext
import android.opengl.GLES20
import android.os.Handler
import android.os.HandlerThread
import android.os.Looper
import android.view.Surface
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.mediacodec.MediaCodecSelector
import java.nio.ByteBuffer
import java.nio.ByteOrder

/** Main-thread ownership. A preview takes priority over a visible system wallpaper. */
internal object WallpaperPlaybackOwner {
    private data class Request(val priority: Int, val change: (Boolean) -> Unit)
    private val requests = linkedMapOf<Any, Request>()
    private var owner: Pair<Any, Request>? = null

    fun request(key: Any, priority: Int, active: Boolean, change: (Boolean) -> Unit) {
        if (active) requests[key] = Request(priority, change) else requests.remove(key)
        val next = requests.entries.maxByOrNull { it.value.priority }?.let { it.key to it.value }
        if (owner?.first == next?.first) return
        owner?.second?.change?.invoke(false)
        owner = next
        next?.second?.change?.invoke(true)
    }
}

@UnstableApi
internal class WallpaperVideo(
    context: Context,
    uri: Uri,
    surface: Surface,
    width: Int,
    height: Int,
    crop: WallpaperCrop,
    ready: () -> Unit,
    failed: () -> Unit,
) : AutoCloseable {
    private val main = Handler(Looper.getMainLooper())
    private var closed = false
    private var player: ExoPlayer? = null
    private var playerMemory: PlayerMemory? = null
    private val app = context.applicationContext
    private val output: WallpaperVideoOutput = WallpaperVideoOutput(surface, width, height, crop,
        surfaceReady = { input ->
            main.post {
                if (closed) return@post
                try {
                    val renderers = DefaultRenderersFactory(app).setMediaCodecSelector { mime, secure, tunnel ->
                        val decoders = MediaCodecSelector.DEFAULT.getDecoderInfos(mime, secure, tunnel)
                        if (mime.startsWith("video/")) decoders.sortedByDescending { it.hardwareAccelerated } else decoders
                    }
                    val playback = ExoPlayer.Builder(app, renderers).setLoadControl(localVideoBuffer(wallpaper = true)).build()
                    player = playback
                    playerMemory = PlayerMemory.attach(playback, MemoryResource.WALLPAPER_PLAYER)
                    playback.trackSelectionParameters = playback.trackSelectionParameters.buildUpon()
                        .setTrackTypeDisabled(C.TRACK_TYPE_AUDIO, true)
                        .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                        .build()
                    playback.volume = 0f
                    playback.repeatMode = Player.REPEAT_MODE_ONE
                    playback.setVideoSurface(input)
                    playback.addListener(object : Player.Listener {
                        override fun onVideoSizeChanged(videoSize: VideoSize) {
                            if (videoSize.width > 0 && videoSize.height > 0) {
                                val sourceWidth = (videoSize.width * videoSize.pixelWidthHeightRatio).toInt().coerceAtLeast(1)
                                setVideoSize(sourceWidth, videoSize.height)
                            }
                        }
                        override fun onRenderedFirstFrame() { if (!closed) ready() }
                        override fun onPlayerError(error: PlaybackException) { failure(failed) }
                    })
                    playback.setMediaItem(MediaItem.fromUri(uri))
                    playback.prepare()
                    playback.play()
                } catch (_: RuntimeException) { failure(failed) }
            }
        }, failed = { main.post { failure(failed) } })

    private fun failure(failed: () -> Unit) {
        if (closed) return
        close()
        failed()
    }

    private fun setVideoSize(width: Int, height: Int) { output.sourceSize(width, height) }
    fun resize(width: Int, height: Int) = output.resize(width, height)
    fun frame(crop: WallpaperCrop) = output.frame(crop)

    override fun close() {
        if (closed) return
        closed = true
        try {
            player?.let { playback ->
                try {
                    traceVideoTeardown("Nuvia wallpaper video detach") { playback.clearVideoSurface() }
                } finally {
                    traceVideoTeardown("Nuvia wallpaper player release") { playback.release() }
                }
            }
        } finally {
            player = null
            playerMemory?.close(); playerMemory = null
            output.close()
        }
    }
}

/** All EGL resources are created, drawn and released serially as the owner changes. */
private object WallpaperRenderWorker {
    private var thread: HandlerThread? = null
    private var count = 0
    @Synchronized fun acquire(): Handler {
        val worker = thread ?: HandlerThread("Nuvia wallpaper output").apply { start(); thread = this }
        count++
        return Handler(worker.looper)
    }
    @Synchronized fun release() {
        if (--count == 0) {
            thread?.quitSafely()
            thread = null
        }
    }
}

private class WallpaperVideoOutput(
    private val target: Surface,
    private var width: Int,
    private var height: Int,
    private var crop: WallpaperCrop,
    private val surfaceReady: (Surface) -> Unit,
    private val failed: () -> Unit,
) : AutoCloseable {
    private val handler = WallpaperRenderWorker.acquire()
    private val outputMemory = MemoryTelemetry.open(MemoryResource.WALLPAPER_RENDER_OUTPUT)
    private var eglDisplay = EGL14.EGL_NO_DISPLAY
    private var eglSurface = EGL14.EGL_NO_SURFACE
    private var eglContext = EGL14.EGL_NO_CONTEXT
    private var texture: SurfaceTexture? = null
    private var input: Surface? = null
    private var program = 0
    private var textureName = 0
    private var position = 0
    private var coordinate = 0
    private var transformLocation = 0
    private var cropLocation = 0
    private var sourceWidth = 1
    private var sourceHeight = 1
    private var cropBounds = crop.bounds(1, 1, width, height)
    private var hasFrame = false
    private var reportedError = false
    @Volatile private var closed = false
    private val transform = FloatArray(16)
    private val quad = ByteBuffer.allocateDirect(16 * Float.SIZE_BYTES).order(ByteOrder.nativeOrder()).asFloatBuffer().apply {
        put(floatArrayOf(-1f,-1f,0f,0f, 1f,-1f,1f,0f, -1f,1f,0f,1f, 1f,1f,1f,1f))
        position(0)
    }

    init { handler.post { if (!closed) runCatching(::initialize).onFailure { reportError() } } }

    fun resize(width: Int, height: Int) = handler.post {
        this.width = width
        this.height = height
        updateCrop()
        redraw(false)
    }

    fun sourceSize(width: Int, height: Int) = handler.post {
        sourceWidth = width
        sourceHeight = height
        updateCrop()
    }

    fun frame(value: WallpaperCrop) = handler.post {
        crop = value
        updateCrop()
        redraw(false)
    }

    private fun updateCrop() { cropBounds = crop.bounds(sourceWidth, sourceHeight, width, height) }

    private fun initialize() {
        eglDisplay = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY)
        check(eglDisplay != EGL14.EGL_NO_DISPLAY)
        check(EGL14.eglInitialize(eglDisplay, IntArray(1), 0, IntArray(1), 0))
        val config = arrayOfNulls<EGLConfig>(1)
        val found = IntArray(1)
        check(EGL14.eglChooseConfig(eglDisplay, intArrayOf(
            EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT,
            EGL14.EGL_SURFACE_TYPE, EGL14.EGL_WINDOW_BIT,
            EGL14.EGL_RED_SIZE, 8, EGL14.EGL_GREEN_SIZE, 8, EGL14.EGL_BLUE_SIZE, 8, EGL14.EGL_NONE
        ), 0, config, 0, 1, found, 0) && found[0] > 0)
        eglContext = EGL14.eglCreateContext(eglDisplay, config[0], EGL14.EGL_NO_CONTEXT,
            intArrayOf(EGL14.EGL_CONTEXT_CLIENT_VERSION, 2, EGL14.EGL_NONE), 0)
        eglSurface = EGL14.eglCreateWindowSurface(eglDisplay, config[0], target, intArrayOf(EGL14.EGL_NONE), 0)
        check(EGL14.eglMakeCurrent(eglDisplay, eglSurface, eglSurface, eglContext))
        val names = IntArray(1)
        GLES20.glGenTextures(1, names, 0)
        textureName = names[0]
        GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, textureName)
        GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
        GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)
        program = GLES20.glCreateProgram()
        val v = shader(GLES20.GL_VERTEX_SHADER, VERTEX)
        val f = shader(GLES20.GL_FRAGMENT_SHADER, FRAGMENT)
        GLES20.glAttachShader(program, v)
        GLES20.glAttachShader(program, f)
        GLES20.glLinkProgram(program)
        GLES20.glDeleteShader(v)
        GLES20.glDeleteShader(f)
        val linked = IntArray(1)
        GLES20.glGetProgramiv(program, GLES20.GL_LINK_STATUS, linked, 0)
        check(linked[0] != 0)
        position = GLES20.glGetAttribLocation(program, "position")
        coordinate = GLES20.glGetAttribLocation(program, "coord")
        transformLocation = GLES20.glGetUniformLocation(program, "textureTransform")
        cropLocation = GLES20.glGetUniformLocation(program, "crop")
        texture = SurfaceTexture(textureName).also {
            it.setOnFrameAvailableListener({ redraw(true) }, handler)
            input = Surface(it)
        }
        if (!closed) surfaceReady(requireNotNull(input))
    }

    private fun shader(type: Int, code: String): Int {
        val id = GLES20.glCreateShader(type)
        GLES20.glShaderSource(id, code)
        GLES20.glCompileShader(id)
        val compiled = IntArray(1)
        GLES20.glGetShaderiv(id, GLES20.GL_COMPILE_STATUS, compiled, 0)
        check(compiled[0] != 0)
        return id
    }

    private fun redraw(next: Boolean) {
        val frame = texture ?: return
        if (closed || reportedError || width <= 0 || height <= 0) return
        try {
            if (next) {
                frame.updateTexImage()
                frame.getTransformMatrix(transform)
                hasFrame = true
            }
            if (!hasFrame) return
            val bounds = cropBounds
            GLES20.glViewport(0, 0, width, height)
            GLES20.glUseProgram(program)
            GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
            GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, textureName)
            GLES20.glUniformMatrix4fv(transformLocation, 1, false, transform, 0)
            GLES20.glUniform4f(cropLocation, bounds.left, 1f - bounds.top - bounds.height, bounds.width, bounds.height)
            quad.position(0)
            GLES20.glVertexAttribPointer(position, 2, GLES20.GL_FLOAT, false, 4 * Float.SIZE_BYTES, quad)
            quad.position(2)
            GLES20.glVertexAttribPointer(coordinate, 2, GLES20.GL_FLOAT, false, 4 * Float.SIZE_BYTES, quad)
            GLES20.glEnableVertexAttribArray(position)
            GLES20.glEnableVertexAttribArray(coordinate)
            GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
            if (!EGL14.eglSwapBuffers(eglDisplay, eglSurface) && target.isValid) reportError()
        } catch (_: RuntimeException) { reportError() }
    }

    private fun reportError() {
        if (closed || reportedError) return
        reportedError = true
        failed()
    }

    override fun close() {
        if (closed) return
        closed = true
        handler.removeCallbacksAndMessages(null)
        handler.post {
            try {
                texture?.setOnFrameAvailableListener(null)
                input?.release()
                texture?.release()
                if (eglDisplay != EGL14.EGL_NO_DISPLAY) {
                    GLES20.glDeleteProgram(program)
                    GLES20.glDeleteTextures(1, intArrayOf(textureName), 0)
                    EGL14.eglMakeCurrent(eglDisplay, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT)
                    if (eglSurface != EGL14.EGL_NO_SURFACE) EGL14.eglDestroySurface(eglDisplay, eglSurface)
                    if (eglContext != EGL14.EGL_NO_CONTEXT) EGL14.eglDestroyContext(eglDisplay, eglContext)
                    EGL14.eglTerminate(eglDisplay)
                    EGL14.eglReleaseThread()
                }
            } finally {
                outputMemory?.close()
                WallpaperRenderWorker.release()
            }
        }
    }

    private companion object {
        const val VERTEX = """
            attribute vec2 position;
            attribute vec2 coord;
            uniform mat4 textureTransform;
            uniform vec4 crop;
            varying vec2 sampleCoord;
            void main() {
                gl_Position = vec4(position, 0.0, 1.0);
                sampleCoord = (textureTransform * vec4(crop.xy + coord * crop.zw, 0.0, 1.0)).xy;
            }
        """
        const val FRAGMENT = """
            #extension GL_OES_EGL_image_external : require
            precision mediump float;
            uniform samplerExternalOES image;
            varying vec2 sampleCoord;
            void main() { gl_FragColor = texture2D(image, sampleCoord); }
        """
    }
}
