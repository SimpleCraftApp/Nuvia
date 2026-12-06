package com.simplecraft.nuvia

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.net.Uri
import android.os.Build
import android.provider.MediaStore.MediaColumns as C

/** MediaStore URI includes volume, collection and row ID. Generation and add time guard against ID reuse. */
internal data class FavoriteIdentity(val uri: String, val added: Long?, val generation: Long?) {
    val volume: String get() = Uri.parse(uri).pathSegments[0]
    val video: Boolean get() = Uri.parse(uri).pathSegments[1] == "video"
    val id: Long get() = Uri.parse(uri).lastPathSegment!!.toLong()

    companion object {
        fun columns(): Array<String> = if (Build.VERSION.SDK_INT >= 30) {
            arrayOf(C.DATE_ADDED, C.GENERATION_ADDED, C._ID, C.VOLUME_NAME)
        } else {
            arrayOf(C.DATE_ADDED, C._ID, C.VOLUME_NAME)
        }

        fun read(uri: String, cursor: Cursor): FavoriteIdentity {
            fun value(column: String): Long? {
                val index = cursor.getColumnIndex(column)
                return if (index < 0 || cursor.isNull(index)) null else cursor.getLong(index)
            }
            return FavoriteIdentity(uri, value(C.DATE_ADDED), value(C.GENERATION_ADDED))
        }
    }
}

/** Keeps device-specific identities in private SQLite storage excluded from Android backup. */
internal class FavoriteStore internal constructor(context: Context) :
    SQLiteOpenHelper(context, context.noBackupFilesDir.resolve("nuvia_favorites.db").path, null, 1) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE favorites (uri TEXT PRIMARY KEY NOT NULL, added INTEGER, generation INTEGER)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit

    fun contains(identity: FavoriteIdentity): Boolean =
        readableDatabase.query("favorites", COLUMNS, "uri = ?", arrayOf(identity.uri), null, null, null)
            .use { it.moveToFirst() && it.identity() == identity }

    fun matching(items: List<FavoriteIdentity>): Set<FavoriteIdentity> {
        if (items.isEmpty()) return emptySet()
        val expected = items.toHashSet()
        val placeholders = items.joinToString(",") { "?" }
        return readableDatabase.query("favorites", COLUMNS, "uri IN ($placeholders)",
            items.map(FavoriteIdentity::uri).toTypedArray(), null, null, null).use { rows ->
            buildSet {
                while (rows.moveToNext()) {
                    val item = rows.identity()
                    if (item in expected) add(item)
                }
            }
        }
    }

    fun set(identity: FavoriteIdentity, favorite: Boolean) {
        if (!favorite) {
            forget(identity)
            return
        }
        writableDatabase.insertWithOnConflict("favorites", null, ContentValues().apply {
            put("uri", identity.uri)
            put("added", identity.added)
            put("generation", identity.generation)
        }, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun forget(identity: FavoriteIdentity) {
        val args = mutableListOf(identity.uri)
        fun match(column: String, value: Long?): String {
            if (value == null) return "$column IS NULL"
            args += value.toString()
            return "$column = ?"
        }
        val selection = "uri = ? AND ${match("added", identity.added)} AND ${match("generation", identity.generation)}"
        writableDatabase.delete("favorites", selection, args.toTypedArray())
    }

    fun setBatch(items: List<FavoriteIdentity>, favorite: Boolean, cancel: android.os.CancellationSignal): Int {
        val db = writableDatabase
        db.beginTransaction()
        try {
            var changed = 0
            for (item in items) {
                cancel.throwIfCanceled()
                if (contains(item) != favorite) {
                    set(item, favorite)
                    check(contains(item) == favorite)
                    changed++
                }
            }
            cancel.throwIfCanceled()
            db.setTransactionSuccessful()
            return changed
        } finally { db.endTransaction() }
    }

    fun forEachBatch(action: (List<FavoriteIdentity>) -> Unit) {
        var after: String? = null
        while (true) {
            val pivot = after
            val rows = readableDatabase.query(
                "favorites", COLUMNS, pivot?.let { "uri > ?" }, pivot?.let { arrayOf(it) },
                null, null, "uri ASC", "64"
            ).use { cursor ->
                buildList { while (cursor.moveToNext()) add(cursor.identity()) }
            }
            if (rows.isEmpty()) return
            action(rows)
            after = rows.last().uri
        }
    }

    private fun Cursor.identity() = FavoriteIdentity(
        getString(0), if (isNull(1)) null else getLong(1), if (isNull(2)) null else getLong(2)
    )

    companion object {
        private val COLUMNS = arrayOf("uri", "added", "generation")

        @Volatile private var shared: FavoriteStore? = null

        fun get(context: Context): FavoriteStore = shared ?: synchronized(this) {
            shared ?: FavoriteStore(context.applicationContext).also { shared = it }
        }
    }
}
