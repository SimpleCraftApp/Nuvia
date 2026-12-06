package com.simplecraft.nuvia

import org.junit.Assert.assertEquals
import org.junit.Test

class AdaptiveWindowTest {
    @Test fun separatingHingeSelectsLargestPaneAndUsesLogicalStartOnTies() {
        val window = ContentPane(0, 0, 1000, 1000)
        val hinge = ContentPane(490, 0, 510, 1000)
        assertEquals(ContentPane(0, 0, 490, 1000), largestContentPane(window, listOf(hinge), rtl = false))
        assertEquals(ContentPane(510, 0, 1000, 1000), largestContentPane(window, listOf(hinge), rtl = true))
        val offsetHinge = ContentPane(320, 40, 320, 1040).offset(0, -40)
        assertEquals(ContentPane(320, 0, 1000, 1000), largestContentPane(window, listOf(offsetHinge), rtl = false))
    }

    @Test fun tabletopFoldSelectsTheLargerRegionButPartialFeatureDoesNotSplit() {
        val window = ContentPane(0, 0, 800, 640)
        assertEquals(ContentPane(0, 200, 800, 640),
            largestContentPane(window, listOf(ContentPane(0, 200, 800, 200)), rtl = false))
        assertEquals(window, largestContentPane(window, listOf(ContentPane(390, 0, 410, 600)), rtl = false))
    }

    @Test fun privateDensityReturnsToTheSamePreferenceAfterLiveResize() {
        assertEquals(listOf(3, 7, 1, 3),
            listOf(350, 1080, 140, 350).map { effectivePrivateColumns(it, preferred = 3) })
        assertEquals(9, effectivePrivateColumns(1400, preferred = 5))
        assertEquals(1, privateAlbumColumns(199))
        assertEquals(3, privateAlbumColumns(550))
    }
}
