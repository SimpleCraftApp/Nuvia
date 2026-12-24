package com.simplecraft.nuvia

import android.app.Activity
import android.graphics.BitmapFactory
import android.graphics.Color
import android.os.ParcelFileDescriptor
import android.view.WindowManager
import android.os.SystemClock
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.core.view.doOnPreDraw
import androidx.test.core.app.ActivityScenario
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import org.junit.Assert.assertTrue
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals

/** Test-owned marker. No capture is written to disk and no protection is changed by this helper. */
internal fun <T : Activity> assertCapture(scenario: ActivityScenario<T>, expected: Boolean, timeoutMs: Long = 4000) {
    val instrumentation = InstrumentationRegistry.getInstrumentation()
    val color = Color.rgb(219, 27, 163)
    var marker: View? = null
    val committed = CountDownLatch(1)
    scenario.onActivity { activity ->
        val decor = activity.window.decorView as FrameLayout
        val view = View(activity).apply {
            setBackgroundColor(color)
            elevation = 500f
        }
        decor.addView(view, FrameLayout.LayoutParams(64, 64, Gravity.CENTER))
        marker = view
        view.doOnPreDraw { it.viewTreeObserver.registerFrameCommitCallback { committed.countDown() } }
    }
    try {
        assertTrue("Test marker frame committed", committed.await(10, TimeUnit.SECONDS))
        var visible = !expected
        var secure = false
        var sampled = false
        val deadline = SystemClock.uptimeMillis() + timeoutMs
        do {
            instrumentation.waitForIdleSync()
            val point = IntArray(2)
            scenario.onActivity {
                marker?.getLocationOnScreen(point)
                secure = it.window.attributes.flags and WindowManager.LayoutParams.FLAG_SECURE != 0
            }
            if (secure == expected) {
                SystemClock.sleep(80)
                continue
            }
            sampled = true
            val screenshot = ParcelFileDescriptor.AutoCloseInputStream(
                instrumentation.uiAutomation.executeShellCommand("screencap -p"),
            ).use(BitmapFactory::decodeStream)
            visible = screenshot?.let {
                try {
                    val pixel = it.getPixel(point[0] + 32, point[1] + 32)
                    Color.red(pixel) > 185 && Color.green(pixel) < 65 && Color.blue(pixel) in 115..195
                } finally { it.recycle() }
            } ?: false
            if (visible == expected) break
            SystemClock.sleep(80)
        } while (SystemClock.uptimeMillis() < deadline)
        assertEquals("FLAG_SECURE did not reach its expected state", !expected, secure)
        assertTrue("At least one screenshot was sampled", sampled)
        assertEquals("Capture of the test marker", expected, visible)
    } finally {
        scenario.onActivity { (marker?.parent as? ViewGroup)?.removeView(marker) }
    }
}
