package com.simplecraft.nuvia

import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStream
import java.net.URI
import java.security.MessageDigest
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class CloudBackupTest {
    @get:Rule val files = TemporaryFolder()

    @Test fun resumesUploadAtConfirmedProviderOffsetAfterLostResponse() {
        val payload = ByteArray(CloudBackupTransfer.UPLOAD_CHUNK * 2 + 100) { it.toByte() }
        val source = files.newFile().apply { writeBytes(payload) }
        val provider = Fixture(payload, failFirstUpload = true)
        val sent = CloudBackupTransfer(provider, {}, {}).upload(
            CloudArchiveKind.GALLERY, source, hash(payload), { _, _ -> }, {},
        )
        assertEquals(payload.size.toLong(), sent.size)
        assertEquals(listOf(0L, CloudBackupTransfer.UPLOAD_CHUNK.toLong(),
            CloudBackupTransfer.UPLOAD_CHUNK * 2L), provider.offsets)
        assertEquals(1, provider.probes)
        assertFalse(provider.cancelled)
    }

    @Test fun interruptedDownloadRequestsOnlyRemainingBytesAndVerifiesDigest() {
        val bytes = ByteArray(140_000) { it.toByte() }
        val source = Fixture(bytes, failFirstDownload = true)
        val target = files.newFile()
        val result = CloudBackupTransfer(source, {}, {}).download(source.fixture, target) { _, _ -> }
        assertArrayEquals(bytes, target.readBytes())
        assertArrayEquals(hash(bytes), result)
        assertEquals(listOf(0L, 4096L), source.downloadOffsets)
    }

    @Test fun localPartialWriteFailureAbortsWithoutResumingTheNetworkRequest() {
        val source = Fixture(ByteArray(80_000))
        val target = files.newFile()
        val transfer = CloudBackupTransfer(source, {}, pause = { error("Unexpected retry") },
            openOutput = { file ->
                object : FileOutputStream(file) {
                    override fun write(bytes: ByteArray, offset: Int, count: Int) {
                        super.write(bytes, offset, count / 2)
                        throw IOException("Simulated partial disk write")
                    }
                }
            })
        assertThrows(IOException::class.java) { transfer.download(source.fixture, target) { _, _ -> } }
        assertEquals(listOf(0L), source.downloadOffsets)
        assertTrue(target.length() > 0)
    }

    @Test fun invalidResumeRangeIsRejectedImmediately() {
        val source = object : Fixture(ByteArray(80_000), failFirstDownload = true) {
            override fun <T> read(item: CloudObject, offset: Long, consume: (CloudDownload) -> T): T =
                super.read(item, offset) { reply ->
                    consume(if (offset == 0L) reply else reply.copy(range = "bytes 0-79999/80000"))
                }
        }
        val pauses = mutableListOf<Int>()
        val transfer = CloudBackupTransfer(source, {}, pause = { pauses += it })
        assertThrows(IOException::class.java) { transfer.download(source.fixture, null) { _, _ -> } }
        assertEquals(listOf(0L, 4096L), source.downloadOffsets)
        assertEquals(listOf(1), pauses)
    }

    @Test fun cancelBeforeDeliverySuppressesTheCompletedResult() {
        val outcome = Result.success("verified")
        assertEquals("verified", cloudTransferResult(outcome, cancelled = false).getOrThrow())
        assertTrue(cloudTransferResult(outcome, cancelled = true).exceptionOrNull() is CloudTransferCancelled)
    }

    @Test fun refusesInvalidServerAcknowledgementAndCancelsSession() {
        val bytes = ByteArray(300) { it.toByte() }
        val f = files.newFile().apply { writeBytes(bytes) }
        val provider = object : Fixture(bytes) {
            override fun upload(session: URI, offset: Long, size: Long, bytes: ByteArray, count: Int) =
                CloudUploadAck.Offset(size + 1)
        }
        assertThrows(IOException::class.java) {
            CloudBackupTransfer(provider, {}, {}).upload(CloudArchiveKind.GALLERY, f, hash(bytes), { _, _ -> }, {})
        }
        assertTrue(provider.cancelled)
    }

    @Test fun refusesChangedCloudRevisionAndWrongDigest() {
        val bytes = ByteArray(100) { it.toByte() }
        val provider = object : Fixture(bytes) {
            override fun file(id: String) = fixture.copy(revision = "changed")
        }
        val transfer = CloudBackupTransfer(provider, {}, {})
        assertThrows(IOException::class.java) { transfer.download(provider.fixture, null) { _, _ -> } }

        val source = files.newFile().apply { writeBytes(bytes) }
        assertThrows(IOException::class.java) {
            CloudBackupTransfer(Fixture(bytes), {}, {}).upload(CloudArchiveKind.GALLERY, source, hash(byteArrayOf(3)),
                { _, _ -> }, {})
        }
    }

    @Test fun cancellationStopsUploadBeforeSendingMoreBytes() {
        val bytes = ByteArray(CloudBackupTransfer.UPLOAD_CHUNK + 5)
        val source = files.newFile().apply { writeBytes(bytes) }
        val drive = Fixture(bytes)
        val transfer = CloudBackupTransfer(drive, {
            if (drive.offsets.isNotEmpty()) throw Stopped()
        }, {})
        assertThrows(Stopped::class.java) {
            transfer.upload(CloudArchiveKind.GALLERY, source, hash(bytes), { _, _ -> }, {})
        }
        assertEquals(listOf(0L), drive.offsets)
        assertTrue(drive.cancelled)
    }

    private class Stopped : RuntimeException()

    @Test fun oauthCallbackRequiresExactRedirectFreshStateAndSingleUse() {
        val redirect = URI("msauth://com.simplecraft.nuvia/key%2B%3D")
        val client = "12345678-1234-1234-1234-123456789abc"
        val legacyRedirect = URI("msauth://com.aylinlabs.nuvia/key%2B%3D")
        assertThrows(IllegalArgumentException::class.java) {
            MicrosoftCloudAttempt.start(client, legacyRedirect, 100)
        }
        val attempt = MicrosoftCloudAttempt.start(client, redirect, 100)
        assertNull(attempt.response(URI("$legacyRedirect?state=${attempt.state}&code=x"), 200))
        val query = attempt.url.query
        assertTrue(query.contains("code_challenge_method=S256"))
        assertFalse(query.contains(attempt.verifier))
        assertNull(attempt.response(URI("$redirect?state=wrong&code=x"), 200))
        assertNull(attempt.response(URI("$redirect?state=${attempt.state}&code=x&code=y"), 200))
        assertNull(attempt.response(URI("msauth://evil.test/a?state=${attempt.state}&code=x"), 200))
        assertNull(attempt.response(URI("$redirect?state=${attempt.state}&code=x"), 400_000))
        try {
            MicrosoftCloudCallback.register(attempt)
            assertTrue(MicrosoftCloudCallback.accept(URI("$redirect?state=${attempt.state}&code=x"), 200))
            assertFalse(MicrosoftCloudCallback.accept(URI("$redirect?state=${attempt.state}&code=x"), 200))
            assertEquals("x", MicrosoftCloudCallback.take()!!.getOrThrow())
            assertNull(MicrosoftCloudCallback.take())
        } finally { MicrosoftCloudCallback.clear() }
    }

    @Test fun validatesCapabilityHostsAndRejectsCrossScopeArchives() {
        assertFalse(CloudArchiveKind.GALLERY.acceptsName("test.nvb"))
        assertFalse(CloudArchiveKind.VAULT.acceptsName("test.npb"))
        assertFalse(CloudArchiveKind.VAULT.acceptsName("../test.nvb"))
        assertTrue(CloudArchiveKind.VAULT.acceptsName("test.nvb"))
        assertEquals(320L, CloudRanges.googleOffset("bytes=0-319"))
        assertEquals(320L, CloudRanges.microsoftOffset("320-"))
        assertEquals(640L, CloudRanges.download("bytes 320-639/640", 320, 640))
        assertThrows(IOException::class.java) { CloudRanges.download("bytes 0-639/640", 320, 640) }
        for (candidate in listOf("https://1drv.com.evil.test/upload", "http://x.1drv.com/upload",
            "https://a.1drv.com:9000/upload", "https://token@a.1drv.com/upload")) {
            assertThrows(IOException::class.java) { CloudUrls.microsoftFile(URI(candidate)) }
        }
        assertThrows(IOException::class.java) { CloudUrls.googleUpload(URI("https://www.googleapis.com/other")) }
    }

    @Test fun validatesArchiveIdentityBeforeReadingTheRestOfTheHeader() {
        for (magic in listOf("NVB1", "NVB2")) {
            val wrong = assertThrows(WrongBackupType::class.java) {
                CloudArchiveKind.GALLERY.inspect(magic.byteInputStream())
            }
            assertEquals(CloudArchiveKind.VAULT, wrong.actual)
        }
        val wrong = assertThrows(WrongBackupType::class.java) {
            CloudArchiveKind.VAULT.inspect("NPB1".byteInputStream())
        }
        assertEquals(CloudArchiveKind.GALLERY, wrong.actual)
        assertNull(CloudArchiveKind.fromMagic("NVB3"))
        assertThrows(java.io.EOFException::class.java) {
            CloudArchiveKind.GALLERY.inspect("NPB1".byteInputStream())
        }
    }

    @Test fun externalHandoffExpiresAndRevocationClearsIt() {
        val handoff = CloudHandoff()
        assertFalse(handoff.active(100L))
        handoff.begin(100L)
        assertTrue(handoff.active(300_099L))
        assertTrue(handoff.expired(300_100L))
        handoff.clear()
        assertFalse(handoff.active(101L))
    }

    private open class Fixture(
        val payload: ByteArray,
        val failFirstUpload: Boolean = false,
        val failFirstDownload: Boolean = false,
    ) : CloudDrive {
        val fixture = CloudObject("123", "Nuvia.npb", payload.size.toLong(), "r1")
        val offsets = mutableListOf<Long>()
        val downloadOffsets = mutableListOf<Long>()
        var probes = 0
        var cancelled = false
        private var confirmed = 0L

        override fun list(kind: CloudArchiveKind) = listOf(fixture)
        override fun file(id: String) = fixture
        override fun start(kind: CloudArchiveKind, size: Long) = URI("https://www.googleapis.com/upload/drive/session")
        override fun upload(session: URI, offset: Long, size: Long, bytes: ByteArray, count: Int): CloudUploadAck {
            offsets.add(offset)
            assertEquals(confirmed, offset)
            assertArrayEquals(payload.copyOfRange(offset.toInt(), offset.toInt() + count), bytes.copyOf(count))
            confirmed += count
            if (offset == 0L && failFirstUpload) throw IOException()
            return if (confirmed == size) CloudUploadAck.Done(fixture.id) else CloudUploadAck.Offset(confirmed)
        }
        override fun status(session: URI, size: Long): CloudUploadAck {
            probes++
            return CloudUploadAck.Offset(confirmed)
        }
        override fun cancel(session: URI) { cancelled = true }
        override fun <T> read(item: CloudObject, offset: Long, consume: (CloudDownload) -> T): T {
            downloadOffsets.add(offset)
            if (offset == 0L && failFirstDownload) {
                val source = object : InputStream() {
                    var attempted = false
                    override fun read(): Int = error("Unexpected byte read")
                    override fun read(b: ByteArray, off: Int, len: Int): Int {
                        if (attempted) throw IOException("Interrupted")
                        attempted = true
                        payload.copyInto(b, off, 0, 4096)
                        return 4096
                    }
                }
                return consume(CloudDownload(source, 200, null))
            }
            val input = payload.inputStream(offset.toInt(), payload.size - offset.toInt())
            return if (offset == 0L) consume(CloudDownload(input, 200, null))
            else consume(CloudDownload(input, 206, "bytes $offset-${payload.lastIndex}/${payload.size}"))
        }
    }

    private fun hash(value: ByteArray) = MessageDigest.getInstance("SHA-256").digest(value)
}
