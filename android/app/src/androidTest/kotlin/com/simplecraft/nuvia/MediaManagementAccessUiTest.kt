package com.simplecraft.nuvia

import android.util.TypedValue
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MediaManagementAccessUiTest {
    @Test fun stackedActionsStayReadableAtCompactWidthWithLargeText() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                var later = 0
                var enable = 0
                val panel = MediaManagementAccess.panel(activity, { later++ }, { enable++ })
                val body = panel.getChildAt(0) as LinearLayout
                val buttons = (0 until body.childCount).map(body::getChildAt).filterIsInstance<Button>()
                assertEquals(listOf("Not now", "Enable access"), buttons.map { it.text.toString() })
                buttons.forEach { it.setTextSize(TypedValue.COMPLEX_UNIT_SP, 28f) }
                val density = activity.resources.displayMetrics.density
                val width = (260 * density).toInt()
                val height = (360 * density).toInt()
                panel.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.AT_MOST))
                panel.layout(0, 0, panel.measuredWidth, panel.measuredHeight)
                for (button in buttons) {
                    assertTrue(button.height >= (48 * density).toInt())
                    assertTrue(button.layout.height <= button.height - button.paddingTop - button.paddingBottom)
                    button.performClick()
                }
                assertTrue(buttons[0].bottom <= buttons[1].top)
                assertEquals(1, later)
                assertEquals(1, enable)
            }
        }
    }
}
