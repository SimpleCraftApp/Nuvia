package com.simplecraft.nuvia

import android.database.Cursor
import net.zetetic.database.Logger
import net.zetetic.database.NoopTarget
import net.zetetic.database.sqlcipher.SQLiteDatabase
import java.io.File
import java.util.UUID
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

internal data class PrivateItem(
    val id: UUID, val parent: UUID?, val name: String, val mime: String, val taken: Long,
    val added: Long, val bytes: Long, val width: Int = 0, val height: Int = 0, val duration: Long = 0,
    val favorite: Boolean = false, val state: String = "pending", val cover: UUID? = null, val orientation: Int = 0
) {
    val album get() = mime == "album"
    init {
        require(name.isNotBlank() && name.length <= 255 && name.none { it.isISOControl() })
        require(album || mime.matches(Regex("(image|video)/[a-zA-Z0-9.+_-]{1,100}")))
        require(bytes in 0..VaultContainer.MAX_LENGTH && width >= 0 && height >= 0 && duration >= 0)
        require(orientation in 0..8)
        require(taken >= 0 && added >= 0 && state in listOf("pending", "ready", "deleting"))
    }
}

internal enum class PrivateSort(val column: String, val descending: Boolean = false) {
    NEWEST("taken", true), OLDEST("taken"), NAME("name COLLATE NOCASE"), SIZE("bytes", true);

    fun value(item: PrivateItem): String = when (this) {
        NEWEST, OLDEST -> item.taken.toString()
        NAME -> item.name
        SIZE -> item.bytes.toString()
    }
}

