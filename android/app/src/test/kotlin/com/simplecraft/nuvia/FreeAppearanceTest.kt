package com.simplecraft.nuvia

import org.junit.Assert.*
import org.junit.Test

class FreeAppearanceTest {
    @Test fun allPaletteAndIconIdsAreAlwaysAvailable() {
        assertEquals(setOf(-3, -4, -5), GalleryPreferences.metalAccents.keys)
        for (id in -5..-3) assertTrue(GalleryPreferences.isValid("metalAccent", id))
        assertFalse(GalleryPreferences.isValid("metalAccent", -6))
        assertEquals(14, LauncherIcons.available().size)
        assertEquals(LauncherIcon.entries.toList(), LauncherIcons.available())
    }
}
