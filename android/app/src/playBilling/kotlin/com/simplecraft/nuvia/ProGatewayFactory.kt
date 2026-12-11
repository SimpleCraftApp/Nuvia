package com.simplecraft.nuvia

import android.app.Activity
import android.content.Context
import android.os.Handler
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams

internal fun createProGateway(
    context: Context,
    main: Handler,
    dispatch: (() -> Unit) -> Unit,
    updates: (ProResult, List<ProRecord>) -> Unit,
): ProCheckoutGateway = PlayProGateway(context, main, dispatch, updates)

/** SDK calls run on the main looper. State and receipt I/O run on the billing executor. */
internal class PlayProGateway(
    private val app: Context,
    private val main: Handler,
    private val dispatch: (() -> Unit) -> Unit,
    private val updates: (ProResult, List<ProRecord>) -> Unit,
) : ProCheckoutGateway {
    private val client by lazy {
        BillingClient.newBuilder(app)
            .setListener { result, purchases ->
                val records = purchases.orEmpty().proRecords()
                dispatch { updates(result.proResult(), records) }
            }
            .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build())
            .enableAutoServiceReconnection()
            .build()
    }
    private val waiting = mutableListOf<(Boolean) -> Unit>()
    private var connectionEpoch = 0
    private var connecting = false

    private fun connected(action: (Boolean) -> Unit) {
        main.post {
            if (client.isReady) {
                action(true)
                return@post
            }
            waiting.add(action)
            if (connecting) return@post
            connecting = true
            val epoch = ++connectionEpoch
            val timeout = Runnable { finishConnection(epoch, false) }
            main.postDelayed(timeout, 12_000L)
            client.startConnection(object : BillingClientStateListener {
                override fun onBillingSetupFinished(result: BillingResult) {
                    main.post {
                        main.removeCallbacks(timeout)
                        finishConnection(epoch, result.responseCode == BillingClient.BillingResponseCode.OK)
                    }
                }

                override fun onBillingServiceDisconnected() {
                    main.post {
                        main.removeCallbacks(timeout)
                        finishConnection(epoch, false)
                    }
                }
            })
        }
    }

    private fun finishConnection(epoch: Int, connected: Boolean) {
        if (epoch != connectionEpoch || !connecting) return
        connecting = false
        val requests = waiting.toList()
        waiting.clear()
        requests.forEach { it(connected) }
    }

    override fun query(callback: (ProResult, List<ProRecord>) -> Unit) = connected { ready ->
        if (!ready) dispatch { callback(ProResult.Unavailable, emptyList()) }
        else client.queryPurchasesAsync(
            QueryPurchasesParams.newBuilder().setProductType(BillingClient.ProductType.INAPP).build(),
        ) { result, purchases ->
            val records = purchases.proRecords()
            dispatch { callback(result.proResult(), records) }
        }
    }

    override fun price(callback: (String?) -> Unit) = offer { _, option ->
        dispatch { callback(option?.formattedPrice) }
    }

    override fun launch(expectedPrice: String, activity: () -> Activity?, callback: (ProResult) -> Unit) {
        offer { details, option ->
            val owner = activity()
            val offerToken = option?.offerToken
            val result = if (owner == null || details == null || option == null || offerToken.isNullOrBlank() ||
                option.formattedPrice != expectedPrice) ProResult.Unavailable
            else client.launchBillingFlow(owner, BillingFlowParams.newBuilder().setProductDetailsParamsList(
                listOf(BillingFlowParams.ProductDetailsParams.newBuilder().setProductDetails(details)
                    .setOfferToken(offerToken).build()),
            ).build()).proResult()
            dispatch { callback(result) }
        }
    }

    private fun offer(callback: (ProductDetails?, ProductDetails.OneTimePurchaseOfferDetails?) -> Unit) =
        connected { ready ->
            if (!ready) callback(null, null)
            else client.queryProductDetailsAsync(QueryProductDetailsParams.newBuilder().setProductList(
                listOf(QueryProductDetailsParams.Product.newBuilder().setProductId(PRO_PRODUCT)
                    .setProductType(BillingClient.ProductType.INAPP).build()),
            ).build()) { result, response ->
                val details = if (result.responseCode == BillingClient.BillingResponseCode.OK)
                    response.productDetailsList.singleOrNull { it.productId == PRO_PRODUCT } else null
                val option = details?.oneTimePurchaseOfferDetailsList?.singleOrNull {
                    it.purchaseOptionId == PRO_BUY_OPTION && it.offerId == null &&
                        it.rentalDetails == null && it.formattedPrice.isNotBlank() && !it.offerToken.isNullOrBlank()
                }
                callback(details, option)
            }
        }

    override fun acknowledge(token: String, callback: (ProResult) -> Unit) = connected { ready ->
        if (!ready) dispatch { callback(ProResult.Unavailable) }
        else client.acknowledgePurchase(AcknowledgePurchaseParams.newBuilder().setPurchaseToken(token).build()) {
            val result = it.proResult()
            dispatch { callback(result) }
        }
    }

    private fun List<Purchase>.proRecords() = filter { PRO_PRODUCT in it.products }.map {
        ProRecord(it.purchaseToken, ProReceipt(it.originalJson, it.signature),
            it.purchaseState == Purchase.PurchaseState.PURCHASED, it.purchaseState == Purchase.PurchaseState.PENDING,
            it.isAcknowledged)
    }

    private fun BillingResult.proResult() = when (responseCode) {
        BillingClient.BillingResponseCode.OK -> ProResult.Ok
        BillingClient.BillingResponseCode.USER_CANCELED -> ProResult.Canceled
        BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> ProResult.AlreadyOwned
        BillingClient.BillingResponseCode.BILLING_UNAVAILABLE, BillingClient.BillingResponseCode.SERVICE_DISCONNECTED,
        BillingClient.BillingResponseCode.SERVICE_UNAVAILABLE, BillingClient.BillingResponseCode.ITEM_UNAVAILABLE ->
            ProResult.Unavailable
        else -> ProResult.Failed
    }
}

