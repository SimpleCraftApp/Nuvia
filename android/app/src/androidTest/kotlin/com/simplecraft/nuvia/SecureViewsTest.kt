package com.simplecraft.nuvia

import android.os.Build
import android.view.View
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SecureViewsTest {
    @Test fun contentCaptureProtectionUsesOnlySupportedPlatformCalls() {
        val instrument = InstrumentationRegistry.getInstrumentation()
        instrument.runOnMainSync {
            val view = View(instrument.targetContext)
            view.importantForAutofill = View.IMPORTANT_FOR_AUTOFILL_NO
            view.excludeFromContentCapture()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                assertEquals(View.IMPORTANT_FOR_CONTENT_CAPTURE_NO_EXCLUDE_DESCENDANTS,
                    view.importantForContentCapture)
            }
            view.excludeFromContentCapture(includeDescendants = false)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                assertEquals(View.IMPORTANT_FOR_CONTENT_CAPTURE_NO, view.importantForContentCapture)
            }
            assertEquals(View.IMPORTANT_FOR_AUTOFILL_NO, view.importantForAutofill)
        }
    }
}
