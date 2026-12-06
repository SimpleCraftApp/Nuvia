package com.simplecraft.nuvia

import android.content.Context
import android.net.Uri
import android.os.CancellationSignal
import androidx.core.content.FileProvider
import androidx.exifinterface.media.ExifInterface
import java.io.File
import java.io.IOException
import java.util.UUID

/** Only generated JPEGs under one private cache directory can receive temporary read grants. */
internal class PublicShareCopies(private val context: Context) {
    private val directory = File(context.cacheDir, "public-jpeg-shares")
    private val resolver get() = context.contentResolver

    fun prune() {
        val expired = System.currentTimeMillis() - LIFETIME
        RemovableCache(context.cacheDir).expiredShares(expired).forEach(::discard)
    }

    fun scheduleCleanup() {
        // After a process restart the gallery schedules a foreground cleanup.
        android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
            Thread({ prune() }, "nuvia-share-cleanup").start()
        }, LIFETIME + 1_000)
    }

    fun discard(file: File) {
        runCatching { context.revokeUriPermission(uri(file), android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION) }
        file.delete()
    }

    fun uri(file: File): Uri = FileProvider.getUriForFile(context, "${context.packageName}.publicshares", file)

    fun prepare(items: List<FavoriteIdentity>, signal: CancellationSignal): List<File> {
        prune()
        if (!directory.exists() && !directory.mkdir()) throw IOException("Share storage unavailable")
        val result = mutableListOf<File>()
        var budget = MAX_BATCH
        try {
            for (item in items) {
                signal.throwIfCanceled()
                val source = Uri.parse(item.uri)
                if (item.video || resolver.getType(source) != "image/jpeg") throw IOException("JPEG photos only")
                val target = File(directory, "${UUID.randomUUID()}.jpg")
                check(target.createNewFile())
                result += target
                resolver.openAssetFileDescriptor(source, "r", signal)?.use { descriptor ->
                    val length = descriptor.length
                    if (length !in 1..budget || length + RESERVE > directory.usableSpace) {
                        throw IOException("Not enough space for a safe share copy")
                    }
                    budget -= length
                    val orientation = resolver.openInputStream(source)?.use {
                        ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
                    } ?: throw IOException("Unable to inspect photo")
                    descriptor.createInputStream().use { input ->
                        target.outputStream().use { output ->
                            PublicJpeg.copy(input, output, orientation, signal::throwIfCanceled)
                        }
                    }
                } ?: throw IOException("Photo unavailable")
            }
            return result
        } catch (error: Throwable) {
            result.forEach(::discard)
            throw error
        }
    }

    companion object {
        const val LIFETIME = 60 * 60 * 1000L
        private const val MAX_BATCH = 256L * 1024 * 1024
        private const val RESERVE = 16L * 1024 * 1024
    }
}

/** Android enforces the per-URI grant. Only unexpired, read-only copies can be opened. */
class PublicShareProvider : FileProvider() {
    override fun openFile(uri: Uri, mode: String): android.os.ParcelFileDescriptor {
        val name = uri.lastPathSegment.orEmpty()
        if (mode != "r" || !name.matches(Regex("[a-f0-9-]{36}\\.jpg"))) throw java.io.FileNotFoundException()
        val directory = File(requireNotNull(context).cacheDir, "public-jpeg-shares")
        val age = System.currentTimeMillis() - File(directory, name).lastModified()
        if (age !in 0 until PublicShareCopies.LIFETIME) throw java.io.FileNotFoundException()
        return super.openFile(uri, "r") ?: throw java.io.FileNotFoundException()
    }
}
