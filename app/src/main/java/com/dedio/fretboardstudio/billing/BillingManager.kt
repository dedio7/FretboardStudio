package com.dedio.fretboardstudio.billing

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
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Thin wrapper around one BillingClient. Client-side verification only, as agreed: this is a
 * low-cost unlock and there is no backend in this phase.
 */
class BillingManager(
    context: Context,
    private val entitlement: EntitlementRepository,
) : BillingController {

    private val purchaseListener = PurchasesUpdatedListener { result, purchases ->
        if (result.responseCode == BillingClient.BillingResponseCode.OK && !purchases.isNullOrEmpty()) {
            handlePurchases(purchases)
        } else {
            handleFlowError(result)
        }
    }

    private var client: BillingClient = BillingClient.newBuilder(context.applicationContext)
        .setListener(purchaseListener)
        .enablePendingPurchases(
            PendingPurchasesParams.newBuilder().enableOneTimeProducts().build()
        )
        .enableAutoServiceReconnection()
        .build()

    private var productDetails: ProductDetails? = null
    private var restoreRequested = false
    private val acknowledgementInFlight = mutableSetOf<String>()

    private val mutableProductInfo = MutableStateFlow(ProProductInfo())
    override val productInfo: StateFlow<ProProductInfo> = mutableProductInfo

    private val mutableMessages = MutableSharedFlow<BillingMessage>(extraBufferCapacity = 4)
    override val messages: SharedFlow<BillingMessage> = mutableMessages

    override fun connect() {
        if (client.isReady) {
            queryProductDetails()
            refreshPurchases()
            return
        }
        client.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(result: BillingResult) {
                if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                    queryProductDetails()
                    refreshPurchases()
                } else {
                    mutableProductInfo.value = ProProductInfo(error = errorFrom(result))
                }
            }

            // Auto service reconnection is enabled: the library retries on the next API call.
            override fun onBillingServiceDisconnected() = Unit
        })
    }

    override fun refreshPurchases() {
        if (!client.isReady) {
            connect()
            return
        }
        val params = QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.INAPP)
            .build()
        client.queryPurchasesAsync(params) { result, purchases ->
            if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                handlePurchases(purchases)
                if (restoreRequested) {
                    restoreRequested = false
                    emit(
                        if (entitlement.status.value.isPro || entitlement.status.value.isPending) {
                            BillingMessage.RESTORE_FOUND
                        } else {
                            BillingMessage.RESTORE_NOTHING
                        }
                    )
                }
            } else {
                // Keep the cached entitlement when the query fails (offline / account switch).
                emit(BillingMessage.NETWORK_UNAVAILABLE)
            }
        }
    }

    override fun restorePurchases() {
        restoreRequested = true
        refreshPurchases()
    }

    override fun purchase(activity: Activity) {
        val details = productDetails
        if (!client.isReady || details == null) {
            mutableProductInfo.value = mutableProductInfo.value.copy(error = BillingError.PRODUCT_NOT_FOUND)
            emit(BillingMessage.PRODUCT_UNAVAILABLE)
            queryProductDetails()
            return
        }

        val offer = details.oneTimePurchaseOfferDetails
            ?: details.oneTimePurchaseOfferDetailsList?.firstOrNull()
        val paramsBuilder = BillingFlowParams.ProductDetailsParams.newBuilder()
            .setProductDetails(details)
        offer?.offerToken?.takeIf { it.isNotBlank() }?.let { token ->
            paramsBuilder.setOfferToken(token)
        }
        val flowParams = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(listOf(paramsBuilder.build()))
            .build()

        val result = client.launchBillingFlow(activity, flowParams)
        when (result.responseCode) {
            BillingClient.BillingResponseCode.OK -> Unit
            BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> {
                refreshPurchases()
                emit(BillingMessage.ALREADY_OWNED)
            }
            else -> emit(messageFrom(result))
        }
    }

    /** Available for a future app-level shutdown; not called on activity rotation. */
    fun disconnect() {
        client.endConnection()
        productDetails = null
    }

    private fun queryProductDetails() {
        if (!client.isReady) {
            connect()
            return
        }
        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(
                listOf(
                    QueryProductDetailsParams.Product.newBuilder()
                        .setProductId(PRO_PRODUCT_ID)
                        .setProductType(BillingClient.ProductType.INAPP)
                        .build()
                )
            )
            .build()
        client.queryProductDetailsAsync(params) { result, detailsResult ->
            if (result.responseCode != BillingClient.BillingResponseCode.OK) {
                mutableProductInfo.value = ProProductInfo(error = errorFrom(result))
                return@queryProductDetailsAsync
            }
            val details = detailsResult.productDetailsList.firstOrNull {
                it.productId == PRO_PRODUCT_ID
            }
            if (details == null) {
                productDetails = null
                mutableProductInfo.value = ProProductInfo(error = BillingError.PRODUCT_NOT_FOUND)
                return@queryProductDetailsAsync
            }
            productDetails = details
            val offer = details.oneTimePurchaseOfferDetails
                ?: details.oneTimePurchaseOfferDetailsList?.firstOrNull()
            mutableProductInfo.value = ProProductInfo(
                formattedPrice = offer?.formattedPrice,
                title = details.title,
                description = details.description,
                isAvailable = offer != null,
                error = if (offer == null) BillingError.PRODUCT_NOT_FOUND else null,
            )
        }
    }

    private fun handlePurchases(purchases: List<Purchase>) {
        // 9.2.1 introduces Purchase.Product; getProducts()/getSkus() are deprecated.
        val relevant = purchases.filter { purchase ->
            purchase.productsList.any { it.productId == PRO_PRODUCT_ID }
        }
        val purchased = relevant.firstOrNull {
            it.purchaseState == Purchase.PurchaseState.PURCHASED
        }
        if (purchased != null) {
            val isNew = entitlement.currentSnapshot.purchaseToken != purchased.purchaseToken ||
                !entitlement.currentSnapshot.purchased
            entitlement.markPurchased(purchased.purchaseToken)
            acknowledgeIfNeeded(purchased)
            if (isNew) emit(BillingMessage.PURCHASED)
            return
        }

        entitlement.clearPurchased()
        if (relevant.any { it.purchaseState == Purchase.PurchaseState.PENDING }) {
            entitlement.markPending()
            emit(BillingMessage.PURCHASE_PENDING)
        }
    }

    private fun acknowledgeIfNeeded(purchase: Purchase) {
        val token = purchase.purchaseToken
        if (purchase.isAcknowledged) {
            // Persistent record only after Play confirms it is already acknowledged.
            entitlement.recordAcknowledgement(token)
            return
        }
        if (entitlement.isAcknowledgementRecorded(token)) return
        if (!acknowledgementInFlight.add(token)) return

        val params = AcknowledgePurchaseParams.newBuilder()
            .setPurchaseToken(token)
            .build()
        client.acknowledgePurchase(params) { result ->
            acknowledgementInFlight.remove(token)
            if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                // Recorded only after success: a failed ack can be retried on the next resume.
                entitlement.recordAcknowledgement(token)
            } else {
                emit(BillingMessage.PURCHASE_FAILED)
            }
        }
    }

    private fun handleFlowError(result: BillingResult) {
        when (result.responseCode) {
            BillingClient.BillingResponseCode.USER_CANCELED -> emit(BillingMessage.PURCHASE_CANCELLED)
            BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> {
                refreshPurchases()
                emit(BillingMessage.ALREADY_OWNED)
            }
            else -> emit(messageFrom(result))
        }
    }

    private fun emit(message: BillingMessage) {
        mutableMessages.tryEmit(message)
    }

    private fun messageFrom(result: BillingResult): BillingMessage = when (result.responseCode) {
        BillingClient.BillingResponseCode.USER_CANCELED -> BillingMessage.PURCHASE_CANCELLED
        BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> BillingMessage.ALREADY_OWNED
        BillingClient.BillingResponseCode.BILLING_UNAVAILABLE -> BillingMessage.BILLING_UNAVAILABLE
        BillingClient.BillingResponseCode.SERVICE_UNAVAILABLE,
        BillingClient.BillingResponseCode.SERVICE_DISCONNECTED,
        BillingClient.BillingResponseCode.NETWORK_ERROR,
        -> BillingMessage.NETWORK_UNAVAILABLE
        else -> BillingMessage.PURCHASE_FAILED
    }

    private fun errorFrom(result: BillingResult): BillingError = when (result.responseCode) {
        BillingClient.BillingResponseCode.BILLING_UNAVAILABLE -> BillingError.BILLING_UNAVAILABLE
        BillingClient.BillingResponseCode.SERVICE_UNAVAILABLE,
        BillingClient.BillingResponseCode.SERVICE_DISCONNECTED,
        BillingClient.BillingResponseCode.NETWORK_ERROR,
        -> BillingError.NETWORK_UNAVAILABLE
        else -> BillingError.UNKNOWN
    }
}
