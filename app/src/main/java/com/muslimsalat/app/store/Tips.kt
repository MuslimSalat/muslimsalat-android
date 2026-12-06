package com.muslimsalat.app.store

import android.app.Activity
import android.content.Context
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.ConsumeParams
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import com.muslimsalat.app.Config
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class Tip(val id: String, val price: String, val available: Boolean)

enum class TipStatus { NONE, THANKS, PENDING, FAILED }

data class TipState(val tips: List<Tip> = emptyList(), val status: TipStatus = TipStatus.NONE) {
    /** With nothing to sell (no Play Store, not set up yet), the whole section stays hidden. */
    val shown get() = tips.any { it.available }
}

/**
 * Optional tips through Google Play Billing (SPEC section 8). They unlock nothing: a
 * completed purchase is consumed, so it can be given again, and thanked for.
 */
class Tips(context: Context) : PurchasesUpdatedListener {
    private val _state = MutableStateFlow(TipState())
    val state: StateFlow<TipState> = _state.asStateFlow()

    private var details: Map<String, ProductDetails> = emptyMap()
    private val client: BillingClient? = if (!Config.SUPPORT_ENABLED) null else BillingClient.newBuilder(context.applicationContext)
        .setListener(this)
        .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build())
        .enableAutoServiceReconnection()
        .build()

    fun start() {
        val billing = client ?: return
        if (billing.isReady) {
            finishWaiting()
            return
        }
        billing.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(result: BillingResult) {
                if (result.responseCode != BillingClient.BillingResponseCode.OK) return
                load()
                finishWaiting()
            }

            override fun onBillingServiceDisconnected() = Unit
        })
    }

    private fun load() {
        val billing = client ?: return
        val products = Config.TIP_PRODUCTS.map { (id, _) ->
            QueryProductDetailsParams.Product.newBuilder().setProductId(id).setProductType(BillingClient.ProductType.INAPP).build()
        }
        billing.queryProductDetailsAsync(QueryProductDetailsParams.newBuilder().setProductList(products).build()) { result, answer ->
            if (result.responseCode != BillingClient.BillingResponseCode.OK) return@queryProductDetailsAsync
            details = answer.productDetailsList.associateBy { it.productId }
            _state.update { state ->
                state.copy(
                    // Bound by id: Play's own local price where it has the product.
                    tips = Config.TIP_PRODUCTS.map { (id, usd) ->
                        val price = details[id]?.oneTimePurchaseOfferDetails?.formattedPrice
                        Tip(id, price ?: usd, price != null)
                    },
                )
            }
        }
    }

    fun buy(activity: Activity, id: String) {
        val billing = client ?: return
        val product = details[id] ?: return
        _state.update { it.copy(status = TipStatus.NONE) }
        val params = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(listOf(BillingFlowParams.ProductDetailsParams.newBuilder().setProductDetails(product).build()))
            .build()
        val result = billing.launchBillingFlow(activity, params)
        if (result.responseCode != BillingClient.BillingResponseCode.OK) _state.update { it.copy(status = TipStatus.FAILED) }
    }

    override fun onPurchasesUpdated(result: BillingResult, purchases: List<Purchase>?) {
        when (result.responseCode) {
            BillingClient.BillingResponseCode.OK -> purchases.orEmpty().forEach(::settle)
            BillingClient.BillingResponseCode.USER_CANCELED -> Unit
            BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> finishWaiting()
            else -> _state.update { it.copy(status = TipStatus.FAILED) }
        }
    }

    /** Purchases completed while the app was closed (a slow payment, say). */
    private fun finishWaiting() {
        val billing = client ?: return
        val query = QueryPurchasesParams.newBuilder().setProductType(BillingClient.ProductType.INAPP).build()
        billing.queryPurchasesAsync(query) { result, purchases ->
            if (result.responseCode == BillingClient.BillingResponseCode.OK) purchases.forEach(::settle)
        }
    }

    private fun settle(purchase: Purchase) {
        when (purchase.purchaseState) {
            Purchase.PurchaseState.PENDING -> _state.update { it.copy(status = TipStatus.PENDING) }
            Purchase.PurchaseState.PURCHASED -> client?.consumeAsync(
                ConsumeParams.newBuilder().setPurchaseToken(purchase.purchaseToken).build(),
            ) { result, _ ->
                if (result.responseCode == BillingClient.BillingResponseCode.OK) _state.update { it.copy(status = TipStatus.THANKS) }
            }
            else -> Unit
        }
    }

    fun close() {
        client?.endConnection()
    }
}
