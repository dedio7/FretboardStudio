package com.dedio.fretboardstudio.billing

import android.app.Activity
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow

const val PRO_PRODUCT_ID = "pro_unlock"

/** Price and copy always come from Play; nothing here is hardcoded. */
data class ProProductInfo(
    val formattedPrice: String? = null,
    val title: String? = null,
    val description: String? = null,
    val isAvailable: Boolean = false,
    val error: BillingError? = null,
) {
    val canPurchase: Boolean get() = isAvailable && !formattedPrice.isNullOrBlank()
}

enum class BillingError {
    BILLING_UNAVAILABLE,
    PRODUCT_NOT_FOUND,
    NETWORK_UNAVAILABLE,
    UNKNOWN,
}

/** User-facing outcomes; localized in UiStrings, never shown as raw Play debug messages. */
enum class BillingMessage {
    PURCHASED,
    PURCHASE_PENDING,
    PURCHASE_CANCELLED,
    ALREADY_OWNED,
    RESTORE_FOUND,
    RESTORE_NOTHING,
    PRODUCT_UNAVAILABLE,
    BILLING_UNAVAILABLE,
    NETWORK_UNAVAILABLE,
    PURCHASE_FAILED,
}

interface BillingController {
    val productInfo: StateFlow<ProProductInfo>
    val messages: SharedFlow<BillingMessage>
    fun connect()
    fun refreshPurchases()
    fun purchase(activity: Activity)
    fun restorePurchases()
}

/** Used when billing is not initialized (unit tests, previews): the app stays fully Free. */
object NoOpBillingController : BillingController {
    private val mutableProductInfo = MutableStateFlow(ProProductInfo(error = BillingError.BILLING_UNAVAILABLE))
    private val mutableMessages = MutableSharedFlow<BillingMessage>(extraBufferCapacity = 1)

    override val productInfo: StateFlow<ProProductInfo> = mutableProductInfo
    override val messages: SharedFlow<BillingMessage> = mutableMessages
    override fun connect() = Unit
    override fun refreshPurchases() = Unit
    override fun purchase(activity: Activity) = Unit
    override fun restorePurchases() = Unit
}
