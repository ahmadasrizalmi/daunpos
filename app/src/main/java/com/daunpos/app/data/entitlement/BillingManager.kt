package com.daunpos.app.data.entitlement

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
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class BillingConnectionState {
    DISCONNECTED,
    CONNECTING,
    CONNECTED,
    UNAVAILABLE
}

sealed class PurchaseLaunchResult {
    data object Success : PurchaseLaunchResult()
    data object UserCanceled : PurchaseLaunchResult()
    data class Error(val message: String) : PurchaseLaunchResult()
}

/**
 * Manages Google Play Billing lifecycle, queries products, acknowledges purchases,
 * and maintains active purchase streams.
 */
class BillingManager(
    context: Context,
    private val coroutineScope: CoroutineScope = CoroutineScope(Dispatchers.Main),
    private val onPurchasesChanged: (List<Purchase>) -> Unit = {}
) : PurchasesUpdatedListener, BillingClientStateListener {

    private val appContext = context.applicationContext

    private val _connectionState = MutableStateFlow(BillingConnectionState.DISCONNECTED)
    val connectionState: StateFlow<BillingConnectionState> = _connectionState.asStateFlow()

    private val _productDetailsMap = MutableStateFlow<Map<String, ProductDetails>>(emptyMap())
    val productDetailsMap: StateFlow<Map<String, ProductDetails>> = _productDetailsMap.asStateFlow()

    private var billingClient: BillingClient = BillingClient.newBuilder(appContext)
        .setListener(this)
        .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build())
        .build()

    fun startConnection() {
        if (_connectionState.value == BillingConnectionState.CONNECTING ||
            _connectionState.value == BillingConnectionState.CONNECTED
        ) return

        _connectionState.value = BillingConnectionState.CONNECTING
        billingClient.startConnection(this)
    }

    override fun onBillingSetupFinished(billingResult: BillingResult) {
        if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
            _connectionState.value = BillingConnectionState.CONNECTED
            queryAllProducts()
            queryExistingPurchases()
        } else {
            _connectionState.value = BillingConnectionState.UNAVAILABLE
        }
    }

    override fun onBillingServiceDisconnected() {
        _connectionState.value = BillingConnectionState.DISCONNECTED
    }

    override fun onPurchasesUpdated(billingResult: BillingResult, purchases: MutableList<Purchase>?) {
        if (billingResult.responseCode == BillingClient.BillingResponseCode.OK && purchases != null) {
            handlePurchases(purchases)
        }
    }

    private fun handlePurchases(purchases: List<Purchase>) {
        coroutineScope.launch(Dispatchers.IO) {
            for (purchase in purchases) {
                if (purchase.purchaseState == Purchase.PurchaseState.PURCHASED && !purchase.isAcknowledged) {
                    val ackParams = AcknowledgePurchaseParams.newBuilder()
                        .setPurchaseToken(purchase.purchaseToken)
                        .build()
                    billingClient.acknowledgePurchase(ackParams) { _ -> }
                }
            }
            withContext(Dispatchers.Main) {
                onPurchasesChanged(purchases)
            }
        }
    }

    fun queryAllProducts() {
        if (_connectionState.value != BillingConnectionState.CONNECTED) return

        val inAppProductList = listOf(
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(PlayBillingConfig.PRODUCT_LIFETIME)
                .setProductType(BillingClient.ProductType.INAPP)
                .build()
        )

        val subProductList = listOf(
            PlayBillingConfig.PRODUCT_PLUS,
            PlayBillingConfig.PRODUCT_PRO,
            PlayBillingConfig.PRODUCT_ADDON_REMOVE_BRANDING,
            PlayBillingConfig.PRODUCT_ADDON_BUSINESS_SLOT,
            PlayBillingConfig.PRODUCT_ADDON_WHATSAPP
        ).map {
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(it)
                .setProductType(BillingClient.ProductType.SUBS)
                .build()
        }

        val inAppParams = QueryProductDetailsParams.newBuilder().setProductList(inAppProductList).build()
        billingClient.queryProductDetailsAsync(inAppParams) { result, queryResult ->
            if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                val current = _productDetailsMap.value.toMutableMap()
                queryResult.productDetailsList.forEach { current[it.productId] = it }
                _productDetailsMap.value = current
            }
        }

        val subParams = QueryProductDetailsParams.newBuilder().setProductList(subProductList).build()
        billingClient.queryProductDetailsAsync(subParams) { result, queryResult ->
            if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                val current = _productDetailsMap.value.toMutableMap()
                queryResult.productDetailsList.forEach { current[it.productId] = it }
                _productDetailsMap.value = current
            }
        }
    }

    fun queryExistingPurchases() {
        if (_connectionState.value != BillingConnectionState.CONNECTED) return

        billingClient.queryPurchasesAsync(
            QueryPurchasesParams.newBuilder().setProductType(BillingClient.ProductType.INAPP).build()
        ) { _, inAppList ->
            billingClient.queryPurchasesAsync(
                QueryPurchasesParams.newBuilder().setProductType(BillingClient.ProductType.SUBS).build()
            ) { _, subsList ->
                val all = inAppList + subsList
                handlePurchases(all)
            }
        }
    }

    fun launchBillingFlow(
        activity: Activity,
        product: EntitlementProduct
    ): PurchaseLaunchResult {
        if (_connectionState.value != BillingConnectionState.CONNECTED) {
            return PurchaseLaunchResult.Error("Layanan Google Play Billing tidak terhubung.")
        }

        val (productId, basePlanId) = PlayBillingConfig.mapEntitlementToProduct(product)
        val productDetails = _productDetailsMap.value[productId]
            ?: return PurchaseLaunchResult.Error("Detail produk $productId belum siap.")

        val productDetailsParamsList = when (productDetails.productType) {
            BillingClient.ProductType.INAPP -> {
                listOf(
                    BillingFlowParams.ProductDetailsParams.newBuilder()
                        .setProductDetails(productDetails)
                        .build()
                )
            }
            BillingClient.ProductType.SUBS -> {
                val offer = productDetails.subscriptionOfferDetails?.firstOrNull {
                    it.basePlanId == basePlanId
                } ?: productDetails.subscriptionOfferDetails?.firstOrNull()
                ?: return PurchaseLaunchResult.Error("Paket berlangganan tidak ditemukan.")

                listOf(
                    BillingFlowParams.ProductDetailsParams.newBuilder()
                        .setProductDetails(productDetails)
                        .setOfferToken(offer.offerToken)
                        .build()
                )
            }
            else -> emptyList()
        }

        val flowParams = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(productDetailsParamsList)
            .build()

        val response = billingClient.launchBillingFlow(activity, flowParams)
        return if (response.responseCode == BillingClient.BillingResponseCode.OK) {
            PurchaseLaunchResult.Success
        } else {
            PurchaseLaunchResult.Error(response.debugMessage)
        }
    }

    fun destroy() {
        if (billingClient.isReady) {
            billingClient.endConnection()
        }
    }
}
