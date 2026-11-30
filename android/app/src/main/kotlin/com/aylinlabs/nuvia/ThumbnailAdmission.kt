package com.aylinlabs.nuvia

internal enum class ThumbnailPriority {
    VISIBLE, AHEAD, NEARBY, OTHER;

    companion object {
        fun fromWire(value: Int?) = entries.getOrNull(value ?: 0) ?: OTHER
    }
}

internal data class ThumbnailDemand(val priority: ThumbnailPriority, val video: Boolean)

internal object ThumbnailAdmission {
    fun <T> next(waiting: Map<T, ThumbnailDemand>, running: Collection<ThumbnailDemand>, slots: Int): T? {
        if (running.size >= slots) return null
        val hasVideo = running.any { it.video }
        val hasPrefetch = running.any { it.priority != ThumbnailPriority.VISIBLE }
        return waiting.entries.asSequence()
            .filter { (_, item) ->
                (!item.video || !hasVideo) &&
                    (item.priority == ThumbnailPriority.VISIBLE || !hasPrefetch)
            }
            .minByOrNull { it.value.priority }?.key
    }

    fun <T> replaceFor(waiting: Map<T, ThumbnailDemand>, incoming: ThumbnailPriority): T? {
        val worst = waiting.values.maxOfOrNull { it.priority } ?: return null
        return if (worst > incoming) waiting.entries.last { it.value.priority == worst }.key else null
    }
}
