package com.azizov.hamyon.system

import android.app.Activity
import android.content.Context
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Один вариант подписки с ценой из Google Play. */
class Offer(val productId: String, val title: String, val price: String, val details: ProductDetails, val token: String)

/**
 * Подписка «Плюс» через Google Play Billing. Цены и сроки берутся из Play Console (товар `hamyon_plus`
 * с базовыми планами месяц и год); пока товара нет, список предложений пуст.
 */
class BillingManager(context: Context, private val onPurchasedChanged: (Boolean) -> Unit) : PurchasesUpdatedListener {
    private val client: BillingClient = BillingClient.newBuilder(context)
        .setListener(this)
        .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build())
        .build()

    private val offersState = MutableStateFlow<List<Offer>>(emptyList())
    val offers: StateFlow<List<Offer>> = offersState.asStateFlow()

    private val messageState = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = messageState.asStateFlow()

    fun connect() {
        if (client.isReady) { refresh(); return }
        client.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(result: BillingResult) {
                if (result.responseCode == BillingClient.BillingResponseCode.OK) refresh()
            }
            override fun onBillingServiceDisconnected() = Unit
        })
    }

    /** Подтягивает цены и проверяет, действует ли подписка. */
    fun refresh() {
        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(listOf(QueryProductDetailsParams.Product.newBuilder().setProductId(PRODUCT_ID).setProductType(BillingClient.ProductType.SUBS).build()))
            .build()
        client.queryProductDetailsAsync(params) { result, details ->
            if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                offersState.value = details.productDetailsList.flatMap { product ->
                    product.subscriptionOfferDetails.orEmpty().mapNotNull { offer ->
                        val phase = offer.pricingPhases.pricingPhaseList.lastOrNull() ?: return@mapNotNull null
                        Offer(product.productId, offer.basePlanId, phase.formattedPrice, product, offer.offerToken)
                    }
                }
            }
        }
        client.queryPurchasesAsync(QueryPurchasesParams.newBuilder().setProductType(BillingClient.ProductType.SUBS).build()) { result, purchases ->
            if (result.responseCode == BillingClient.BillingResponseCode.OK) handle(purchases)
        }
    }

    fun launch(activity: Activity, offer: Offer) {
        val product = BillingFlowParams.ProductDetailsParams.newBuilder().setProductDetails(offer.details).setOfferToken(offer.token).build()
        client.launchBillingFlow(activity, BillingFlowParams.newBuilder().setProductDetailsParamsList(listOf(product)).build())
    }

    override fun onPurchasesUpdated(result: BillingResult, purchases: MutableList<Purchase>?) {
        when (result.responseCode) {
            BillingClient.BillingResponseCode.OK -> handle(purchases.orEmpty())
            BillingClient.BillingResponseCode.USER_CANCELED -> Unit
            else -> messageState.value = result.debugMessage
        }
    }

    private fun handle(purchases: List<Purchase>) {
        val active = purchases.filter { it.purchaseState == Purchase.PurchaseState.PURCHASED }
        for (purchase in active) {
            if (!purchase.isAcknowledged) {
                client.acknowledgePurchase(AcknowledgePurchaseParams.newBuilder().setPurchaseToken(purchase.purchaseToken).build()) { }
            }
        }
        onPurchasedChanged(active.isNotEmpty())
    }

    fun clearMessage() { messageState.value = null }

    companion object {
        const val PRODUCT_ID = "hamyon_plus"
    }
}
