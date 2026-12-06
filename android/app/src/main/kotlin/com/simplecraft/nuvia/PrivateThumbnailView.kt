package com.simplecraft.nuvia

import android.content.Context
import android.view.View
import android.widget.ImageView

/** GridView can temporarily detach and reuse a cell without a layout or normal attach callback. */
internal class PrivateThumbnailView(context: Context) : ImageView(context) {
    var refreshThumbnail: (() -> Unit)? = null

    val canRequestThumbnail: Boolean
        get() = isAttachedToWindow && !isTemporarilyDetached && isShown &&
            windowVisibility == View.VISIBLE && width > 0 && height > 0

    override fun onVisibilityAggregated(isVisible: Boolean) {
        super.onVisibilityAggregated(isVisible)
        if (isVisible) refreshThumbnail?.invoke()
    }

    override fun onFinishTemporaryDetach() {
        super.onFinishTemporaryDetach()
        post { refreshThumbnail?.invoke() }
    }
}
