package com.aylinlabs.nuvia

internal enum class GallerySort {
    takenNewest, takenOldest, addedNewest, addedOldest, nameAscending, nameDescending, sizeLargest, sizeSmallest;

    private val ascending get() = this in listOf(takenOldest, addedOldest, nameAscending, sizeSmallest)

    // Compare using the same UTF-8 binary order as the MediaStore filename column.
    fun order(reverse: Boolean): Comparator<OrderKey> {
        val forward = Comparator<OrderKey> { a, b ->
            val primary = when {
                a.value == null -> if (b.value == null) 0 else 1
                b.value == null -> -1
                else -> compareValues(a.value, b.value) * if (ascending) 1 else -1
            }
            if (primary != 0) primary
            else compareValues(b.id, a.id).takeIf { it != 0 } ?: compareValues(b.video, a.video)
        }
        return if (reverse) forward.reversed() else forward
    }

    fun parts(): List<SortPart> = when (this) {
        takenNewest, takenOldest -> listOf(
            SortPart("datetaken", VALID_TAKEN),
            SortPart("date_added", "($INVALID_TAKEN) AND ($VALID_ADDED)", divisor = 1000),
            SortPart(null, "($INVALID_TAKEN) AND ($INVALID_ADDED)")
        )
        addedNewest, addedOldest -> listOf(
            SortPart("date_added", VALID_ADDED),
            SortPart(null, INVALID_ADDED)
        )
        nameAscending, nameDescending -> listOf(
            SortPart("_display_name", "_display_name IS NOT NULL AND _display_name != ''", name = true),
            SortPart(null, "_display_name IS NULL OR _display_name = ''")
        )
        sizeLargest, sizeSmallest -> listOf(
            SortPart("_size", "_size >= 0"),
            SortPart(null, "_size IS NULL OR _size < 0")
        )
    }

    fun plan(part: SortPart, pivot: OrderKey?, video: Boolean, reverse: Boolean, inclusive: Boolean): QueryOrder? {
        val ascendingValue = ascending != reverse
        val valueOp = if (ascendingValue) ">" else "<"
        val idOp = if (reverse) ">" else "<"
        val includeEqualId = if (video == pivot?.video) inclusive else if (reverse) video else !video
        val idCondition = "_id $idOp${if (includeEqualId) "=" else ""} ?"
        val idOrder = "_id ${if (reverse) "ASC" else "DESC"}"
        val column = part.column
        val order = if (column == null) idOrder else "$column ${if (ascendingValue) "ASC" else "DESC"}, $idOrder"
        if (pivot == null) return QueryOrder(part.filter, emptyList(), order)

        val value = pivot.value
        val suffix = when {
            column == null && value == null -> QueryOrder(idCondition, listOf(pivot.id.toString()), order)
            column == null -> if (reverse) return null else QueryOrder("", emptyList(), order)
            value == null -> if (reverse) QueryOrder("", emptyList(), order) else return null
            value is Long && value % part.divisor != 0L -> {
                val op = if (ascendingValue) ">" else "<="
                QueryOrder("$column $op ?", listOf((value / part.divisor).toString()), order)
            }
            else -> {
                val edge = if (value is Long) (value / part.divisor).toString() else value.toString()
                QueryOrder("($column $valueOp ? OR ($column = ? AND $idCondition))", listOf(edge, edge, pivot.id.toString()), order)
            }
        }
        return suffix.copy(filter = listOf(part.filter, suffix.filter).filter { it.isNotEmpty() }.joinToString(") AND (", "(", ")"))
    }

    fun accepts(value: Any?): Boolean = value == null || when (this) {
        nameAscending, nameDescending -> value is String
        else -> value is Long
    }

    private fun compareValues(a: Any, b: Any): Int = when (a) {
        is Long -> a.compareTo(b as Long)
        is String -> compareNames(a, b as String)
        else -> error("Unexpected sort key")
    }

    private fun compareNames(a: String, b: String): Int {
        var i = 0
        var j = 0
        while (i < a.length && j < b.length) {
            val first = a.codePointAt(i)
            val second = b.codePointAt(j)
            if (first != second) return first.compareTo(second)
            i += Character.charCount(first)
            j += Character.charCount(second)
        }
        return (a.length - i).compareTo(b.length - j)
    }

    companion object {
        private const val MAX_DATE = 253402300799999L
        private const val MAX_ADDED = MAX_DATE / 1000
        private const val VALID_TAKEN = "datetaken > 0 AND datetaken <= $MAX_DATE"
        private const val INVALID_TAKEN = "datetaken IS NULL OR datetaken <= 0 OR datetaken > $MAX_DATE"
        private const val VALID_ADDED = "date_added > 0 AND date_added <= $MAX_ADDED"
        private const val INVALID_ADDED = "date_added IS NULL OR date_added <= 0 OR date_added > $MAX_ADDED"
    }
}

internal data class OrderKey(val value: Any?, val id: Long, val video: Boolean)
internal data class SortPart(val column: String?, val filter: String, val divisor: Long = 1, val name: Boolean = false)
internal data class QueryOrder(val filter: String, val args: List<String>, val order: String)
