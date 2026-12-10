package com.simplecraft.nuvia

import android.app.Activity
import android.content.Context
import android.os.Handler

@Suppress("UNUSED_PARAMETER")
internal fun createProGateway(
    context: Context,
    main: Handler,
    dispatch: (() -> Unit) -> Unit,
    updates: (ProResult, List<ProRecord>) -> Unit,
): ProCheckoutGateway = object : ProCheckoutGateway {
    override fun query(callback: (ProResult, List<ProRecord>) -> Unit) =
        callback(ProResult.Unavailable, emptyList())

    override fun price(callback: (String?) -> Unit) = callback(null)

    override fun acknowledge(token: String, callback: (ProResult) -> Unit) =
        callback(ProResult.Unavailable)

    override fun launch(expectedPrice: String, activity: () -> Activity?, callback: (ProResult) -> Unit) =
        callback(ProResult.Unavailable)
}
