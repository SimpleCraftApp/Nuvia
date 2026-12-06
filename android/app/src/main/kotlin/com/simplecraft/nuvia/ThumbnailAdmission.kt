package com.simplecraft.nuvia

internal enum class ThumbnailPriority {
    VISIBLE, AHEAD, NEARBY, OTHER;

    companion object {
        fun fromWire(value: Int?) = entries.getOrNull(value ?: 0) ?: OTHER
    }
}

internal data class ThumbnailDemand(val priority: ThumbnailPriority, val video: Boolean, val expensive: Boolean = false) {
    val heavy get() = video || expensive
}

internal object ThumbnailAdmission {
    fun <T> next(waiting: Map<T, ThumbnailDemand>, running: Collection<ThumbnailDemand>, slots: Int): T? {
        if (running.size >= slots) return null
        val hasHeavy = running.any { it.heavy }
        val hasPrefetch = running.any { it.priority != ThumbnailPriority.VISIBLE }
        return waiting.entries.asSequence()
            .filter { (_, item) ->
                (!item.heavy || !hasHeavy) &&
                    (item.priority == ThumbnailPriority.VISIBLE || !hasPrefetch)
            }
            .minWithOrNull(compareBy({ it.value.priority }, { it.value.expensive }))?.key
    }

    fun <T> replaceFor(waiting: Map<T, ThumbnailDemand>, incoming: ThumbnailPriority): T? {
        val worst = waiting.values.maxOfOrNull { it.priority } ?: return null
        return if (worst > incoming) waiting.entries.last { it.value.priority == worst }.key else null
    }
}
