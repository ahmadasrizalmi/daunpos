package com.daunpos.app.ui.screens

import androidx.lifecycle.ViewModel
import com.daunpos.app.data.entitlement.DaunPosPlan
import com.daunpos.app.data.entitlement.EffectiveEntitlements
import com.daunpos.app.data.entitlement.EntitlementProduct
import com.daunpos.app.data.entitlement.EntitlementResolver
import com.daunpos.app.data.entitlement.EntitlementSnapshot
import com.daunpos.app.data.entitlement.PurchaseLaunchResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class PricingUiState(
    val isYearly: Boolean = false, // Default: Bulanan
    val selectedPlan: DaunPosPlan = DaunPosPlan.PLUS, // Default pilihan yang disorot
    val currentEntitlements: EffectiveEntitlements = EffectiveEntitlements(),
    val isProcessing: Boolean = false,
    val feedbackMessage: String? = null
)

class PricingViewModel(
    initialSnapshot: EntitlementSnapshot = EntitlementSnapshot(),
    private val onLaunchPurchase: ((EntitlementProduct) -> PurchaseLaunchResult)? = null,
    private val onRestorePurchases: (() -> Unit)? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        PricingUiState(
            currentEntitlements = EntitlementResolver.resolve(initialSnapshot, System.currentTimeMillis())
        )
    )
    val uiState: StateFlow<PricingUiState> = _uiState.asStateFlow()

    fun toggleBillingCycle(isYearly: Boolean) {
        _uiState.value = _uiState.value.copy(isYearly = isYearly)
    }

    fun setSelectedPlan(plan: DaunPosPlan) {
        _uiState.value = _uiState.value.copy(selectedPlan = plan)
    }

    fun selectPlan(plan: DaunPosPlan = _uiState.value.selectedPlan) {
        val isYearly = _uiState.value.isYearly
        val product = when (plan) {
            DaunPosPlan.FREE -> null
            DaunPosPlan.PLUS -> if (isYearly) EntitlementProduct.PLUS_YEARLY else EntitlementProduct.PLUS_MONTHLY
            DaunPosPlan.PRO -> if (isYearly) EntitlementProduct.PRO_YEARLY else EntitlementProduct.PRO_MONTHLY
            DaunPosPlan.LIFETIME -> EntitlementProduct.LIFETIME
        }

        if (product == null) {
            _uiState.value = _uiState.value.copy(feedbackMessage = "Paket Free sudah aktif secara default.")
            return
        }

        _uiState.value = _uiState.value.copy(isProcessing = true, feedbackMessage = null)
        val result = onLaunchPurchase?.invoke(product) ?: PurchaseLaunchResult.Success
        _uiState.value = when (result) {
            is PurchaseLaunchResult.Success -> _uiState.value.copy(isProcessing = false, feedbackMessage = "Membuka alur pembayaran...")
            is PurchaseLaunchResult.UserCanceled -> _uiState.value.copy(isProcessing = false, feedbackMessage = "Pembelian dibatalkan.")
            is PurchaseLaunchResult.Error -> _uiState.value.copy(isProcessing = false, feedbackMessage = result.message)
        }
    }

    fun selectAddOn(product: EntitlementProduct) {
        _uiState.value = _uiState.value.copy(isProcessing = true, feedbackMessage = null)
        val result = onLaunchPurchase?.invoke(product) ?: PurchaseLaunchResult.Success
        _uiState.value = when (result) {
            is PurchaseLaunchResult.Success -> _uiState.value.copy(isProcessing = false, feedbackMessage = "Membuka alur add-on...")
            is PurchaseLaunchResult.UserCanceled -> _uiState.value.copy(isProcessing = false, feedbackMessage = "Pembelian add-on dibatalkan.")
            is PurchaseLaunchResult.Error -> _uiState.value.copy(isProcessing = false, feedbackMessage = result.message)
        }
    }

    fun restore() {
        _uiState.value = _uiState.value.copy(isProcessing = true)
        onRestorePurchases?.invoke()
        _uiState.value = _uiState.value.copy(isProcessing = false, feedbackMessage = "Pemeriksaan riwayat pembelian selesai.")
    }

    fun clearFeedback() {
        _uiState.value = _uiState.value.copy(feedbackMessage = null)
    }
}
