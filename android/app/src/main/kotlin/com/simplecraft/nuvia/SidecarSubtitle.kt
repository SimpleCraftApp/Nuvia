package com.simplecraft.nuvia

import android.content.ContentResolver
import android.net.Uri
import android.os.CancellationSignal
import android.provider.OpenableColumns
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import java.util.Locale

internal data class SidecarSubtitle(val uri: Uri, val name: String, val mime: String) {
    fun configuration(): MediaItem.SubtitleConfiguration =
        MediaItem.SubtitleConfiguration.Builder(uri).setMimeType(mime)
            .setLabel(name).setId(TRACK_ID).build()

    companion object {
        const val TRACK_ID = "nuvia-local-subtitle"
        private const val MAX_BYTES = 4L * 1024 * 1024

        fun mime(name: String, type: String?): String? =
            when (name.substringAfterLast('.', "").lowercase(Locale.ROOT)) {
                "srt" -> MimeTypes.APPLICATION_SUBRIP
                "vtt" -> MimeTypes.TEXT_VTT
                "ass", "ssa" -> MimeTypes.TEXT_SSA
                "ttml", "dfxp" -> MimeTypes.APPLICATION_TTML
                else -> type?.lowercase(Locale.ROOT)?.takeIf {
                    it in setOf(MimeTypes.APPLICATION_SUBRIP, MimeTypes.TEXT_VTT,
                        MimeTypes.TEXT_SSA, MimeTypes.APPLICATION_TTML)
                }
            }

        fun read(resolver: ContentResolver, uri: Uri, signal: CancellationSignal, unnamedTrack: String): SidecarSubtitle? = runCatching {
            if (uri.scheme != "content" || uri.authority.isNullOrBlank()) return null
            val name = resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null, signal)
                ?.use { if (it.moveToFirst()) it.getString(0) else null } ?: unnamedTrack
            val mime = mime(name, resolver.getType(uri)) ?: return null
            resolver.openAssetFileDescriptor(uri, "r", signal)?.use { asset ->
                if (asset.length > MAX_BYTES) return null
                if (asset.length < 0) asset.createInputStream().use { input ->
                    val buffer = ByteArray(8192)
                    var length = 0L
                    while (length <= MAX_BYTES) {
                        signal.throwIfCanceled()
                        val count = input.read(buffer)
                        if (count < 0) break
                        length += count
                    }
                    if (length > MAX_BYTES) return null
                }
            } ?: return null
            SidecarSubtitle(uri, name.take(100), mime)
        }.getOrNull()
    }
}
