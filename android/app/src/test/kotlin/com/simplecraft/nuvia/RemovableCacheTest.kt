package com.simplecraft.nuvia

import java.io.File
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class RemovableCacheTest {
    @get:Rule val sandbox = TemporaryFolder()

    @Test fun onlyDisposableFilesAreCounted() {
        fun fixture(path: String) = File(sandbox.root, path).apply {
            parentFile.mkdirs()
            writeBytes(ByteArray(8))
        }
        val excluded = listOf("vault/secret", "backups/portable.nvb", "prefs/state",
            "public-jpeg-shares/other.jpg", "duplicate-review/notes.txt").map(::fixture)
        val old = fixture("public-jpeg-shares/ffffffff-ffff-ffff-ffff-ffffffffffff.jpg")
        val live = fixture("public-jpeg-shares/aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa.jpg")
        val index = fixture("duplicate-review/scan-123.db")
        assertTrue(old.setLastModified(5000))
        assertTrue(live.setLastModified(40000))
        val cache = RemovableCache(sandbox.root)
        assertEquals(16L, cache.size(20000))
        assertEquals(listOf(index), cache.orphanIndexes())
        assertEquals(listOf(old), cache.expiredShares(20000))
        (cache.orphanIndexes() + cache.expiredShares(20000)).forEach { assertTrue(it.delete()) }
        assertEquals(0L, cache.size(20000))
        assertTrue((excluded + live).all { it.exists() })
    }
}
