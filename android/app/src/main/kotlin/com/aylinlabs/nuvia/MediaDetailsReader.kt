package com.aylinlabs.nuvia

import android.content.ContentResolver
import android.content.res.AssetFileDescriptor
import android.database.Cursor
import android.media.MediaCodecInfo.CodecProfileLevel
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import android.provider.MediaStore
import android.provider.MediaStore.MediaColumns as Columns
import androidx.exifinterface.media.ExifInterface as Exif

internal data class DetailValue(val label: String, val value: String, val sensitive: Boolean = false)
internal data class DetailSection(val label: String, val rows: List<DetailValue>, val advanced: Boolean = false)
internal enum class PhotoLocation { LOCKED, ABSENT, AVAILABLE, UNAVAILABLE }

internal data class MediaDetails(val sections: List<DetailSection>, val location: PhotoLocation?)
internal data class DetailsIndex(
    val uri: Uri, val video: Boolean, val id: Long?, val volume: String?, val name: String?,
    val mime: String?, val bytes: Long?, val width: Int?, val height: Int?, val taken: Long?,
    val modified: Long?, val generation: Long?, val folder: String?, val path: String?,
    val orientation: Int?, val duration: Long?
)
internal data class DetailsSnapshot(val index: DetailsIndex, val locationAllowed: Boolean, val details: MediaDetails)

