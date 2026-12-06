package com.simplecraft.nuvia

import android.app.Activity
import android.content.Intent
import android.view.View
import android.view.WindowManager
import android.view.contentcapture.ContentCaptureManager
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BackupWindowProtectionTest {
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext

    @Test fun backupWindowsLaunchAndKeepSystemCaptureDisabled() {
        ActivityScenario.launch(PublicBackupActivity::class.java).use { it.onActivity(::checkProtection) }
        val cloud = Intent(context, CloudBackupActivity::class.java)
            .putExtra(CloudBackupActivity.ARG_KIND, CloudArchiveKind.GALLERY.name)
        ActivityScenario.launch<CloudBackupActivity>(cloud).use { it.onActivity(::checkProtection) }
        val vault = Intent(context, VaultActivity::class.java)
            .putExtra(VaultActivity.EXTRAS_BACKUPS, true)
        ActivityScenario.launch<VaultActivity>(vault).use { it.onActivity(::checkProtection) }
    }

    private fun checkProtection(activity: Activity) {
        val window = activity.window
        assertTrue(window.attributes.flags and WindowManager.LayoutParams.FLAG_SECURE != 0)
        assertEquals(View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS, window.decorView.importantForAutofill)
        activity.getSystemService(ContentCaptureManager::class.java)?.let {
            assertFalse(it.isContentCaptureEnabled)
        }
    }
}
