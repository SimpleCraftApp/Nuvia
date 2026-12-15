package com.simplecraft.nuvia

import java.security.KeyPairGenerator
import java.security.Signature
import java.util.Base64
import org.junit.Assert.*
import org.junit.Test

class ProEntitlementTest {
    private companion object {
        const val PACKAGE = "com.simplecraft.nuvia"
        val keys = KeyPairGenerator.getInstance("RSA").apply { initialize(2048) }.generateKeyPair()
    }

    private fun record(
        pkg: String = PACKAGE,
        product: String = PRO_PRODUCT,
        state: Int = 0,
        token: String = "fixture-token",
        acknowledged: Boolean = false,
    ): ProRecord {
        val json = """{"packageName":"$pkg","productId":"$product","purchaseState":$state,"purchaseToken":"$token"}"""
        val signer = Signature.getInstance("SHA1withRSA")
        signer.initSign(keys.private)
        signer.update(json.toByteArray())
        val receipt = ProReceipt(json, Base64.getEncoder().encodeToString(signer.sign()))
        return ProRecord(token, receipt, state == 0, state == 4, acknowledged)
    }

    private class FakeStore(var receipt: ProReceipt? = null) : ProEvidence {
        var writable = true
        override fun read() = receipt
        override fun save(receipt: ProReceipt): Boolean {
            if (!writable) return false
            this.receipt = receipt
            return true
        }
        override fun clear(): Boolean { receipt = null; return true }
    }

    private class FakePlay : ProGateway {
        val queries = ArrayDeque<(ProResult, List<ProRecord>) -> Unit>()
        val acknowledgments = ArrayDeque<Pair<String, (ProResult) -> Unit>>()
        var catalogPrice: String? = "₹99"
        override fun query(callback: (ProResult, List<ProRecord>) -> Unit) { queries.add(callback) }
        override fun price(callback: (String?) -> Unit) { callback(catalogPrice) }
        override fun acknowledge(token: String, callback: (ProResult) -> Unit) {
            acknowledgments.add(token to callback)
        }
        fun respond(result: ProResult, vararg records: ProRecord) = queries.removeFirst()(result, records.toList())
    }

    private class Fixture(
        val store: FakeStore = FakeStore(),
        configured: Boolean = true,
    ) {
        val play = FakePlay()
        val retries = ArrayDeque<() -> Unit>()
        var online = true
        var time = 0L
        lateinit var visible: ProState
        val engine = ProEntitlement(store, ProReceiptVerifier(PACKAGE, keys.public), play,
            configured, { online }, { time }, { _, action -> retries.add(action) }) { visible = it }

        init { engine.load() }

        fun ready() {
            engine.foreground(true)
            play.respond(ProResult.Ok)
            assertEquals(ProPhase.Ready, visible.phase)
        }
    }

    @Test fun validReceiptIsPersistedBeforeAckAndDuplicateDoesNotAckTwice() {
        val f = Fixture()
        f.ready()
        assertTrue(f.engine.beginPayment())
        assertFalse(f.engine.beginPayment())
        val receipt = record()
        f.engine.paymentUpdate(ProResult.Ok, listOf(receipt))
        assertTrue(f.visible.owned)
        assertEquals(receipt.receipt, f.store.receipt)
        assertEquals(ProPhase.AcknowledgmentPending, f.visible.phase)
        f.engine.paymentUpdate(ProResult.Ok, listOf(receipt))
        assertEquals(1, f.play.acknowledgments.size)
        f.play.acknowledgments.removeFirst().second(ProResult.Ok)
        assertEquals(ProPhase.Owned, f.visible.phase)
    }

    @Test fun invalidSignatureWrongIdentityAndMismatchedTokenNeverGrant() {
        val original = record()
        for (candidate in listOf(
            original.copy(receipt = original.receipt.copy(signature = "AAAA")),
            record(pkg = "com.example.other"),
            record(product = "other"),
            original.copy(token = "wrong"),
            original.copy(receipt = original.receipt.copy(json = "{broken")),
        )) {
            val f = Fixture()
            f.engine.paymentUpdate(ProResult.Ok, listOf(candidate))
            assertFalse(f.visible.owned)
            assertNull(f.store.receipt)
            assertTrue(f.play.acknowledgments.isEmpty())
        }
    }

    @Test fun pendingCanCompleteOrDisappearWithoutGrant() {
        val f = Fixture()
        f.engine.paymentUpdate(ProResult.Ok, listOf(record(state = 4)))
        assertEquals(ProPhase.Pending, f.visible.phase)
        assertFalse(f.visible.owned)
        assertTrue(f.play.acknowledgments.isEmpty())
        f.ready()
        f.engine.paymentUpdate(ProResult.Ok, listOf(record(state = 4)))
        f.engine.paymentUpdate(ProResult.Ok, listOf(record(acknowledged = true)))
        assertTrue(f.visible.owned)
        assertTrue(f.play.acknowledgments.isEmpty())
    }

