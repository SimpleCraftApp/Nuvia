package com.simplecraft.nuvia

import java.sql.Connection
import java.sql.DriverManager
import org.junit.Assert.assertEquals
import org.junit.Test

class GalleryOrderQueryTest {
    private val fixture = listOf(
        Entry(1, false, 2501, 1, "Z.jpg", 20),
        Entry(2, false, null, 2, "a.jpg", 10),
        Entry(3, true, 0, 3, "a.jpg", null),
        Entry(4, true, null, null, null, -1),
        Entry(5, false, 2000, 9, "é.jpg", 10),
        Entry(5, true, 2000, 9, "é.jpg", 10)
    )

    @Test
    fun nativeSqlAndMergeOrderAgreeAcrossAllPagesAndBothDirections() {
        database { db ->
            val expected = mapOf(
                GallerySort.takenNewest to listOf(3, 1, 5, 5, 2, 4),
                GallerySort.takenOldest to listOf(5, 5, 2, 1, 3, 4),
                GallerySort.addedNewest to listOf(5, 5, 3, 2, 1, 4),
                GallerySort.addedOldest to listOf(1, 2, 3, 5, 5, 4),
                GallerySort.nameAscending to listOf(1, 3, 2, 5, 5, 4),
                GallerySort.nameDescending to listOf(5, 5, 3, 2, 1, 4),
                GallerySort.sizeLargest to listOf(1, 5, 5, 2, 4, 3),
                GallerySort.sizeSmallest to listOf(5, 5, 2, 1, 4, 3)
            )
            for ((sort, ids) in expected) {
                val forward = paginate(db, sort, false)
                assertEquals(sort.name, ids.map(Int::toLong), forward.map { it.id })
                assertEquals(sort.name, fixture.size, forward.toSet().size)
                assertEquals(sort.name, forward.asReversed(), paginate(db, sort, true))
                for ((index, anchor) in forward.withIndex()) {
                    assertEquals(forward.drop(index).take(2), page(db, sort, anchor, reverse = false, inclusive = true))
                    assertEquals(forward.take(index).asReversed().take(2), page(db, sort, anchor, reverse = true, inclusive = false))
                }
            }
        }
    }

    private fun paginate(db: Connection, sort: GallerySort, reverse: Boolean): List<OrderKey> {
        val all = mutableListOf<OrderKey>()
        repeat(fixture.size + 1) {
            val rows = page(db, sort, all.lastOrNull(), reverse, false)
            if (rows.isEmpty()) return all
            all += rows
        }
        error("Pagination failed to advance")
    }

    private fun page(db: Connection, sort: GallerySort, pivot: OrderKey?, reverse: Boolean, inclusive: Boolean): List<OrderKey> {
        val candidates = mutableListOf<OrderKey>()
        for (video in listOf(false, true)) {
            for (part in sort.parts()) {
                val plan = sort.plan(part, pivot, video, reverse, inclusive) ?: continue
                db.prepareStatement("SELECT _id, ${part.column ?: "NULL"} FROM media WHERE video = ? AND (${plan.filter}) ORDER BY ${plan.order} LIMIT 2").use { statement ->
                    statement.setBoolean(1, video)
                    plan.args.forEachIndexed { index, value -> statement.setString(index + 2, value) }
                    statement.executeQuery().use { rows ->
                        while (rows.next()) {
                            val value = rows.getObject(2).let { if (it is Number) it.toLong() * part.divisor else it }
                            candidates += OrderKey(value, rows.getLong(1), video)
                        }
                    }
                }
            }
        }
        return candidates.sortedWith(sort.order(reverse)).take(2)
    }

    private fun database(test: (Connection) -> Unit) {
        DriverManager.getConnection("jdbc:sqlite::memory:").use { db ->
            db.createStatement().use {
                it.execute("CREATE TABLE media (_id INTEGER, video INTEGER, datetaken INTEGER, date_added INTEGER, _display_name TEXT, _size INTEGER)")
            }
            db.prepareStatement("INSERT INTO media VALUES (?, ?, ?, ?, ?, ?)").use {
                for (entry in fixture) {
                    listOf(entry.id, entry.video, entry.taken, entry.added, entry.name, entry.size)
                        .forEachIndexed { index, value -> it.setObject(index + 1, value) }
                    it.executeUpdate()
                }
            }
            test(db)
        }
    }

    private data class Entry(val id: Int, val video: Boolean, val taken: Int?, val added: Int?, val name: String?, val size: Int?)
}
