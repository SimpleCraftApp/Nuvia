package com.aylinlabs.nuvia

import android.content.ContentResolver
import android.database.ContentObserver
import android.os.Handler
import android.provider.MediaStore

/** Coalesces provider notifications without starving refresh during sustained writes. */
internal class MediaChanges(
    private val resolver: ContentResolver,
    private val handler: Handler,
    private val refresh: () -> Unit
) : ContentObserver(handler) {
    private var registered = false
    private var scheduled = false
    private val deliver = Runnable {
        scheduled = false
        if (registered) refresh()
    }

    override fun onChange(selfChange: Boolean) {
        if (!registered || scheduled) return
        scheduled = true
        handler.postDelayed(deliver, 500)
    }

    fun start() {
        if (registered) return
        try {
            for (kind in MediaKind.values()) {
                resolver.registerContentObserver(kind.collection(MediaStore.VOLUME_EXTERNAL), true, this)
            }
            resolver.registerContentObserver(MediaStore.Files.getContentUri(MediaStore.VOLUME_EXTERNAL), true, this)
            registered = true
        } catch (_: SecurityException) {
            resolver.unregisterContentObserver(this)
        }
    }

    fun stop() {
        if (registered) resolver.unregisterContentObserver(this)
        registered = false
        scheduled = false
        handler.removeCallbacks(deliver)
    }
}
