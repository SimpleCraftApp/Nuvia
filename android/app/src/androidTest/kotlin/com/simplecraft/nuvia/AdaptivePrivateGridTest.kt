package com.simplecraft.nuvia

import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.math.roundToInt

@RunWith(AndroidJUnit4::class)
class AdaptivePrivateGridTest {
    @Test fun liveMeasureRetainsAdapterAndKeepsScrolledItemVisible() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        instrumentation.runOnMainSync {
            val target = instrumentation.targetContext
            val grid = PrivateMediaGrid(target)
            fun px(dp: Int) = (dp * target.resources.displayMetrics.density).roundToInt()
            val adapter = object : BaseAdapter() {
                override fun getCount() = 100
                override fun getItem(position: Int) = position
                override fun getItemId(position: Int) = position.toLong()
                override fun getView(position: Int, reuse: View?, parent: ViewGroup): View =
                    reuse ?: View(target).apply {
                        layoutParams = android.widget.AbsListView.LayoutParams(-1, px(54))
                    }
            }
            var measured = 0
            grid.columnsForWidth = { width ->
                measured++
                effectivePrivateColumns(width, preferred = 3)
            }
            grid.adapter = adapter
            fun layout(widthDp: Int) {
                val width = px(widthDp)
                val height = px(420)
                grid.measure(
                    View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY)
                )
                grid.layout(0, 0, width, height)
            }
            layout(375)
            assertEquals(3, grid.numColumns)
            grid.setSelectionFromTop(45, 0)
            layout(375)
            val anchor = grid.firstVisiblePosition
            assertTrue(anchor > 0)
            layout(1050)
            assertEquals(6, grid.numColumns)
            assertTrue(anchor in grid.firstVisiblePosition..grid.lastVisiblePosition)
            layout(375)
            assertEquals(3, grid.numColumns)
            assertSame(adapter, grid.adapter)
            assertEquals(3, measured)
        }
    }
}
