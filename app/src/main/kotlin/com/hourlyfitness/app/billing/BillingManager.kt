package com.hourlyfitness.app.billing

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
import com.hourlyfitness.app.BuildConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class BillingUiState(
    val isPurchasedPro: Boolean = false,
    val debugUnlockPro: Boolean = false,
    val lifetimePrice: String = "$9.99",
    val annualPrice: String = "$4.99",
    val isStoreConnected: Boolean = false,
    val isLoading: Boolean = false,
    val statusMessage: String? = null
) {
    val isProUnlocked: Boolean
        get() = isPurchasedPro || (BuildConfig.DEBUG && debugUnlockPro)
}

class BillingManager(context: Context) : PurchasesUpdatedListener {

    companion object {
        const val PRODUCT_LIFETIME = "com.hourlyfitness.pro.lifetime"
        const val PRODUCT_ANNUAL = "com.hourlyfitness.pro.annual"
    }

    private val _state = MutableStateFlow(BillingUiState())
    val state: StateFlow<BillingUiState> = _state.asStateFlow()

    private var lifetimeDetails: ProductDetails? = null
    private var annualDetails: ProductDetails? = null

    private val billingClient: BillingClient = BillingClient.newBuilder(context)
        .setListener(this)
        .enableAutoServiceReconnection()
        .enablePendingPurchases(
            PendingPurchasesParams.newBuilder()
                .enableOneTimeProducts()
                .enablePrepaidPlans()
                .build()
        )
        .build()

    fun connect() {
        if (billingClient.isReady) {
            queryProductsAndPurchases()
            return
        }
        _state.value = _state.value.copy(isLoading = true)
        billingClient.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(result: BillingResult) {
                if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                    _state.value = _state.value.copy(isStoreConnected = true, isLoading = false)
                    queryProductsAndPurchases()
                } else {
                    _state.value = _state.value.copy(isStoreConnected = false, isLoading = false)
                }
            }