internal class VaultCatalog private constructor(private val db: SQLiteDatabase, private val checkAccess: () -> Unit,
    private val publish: (() -> Unit) -> Unit) : AutoCloseable {
    override fun close() = db.close()
    private fun exec(sql: String, vararg args: Any?) {
        checkAccess()
        if (db.inTransaction()) db.execSQL(sql,args)
        else transaction { db.execSQL(sql,args) }
    }
    fun <T> transaction(action: () -> T): T {
        checkAccess()
        db.beginTransaction()
        var ending = false
        try {
            val result = action()
            publish {
                db.setTransactionSuccessful()
                ending = true
                db.endTransaction()
            }
            return result
        } finally { if (!ending) db.endTransaction() }
    }
    private fun row(c: Cursor) = PrivateItem(UUID.fromString(c.getString(0)), c.getString(1)?.let(UUID::fromString),
        c.getString(2), c.getString(3), c.getLong(4), c.getLong(5), c.getLong(6), c.getInt(7),
        c.getInt(8), c.getLong(9), c.getInt(10) != 0, c.getString(11), c.getString(12)?.let(UUID::fromString),c.getInt(13))

    fun item(id: UUID): PrivateItem? = db.rawQuery("SELECT * FROM item WHERE id=?", arrayOf(id.toString())).use {
        if (it.moveToFirst()) row(it) else null
    }
    fun page(parent: UUID?, albums: Boolean, sort: PrivateSort, offset: Int, global: Boolean = false,
             search: String = "", favorites: Boolean = false, includeChildAlbums: Boolean = false,
             cancel: android.os.CancellationSignal? = null): List<PrivateItem> =
        browsePage(parent, albums, sort, offset, global, search, favorites, includeChildAlbums, cancel).items

    fun browsePage(parent: UUID?, albums: Boolean, sort: PrivateSort, offset: Int, global: Boolean = false,
                   search: String = "", favorites: Boolean = false, includeChildAlbums: Boolean = false,
                   cancel: android.os.CancellationSignal? = null,
                   seek: VaultPageSeek? = null): VaultCatalogPage {
        checkAccess()
        cancel?.throwIfCanceled()
        require(offset >= 0)
        val mixed = includeChildAlbums && parent != null && !global && !albums && !favorites
        require(seek == null || !mixed)
        val kind = when {
            mixed -> "1=1"
            albums -> "mime='album'"
            else -> "mime!='album'"
        }
        val folderOrder = if (mixed) "(mime='album') DESC," else ""
        val scope = if (global) "" else if (parent == null) "AND parent IS NULL" else "AND parent=?"
        val query = search.trim().take(96)
        val escaped = query.replace("!", "!!").replace("%", "!%").replace("_", "!_")
        val nameFilter = if (query.isEmpty()) "" else "AND name LIKE ? ESCAPE '!'"
        val favoriteFilter = if (favorites && !albums) "AND favorite=1" else ""
        val backwards = seek?.backwards == true
        val descending = sort.descending != backwards
        val direction = if (descending) "DESC" else "ASC"
        val boundary = if (seek == null) "" else {
            val comparison = if (descending) "<" else ">"
            if (sort == PrivateSort.NAME) {
                // SQLite can use the collation index for the leading range with this explicit bound.
                "AND ${sort.column} ${comparison}= ? AND (${sort.column},id) $comparison (?,?)"
            } else {
                "AND (${sort.column},id) $comparison (CAST(? AS INTEGER),?)"
            }
        }
        val skip = if (seek == null) "OFFSET $offset" else ""
        val args = buildList {
            if (!global && parent != null) add(parent.toString())
            if (query.isNotEmpty()) add("%$escaped%")
            if (seek != null) {
                val value = sort.value(seek.anchor)
                if (sort == PrivateSort.NAME) add(value)
                add(value)
                add(seek.anchor.id.toString())
            }
        }.toTypedArray()
        val result = mutableListOf<PrivateItem>()
        return db.rawQuery(
            "SELECT * FROM item WHERE state='ready' AND $kind $scope $nameFilter $favoriteFilter $boundary " +
                "ORDER BY $folderOrder ${sort.column} $direction,id $direction LIMIT 49 $skip", args, cancel
        ).use {
            while (result.size < VAULT_PAGE_SIZE && it.moveToNext()) {
                cancel?.throwIfCanceled()
                result.add(row(it))
            }
            VaultCatalogPage(if (backwards) result.asReversed() else result,
                backwards || (result.size == VAULT_PAGE_SIZE && it.moveToNext()))
        }
    }

    fun browseRevision(): Long {
        checkAccess()
        return db.rawQuery("SELECT revision FROM browse_revision WHERE singleton=1", null).use {
            check(it.moveToFirst())
            it.getLong(0)
        }
    }
    fun albumCounts(ids: List<UUID>): Map<UUID, Int> {
        checkAccess()
        if (ids.isEmpty()) return emptyMap()
        require(ids.size <= 48)
        val marks = ids.joinToString(",") { "?" }
        return db.rawQuery(
            "SELECT parent, COUNT(*) FROM item WHERE state='ready' AND parent IN ($marks) GROUP BY parent",
            ids.map(UUID::toString).toTypedArray()
        ).use { rows ->
            buildMap {
                while (rows.moveToNext()) {
                    checkAccess()
                    put(UUID.fromString(rows.getString(0)), rows.getInt(1))
                }
            }
        }
    }

    fun backupRows(): List<PrivateItem> {
        if (outstanding() != null) throw BackupProblem(R.string.ui_open_the_private_gallery_to_finish_an_interrupted)
        val rows = ArrayList<PrivateItem>()
        db.rawQuery("SELECT * FROM item ORDER BY id LIMIT ${PortableBackup.LIMIT + 1}", null).use { c ->
            while (c.moveToNext()) {
                checkAccess()
                require(rows.size < PortableBackup.LIMIT) { "Backup item limit exceeded" }
                rows.add(row(c))
            }
        }
        return rows
    }

    fun empty() = db.rawQuery("SELECT 1 FROM item LIMIT 1", null).use { !it.moveToFirst() }

    fun restore(m: PortableBackup.Manifest) = transaction {
        check(empty())
        for (v in m.rows) insert(v.copy(parent = null, cover = null))
        for (v in m.rows) exec("UPDATE item SET parent=?,cover=?,favorite=? WHERE id=?",
            v.parent?.toString(), v.cover?.toString(), if (v.favorite) 1 else 0, v.id.toString())
    }

    fun backupVerified(at: Long) =
        exec("UPDATE backup_status SET verified=?,dirty=0 WHERE singleton=1", at)

    fun backupStatus(): Pair<Long, Boolean> = db.rawQuery("SELECT verified,dirty FROM backup_status WHERE singleton=1", null).use {
        check(it.moveToFirst())
        it.getLong(0) to (it.getInt(1) != 0)
    }

    fun outstanding(): PrivateItem? = db.rawQuery("SELECT * FROM item WHERE state!='ready' LIMIT 1", null).use {
        if (it.moveToFirst()) row(it) else null
    }
    private fun album(id: UUID?) { if (id != null) require(item(id)?.let { it.album && it.state == "ready" } == true) }
    fun insert(v: PrivateItem) {
        album(v.parent)
        exec("INSERT INTO item VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?)", v.id.toString(), v.parent?.toString(), v.name,
            v.mime, v.taken, v.added, v.bytes, v.width, v.height, v.duration, 0, v.state, null, v.orientation)
    }
    fun create(name: String, parent: UUID?): UUID {
        val now = System.currentTimeMillis()
        val v = PrivateItem(UUID.randomUUID(), parent, name.trim(), "album", now, now, 0, state = "ready")
        insert(v); return v.id
    }
    fun rename(id: UUID, name: String) {
        val v = requireNotNull(item(id)); require(v.album)
        exec("UPDATE item SET name=? WHERE id=?", v.copy(name = name.trim()).name, id.toString())
    }
    fun move(ids: Collection<UUID>, target: UUID?) = transaction {
        album(target)
        var ancestor = target
        val seen = HashSet<UUID>()
        while (ancestor != null) {
            require(ancestor !in ids && seen.add(ancestor) && seen.size <= 1024)
            ancestor = requireNotNull(item(ancestor)).parent
        }
        for (id in ids) {
            exec("UPDATE item SET cover=NULL WHERE cover=?", id.toString())
            exec("UPDATE item SET parent=? WHERE id=? AND state='ready'", target?.toString(), id.toString())
        }
    }
    fun favorite(ids: Collection<UUID>) = transaction {
        for (id in ids) exec("UPDATE item SET favorite=1-favorite WHERE id=? AND mime!='album'", id.toString())
    }
    fun setFavorites(ids: Collection<UUID>, marked: Boolean): Int = transaction {
        var changed = 0
        for (id in ids) {
            val row = item(id) ?: continue
            if (row.album || row.state != "ready" || row.favorite == marked) continue
            exec("UPDATE item SET favorite=? WHERE id=? AND state='ready'", if (marked) 1 else 0, id.toString())
            changed++
        }
        changed
    }

    fun cover(id: UUID) {
        val v = requireNotNull(item(id)); require(!v.album && v.parent != null)
        exec("UPDATE item SET cover=? WHERE id=? AND mime='album'", id.toString(), v.parent.toString())
    }
    fun dissolve(id: UUID) = transaction {
        val v = requireNotNull(item(id)); require(v.album)
        exec("UPDATE item SET parent=? WHERE parent=?", v.parent?.toString(), id.toString())
        exec("DELETE FROM item WHERE id=?", id.toString())
    }
    fun mark(id: UUID, from: String, to: String) {
        require(from to to in listOf("pending" to "ready", "ready" to "deleting"))
        require(item(id)?.let { !it.album && it.state == from } == true)
        exec("UPDATE item SET state=? WHERE id=?", to, id.toString())
    }
    fun removePending(id: UUID) = exec("DELETE FROM item WHERE id=? AND state='pending'", id.toString())
    fun removeTombstone(id: UUID) = exec("DELETE FROM item WHERE id=? AND state='deleting'", id.toString())
    fun thumb(id: UUID): ByteArray? = db.rawQuery("SELECT data FROM thumbnail WHERE id=?", arrayOf(id.toString())).use {
        if (it.moveToFirst()) it.getBlob(0) else null
    }
    fun cache(id: UUID, jpeg: ByteArray) {
        require(jpeg.size in 1..131072 && item(id)?.state == "ready")
        exec("INSERT OR REPLACE INTO thumbnail VALUES(?,?)", id.toString(), jpeg)
    }
    companion object {
        init { System.loadLibrary("sqlcipher"); Logger.setTarget(NoopTarget()) }
        // This index is optional. A full disk must not lock users out of an
        // otherwise readable catalog. DDL is one atomic SQLite statement.
        internal fun ensureFavoritesIndex(db: SQLiteDatabase) {
            try {
                db.execSQL("CREATE INDEX IF NOT EXISTS favorites_date ON item(state,taken,id) WHERE favorite=1")
            } catch (_: android.database.sqlite.SQLiteFullException) {
                // Keep the original query plan until a later open has enough space.
            }
        }

        fun open(home: File, root: ByteArray, check: () -> Unit, publish: (() -> Unit) -> Unit): VaultCatalog {
            val dir = directory(File(home, "collection"))
            val file = File(dir, "index")
            val installed = File(dir, "v1")
            if (!file.isFile) {
                val objects = File(home,"objects")
                val hasObjects = !java.nio.file.Files.notExists(objects.toPath(), java.nio.file.LinkOption.NOFOLLOW_LINKS) &&
                    java.nio.file.Files.newDirectoryStream(objects.toPath()).use { it.iterator().hasNext() }
                val hasSidecar = listOf("index-journal", "index-wal", "index-shm").any {
                    !java.nio.file.Files.notExists(File(dir, it).toPath(), java.nio.file.LinkOption.NOFOLLOW_LINKS)
                }
                if (installed.exists() || hasObjects || hasSidecar || File(home, VaultBackupFiles.JOURNAL).exists())
                    throw VaultFailure(VaultFault.CORRUPT)
            }
            val key = Mac.getInstance("HmacSHA256").run {
                init(SecretKeySpec(root, "HmacSHA256")); doFinal("Nuvia/PrivateVault/catalog/v1".toByteArray())
            }
            // SQLCipher raw-key syntax avoids passphrase KDF work for each short-lived connection.
            val raw = ByteArray(67)
            raw[0] = 120; raw[1] = 39; raw[66] = 39
            val hex = "0123456789abcdef"
            for (i in key.indices) {
                val b = key[i].toInt() and 255
                raw[2+i*2] = hex[b/16].code.toByte(); raw[3+i*2] = hex[b%16].code.toByte()
            }
            key.fill(0)
            val db = try {
                SQLiteDatabase.openDatabase(file.path, raw, null, SQLiteDatabase.CREATE_IF_NECESSARY,
                    { _, _ -> throw VaultFailure(VaultFault.CORRUPT) }, null)
            } finally { raw.fill(0) }
            try {
                db.execSQL("PRAGMA foreign_keys=ON")
                db.execSQL("PRAGMA temp_store=MEMORY")
                db.execSQL("PRAGMA synchronous=FULL")
                if (db.version == 0 && !installed.exists()) {
                    db.beginTransaction()
                    try {
                        db.execSQL("CREATE TABLE item(id TEXT PRIMARY KEY,parent TEXT REFERENCES item(id),name TEXT NOT NULL,mime TEXT NOT NULL,taken INTEGER NOT NULL,added INTEGER NOT NULL,bytes INTEGER NOT NULL,width INTEGER,height INTEGER,duration INTEGER,favorite INTEGER,state TEXT NOT NULL,cover TEXT REFERENCES item(id) ON DELETE SET NULL,orientation INTEGER NOT NULL)")
                        for ((index,ordering) in listOf("date" to "taken", "name" to "name COLLATE NOCASE", "size" to "bytes")) {
                            db.execSQL("CREATE INDEX global_$index ON item(state,$ordering,id)")
                            db.execSQL("CREATE INDEX folder_$index ON item(parent,state,$ordering,id)")
                        }
                        db.execSQL("CREATE TABLE thumbnail(id TEXT PRIMARY KEY REFERENCES item(id) ON DELETE CASCADE,data BLOB NOT NULL CHECK(length(data)<=131072))")
                        db.version = 1
                        check(); db.setTransactionSuccessful()
                    } finally { db.endTransaction() }
                }
                if (db.version != 1) throw VaultFailure(VaultFault.UNSUPPORTED)
                var hasBackupStatus = false
                var hasBrowseRevision = false
                db.rawQuery("SELECT name FROM sqlite_master WHERE type='table' AND name IN ('backup_status','browse_revision')",
                    null).use { tables ->
                    while (tables.moveToNext()) when (tables.getString(0)) {
                        "backup_status" -> hasBackupStatus = true
                        "browse_revision" -> hasBrowseRevision = true
                    }
                }
                if (!hasBackupStatus) {
                    db.beginTransaction()
                    try {
                        db.execSQL("CREATE TABLE IF NOT EXISTS backup_status(singleton INTEGER PRIMARY KEY,verified INTEGER NOT NULL,dirty INTEGER NOT NULL)")
                        db.execSQL("INSERT OR IGNORE INTO backup_status VALUES(1,0,1)")
                        for (event in listOf("INSERT","UPDATE","DELETE")) {
                            db.execSQL("CREATE TRIGGER IF NOT EXISTS backup_dirty_$event AFTER $event ON item BEGIN UPDATE backup_status SET dirty=1 WHERE singleton=1 AND dirty=0; END")
                        }
                        check(); db.setTransactionSuccessful()
                    } finally { db.endTransaction() }
                }
                if (!hasBrowseRevision) {
                    db.beginTransaction()
                    try {
                        db.execSQL("CREATE TABLE browse_revision(singleton INTEGER PRIMARY KEY,revision INTEGER NOT NULL)")
                        db.execSQL("INSERT INTO browse_revision VALUES(1,0)")
                        for (event in listOf("INSERT", "UPDATE", "DELETE")) {
                            db.execSQL("CREATE TRIGGER browse_change_$event AFTER $event ON item " +
                                "BEGIN UPDATE browse_revision SET revision=revision+1 WHERE singleton=1; END")
                        }
                        publish { db.setTransactionSuccessful(); db.endTransaction() }
                    } finally {
                        if (db.inTransaction()) db.endTransaction()
                    }
                }
                // Sparse Favorites can otherwise walk thousands of non-favorites per page.
                // Additive, with the same date/id tie-breaker as both chronological sorts.
                check()
                ensureFavoritesIndex(db)
                check()
                if (!installed.exists()) { durableWrite(installed, byteArrayOf(1)); syncDirectory(dir) }
                return VaultCatalog(db, check, publish)
            } catch (e: Throwable) { db.close(); throw e }
        }
    }
}
