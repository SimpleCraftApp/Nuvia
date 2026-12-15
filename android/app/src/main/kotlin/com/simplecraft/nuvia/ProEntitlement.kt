package com.simplecraft.nuvia

import org.json.JSONObject
import java.security.KeyFactory
import java.security.PublicKey
import java.security.Signature
import java.security.spec.X509EncodedKeySpec
import java.util.Base64

internal const val PRO_PRODUCT = "nuvia_pro"
internal const val PRO_BUY_OPTION = "permanent"

internal data class ProReceipt(val json: String, val signature: String) {
    override fun toString() = "ProReceipt(redacted)"
}

internal class ProReceiptVerifier(private val packageName: String, private val key: PublicKey?) {
    fun verify(receipt: ProReceipt): String? = runCatching {
        if (key == null || receipt.json.length !in 1..16384 || receipt.signature.length !in 1..2048) {
            return null
        }
        val verifier = Signature.getInstance("SHA1withRSA")
        verifier.initVerify(key)
        verifier.update(receipt.json.toByteArray(Charsets.UTF_8))
        if (!verifier.verify(Base64.getDecoder().decode(receipt.signature))) return null
        val json = JSONObject(receipt.json)
        if (json.optString("packageName") != packageName || json.opt("purchaseState") != 0 ||
            json.optInt("quantity", 1) != 1) return null
        val products = json.optJSONArray("productIds")
        val product = json.optString("productId")
        if (products == null && product != PRO_PRODUCT ||
            products != null && (products.length() != 1 || products.optString(0) != PRO_PRODUCT ||
                product.isNotEmpty() && product != PRO_PRODUCT)) return null
        val token = json.optString("purchaseToken").ifEmpty { json.optString("token") }
        token.takeIf { it.length in 1..2048 }
    }.getOrNull()

    companion object {
        fun publicKey(value: String): PublicKey? = runCatching {
            KeyFactory.getInstance("RSA").generatePublic(X509EncodedKeySpec(Base64.getDecoder().decode(value)))
        }.getOrNull()
    }
}

internal enum class ProPhase {
    Unavailable, Initializing, NotOwned, Ready, Purchasing, Pending, Verifying, Owned,
    AcknowledgmentPending, Canceled, Failed, Restoring, Restored, NoPurchase, OfflineOwned, OwnershipUnconfirmed,
}

internal enum class ProResult { Ok, Canceled, AlreadyOwned, Unavailable, Failed }
internal data class ProState(val phase: ProPhase, val owned: Boolean, val price: String?, val configured: Boolean)
internal data class ProRecord(
    val token: String,
    val receipt: ProReceipt,
    val purchased: Boolean,
    val pending: Boolean,
    val acknowledged: Boolean,
) {
    override fun toString() = "ProRecord(redacted)"
}

internal interface ProEvidence {
    fun read(): ProReceipt?
    fun save(receipt: ProReceipt): Boolean
    fun clear(): Boolean
}

internal interface ProGateway {
    fun query(callback: (ProResult, List<ProRecord>) -> Unit)
    fun price(callback: (String?) -> Unit)
    fun acknowledge(token: String, callback: (ProResult) -> Unit)
}

