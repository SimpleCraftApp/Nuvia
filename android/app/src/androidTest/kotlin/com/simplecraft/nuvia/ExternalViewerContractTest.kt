package com.simplecraft.nuvia

import android.content.Intent
import android.net.Uri
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ExternalViewerContractTest {
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext

    @Test fun systemViewUsesOnlyTheAuthorizedInputShape() {
        val input = Uri.parse("content://example.documents/document/video")
        val intent = Intent(Intent.ACTION_VIEW).setDataAndType(input, "video/mp4")
            .putExtra("viewerVolume", "external")
            .putExtra("viewerSort", "sizeLargest")
            .putExtra("viewerBin", "not an internal gallery record")
        val launch = requireNotNull(ExternalMediaRequest.launch(context, intent))
        assertEquals(input.toString(), launch.initial.uri)
        assertTrue(launch.initial.key.video)
        assertEquals(GallerySort.addedNewest, launch.sort)
        assertNull(launch.album)
        assertTrue(launch.bin.isEmpty())
        assertFalse(ExternalMediaRequest.readable(context, input, intent.type))
    }

    @Test fun rejectsWrongActionUnsupportedTypeAndPrivateUris() {
        fun launch(action: String, encoded: String, mime: String) =
            ExternalMediaRequest.launch(context, Intent(action).setDataAndType(Uri.parse(encoded), mime))
        assertNull(launch(Intent.ACTION_SEND, "content://media/images/1", "image/png"))
        assertNull(launch(Intent.ACTION_VIEW, "file:///sdcard/secret.png", "image/png"))
        assertNull(launch(Intent.ACTION_VIEW, "https://example.com/image.jpg", "image/jpeg"))
        assertNull(launch(Intent.ACTION_VIEW, "content://${context.packageName}.publicshares/private", "image/jpeg"))
        assertNull(launch(Intent.ACTION_VIEW, "content://media/images/1", "application/pdf"))
    }
}