    @Test fun cancellationAlreadyOwnedAndRestoreDoNotChargeAgain() {
        val f = Fixture()
        f.ready()
        f.engine.beginPayment()
        f.engine.paymentUpdate(ProResult.Canceled, emptyList())
        assertEquals(ProPhase.Canceled, f.visible.phase)
        f.engine.beginPayment()
        f.engine.paymentUpdate(ProResult.AlreadyOwned, emptyList())
        f.play.respond(ProResult.Ok, record(acknowledged = true))
        assertTrue(f.visible.owned)
        assertFalse(f.engine.beginPayment())
        val fresh = Fixture()
        fresh.engine.refresh(restore = true)
        fresh.play.respond(ProResult.Ok, record(acknowledged = true))
        assertEquals(ProPhase.Restored, fresh.visible.phase)
    }

    @Test fun persistenceFailureCannotGrantOrAcknowledge() {
        val f = Fixture(FakeStore().apply { writable = false })
        f.engine.paymentUpdate(ProResult.Ok, listOf(record()))
        assertFalse(f.visible.owned)
        assertTrue(f.play.acknowledgments.isEmpty())
    }

    @Test fun missingStoreOrCorruptReceiptCannotGrantOffline() {
        val record = record()
        for (receipt in listOf(null, record.receipt.copy(signature = "garbled"))) {
            val f = Fixture(FakeStore(receipt))
            f.engine.foreground(true)
            f.play.respond(ProResult.Unavailable)
            assertFalse(f.visible.owned)
        }
    }

    @Test fun offlineRestartAndInterruptedAcknowledgmentRemainOwned() {
        val f = Fixture(FakeStore(record().receipt))
        assertEquals(ProPhase.OfflineOwned, f.visible.phase)
        f.engine.foreground(true)
        f.play.respond(ProResult.Unavailable)
        assertTrue(f.visible.owned)
        f.engine.refresh()
        f.play.respond(ProResult.Ok, record())
        f.play.acknowledgments.removeFirst().second(ProResult.Unavailable)
        f.retries.removeFirst()()
        f.play.acknowledgments.removeFirst().second(ProResult.Ok)
        assertEquals(ProPhase.Owned, f.visible.phase)
    }

    @Test fun ambiguousAndOfflineAbsenceDoNotRevokeAndTwoOnlineResultsCan() {
        val f = Fixture(FakeStore(record().receipt))
        f.online = false
        f.engine.refresh()
        f.play.respond(ProResult.Ok)
        assertTrue(f.visible.owned)
        f.online = true
        f.engine.refresh()
        f.play.respond(ProResult.Ok)
        f.time += ProEntitlement.ABSENCE_INTERVAL_MS
        f.engine.refresh()
        f.play.respond(ProResult.Failed)
        assertTrue(f.visible.owned)
        f.engine.refresh()
        f.play.respond(ProResult.Ok)
        f.engine.refresh()
        f.play.respond(ProResult.Ok)
        assertTrue(f.visible.owned)
        f.time += ProEntitlement.ABSENCE_INTERVAL_MS
        f.engine.refresh()
        f.play.respond(ProResult.Ok)
        assertFalse(f.visible.owned)
        assertNull(f.store.receipt)
    }

    @Test fun staleEmptyQueryCannotUndoNewlyVerifiedPurchase() {
        val f = Fixture()
        f.engine.refresh()
        f.engine.paymentUpdate(ProResult.Ok, listOf(record(acknowledged = true)))
        f.play.respond(ProResult.Ok)
        assertTrue(f.visible.owned)
    }

    @Test fun foregroundDiscoversCompletionWithoutCheckoutOrProPage() {
        val f = Fixture()
        f.engine.foreground(true)
        f.engine.foreground(true)
        assertEquals(1, f.play.queries.size)
        val callback = f.play.queries.removeFirst()
        callback(ProResult.Ok, listOf(record(state = 4)))
        assertEquals(ProPhase.Pending, f.visible.phase)
        f.engine.foreground(false)
        f.engine.foreground(true)
        f.play.respond(ProResult.Ok, record())
        callback(ProResult.Ok, emptyList())
        assertTrue(f.visible.owned)
        assertEquals(1, f.play.acknowledgments.size)
    }

    @Test fun unconfiguredBuildNeverQueriesOrLaunches() {
        val f = Fixture(configured = false)
        f.engine.foreground(true)
        f.engine.refresh(restore = true)
        assertFalse(f.engine.beginPayment())
        assertTrue(f.play.queries.isEmpty())
    }

    @Test fun supporterLauncherAliasesRequireOwnership() {
        assertTrue(LauncherIcon.Mint.available(false))
        for (icon in listOf(LauncherIcon.Champagne, LauncherIcon.Bronze, LauncherIcon.RoseChampagne)) {
            assertFalse(icon.available(false))
            assertTrue(icon.available(true))
        }
    }
}
