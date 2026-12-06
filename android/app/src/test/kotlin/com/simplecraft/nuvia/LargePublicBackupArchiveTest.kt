package com.simplecraft.nuvia

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.security.MessageDigest
import java.util.UUID

class LargePublicBackupArchiveTest {
    @get:Rule val scratch = TemporaryFolder()

    @Test fun streamsTheKnownLargeFileLengthWithFixedBuffers() {
        val length = 1_219_545_556L
        val manifest = PublicBackupArchive.Manifest(UUID.randomUUID(), 1, PublicBackupArchive.MEDIA,
            listOf("Pictures/Test/"), listOf(PublicBackupArchive.Item(
                "size-fixture.webp", "Pictures/Test/", "image/webp", 1, length, true, false,
            )), emptyMap())
        val key = BackupRecoveryKey.generate()
        val file = scratch.newFile("large.npb")
        val block = ByteArray(PublicBackupArchive.BUFFER) { ((it * 131) xor (it / 29)).toByte() }
        val hash = MessageDigest.getInstance("SHA-256")
        val runtime = Runtime.getRuntime()
        // The host JVM has this API, but the Android unit-test compile stubs do not.
        val cpu = Class.forName("java.lang.management.ManagementFactory").getMethod("getThreadMXBean").invoke(null)
        val cpuTime = Class.forName("java.lang.management.ThreadMXBean").getMethod("getCurrentThreadCpuTime")
        fun threadCpuTime() = cpuTime.invoke(cpu) as Long
        fun heapUsed() = runtime.totalMemory() - runtime.freeMemory()
        var peakHeap = heapUsed()
        var nextSample = 0L
        fun sample(processed: Long) {
            if (processed < nextSample) return
            peakHeap = maxOf(peakHeap, heapUsed())
            nextSample = processed + 8L * 1024 * 1024
        }
        val started = System.nanoTime()
        val cpuStarted = threadCpuTime()
        file.outputStream().use { destination ->
            PublicBackupArchive.write(destination, key, BackupUnlock.RECOVERY_KEY, manifest, {}) { _, _, out ->
                var left = length
                while (left > 0) {
                    val n = minOf(left, block.size.toLong()).toInt()
                    out.write(block, 0, n)
                    hash.update(block, 0, n)
                    left -= n
                    sample(length - left)
                }
                hash.digest()
            }
        }
        val written = System.nanoTime()
        val cpuWritten = threadCpuTime()
        assertTrue(file.length() in (length + 1)..(length + 1_000_000))
        val restored = MessageDigest.getInstance("SHA-256")
        var processed = 0L
        nextSample = 0L
        file.inputStream().use { input ->
            assertEquals(manifest, PublicBackupArchive.read(input, key, {},
                payload = { _, _, data ->
                    val buffer = ByteArray(PublicBackupArchive.BUFFER)
                    while (true) {
                        val count = data.read(buffer)
                        if (count < 0) break
                        restored.update(buffer, 0, count)
                        processed += count
                        sample(processed)
                    }
                },
                digestRead = { _, _, expected -> assertArrayEquals(expected, restored.digest()) }))
        }
        val verified = System.nanoTime()
        val cpuVerified = threadCpuTime()
        assertEquals(length, processed)
        println("NPB1 host stream: bytes=$length archiveBytes=${file.length()} " +
            "writeNs=${written - started} readNs=${verified - written} " +
            "writeThreadCpuNs=${if (cpuStarted >= 0) cpuWritten - cpuStarted else -1} " +
            "readThreadCpuNs=${if (cpuWritten >= 0) cpuVerified - cpuWritten else -1} " +
            "peakSampledUsedHeapBytes=$peakHeap maxHeapBytes=${runtime.maxMemory()}")
    }
}
