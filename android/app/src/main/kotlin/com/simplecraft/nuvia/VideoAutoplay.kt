package com.simplecraft.nuvia

/** One launch intent belongs to one public player, never to a background or replaced page. */
internal class VideoAutoplay(enabled: Boolean) {
    private var pending = enabled

    fun consume(ready: Boolean, foreground: Boolean): Boolean {
        if (!pending || !ready || !foreground) return false
        pending = false
        return true
    }

    fun cancel() { pending = false }
}
