package com.simplecraft.nuvia

/** A MediaStore Files notification may refer to either image or video for the same row. */
internal data class ThumbnailMediaIdentity(val volume: String, val id: Long) {
    fun matches(other: ThumbnailMediaIdentity) =
        id == other.id && (volume == other.volume || volume == "external" || other.volume == "external")

    companion object {
        fun fromPath(authority: String?, path: List<String>): ThumbnailMediaIdentity? {
            if (authority != "media") return null
            val collection = path.drop(1).dropLast(1)
            if (collection != listOf("images", "media") && collection != listOf("video", "media") &&
                collection != listOf("file")) return null
            val id = path.lastOrNull()?.toLongOrNull()?.takeIf { it > 0 } ?: return null
            return ThumbnailMediaIdentity(path.first(), id)
        }
    }
}

/** Tracks a single bounded notification window. Null means the provider did not identify a row. */
internal class ThumbnailChanges<T : Any>(private val limit: Int = 128) {
    private val pending = linkedSetOf<T?>()

    fun add(changes: Collection<T?>): Collection<T?> {
        if (null in pending) return emptyList()
        val fresh = changes.distinct().filterNot(pending::contains)
        if (null in fresh || pending.size + fresh.size > limit) {
            pending.clear()
            pending.add(null)
            return listOf(null)
        }
        pending.addAll(fresh)
        return fresh
    }

    fun take(): List<T?> = pending.toList().also { pending.clear() }
}
