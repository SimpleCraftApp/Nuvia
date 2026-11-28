package com.aylinlabs.nuvia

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
    fun orphanIndexes() = files(indexes, scanName)
    fun size(deadline: Long): Long = (orphanIndexes() + expiredShares(deadline)).sumOf { it.length() }
}
