package com.simplecraft.nuvia

import android.os.CancellationSignal
import android.os.SystemClock
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import java.security.KeyStore
import java.security.MessageDigest
import java.util.UUID
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

/** The signing fixture invokes this test on two APK versions in separate Android processes. */
@RunWith(AndroidJUnit4::class)
class VaultUpgradeTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val args = InstrumentationRegistry.getArguments()
    private val tag = args.getString("nuviaUpgradeId")?.let { UUID.fromString(it) } ?: UUID.randomUUID()
    private val home = File(context.noBackupFilesDir, "upgrade-fixture-$tag")
    private val prefs = context.getSharedPreferences("nuvia_preferences", 0)
    private val prefKey = "test.appearance.$tag"
    private val plain = ByteArray(128 * 1024 + 13) { (it % 199).toByte() }
    private val metadata = byteArrayOf(4, 8, 15, 16)
    private val media = UUID.nameUUIDFromBytes("fixture-$tag".toByteArray())
    private val backup = File(home, "portable.nvb")
    private val pass = "offline upgrade test fixture".toCharArray()
    private fun alias(label: String) = "nuvia.fixture.$tag.$label"
    private fun secret(domain: SecurityDomain) =
        (if (domain == SecurityDomain.APP_LOCK) "7864" else "0125").toCharArray()

    private fun authenticate(domain: SecurityDomain, seed: Boolean): VaultSession {
        val session = VaultSession(domain).apply { resume(0, false) }
        val engine = VaultEngine(AndroidVaultRecords(context, domain, File(home, "auth"), alias(domain.id)),
            { VaultClock(1, SystemClock.elapsedRealtime()) }, session)
        val epoch = session.token()
        val method = if (domain == SecurityDomain.APP_LOCK) VaultMethod.PIN4 else VaultMethod.PATTERN
        val options = VaultOptions(hideTrail = true, autoLock = VaultAutoLock.SECONDS_30)
        if (seed) {
            assertEquals(VaultOutcome.ACCEPTED, engine.setCredential(method, secret(domain), epoch).outcome)
        } else {
            assertEquals(method, engine.status().profile.method)
            assertTrue(engine.status().profile.enabled)
            assertEquals(options, engine.status().profile.options)
            assertEquals(VaultOutcome.WRONG, engine.verify("9999".toCharArray(), epoch).outcome)
        }
        assertEquals(VaultOutcome.ACCEPTED, engine.verify(secret(domain), epoch).outcome)
        assertTrue(session.grant(epoch))
        if (seed) assertEquals(VaultOutcome.SAVED, engine.options(options, epoch).outcome)
        return session
    }

    private fun seed() {
        assertTrue(home.mkdir())
        assertTrue(prefs.edit().putString(prefKey, "amoled").commit())
        authenticate(SecurityDomain.APP_LOCK, true)
        val session = authenticate(SecurityDomain.PRIVATE_VAULT, true)
        val access = session.storageAccess()
        val store = VaultStorage(File(home, "original"), session, alias("storage"))
        val parent = store.catalog(access) { it.create("Parent", null) }
        val child = store.catalog(access) { it.create("Child", parent) }
        val source = File(home, "synthetic-source").apply { writeBytes(plain) }
        val row = PrivateItem(media, child, "disposable.jpg", "image/jpeg", 2, 3, source.length())
        store.catalog(access) { it.insert(row) }
        store.write(access, media, source, metadata)
        assertTrue(source.delete())
        store.catalog(access) { it.mark(media, "pending", "ready"); it.favorite(listOf(media)); it.cover(media) }
        store.portable(access, CancellationSignal()) { it.create(pass, backup::outputStream, backup::inputStream) {} }
        File(home, "root-digest").writeBytes(rootDigest())
        session.lock()
    }

    private fun rootDigest() = MessageDigest.getInstance("SHA-256")
        .digest(File(home, "original/root.v1").readBytes())

    private fun verify() {
        assertEquals("amoled", prefs.getString(prefKey, null))
        assertArrayEquals(File(home, "root-digest").readBytes(), rootDigest())
        val app = authenticate(SecurityDomain.APP_LOCK, false)
        assertThrows(VaultFailure::class.java) { app.storageAccess() }
        val vault = authenticate(SecurityDomain.PRIVATE_VAULT, false)
        val access = vault.storageAccess()
        val original = VaultStorage(File(home, "original"), vault, alias("storage"))
        val restored = VaultStorage(File(home, "restored"), vault, alias("restored"))
        val manifest = original.portable(access, CancellationSignal()) { it.verify(pass, backup::inputStream) }
        val copy = restored.portable(access, CancellationSignal()) { it.restore(pass, backup::inputStream) {} }
        assertEquals(manifest, copy)
        for (store in listOf(original, restored)) {
            val rows = store.catalog(access) { it.backupRows() }
            assertEquals(manifest.rows, rows)
            val parent = rows.single { it.name == "Parent" }
            val child = rows.single { it.parent == parent.id }
            val item = rows.single { it.id == media }
            assertEquals(child.id, item.parent)
            assertEquals(media, child.cover)
            assertTrue(item.favorite)
            assertArrayEquals(metadata, store.metadata(access, media))
            store.verify(access, media)
            val bytes = ByteArray(plain.size)
            store.reader(access, media).use { reader ->
                var pos = 0
                while (pos < bytes.size) {
                    val n = reader.readAt(pos.toLong(), bytes, pos, minOf(65536, bytes.size - pos))
                    assertTrue(n > 0)
                    pos += n
                }
            }
            assertArrayEquals(plain, bytes)
        }
        assertFalse(File(home, "original/root.v1").readBytes().contentEquals(File(home, "restored/root.v1").readBytes()))
        vault.lock()
    }

    @Test fun upgradePreviewCatalog() {
        val phase = args.getString("previewPhase") ?: return
        val version = context.packageManager.getPackageInfo(context.packageName, 0).longVersionCode
        check(args.containsKey("nuviaUpgradeId"))
        try {
            when (phase) {
                "seed66", "seed67", "seed68" -> {
                    assertEquals(phase.removePrefix("seed").toLong(), version)
                    seed()
                }
                "verify68", "verify69" -> {
                    assertEquals(phase.removePrefix("verify").toLong(), version)
                    verify()
                }
                else -> error("Unexpected preview fixture phase")
            }
        } finally {
            pass.fill('\u0000')
            if (phase.startsWith("verify")) cleanupFixture()
        }
    }

    @Test fun preserveAuthenticatedVaultAcrossUpdate() {
        val phase = args.getString("nuviaUpgradePhase")
        try {
            when (phase) {
                "seed", "verify" -> {
                    val version = context.packageManager.getPackageInfo(context.packageName, 0).longVersionCode
                    assertEquals(if (phase == "seed") 1001L else 1002L, version)
                    if (phase == "seed") seed() else verify()
                }
                null -> { seed(); verify() }
                else -> error("Unknown fixture phase")
            }
        } finally {
            pass.fill('\u0000')
            if (phase != "seed") cleanupFixture()
        }
    }

    private fun cleanupFixture() {
        val keys = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        for (key in listOf(alias("storage"), alias("restored")) + SecurityDomain.values().map { alias(it.id) }) {
            if (keys.containsAlias(key)) keys.deleteEntry(key)
        }
        prefs.edit().remove(prefKey).commit()
        home.deleteRecursively()
    }
}
