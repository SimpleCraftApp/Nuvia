package com.simplecraft.nuvia

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.graphics.Rect
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.CancellationSignal
import android.os.StatFs
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.UUID
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

internal data class WallpaperCrop(val zoom: Float = 1f, val x: Float = .5f, val y: Float = .5f) {
    fun bounds(sourceWidth: Int, sourceHeight: Int, viewWidth: Int, viewHeight: Int): CropBounds {
        val ratio = (viewWidth.coerceAtLeast(1).toFloat() / viewHeight.coerceAtLeast(1)) /
            (sourceWidth.coerceAtLeast(1).toFloat() / sourceHeight.coerceAtLeast(1))
        val width = min(1f, ratio) / zoom
        val height = min(1f, 1f / ratio) / zoom
        return CropBounds((x - width / 2).coerceIn(0f, 1f - width),
            (y - height / 2).coerceIn(0f, 1f - height), width, height)
    }

    fun normalized() = WallpaperCrop(zoom.takeIf(Float::isFinite)?.coerceIn(1f, MAX_ZOOM) ?: 1f,
        x.takeIf(Float::isFinite)?.coerceIn(0f, 1f) ?: .5f,
        y.takeIf(Float::isFinite)?.coerceIn(0f, 1f) ?: .5f)

    companion object { const val MAX_ZOOM = 4f }
}

internal data class CropBounds(val left: Float, val top: Float, val width: Float, val height: Float)

internal data class WallpaperInput(val identity: FavoriteIdentity, val video: Boolean) {
    val uri get() = Uri.parse(identity.uri)

    fun canRead(context: Context, signal: CancellationSignal): Boolean = runCatching {
        val kind = GalleryBridge.mediaKind(uri) ?: return false
        if (kind.video != video) return false
        val actual = MediaRepository(context.contentResolver, FavoriteStore.get(context))
            .viewerIdentity(uri, signal, withName = false)?.first ?: return false
        if (actual != identity) return false
        context.contentResolver.openAssetFileDescriptor(uri, "r", signal)?.use { true } ?: false
    }.getOrDefault(false)
}

internal data class VideoWallpaperAsset(val id: String, val file: File, val crop: WallpaperCrop)

internal class VideoWallpaperProblem(@androidx.annotation.StringRes val messageResource: Int) : IOException()

internal class WallpaperAssets(context: Context) {
    private val app = context.applicationContext
    internal val preferences = context.getSharedPreferences("nuvia_live_wallpaper", Context.MODE_PRIVATE)
    private val directory = File(app.noBackupFilesDir, "video-wallpaper")
    private fun video(id: String) = File(directory, "$id.video")
    private fun valid(id: String?) = id != null && runCatching { UUID.fromString(id).toString() == id }.getOrDefault(false)

    fun read(preview: Boolean): VideoWallpaperAsset? {
        val key = if (preview) PENDING else ACTIVE
        val id = preferences.getString(key, null) ?: return null
        if (!valid(id)) return null
        val stored = video(id).takeIf { it.isFile && it.length() in 1..MAX_BYTES } ?: return null
        return VideoWallpaperAsset(id, stored, WallpaperCrop(preferences.getFloat(key + "Zoom", 1f),
            preferences.getFloat(key + "X", .5f), preferences.getFloat(key + "Y", .5f)).normalized())
    }

    fun stage(input: WallpaperInput, crop: WallpaperCrop, signal: CancellationSignal): String {
        require(input.video && input.canRead(app, signal)) { "The video is no longer available." }
        val id = UUID.randomUUID().toString()
        check(directory.isDirectory || directory.mkdirs()) { "Wallpaper storage isn’t available." }
        pruneExpired()
        val partial = File(directory, "$id.part")
        val completed = video(id)
        try {
            val source = app.contentResolver.openAssetFileDescriptor(input.uri, "r", signal)
                ?: throw IOException("The video is no longer available.")
            source.use { asset ->
                val length = asset.length
                if (length >= 0L && length !in 1..MAX_BYTES) {
                    throw VideoWallpaperProblem(R.string.text_choose_a_video_under_192_mb)
                }
                val available = StatFs(directory.path).availableBytes
                val reserve = 16L * 1024 * 1024
                if (available <= reserve + (if (length > 0L) length else COPY_BUFFER.toLong())) {
                    throw VideoWallpaperProblem(R.string.text_free_up_space_to_save_this_wallpaper)
                }
                asset.createInputStream().use { stream ->
                    FileOutputStream(partial).use { output ->
                        val buffer = ByteArray(COPY_BUFFER)
                        var written = 0L
                        while (true) {
                            signal.throwIfCanceled()
                            val count = stream.read(buffer)
                            if (count < 0) break
                            written += count.toLong()
                            if (written > MAX_BYTES) throw VideoWallpaperProblem(R.string.text_choose_a_video_under_192_mb)
                            if (written >= available - reserve) {
                                throw VideoWallpaperProblem(R.string.text_free_up_space_to_save_this_wallpaper)
                            }
                            output.write(buffer, 0, count)
                        }
                        output.fd.sync()
                    }
                }
            }
            signal.throwIfCanceled()
            check(input.canRead(app, signal)) { "The video is no longer available." }
            check(partial.renameTo(completed)) { "Couldn’t save the wallpaper copy." }
            val old = preferences.getString(PENDING, null)
            if (!preferences.edit().setAsset(PENDING, id, crop).commit()) throw IOException("Couldn’t save the wallpaper copy.")
            if (valid(old) && old != preferences.getString(ACTIVE, null)) video(requireNotNull(old)).delete()
            return id
        } catch (error: Exception) {
            partial.delete()
            completed.delete()
            throw error
        }
    }

