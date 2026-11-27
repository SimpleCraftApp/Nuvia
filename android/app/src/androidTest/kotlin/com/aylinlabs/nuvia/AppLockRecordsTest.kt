package com.aylinlabs.nuvia

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.security.KeyStore
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class AppLockRecordsTest {
    @Test fun appConfigurationDoesNotChangePrivateVaultAccess() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val dir = File(context.noBackupFilesDir,"app-lock-test-${UUID.randomUUID()}")
        val appAlias = "${SecurityDomain.APP_LOCK.alias}.${UUID.randomUUID()}"
        val mediaAlias = "${VaultRoot.ALIAS}.${UUID.randomUUID()}"
        val records = AndroidVaultRecords(context,SecurityDomain.APP_LOCK,File(dir,"auth"),appAlias)
        val vault = VaultSession().apply { resume(0,false); grant(token()) }
        val app = VaultSession(SecurityDomain.APP_LOCK).apply { resume(0,false) }
        val source = File(dir,"synthetic-source")
        val store = VaultStorage(File(dir,"vault"),vault,mediaAlias)
        val item = UUID.randomUUID()
        var now = 0L
        fun engine() = VaultEngine(records,{ VaultClock(1,now) },app)
        val keys = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        try {
            assertTrue(dir.mkdir())
            source.writeBytes(byteArrayOf(12,34,56))
            store.write(vault.storageAccess(),item,source,byteArrayOf(1))
            val epoch = app.token()
            assertFalse(engine().status().profile.enabled)
            assertEquals(VaultOutcome.ACCEPTED,engine().setCredential(VaultMethod.PIN4,"7319".toCharArray(),epoch).outcome)
            assertTrue(engine().status().profile.enabled)
            assertEquals(VaultOutcome.LOCKED,engine().appLockEnabled(false,epoch).outcome)
            repeat(3) {
                assertEquals(VaultOutcome.WRONG,engine().verify("0000".toCharArray(),epoch).outcome)
            }
            assertEquals(VaultOutcome.WAIT,engine().verify("7319".toCharArray(),epoch).outcome)
            now = 6000
            assertEquals(VaultOutcome.ACCEPTED,engine().verify("7319".toCharArray(),epoch).outcome)
            assertTrue(app.grant(epoch))
            assertEquals(VaultOutcome.ACCEPTED,engine().setCredential(VaultMethod.PATTERN,"0125".toCharArray(),epoch).outcome)
            app.pause()
            assertFalse(app.grant(epoch))
            app.resume(now,false)
            val fresh=app.token()
            assertEquals(VaultOutcome.ACCEPTED,engine().verify("0125".toCharArray(),fresh).outcome)
            assertTrue(app.grant(fresh))
            assertEquals(VaultOutcome.SAVED,engine().appLockEnabled(false,fresh).outcome)
            assertFalse(engine().status().profile.enabled)
            assertThrows(VaultFailure::class.java) { app.storageAccess() }
            store.verify(vault.storageAccess(),item)
            keys.deleteEntry(appAlias)
            assertEquals(VaultOutcome.UNAVAILABLE,engine().status().outcome)
            store.verify(vault.storageAccess(),item)
        } finally {
            for (alias in listOf(appAlias,mediaAlias)) if (keys.containsAlias(alias)) keys.deleteEntry(alias)
            dir.deleteRecursively()
        }
    }
}