            override fun onBillingServiceDisconnected() {
                _state.value = _state.value.copy(isStoreConnected = false)
            }
        })
    }

    fun setDebugUnlockPro(enabled: Boolean) {
        if (!BuildConfig.DEBUG) return
        _state.value = _state.value.copy(debugUnlockPro = enabled)
    }

    fun restorePurchases() {
        if (!billingClient.isReady) {
            connect()
            _state.value = _state.value.copy(statusMessage = "Connecting to Google Play…")
            return
        }
        _state.value = _state.value.copy(statusMessage = "Checking Google Play purchases…")
        queryExistingPurchases(showResult = true)
    }

    fun launchLifetimePurchase(activity: Activity) {
        val details = lifetimeDetails
        if (details == null) {
            _state.value = _state.value.copy(
                statusMessage = "Lifetime Pro ($9.99) activates once configured in Google Play Console."
            )
            return
        }
        val params = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(
                listOf(
                    BillingFlowParams.ProductDetailsParams.newBuilder()
                        .setProductDetails(details)
                        .build()
                )
            )
            .build()
        billingClient.launchBillingFlow(activity, params)
    }

    fun launchAnnualPurchase(activity: Activity) {
        val details = annualDetails
        val offerToken = details?.subscriptionOfferDetails?.firstOrNull()?.offerToken
        if (details == null || offerToken == null) {
            _state.value = _state.value.copy(
                statusMessage = "Annual Pro ($4.99/yr) activates once configured in Google Play Console."
            )
            return
        }
        val params = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(
                listOf(
                    BillingFlowParams.ProductDetailsParams.newBuilder()
                        .setProductDetails(details)
                        .setOfferToken(offerToken)
                        .build()
                )
            )
            .build()
        billingClient.launchBillingFlow(activity, params)
    }

    override fun onPurchasesUpdated(result: BillingResult, purchases: MutableList<Purchase>?) {
        when (result.responseCode) {
            BillingClient.BillingResponseCode.OK -> {
                purchases?.forEach { handlePurchase(it) }
            }
            BillingClient.BillingResponseCode.USER_CANCELED -> {
                _state.value = _state.value.copy(statusMessage = null)
            }
            else -> {
                _state.value = _state.value.copy(statusMessage = result.debugMessage.ifBlank { "Purchase could not be completed." })
            }
        }
    }

    private fun queryProductsAndPurchases() {
        val inAppParams = QueryProductDetailsParams.newBuilder()
            .setProductList(
                listOf(
                    QueryProductDetailsParams.Product.newBuilder()
                        .setProductId(PRODUCT_LIFETIME)
                        .setProductType(BillingClient.ProductType.INAPP)
                        .build()
                )
            )
            .build()
        billingClient.queryProductDetailsAsync(inAppParams) { result, queryResult ->
            if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                val item = queryResult.productDetailsList.firstOrNull()
                lifetimeDetails = item
                val formatted = item?.oneTimePurchaseOfferDetails?.formattedPrice
                if (formatted != null) {
                    _state.value = _state.value.copy(lifetimePrice = formatted)
                }
            }
        }

        val subsParams = QueryProductDetailsParams.newBuilder()
            .setProductList(
                listOf(
                    QueryProductDetailsParams.Product.newBuilder()
                        .setProductId(PRODUCT_ANNUAL)
                        .setProductType(BillingClient.ProductType.SUBS)
                        .build()
                )
            )
            .build()
        billingClient.queryProductDetailsAsync(subsParams) { result, queryResult ->
            if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                val item = queryResult.productDetailsList.firstOrNull()
                annualDetails = item
                val formatted = item?.subscriptionOfferDetails
                    ?.firstOrNull()
                    ?.pricingPhases
                    ?.pricingPhaseList
                    ?.firstOrNull()
                    ?.formattedPrice
                if (formatted != null) {
                    _state.value = _state.value.copy(annualPrice = formatted)
                }
            }
        }

        queryExistingPurchases(showResult = false)
    }

    private fun queryExistingPurchases(showResult: Boolean) {
        var foundPro = false
        billingClient.queryPurchasesAsync(
            QueryPurchasesParams.newBuilder().setProductType(BillingClient.ProductType.INAPP).build()
        ) { _, inAppPurchases ->
            inAppPurchases.forEach {
                if (it.purchaseState == Purchase.PurchaseState.PURCHASED && it.products.contains(PRODUCT_LIFETIME)) {
                    foundPro = true
                    acknowledgeIfNeeded(it)
                }
            }
            billingClient.queryPurchasesAsync(
                QueryPurchasesParams.newBuilder().setProductType(BillingClient.ProductType.SUBS).build()
            ) { _, subPurchases ->
                subPurchases.forEach {
                    if (it.purchaseState == Purchase.PurchaseState.PURCHASED && it.products.contains(PRODUCT_ANNUAL)) {
                        foundPro = true
                        acknowledgeIfNeeded(it)
                    }
                }
                _state.value = _state.value.copy(
                    isPurchasedPro = foundPro,
                    statusMessage = if (showResult) {
                        if (foundPro) "HourlyFitness Pro restored!" else "No previous Pro purchases found."
                    } else {
                        _state.value.statusMessage
                    }
                )
            }
        }
    }

    private fun handlePurchase(purchase: Purchase) {
        if (purchase.purchaseState == Purchase.PurchaseState.PURCHASED) {
            acknowledgeIfNeeded(purchase)
            _state.value = _state.value.copy(
                isPurchasedPro = true,
                statusMessage = "HourlyFitness Pro unlocked!"
            )
        }
    }

    private fun acknowledgeIfNeeded(purchase: Purchase) {
        if (!purchase.isAcknowledged) {
            val params = AcknowledgePurchaseParams.newBuilder()
                .setPurchaseToken(purchase.purchaseToken)
                .build()
            billingClient.acknowledgePurchase(params) {}
        }
    }
}
