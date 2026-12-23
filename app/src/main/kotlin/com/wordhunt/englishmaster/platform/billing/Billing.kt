package com.wordhunt.englishmaster.platform.billing

import android.app.Activity
import android.content.Context
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClient.BillingResponseCode
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

data class Store(val available: Boolean = false, val price: String? = null, val message: String? = null)

interface Billing {
    val store: StateFlow<Store>

    /** Null until Google Play has answered; the app then keeps its saved value. */
    val premium: StateFlow<Boolean?>
    fun connect()
    fun buyPremium(activity: Activity)
    fun restore()
}

/** One-time "ad-free" purchase through Google Play. The product must exist in Play Console with ID [PRODUCT]. */
class PlayBilling(context: Context) : Billing {
    override val store = MutableStateFlow(Store())
    override val premium = MutableStateFlow<Boolean?>(null)
    private var product: ProductDetails? = null
    private var connecting = false

    private val client = BillingClient.newBuilder(context)
        .setListener { result, purchases ->
            when (result.responseCode) {
                BillingResponseCode.OK -> purchases?.forEach(::accept)
                BillingResponseCode.ITEM_ALREADY_OWNED -> queryPurchases(tellPlayer = true)
                BillingResponseCode.USER_CANCELED -> Unit
                else -> say("The purchase did not go through. You have not been charged.")
            }
        }
        .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build())
        .enableAutoServiceReconnection()
        .build()

    override fun connect() {
        if (client.isReady) return refresh()
        if (connecting) return
        connecting = true
        client.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(result: BillingResult) {
                connecting = false
                if (result.responseCode == BillingResponseCode.OK) refresh()
            }

            override fun onBillingServiceDisconnected() {
                connecting = false
            }
        })
    }

    private fun refresh() {
        queryProduct()
        queryPurchases(tellPlayer = false)
    }

    private fun queryProduct() {
        val item = QueryProductDetailsParams.Product.newBuilder()
            .setProductId(PRODUCT).setProductType(BillingClient.ProductType.INAPP).build()
        client.queryProductDetailsAsync(QueryProductDetailsParams.newBuilder().setProductList(listOf(item)).build()) { result, details ->
            if (result.responseCode != BillingResponseCode.OK) return@queryProductDetailsAsync
            product = details.productDetailsList.firstOrNull()
            store.value = store.value.copy(available = product != null, price = product?.oneTimePurchaseOfferDetails?.formattedPrice)
        }
    }

    private fun queryPurchases(tellPlayer: Boolean) {
        val params = QueryPurchasesParams.newBuilder().setProductType(BillingClient.ProductType.INAPP).build()
        client.queryPurchasesAsync(params) { result, purchases ->
            if (result.responseCode != BillingResponseCode.OK) {
                if (tellPlayer) say("Google Play could not be reached. Try again later.")
                return@queryPurchasesAsync
            }
            val owned = purchases.filter { it.isPremium() && it.purchaseState == Purchase.PurchaseState.PURCHASED }
            owned.forEach(::accept)
            premium.value = owned.isNotEmpty()
            if (tellPlayer) say(if (owned.isNotEmpty()) "Your purchase is restored." else "No earlier purchase was found on this account.")
        }
    }

    private fun accept(purchase: Purchase) {
        if (!purchase.isPremium()) return
        if (purchase.purchaseState == Purchase.PurchaseState.PENDING) {
            return say("Your payment is pending. Ad-free starts when it clears.")
        }
        if (purchase.purchaseState != Purchase.PurchaseState.PURCHASED) return
        premium.value = true
        // Google refunds purchases that are not acknowledged within three days.
        if (!purchase.isAcknowledged) {
            val params = AcknowledgePurchaseParams.newBuilder().setPurchaseToken(purchase.purchaseToken).build()
            client.acknowledgePurchase(params) {}
        }
    }

    override fun buyPremium(activity: Activity) {
        val details = product ?: return say("The shop is not available right now.")
        val item = BillingFlowParams.ProductDetailsParams.newBuilder().setProductDetails(details)
            .apply { details.oneTimePurchaseOfferDetails?.offerToken?.let(::setOfferToken) }
            .build()
        client.launchBillingFlow(activity, BillingFlowParams.newBuilder().setProductDetailsParamsList(listOf(item)).build())
    }

    override fun restore() {
        if (client.isReady) queryPurchases(tellPlayer = true) else {
            say("Google Play could not be reached. Try again later.")
            connect()
        }
    }

    private fun Purchase.isPremium() = productsList.any { it.productId == PRODUCT }

    private fun say(message: String) {
        store.value = store.value.copy(message = message)
    }

    companion object {
        const val PRODUCT = "premium_ad_free"
    }
}
