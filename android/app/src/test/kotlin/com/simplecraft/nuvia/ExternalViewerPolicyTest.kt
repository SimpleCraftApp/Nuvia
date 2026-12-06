package com.simplecraft.nuvia

import androidx.media3.common.MimeTypes
import org.junit.Assert.*
import org.junit.Test

class ExternalViewerPolicyTest {
    @Test fun incomingTypesMatchOnlySupportedImageAndVideoFamilies() {
        assertEquals("image", ExternalMediaRequest.kind("image/JPEG"))
        assertEquals("video", ExternalMediaRequest.kind("video/x-matroska"))
        assertEquals("image", ExternalMediaRequest.kind("image/*", allowWildcard = true))
        assertNull(ExternalMediaRequest.kind("image/*"))
        assertNull(ExternalMediaRequest.kind("image/svg+xml"))
        assertNull(ExternalMediaRequest.kind("text/html", allowWildcard = true))
    }

    @Test fun subtitleMimeSelectionRecognizesPinnedMedia3Parsers() {
        assertEquals(MimeTypes.APPLICATION_SUBRIP, SidecarSubtitle.mime("clip.SRT", null))
        assertEquals(MimeTypes.TEXT_VTT, SidecarSubtitle.mime("clip", MimeTypes.TEXT_VTT))
        assertEquals(MimeTypes.TEXT_SSA, SidecarSubtitle.mime("clip.ass", "application/octet-stream"))
        assertEquals(MimeTypes.APPLICATION_TTML, SidecarSubtitle.mime("clip.dfxp", "text/xml"))
        assertNull(SidecarSubtitle.mime("clip.mp4", "video/mp4"))
    }
}
