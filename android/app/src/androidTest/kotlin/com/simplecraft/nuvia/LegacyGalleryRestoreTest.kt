package com.simplecraft.nuvia

import android.content.ContentUris
import android.net.Uri
import android.os.CancellationSignal
import android.provider.MediaStore
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LegacyGalleryRestoreTest {
    @Test fun restoresLegacyNpb1UsingItsPassphrase() = restore(BackupUnlock.PASSPHRASE)

    @Test fun restoresLegacyNpb1UsingItsRecoveryKey() = restore(BackupUnlock.RECOVERY_KEY)

    private fun restore(unlock: BackupUnlock) {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        assertEquals("com.simplecraft.nuvia", context.packageName)
        val assets = instrumentation.context.assets
        val document = object : PublicBackupDocument {
            override fun read() = assets.open("identity-v55/gallery-v${unlock.version}.npb")
            override fun write(requiredBytes: Long) = error("Read-only legacy fixture")
        }
        val secret = if (unlock == BackupUnlock.PASSPHRASE) "Nuvia fixture password 55".toCharArray()
        else assets.open("identity-v55/recovery.txt").bufferedReader().use { it.readText().trim().toCharArray() }
        val resolver = context.contentResolver
        val images = MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        val owner = MediaStore.MediaColumns.OWNER_PACKAGE_NAME
        val folder = MediaStore.MediaColumns.RELATIVE_PATH
        fun fixtureRows(): Set<Uri> = requireNotNull(resolver.query(
            images, arrayOf(MediaStore.MediaColumns._ID), "$owner=? AND $folder=?",
            arrayOf(context.packageName, "Pictures/Sample/"), null,
        )).use { rows ->
            buildSet { while (rows.moveToNext()) add(ContentUris.withAppendedId(images, rows.getLong(0))) }
        }
        val before = fixtureRows()
        try {
            val signal = CancellationSignal()
            val operation = PublicBackupOperation(
                context, PublicBackupMedia(context, signal), signal::throwIfCanceled, { _, _, _, _, _ -> },
            )
            val verified = operation.verify(document, secret)
            assertEquals(1, verified.manifest.favoriteCount)
            assertEquals("dark", verified.manifest.preferences["appearance"])
            val receipt = PublicBackupOperation.Receipt()
            operation.restore(document, secret, verified, PublicBackupArchive.MEDIA, receipt) {}
            assertFalse(receipt.uncertain)
            assertEquals(1, receipt.published)
            val restored = (fixtureRows() - before).single()
            assertArrayEquals("synthetic-media-v55".toByteArray(),
                requireNotNull(resolver.openInputStream(restored)).use { it.readBytes() })
        } finally {
            secret.fill('\u0000')
            for (uri in fixtureRows() - before) resolver.delete(uri, null, null)
        }
    }
}
