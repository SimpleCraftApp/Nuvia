package com.simplecraft.nuvia

import android.os.Bundle
import android.provider.MediaStore.MediaColumns as C

internal enum class MediaType {
    all, photos, videos, gif, webp;

    fun allows(kind: MediaKind): Boolean = when (this) {
        all -> true
        videos -> kind.video
        else -> !kind.video
    }
}

internal data class Selection(val sql: String, val args: List<String> = emptyList())

internal data class MediaFilter(
    val search: String = "",
    val type: MediaType = MediaType.all,
    val from: Long? = null,
    val until: Long? = null,
    val favorites: Boolean = false
) {
    fun selection(video: Boolean = true): List<Selection> = buildList {
        val literal = if (search.startsWith('"') && search.endsWith('"') && search.length > 1) {
            search.drop(1).dropLast(1)
        } else {
            val words = search.split(whitespace)
            val remaining = ArrayList<String>()
            for (word in words) {
                val condition = metadataTerm(word, video)
                if (condition == null || size >= 8) remaining.add(word) else add(condition)
            }
            if (isEmpty()) search else remaining.joinToString(" ")
        }
        if (literal.isNotEmpty()) {
            val pattern = "%${escapeLike(literal)}%"
            add(Selection(
                "(${C.DISPLAY_NAME} LIKE ? ESCAPE ? OR ${C.TITLE} LIKE ? ESCAPE ? OR ${C.BUCKET_DISPLAY_NAME} LIKE ? ESCAPE ?)",
                List(3) { listOf(pattern, "!") }.flatten()
            ))
        }
        when (type) {
            MediaType.gif -> add(Selection("${C.MIME_TYPE} = ?", listOf("image/gif")))
            MediaType.webp -> add(Selection("${C.MIME_TYPE} = ?", listOf("image/webp")))
            else -> Unit
        }
        if (from != null || until != null) {
            val date = C.DATE_TAKEN
            val added = C.DATE_ADDED
            val validTaken = "$date > 0 AND $date <= 253402300799999"
            val invalidTaken = "$date IS NULL OR $date <= 0 OR $date > 253402300799999"
            val args = mutableListOf<String>()
            fun bounds(column: String, divisor: Long): String = buildString {
                if (from != null) {
                    append(" AND $column >= ?")
                    args += ((from + divisor - 1) / divisor).toString()
                }
                if (until != null) {
                    append(" AND $column < ?")
                    args += ((until + divisor - 1) / divisor).toString()
                }
            }
            val takenBounds = bounds(date, 1)
            val addedBounds = bounds(added, 1000)
            add(Selection(
                "(($validTaken$takenBounds) OR (($invalidTaken) AND $added > 0 AND $added <= 253402300799$addedBounds))",
                args
            ))
        }
    }

    fun bundle() = Bundle().apply {
        putString("search", search)
        putString("type", type.name)
        from?.let { putLong("from", it) }
        until?.let { putLong("until", it) }
        putBoolean("favorites", favorites)
    }

    companion object {
        private val whitespace = Regex("""\s+""")
        private val comparison = Regex("""(size|duration|width|height)(>=|<=|>|<|=)([0-9]{1,8})(kb|mb|gb|s|m|h|px)?""")
        private val extension = Regex("""ext:([a-z0-9]{1,10})""")

        private fun metadataTerm(word: String, video: Boolean): Selection? {
            val normalized = word.lowercase().map { it.digitToIntOrNull()?.digitToChar() ?: it }.joinToString("")
            when (normalized) {
                "is:portrait" -> return Selection("(${C.WIDTH} > 0 AND ${C.HEIGHT} > ${C.WIDTH})")
                "is:landscape" -> return Selection("(${C.HEIGHT} > 0 AND ${C.WIDTH} > ${C.HEIGHT})")
                "is:4k" -> return Selection("(${C.WIDTH} >= 3840 OR ${C.HEIGHT} >= 3840)")
            }
            extension.matchEntire(normalized)?.let {
                return Selection("${C.DISPLAY_NAME} LIKE ?", listOf("%." + it.groupValues[1]))
            }
            val (field, operator, digits, unit) = comparison.matchEntire(normalized)?.destructured ?: return null
            val column = when (field) {
                "width" -> C.WIDTH
                "height" -> C.HEIGHT
                "size" -> C.SIZE
                else -> C.DURATION
            }
            val scale = when (field) {
                "size" -> when (unit) { "" -> 1L; "kb" -> 1000L; "mb" -> 1000000L; "gb" -> 1000000000L; else -> return null }
                "duration" -> when (unit) { "", "s" -> 1000L; "m" -> 60000L; "h" -> 3600000L; else -> return null }
                else -> if (unit == "" || unit == "px") 1L else return null
            }
            if (!video && field == "duration") return Selection("${C._ID} IS NULL")
            return Selection("$column $operator ?", listOf((digits.toLong() * scale).toString()))
        }

        fun read(bundle: Bundle?): MediaFilter = fromWire(
            bundle?.getString("search"), bundle?.getString("type"),
            bundle?.takeIf { it.containsKey("from") }?.getLong("from"),
            bundle?.takeIf { it.containsKey("until") }?.getLong("until"),
            bundle?.getBoolean("favorites") == true
        )

        fun fromWire(search: String?, type: String?, from: Long?, until: Long?, favorites: Boolean): MediaFilter {
            val range = 0L..253402300800000L
            return MediaFilter(
                search.orEmpty().trim().take(200),
                MediaType.values().firstOrNull { it.name == type } ?: MediaType.all,
                from?.takeIf { it in range },
                until?.takeIf { it in range },
                favorites
            )
        }

        internal fun escapeLike(value: String): String = buildString {
            for (character in value) {
                if (character == '!' || character == '%' || character == '_') append('!')
                append(character)
            }
        }
    }
}
