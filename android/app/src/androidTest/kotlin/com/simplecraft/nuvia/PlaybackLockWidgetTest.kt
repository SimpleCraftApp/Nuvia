package com.simplecraft.nuvia

import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import android.view.accessibility.AccessibilityNodeInfo
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PlaybackLockWidgetTest {
    @Test fun cancelledAndShortDragsRemainLockedAndAccessibilityCanUnlock() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        instrumentation.runOnMainSync {
            val context = instrumentation.targetContext
            val chrome = ViewerChrome(context)
            var unlocks = 0
            val control = PlaybackUnlock(context, chrome, true) { unlocks++ }
            val width = chrome.dp(248)
            val height = chrome.touchSize + chrome.dp(8)
            control.layoutDirection = View.LAYOUT_DIRECTION_LTR
            control.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY))
            control.layout(0, 0, width, height)

            val start = chrome.touchSize / 2f
            fun send(action: Int, x: Float) {
                val now = SystemClock.uptimeMillis()
                val event = MotionEvent.obtain(now, now, action, x, height / 2f, 0)
                try { assertTrue(control.dispatchTouchEvent(event)) } finally { event.recycle() }
            }

            send(MotionEvent.ACTION_DOWN, start)
            send(MotionEvent.ACTION_MOVE, start + chrome.dp(30))
            send(MotionEvent.ACTION_UP, start + chrome.dp(30))
            assertEquals(0, unlocks)
            send(MotionEvent.ACTION_DOWN, start)
            send(MotionEvent.ACTION_MOVE, width - start)
            send(MotionEvent.ACTION_CANCEL, width - start)
            assertEquals(0, unlocks)
            send(MotionEvent.ACTION_DOWN, start)
            send(MotionEvent.ACTION_MOVE, width - start)
            send(MotionEvent.ACTION_UP, width - start)
            assertEquals(1, unlocks)
            assertTrue(control.performAccessibilityAction(AccessibilityNodeInfo.ACTION_CLICK, null))
            assertEquals(2, unlocks)
        }
    }
}
