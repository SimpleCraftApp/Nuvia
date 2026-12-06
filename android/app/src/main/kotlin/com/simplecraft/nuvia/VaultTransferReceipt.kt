package com.simplecraft.nuvia

import android.content.Intent

/** Public source identities only. A receipt has no role in Vault authorization. */
internal class VaultTransferReceipt(
    private val request: Long,
    private val moving: Boolean,
    sources: Collection<String>
) {
    private val original = sources.toSet()
    private val confirmed = linkedSetOf<String>()
    private var status = "cancelled"
    private var uncertain = false

    @Synchronized fun started(move: Boolean) {
        if (moving == move) status = "unknown"
    }

    @Synchronized fun confirmed(move: Boolean, source: String) {
        if (moving == move && source in original) confirmed.add(source)
    }

    @Synchronized fun markUncertain(move: Boolean) {
        if (moving == move) uncertain = true
    }

    @Synchronized fun settled(move: Boolean, outcome: String) {
        if (moving == move) status = outcome
    }

    @Synchronized fun snapshot(): Intent = Intent()
        .putExtra(REQUEST, request)
        .putExtra(OPERATION, if (moving) "vaultMove" else "vault")
        .putExtra(STATUS, if (uncertain) "unknown" else status)
        .putStringArrayListExtra(CONFIRMED, ArrayList(confirmed))

    companion object {
        const val REQUEST = "nuvia.vault.transfer.request"
        const val OPERATION = "nuvia.vault.transfer.operation"
        const val STATUS = "nuvia.vault.transfer.status"
        const val CONFIRMED = "nuvia.vault.transfer.confirmed"
    }
}
