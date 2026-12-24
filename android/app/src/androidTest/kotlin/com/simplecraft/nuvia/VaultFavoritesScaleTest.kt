package com.simplecraft.nuvia

import android.app.Activity
import android.graphics.Bitmap
import android.os.Bundle
import androidx.test.platform.app.InstrumentationRegistry
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.UUID
import kotlin.random.Random
import org.junit.Assert.*
import org.junit.Test

class VaultFavoritesScaleTest {
    @Test fun encryptedChronologyAndThumbnailRoundTrip() {
        val instrument = InstrumentationRegistry.getInstrumentation()
        val home = File(instrument.targetContext.cacheDir, "fixture-${UUID.randomUUID()}")
        check(home.mkdir())
        val key = ByteArray(32).also { java.security.SecureRandom().nextBytes(it) }
        fun open() = VaultCatalog.open(home, key.copyOf(), {}) { it() }
        try {
            open().use { db ->
                var previous = 0
                for (count in listOf(1000, 10000, 50000)) {
                    val favorites = mutableListOf<UUID>()
                    db.transaction {
                        for (i in previous until count) {
                            val id = UUID(0, i.toLong())
                            if (i % 100 == 0) favorites.add(id)
                            db.insert(PrivateItem(id, null, "item-${i % 100}", if (i % 3 == 0) "video/mp4" else "image/jpeg",
                                i / 8L, i.toLong(), 100L, state = "ready"))
                        }
                    }
                    db.favorite(favorites)
                    previous = count
                    // Exercise the v66 schema on a freshly populated, encrypted fixture only.
                    val sql = VaultCatalog::class.java.getDeclaredField("db").apply {
                        isAccessible = true
                    }.get(db) as net.zetetic.database.sqlcipher.SQLiteDatabase
                    fun scalar(q: String) = sql.rawQuery(q, null).use { check(it.moveToFirst()); it.getLong(0) }
                    fun indexCount() = scalar("SELECT count(*) FROM sqlite_master WHERE name='favorites_date'")
                    sql.execSQL("DROP INDEX favorites_date")
                    val saved = db.page(null, false, PrivateSort.NEWEST, 0, global = true, favorites = true)
                    if (count == 50000) {
                        // Free pages released by DROP INDEX would otherwise let creation succeed.
                        sql.execSQL("VACUUM")
                        assertEquals(0L, scalar("PRAGMA freelist_count"))
                        val oldLimit = scalar("PRAGMA max_page_count")
                        try {
                            val pages = scalar("PRAGMA page_count")
                            assertEquals(pages, scalar("PRAGMA max_page_count=$pages"))
                            VaultCatalog.ensureFavoritesIndex(sql)
                            assertEquals(0L, indexCount())
                            assertEquals(saved, db.page(null, false, PrivateSort.NEWEST, 0, global = true, favorites = true))
                        } finally { scalar("PRAGMA max_page_count=$oldLimit") }
                    }
                    sql.beginTransaction()
                    try { VaultCatalog.ensureFavoritesIndex(sql) } finally { sql.endTransaction() }
                    assertEquals(0L, indexCount())
                    val creation = List(10) {
                        if (it > 0) sql.execSQL("DROP INDEX favorites_date")
                        val start = System.nanoTime()
                        VaultCatalog.ensureFavoritesIndex(sql)
                        (System.nanoTime() - start) / 1000
                    }.sorted()
                    assertEquals(1L, indexCount())
                    assertEquals(saved, db.page(null, false, PrivateSort.NEWEST, 0, global = true, favorites = true))
                    val plan = sql.rawQuery("EXPLAIN QUERY PLAN SELECT * FROM item WHERE state='ready' AND favorite=1 AND mime!='album' ORDER BY taken DESC,id DESC LIMIT 49", null).use {
                        check(it.moveToFirst()); it.getString(3)
                    }
                    assertTrue(plan, plan.contains("favorites_date"))
                    val times = List(21) {
                        val start = System.nanoTime()
                        val results = db.page(null, false, PrivateSort.NEWEST, 0, global = true, favorites = true)
                        val elapsed = System.nanoTime() - start
                        assertEquals(minOf(48, count / 100), results.size)
                        assertEquals(UUID(0, count - 100L), results.first().id)
                        elapsed
                    }
                    instrument.sendStatus(Activity.RESULT_OK, Bundle().apply {
                        putInt("rows", count)
                        putString("plan", plan)
                        putLong("indexMedianUs", (creation[4] + creation[5]) / 2)
                        putLong("indexP95Us", creation.last())
                        putLong("medianUs", times.sorted()[10] / 1000)
                        putLong("catalogBytes", File(home, "collection/index").length())
                    })
                }
                val bitmap = Bitmap.createBitmap(192, 192, Bitmap.Config.ARGB_8888)
                try {
                    val rng = Random(42)
                    bitmap.setPixels(IntArray(192 * 192) { rng.nextInt() or (255 shl 24) }, 0, 192, 0, 0, 192, 192)
                    val jpeg = ByteArrayOutputStream().also { check(bitmap.compress(Bitmap.CompressFormat.JPEG, 80, it)) }.toByteArray()
                    db.transaction { repeat(100) { db.cache(UUID(0, it.toLong()), jpeg) } }
                    instrument.sendStatus(Activity.RESULT_OK, Bundle().apply {
                        putInt("fixtureJpegBytes", jpeg.size)
                        putLong("catalogWith100Thumbs", File(home, "collection/index").length())
                    })
                } finally { bitmap.recycle() }
            }
            open().use { db ->
                assertNotNull(db.thumb(UUID(0, 0)))
                for (sort in PrivateSort.values()) {
                    val rows = db.page(null, false, sort, 0, global = true, favorites = true)
                    assertEquals(48, rows.map { it.id }.distinct().size)
                    assertTrue(rows.all { it.favorite })
                }
            }
        } finally {
            key.fill(0)
            home.deleteRecursively()
        }
    }
}