/** Exact-item metadata reads. This code never decodes a frame or modifies the media. */
internal class MediaDetailsReader(
    private val resolver: ContentResolver,
    private val format: MediaDetailsFormat = MediaDetailsFormat(),
    private val openPhotoAsset: (Uri, CancellationSignal) -> AssetFileDescriptor? = { uri, signal ->
        resolver.openAssetFileDescriptor(uri, "r", signal)
    }
) {
    fun read(uri: Uri, video: Boolean, locationAllowed: Boolean, previous: DetailsSnapshot?, signal: CancellationSignal, trashed: Boolean = false): DetailsSnapshot? {
        signal.throwIfCanceled()
        val index = index(uri, video, signal, trashed) ?: return null
        if (previous?.index == index && previous.locationAllowed == locationAllowed) return previous
        val details = if (video) video(index, signal) else photo(index, locationAllowed, signal)
        signal.throwIfCanceled()
        return DetailsSnapshot(index, locationAllowed, details)
    }

    private fun index(uri: Uri, video: Boolean, signal: CancellationSignal, trashed: Boolean): DetailsIndex? {
        val columns = buildList {
            addAll(listOf(Columns._ID, Columns.VOLUME_NAME, Columns.DISPLAY_NAME, Columns.MIME_TYPE, Columns.SIZE,
                Columns.WIDTH, Columns.HEIGHT, Columns.DATE_TAKEN, Columns.DATE_MODIFIED, Columns.BUCKET_DISPLAY_NAME,
                Columns.RELATIVE_PATH, Columns.ORIENTATION))
            if (Build.VERSION.SDK_INT >= 30) add(Columns.GENERATION_MODIFIED)
            if (video) add(Columns.DURATION)
        }
        val query = Bundle().apply {
            if (trashed && Build.VERSION.SDK_INT >= 30) {
                putInt(MediaStore.QUERY_ARG_MATCH_TRASHED, MediaStore.MATCH_ONLY)
            }
        }
        return resolver.query(uri, columns.toTypedArray(), query, signal)?.use { cursor ->
            if (!cursor.moveToFirst()) return@use null
            DetailsIndex(uri, video, cursor.number(Columns._ID), cursor.text(Columns.VOLUME_NAME),
                cursor.text(Columns.DISPLAY_NAME), cursor.text(Columns.MIME_TYPE), cursor.number(Columns.SIZE),
                cursor.positive(Columns.WIDTH), cursor.positive(Columns.HEIGHT), cursor.number(Columns.DATE_TAKEN),
                cursor.number(Columns.DATE_MODIFIED), cursor.number(Columns.GENERATION_MODIFIED),
                cursor.text(Columns.BUCKET_DISPLAY_NAME), cursor.text(Columns.RELATIVE_PATH),
                cursor.number(Columns.ORIENTATION)?.toInt(), cursor.number(Columns.DURATION)?.takeIf { it > 0 })
        }
    }

    private fun photo(index: DetailsIndex, locationAllowed: Boolean, signal: CancellationSignal): MediaDetails {
        val original = if (locationAllowed) optional(signal) {
            exif(MediaStore.setRequireOriginal(index.uri), signal)
        } else null
        val tags = original ?: optional(signal) { exif(index.uri, signal) }
        fun attr(tag: String) = tags?.getAttribute(tag)?.trim()?.takeIf { it.isNotEmpty() }
        fun number(tag: String) = tags?.getAttributeDouble(tag, Double.NaN)?.takeIf { it.isFinite() }
        fun positive(tag: String) = number(tag)?.takeIf { it > 0 }
        fun value(tag: String, suffix: String) = positive(tag)?.let { format.number(it) + suffix }
        val width = (index.width ?: attr(Exif.TAG_PIXEL_X_DIMENSION)?.toIntOrNull()
            ?: attr(Exif.TAG_IMAGE_WIDTH)?.toIntOrNull())?.takeIf { it > 0 }
        val height = (index.height ?: attr(Exif.TAG_PIXEL_Y_DIMENSION)?.toIntOrNull()
            ?: attr(Exif.TAG_IMAGE_LENGTH)?.toIntOrNull())?.takeIf { it > 0 }
        val captured = format.capture(attr(Exif.TAG_DATETIME_ORIGINAL), attr(Exif.TAG_OFFSET_TIME_ORIGINAL))
            ?: format.timestamp(index.taken)
        val gps = original?.let { optional(signal) { it.latLong } }
        val coordinates = gps?.takeIf { it.size >= 2 }?.let { format.coordinates(it[0], it[1]) }
        val location = when {
            !locationAllowed -> PhotoLocation.LOCKED
            original == null -> PhotoLocation.UNAVAILABLE
            coordinates == null -> PhotoLocation.ABSENT
            else -> PhotoLocation.AVAILABLE
        }
        return MediaDetails(listOfNotNull(
            general(index, captured, null),
            section("Image", rows(
                "Pixel dimensions" to dimensions(width, height),
                "Megapixels" to if (width != null && height != null) "${format.number(width.toLong() * height / 1_000_000.0)} MP" else null,
                "Orientation" to (exifOrientation(attr(Exif.TAG_ORIENTATION)?.toIntOrNull()) ?: rotation(index.orientation)),
                "Color space" to if (attr(Exif.TAG_COLOR_SPACE) == "1") "sRGB (EXIF)" else null
            )),
            section("Camera", rows(
                "Manufacturer" to attr(Exif.TAG_MAKE), "Camera model" to attr(Exif.TAG_MODEL),
                "Lens" to attr(Exif.TAG_LENS_MODEL), "ISO" to value(Exif.TAG_PHOTOGRAPHIC_SENSITIVITY, ""),
                "Aperture" to positive(Exif.TAG_F_NUMBER)?.let { "f/${format.number(it)}" },
                "Exposure time" to format.exposure(positive(Exif.TAG_EXPOSURE_TIME)),
                "Focal length" to value(Exif.TAG_FOCAL_LENGTH, " mm"),
                "Exposure compensation" to number(Exif.TAG_EXPOSURE_BIAS_VALUE)?.let {
                    "${if (it > 0) "+" else ""}${format.number(it)} EV"
                }
            )),
            section("Location", coordinates?.let { listOf(DetailValue("Coordinates", it, sensitive = true)) }.orEmpty(), true),
            technical(index, emptyList())
        ), location)
    }

    private fun exif(uri: Uri, signal: CancellationSignal): Exif? =
        openPhotoAsset(uri, signal)?.use { asset ->
            signal.throwIfCanceled()
            asset.createInputStream().use { input -> Exif(input) }
        }

    private fun video(index: DetailsIndex, signal: CancellationSignal): MediaDetails {
        var video: MediaFormat? = null
        val audio = mutableListOf<MediaFormat>()
        val container = mutableMapOf<Int, String>()
        optional(signal) {
            val options = Bundle().apply { putBoolean(MediaStore.EXTRA_ACCEPT_ORIGINAL_MEDIA_FORMAT, true) }
            resolver.openTypedAssetFileDescriptor(index.uri, "*/*", options, signal)?.use { asset ->
                optional(signal) {
                    val extractor = MediaExtractor()
                    try {
                        if (asset.length >= 0) extractor.setDataSource(asset.fileDescriptor, asset.startOffset, asset.length)
                        else extractor.setDataSource(asset.fileDescriptor)
                        for (i in 0 until minOf(extractor.trackCount, 64)) {
                            signal.throwIfCanceled()
                            val track = extractor.getTrackFormat(i)
                            val mime = track.text(MediaFormat.KEY_MIME).orEmpty()
                            if (mime.startsWith("video/") && video == null) video = track
                            if (mime.startsWith("audio/") && audio.size < 8) audio += track
                        }
                    } finally {
                        extractor.release()
                    }
                }
                optional(signal) {
                    val retriever = MediaMetadataRetriever()
                    try {
                        if (asset.length >= 0) retriever.setDataSource(asset.fileDescriptor, asset.startOffset, asset.length)
                        else retriever.setDataSource(asset.fileDescriptor)
                        for (key in CONTAINER_FIELDS) {
                            signal.throwIfCanceled()
                            retriever.extractMetadata(key)?.trim()?.takeIf { it.isNotEmpty() }?.let { container[key] = it }
                        }
                    } finally {
                        retriever.release()
                    }
                }
            }
        }
        val track = video
        val width = track?.integer(MediaFormat.KEY_WIDTH)?.takeIf { it > 0 } ?: index.width
        val height = track?.integer(MediaFormat.KEY_HEIGHT)?.takeIf { it > 0 } ?: index.height
        val duration = container[MediaMetadataRetriever.METADATA_KEY_DURATION]?.toLongOrNull()?.takeIf { it > 0 }
            ?: index.duration ?: track?.long(MediaFormat.KEY_DURATION)?.div(1000)?.takeIf { it > 0 }
        val transfer = track?.integer(MediaFormat.KEY_COLOR_TRANSFER)
            ?: container[MediaMetadataRetriever.METADATA_KEY_COLOR_TRANSFER]?.toIntOrNull()
        val standard = track?.integer(MediaFormat.KEY_COLOR_STANDARD)
            ?: container[MediaMetadataRetriever.METADATA_KEY_COLOR_STANDARD]?.toIntOrNull()
        val profile = track?.integer(MediaFormat.KEY_PROFILE)
        val videoMime = track?.text(MediaFormat.KEY_MIME)
        val picture = rows(
            "Resolution" to dimensions(width, height),
            "Duration" to duration?.let { videoTime(it) },
            "Rotation" to rotation(container[MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION]?.toIntOrNull()
                ?: track?.integer(MediaFormat.KEY_ROTATION) ?: index.orientation),
            "Video codec" to codec(videoMime),
            "Frame rate" to track?.decimal(MediaFormat.KEY_FRAME_RATE)?.takeIf { it > 0 }?.let { "${format.number(it)} fps" }
        )
        val audioSections = audio.mapIndexedNotNull { n, item ->
            section(if (audio.size == 1) "Audio" else "Audio track ${n + 1}", rows(
                "Audio codec" to codec(item.text(MediaFormat.KEY_MIME)),
                "Channels" to item.integer(MediaFormat.KEY_CHANNEL_COUNT)?.takeIf { it > 0 }?.let { format.number(it, 0) },
                "Sample rate" to item.integer(MediaFormat.KEY_SAMPLE_RATE)?.takeIf { it > 0 }?.let { "${format.number(it, 0)} Hz" }
            ), audio.size > 1)
        }
        return MediaDetails(listOfNotNull(
            general(index, format.timestamp(index.taken), container[MediaMetadataRetriever.METADATA_KEY_MIMETYPE]),
            section("Video", picture)
        ) + audioSections + listOfNotNull(technical(index, rows(
            "Video bitrate" to format.bitrate(track?.long(MediaFormat.KEY_BIT_RATE)),
            "Average file bitrate" to format.bitrate(container[MediaMetadataRetriever.METADATA_KEY_BITRATE]?.toLongOrNull()),
            "Codec profile" to if (videoMime == "video/hevc" && profile != null && profile in MAIN_10) "HEVC Main 10" else null,
            "HDR" to hdr(transfer, videoMime, profile),
            "Color transfer" to colorTransfer(transfer),
            "Color standard" to colorStandard(standard)
        ))), null)
    }

    private fun general(index: DetailsIndex, captured: String?, container: String?) = section("General", rows(
        "Filename" to index.name,
        (if (!index.video) "Format" else if (container != null) "Container" else "Indexed container") to mimeName(container ?: index.mime),
        "MIME type" to index.mime,
        "File size" to format.size(index.bytes),
        "Captured" to captured,
        "Modified" to format.timestamp(index.modified?.takeIf { it in 1..253402300799 }?.times(1000)),
        "Album" to index.folder,
        "Relative location" to index.path?.takeUnless { it.startsWith('/') || it.split('/').any { part -> part == ".." } }
    ))

    private fun technical(index: DetailsIndex, additional: List<DetailValue>) = section("Technical",
        additional + rows(
            "MediaStore ID" to index.id?.toString(),
            "Volume" to index.volume,
            "Content URI" to index.uri.toString()
        ), advanced = true
    )

    private fun dimensions(width: Int?, height: Int?): String? =
        if (width == null || height == null) null else "${format.number(width, 0)} × ${format.number(height, 0)} px"

    private fun section(label: String, rows: List<DetailValue>, advanced: Boolean = false) =
        rows.takeIf { it.isNotEmpty() }?.let { DetailSection(label, it, advanced) }

    private fun rows(vararg values: Pair<String, String?>) = values.mapNotNull { (label, value) ->
        value?.takeIf { it.isNotBlank() }?.let { DetailValue(label, it) }
    }

    private fun <T> optional(signal: CancellationSignal, read: () -> T): T? {
        signal.throwIfCanceled()
        return try { read() } catch (_: Exception) {
            signal.throwIfCanceled()
            null
        }
    }

    private fun Cursor.text(key: String): String? = getColumnIndex(key).takeIf { it >= 0 && !isNull(it) }
        ?.let { getString(it) }?.trim()?.takeIf { it.isNotEmpty() }
    private fun Cursor.number(key: String): Long? =
        getColumnIndex(key).takeIf { it >= 0 && !isNull(it) }?.let { getLong(it) }
    private fun Cursor.positive(key: String): Int? =
        number(key)?.takeIf { it in 1..Int.MAX_VALUE.toLong() }?.toInt()

    private fun MediaFormat.integer(key: String): Int? = runCatching { getInteger(key) }.getOrNull()
    private fun MediaFormat.long(key: String): Long? = runCatching { getLong(key) }.getOrNull() ?: integer(key)?.toLong()
    private fun MediaFormat.decimal(key: String): Double? =
        runCatching { getFloat(key).toDouble() }.getOrNull()?.takeIf { it.isFinite() } ?: integer(key)?.toDouble()
    private fun MediaFormat.text(key: String): String? = runCatching { getString(key) }.getOrNull()

    private fun codec(mime: String?): String? = when (mime) {
        "video/avc" -> "H.264 / AVC"
        "video/hevc" -> "H.265 / HEVC"
        "video/x-vnd.on2.vp9" -> "VP9"
        "video/av01" -> "AV1"
        "audio/mp4a-latm" -> "AAC"
        "audio/opus" -> "Opus"
        "audio/vorbis" -> "Vorbis"
        else -> mime
    }

    private fun mimeName(mime: String?): String? = when (mime) {
        "image/jpeg" -> "JPEG"
        "image/png" -> "PNG"
        "image/heic", "image/heif" -> "HEIF"
        "image/webp" -> "WebP"
        "image/gif" -> "GIF"
        "image/avif" -> "AVIF"
        "video/mp4", "application/mp4" -> "MP4 family"
        "video/x-matroska" -> "Matroska"
        "video/webm" -> "WebM"
        "video/quicktime" -> "QuickTime"
        else -> mime
    }

    private fun rotation(degrees: Int?): String? = degrees?.takeIf { it in setOf(0, 90, 180, 270) }?.let { "$it°" }
    private fun exifOrientation(value: Int?): String? = when (value) {
        1 -> "Normal"
        2 -> "Mirrored horizontally"
        3 -> "Rotated 180°"
        4 -> "Mirrored vertically"
        5 -> "Transposed"
        6 -> "Rotated 90° clockwise"
        7 -> "Transverse"
        8 -> "Rotated 90° counterclockwise"
        else -> null
    }

    private fun hdr(transfer: Int?, mime: String?, profile: Int?): String? = when {
        mime == "video/hevc" && profile == CodecProfileLevel.HEVCProfileMain10HDR10Plus -> "HDR10+ (signaled)"
        mime == "video/hevc" && profile == CodecProfileLevel.HEVCProfileMain10HDR10 -> "HDR10 (signaled)"
        transfer == MediaFormat.COLOR_TRANSFER_ST2084 -> "PQ (HDR transfer)"
        transfer == MediaFormat.COLOR_TRANSFER_HLG -> "HLG"
        else -> null
    }

    private fun colorTransfer(value: Int?) = when (value) {
        MediaFormat.COLOR_TRANSFER_LINEAR -> "Linear"
        MediaFormat.COLOR_TRANSFER_SDR_VIDEO -> "SDR video"
        MediaFormat.COLOR_TRANSFER_ST2084 -> "SMPTE ST 2084 (PQ)"
        MediaFormat.COLOR_TRANSFER_HLG -> "HLG"
        else -> null
    }

    private fun colorStandard(value: Int?) = when (value) {
        MediaFormat.COLOR_STANDARD_BT709 -> "BT.709"
        MediaFormat.COLOR_STANDARD_BT601_PAL -> "BT.601 PAL"
        MediaFormat.COLOR_STANDARD_BT601_NTSC -> "BT.601 NTSC"
        MediaFormat.COLOR_STANDARD_BT2020 -> "BT.2020"
        else -> null
    }

    companion object {
        private val MAIN_10 = setOf(CodecProfileLevel.HEVCProfileMain10, CodecProfileLevel.HEVCProfileMain10HDR10,
            CodecProfileLevel.HEVCProfileMain10HDR10Plus)
        private val CONTAINER_FIELDS = listOf(MediaMetadataRetriever.METADATA_KEY_MIMETYPE,
            MediaMetadataRetriever.METADATA_KEY_DURATION, MediaMetadataRetriever.METADATA_KEY_BITRATE,
            MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION, MediaMetadataRetriever.METADATA_KEY_COLOR_TRANSFER,
            MediaMetadataRetriever.METADATA_KEY_COLOR_STANDARD)
    }
}