    @Synchronized
    fun finish(id: String, confirmed: Boolean): Boolean {
        val next = read(preview = true)
        if (next?.id != id) return false
        val old = preferences.getString(ACTIVE, null)
        val editor = preferences.edit().remove(PENDING).remove(PENDING + "Zoom").remove(PENDING + "X").remove(PENDING + "Y")
        if (confirmed) editor.setAsset(ACTIVE, id, next.crop)
        if (!editor.commit()) return false
        if (!confirmed) next.file.delete()
        else if (valid(old) && old != id) video(requireNotNull(old)).delete()
        return true
    }

    private fun android.content.SharedPreferences.Editor.setAsset(key: String, id: String, crop: WallpaperCrop) =
        putFloat(key + "Zoom", crop.zoom).putFloat(key + "X", crop.x).putFloat(key + "Y", crop.y).putString(key, id)

    private fun pruneExpired() {
        val pending = preferences.getString(PENDING, null)
        val active = preferences.getString(ACTIVE, null)
        if (valid(pending) && pending != active) {
            val id = requireNotNull(pending)
            if (System.currentTimeMillis() - video(id).lastModified() > MAX_PENDING_AGE) finish(id, false)
        }
        directory.listFiles()?.forEach { file ->
            val id = file.name.substringBeforeLast('.')
            if (valid(id) && id != preferences.getString(PENDING, null) && id != active &&
                System.currentTimeMillis() - file.lastModified() > MAX_PENDING_AGE) file.delete()
        }
    }

    companion object {
        const val ACTIVE = "active"
        const val PENDING = "pending"
        const val MAX_BYTES = 192L * 1024 * 1024
        private const val MAX_PENDING_AGE = 24L * 60 * 60 * 1000
        private const val COPY_BUFFER = 128 * 1024

        fun videoDimensions(context: Context, uri: Uri): Pair<Int, Int> {
            val metadata = MediaMetadataRetriever()
            try {
                metadata.setDataSource(context, uri)
                fun value(key: Int) = metadata.extractMetadata(key)?.toIntOrNull() ?: 0
                val w = value(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)
                val h = value(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)
                val rate = metadata.extractMetadata(MediaMetadataRetriever.METADATA_KEY_CAPTURE_FRAMERATE)?.toFloatOrNull()
                require(w > 0 && h > 0 && maxOf(w, h) <= 4096 && w.toLong() * h <= 8_847_360 &&
                    (rate == null || (rate.isFinite() && rate <= 60f))) {
                    "Choose a supported video up to 4K and 60 fps."
                }
                val rotated = value(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION) % 180 != 0
                return if (rotated) h to w else w to h
            } finally { metadata.release() }
        }
    }
}

internal fun wallpaperBitmap(
    context: Context, uri: Uri, crop: WallpaperCrop? = null, viewWidth: Int = 0, viewHeight: Int = 0,
): Bitmap = ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri)) { decoder, info, _ ->
    val source = info.size
    require(source.width > 0 && source.height > 0 && maxOf(source.width, source.height) <= 32_768)
    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
    if (crop == null) {
        val scale = minOf(1.0, 1920.0 / maxOf(source.width, source.height),
            sqrt(3_000_000.0 / (source.width.toLong() * source.height)))
        decoder.setTargetSize((source.width * scale).roundToInt().coerceAtLeast(1),
            (source.height * scale).roundToInt().coerceAtLeast(1))
    } else {
        val bounds = crop.bounds(source.width, source.height, viewWidth, viewHeight)
        val cropWidth = source.width * bounds.width
        val cropHeight = source.height * bounds.height
        val screenScale = minOf(1.0, 3840.0 / maxOf(viewWidth, viewHeight),
            sqrt(5_000_000.0 / (viewWidth.toLong() * viewHeight)))
        val scale = minOf(1.0, viewWidth * screenScale / cropWidth,
            viewHeight * screenScale / cropHeight)
        val width = (source.width * scale).roundToInt().coerceAtLeast(1)
        val height = (source.height * scale).roundToInt().coerceAtLeast(1)
        val x = (bounds.left * width).roundToInt().coerceIn(0, width - 1)
        val y = (bounds.top * height).roundToInt().coerceIn(0, height - 1)
        val right = ((bounds.left + bounds.width) * width).roundToInt().coerceIn(x + 1, width)
        val bottom = ((bounds.top + bounds.height) * height).roundToInt().coerceIn(y + 1, height)
        decoder.setTargetSize(width, height)
        decoder.setCrop(Rect(x, y, right, bottom))
    }
}
