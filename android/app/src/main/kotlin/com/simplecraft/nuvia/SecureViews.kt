package com.simplecraft.nuvia

import android.os.Build
import android.view.View

internal fun View.excludeFromContentCapture(includeDescendants: Boolean = true) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        importantForContentCapture = if (includeDescendants) {
            View.IMPORTANT_FOR_CONTENT_CAPTURE_NO_EXCLUDE_DESCENDANTS
        } else View.IMPORTANT_FOR_CONTENT_CAPTURE_NO
    }
}
