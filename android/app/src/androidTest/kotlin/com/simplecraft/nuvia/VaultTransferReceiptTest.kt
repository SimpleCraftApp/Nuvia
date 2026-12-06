package com.simplecraft.nuvia

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class VaultTransferReceiptTest {
    private val first = "content://media/external_primary/images/media/1"
    private val second = "content://media/external_primary/video/media/2"

    @Test fun cancellationIncludesOnlyConfirmedEffectsFromTheOriginatingOperation() {
        val receipt = VaultTransferReceipt(42, true, listOf(first, second))
        receipt.started(true)
        receipt.confirmed(true, first)
        receipt.confirmed(true, first)
        receipt.confirmed(false, second)
        receipt.confirmed(true, "unrelated")
        receipt.settled(true, "cancelled")

        val result = receipt.snapshot()
        assertEquals(42L, result.getLongExtra(VaultTransferReceipt.REQUEST, -1))
        assertEquals("vaultMove", result.getStringExtra(VaultTransferReceipt.OPERATION))
        assertEquals("cancelled", result.getStringExtra(VaultTransferReceipt.STATUS))
        assertEquals(listOf(first), result.getStringArrayListExtra(VaultTransferReceipt.CONFIRMED))
        assertEquals(4, result.extras?.size())
    }

    @Test fun uncertainPublicationCannotBePromotedToFullSuccess() {
        val receipt = VaultTransferReceipt(43, false, listOf(first, second))
        assertEquals("cancelled", receipt.snapshot().getStringExtra(VaultTransferReceipt.STATUS))
        receipt.started(false)
        receipt.confirmed(false, first)
        receipt.markUncertain(false)
        receipt.settled(false, "partial")

        val result = receipt.snapshot()
        assertEquals("unknown", result.getStringExtra(VaultTransferReceipt.STATUS))
        assertEquals(listOf(first), result.getStringArrayListExtra(VaultTransferReceipt.CONFIRMED))
    }
}
