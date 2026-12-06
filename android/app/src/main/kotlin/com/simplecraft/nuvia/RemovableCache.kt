package com.simplecraft.nuvia

import java.io.File

/** Only Nuvia's disposable scan indexes and expired public share copies. */
internal class RemovableCache(cache: File) {
    private val indexes = File(cache, "duplicate-review")
    private val shares = File(cache, "public-jpeg-shares")
    private val scanName = Regex("scan-[0-9]+\\.db(?:-journal|-wal|-shm)?")
    private val shareName = Regex("[a-f0-9-]{36}\\.jpg")

    private fun files(directory: File, name: Regex): List<File> =
        directory.listFiles().orEmpty().filter {
            it.isFile && name.matches(it.name) && it.canonicalFile.parentFile == directory.canonicalFile
        }

    fun expiredShares(deadline: Long) = files(shares, shareName).filter { it.lastModified() <= deadline }
    fun orphanIndexes() = synchronized(scanLock) {
        files(indexes, scanName).filter { file ->
            File(indexes, file.name.substringBefore(".db") + ".db").canonicalPath !in activeIndexes
        }
    }
    fun size(deadline: Long): Long = (orphanIndexes() + expiredShares(deadline)).sumOf { it.length() }

    companion object {
        private val scanLock = Any()
        private val activeIndexes = mutableSetOf<String>()

        fun createScanIndex(directory: File): File = synchronized(scanLock) {
            check(directory.isDirectory || directory.mkdirs())
            File.createTempFile("scan-", ".db", directory).canonicalFile.also {
                activeIndexes.add(it.path)
            }
        }

        fun closeScanIndex(file: File) {
            try {
                android.database.sqlite.SQLiteDatabase.deleteDatabase(file)
            } finally {
                synchronized(scanLock) { activeIndexes.remove(file.path) }
            }
        }
    }
}