/** All calls and gateway completions are serialized by the coordinator. */
internal class ProEntitlement(
    private val store: ProEvidence,
    private val verifier: ProReceiptVerifier,
    private val gateway: ProGateway,
    private val configured: Boolean,
    private val mayReconcileAbsence: () -> Boolean,
    private val nowMs: () -> Long,
    private val schedule: (Long, () -> Unit) -> Unit,
    private val changed: (ProState) -> Unit,
) {
    private var verified: ProReceipt? = null
    private var token: String? = null
    private var price: String? = null
    private var firstAbsence: Long? = null
    private var queryActive = false
    private var pendingRestore = false
    private var session = 0
    private var ackToken: String? = null
    private var acknowledgedToken: String? = null
    private var ackAttempt = 0
    private var paying = false
    private var foreground = false

    fun load() {
        val receipt = store.read()
        val value = receipt?.let(verifier::verify)
        if (value != null) {
            verified = receipt
            token = value
        }
        publish(if (verified != null) ProPhase.OfflineOwned else ProPhase.Unavailable)
    }

    fun foreground(value: Boolean) {
        if (foreground == value) return
        foreground = value
        if (value) refresh()
    }

    fun refresh(restore: Boolean = false) {
        if (!configured) return
        if (queryActive || paying) {
            pendingRestore = pendingRestore || restore
            return
        }
        queryActive = true
        val started = ++session
        publish(if (restore) ProPhase.Restoring else if (verified == null) ProPhase.Initializing else ProPhase.Owned)
        var consumed = false
        gateway.query { result, records ->
            if (consumed) return@query
            consumed = true
            queryActive = false
            if (started == session) reconcile(result, records, restore)
            if (pendingRestore) {
                pendingRestore = false
                refresh(restore = true)
            }
        }
    }

    fun beginPayment(): Boolean {
        if (!configured || !foreground || paying || queryActive || token != null || price == null) return false
        paying = true
        session++
        publish(ProPhase.Purchasing)
        return true
    }

    fun paymentUpdate(result: ProResult, records: List<ProRecord>) {
        paying = false
        session++
        when (result) {
            ProResult.Ok -> {
                publish(ProPhase.Verifying)
                val verifiedPurchase = records.firstOrNull(::valid)
                when {
                    verifiedPurchase != null -> fulfill(verifiedPurchase, false)
                    records.any { it.pending } -> {
                        price = null
                        publish(ProPhase.Pending)
                    }
                    else -> publish(ProPhase.Failed)
                }
            }
            ProResult.AlreadyOwned -> refresh()
            ProResult.Canceled -> publish(ProPhase.Canceled)
            ProResult.Unavailable -> {
                price = null
                publish(ProPhase.Unavailable)
            }
            ProResult.Failed -> publish(ProPhase.Failed)
        }
        if (pendingRestore) {
            pendingRestore = false
            refresh(restore = true)
        }
    }

    private fun reconcile(result: ProResult, records: List<ProRecord>, restore: Boolean) {
        if (result != ProResult.Ok) {
            firstAbsence = null
            price = null
            publish(if (verified != null) ProPhase.OfflineOwned else if (restore && result == ProResult.Failed) ProPhase.Failed else ProPhase.Unavailable)
            return
        }
        val record = records.firstOrNull(::valid)
        when {
            record != null -> fulfill(record, restore)
            records.any { it.pending } -> {
                firstAbsence = null
                price = null
                publish(ProPhase.Pending)
            }
            records.isNotEmpty() -> {
                firstAbsence = null
                price = null
                publish(ProPhase.OwnershipUnconfirmed)
            }
            verified != null -> {
                if (!mayReconcileAbsence()) {
                    firstAbsence = null
                    publish(ProPhase.OfflineOwned)
                    return
                }
                val observed = firstAbsence
                val now = nowMs()
                if (observed == null) firstAbsence = now
                if (observed != null && now - observed >= ABSENCE_INTERVAL_MS && store.clear()) {
                    verified = null
                    token = null
                    acknowledgedToken = null
                    firstAbsence = null
                    price = null
                }
                publish(ProPhase.OwnershipUnconfirmed)
            }
            else -> {
                price = null
                publish(if (restore) ProPhase.NoPurchase else ProPhase.NotOwned)
                val started = session
                gateway.price { found ->
                    if (started == session && !paying && verified == null) {
                        price = found
                        publish(if (restore) ProPhase.NoPurchase else if (found != null) ProPhase.Ready else ProPhase.Unavailable)
                    }
                }
            }
        }
    }

    private fun valid(record: ProRecord) =
        record.purchased && record.token.isNotBlank() && verifier.verify(record.receipt) == record.token

    private fun fulfill(record: ProRecord, restore: Boolean) {
        firstAbsence = null
        price = null
        if (verified != record.receipt && !store.save(record.receipt)) {
            publish(ProPhase.Failed)
            return
        }
        verified = record.receipt
        token = record.token
        if (record.acknowledged) acknowledgedToken = record.token
        publish(when {
            acknowledgedToken != token -> ProPhase.AcknowledgmentPending
            restore -> ProPhase.Restored
            else -> ProPhase.Owned
        })
        if (acknowledgedToken != token && ackToken != token) {
            ackAttempt = 0
            acknowledge(record.token, restore)
        }
    }

    private fun acknowledge(value: String, restore: Boolean) {
        ackToken = value
        gateway.acknowledge(value) { result ->
            if (ackToken == value) ackToken = null
            if (token == value && acknowledgedToken != value) {
                if (result == ProResult.Ok) {
                    acknowledgedToken = value
                    publish(if (restore) ProPhase.Restored else ProPhase.Owned)
                } else if (foreground && ackAttempt < 2) {
                    val delay = if (ackAttempt++ == 0) 2000L else 5000L
                    ackToken = value
                    schedule(delay) {
                        if (ackToken == value && token == value && acknowledgedToken != value && foreground) {
                            acknowledge(value, restore)
                        } else if (ackToken == value) ackToken = null
                    }
                }
            }
        }
    }

    private fun publish(phase: ProPhase) = changed(ProState(phase, verified != null, price, configured))

    companion object {
        const val ABSENCE_INTERVAL_MS = 300_000L
    }
}
