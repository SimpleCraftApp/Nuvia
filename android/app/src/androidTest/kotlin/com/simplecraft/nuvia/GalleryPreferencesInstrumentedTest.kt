package com.simplecraft.nuvia

import android.content.Context
import android.content.ContextWrapper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class GalleryPreferencesInstrumentedTest {
    @Test fun ordinaryPreferenceWritesAndResetAreAllowlisted() {
        val base = InstrumentationRegistry.getInstrumentation().targetContext
        val file = "gallery-test-${java.util.UUID.randomUUID()}"
        val store = base.getSharedPreferences(file, Context.MODE_PRIVATE)
        val isolated = object : ContextWrapper(base) {
            override fun getSharedPreferences(name: String, mode: Int) = store
        }
        try {
            store.edit().putString("protected-sentinel", "keep").putBoolean("reduceMotion", true).apply()
            assertEquals("reduced", GalleryPreferences.load(isolated)["motion"])
            assertFalse(GalleryPreferences.save(isolated, "protected-sentinel", "overwrite"))
            assertFalse(GalleryPreferences.save(isolated, "galleryColumns", 200))
            assertFalse(GalleryPreferences.save(isolated, "motion", "unsupported"))
            assertTrue(GalleryPreferences.save(isolated, "accentRgb", 0xff9922))
            assertTrue(GalleryPreferences.save(isolated, "motion", "minimal"))
            assertTrue(GalleryPreferences.save(isolated, "lastTab", 1))
            assertEquals(1, GalleryPreferences.load(isolated)["lastTab"])
            val navigation = mapOf("style" to "frosted", "strength" to "balanced", "color" to "auto",
                "blur" to 35, "opacity" to 30, "height" to 90, "width" to 70,
                "position" to 8, "roundEnds" to true)
            assertTrue(GalleryPreferences.save(isolated, "navigationBar", navigation))
            assertFalse(GalleryPreferences.dockAutoHideDisabled(isolated))
            assertTrue(GalleryPreferences.save(isolated, "navigationBar", navigation + ("disableAutoHide" to true)))
            assertTrue(GalleryPreferences.dockAutoHideDisabled(isolated))
            assertFalse(GalleryPreferences.save(isolated, "navigationBar", navigation + ("disableAutoHide" to "true")))
            GalleryPreferences.savePrivateGridColumns(isolated, 5)
            assertEquals(5, GalleryPreferences.privateGridColumns(isolated, 3))
            assertEquals(3, GalleryPreferences.load(isolated)["galleryColumns"])
            assertEquals("Opening image\u2026", isolated.getString(R.string.vault_opening_image))
            GalleryPreferences.removeGalleryKeys(store)
            assertFalse(GalleryPreferences.dockAutoHideDisabled(isolated))
            assertEquals(3, GalleryPreferences.privateGridColumns(isolated, 3))
            assertEquals(mapOf("protected-sentinel" to "keep"), store.all)
            assertEquals(3, GalleryPreferences.load(isolated)["galleryColumns"])
        } finally {
            base.deleteSharedPreferences(file)
        }
    }
}
