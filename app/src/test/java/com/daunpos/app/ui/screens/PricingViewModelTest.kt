package com.daunpos.app.ui.screens

import com.daunpos.app.data.entitlement.DaunPosPlan
import com.daunpos.app.data.entitlement.EntitlementProduct
import com.daunpos.app.data.entitlement.PurchaseLaunchResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PricingViewModelTest {

    @Test
    fun toggleBillingCycleSwitchesBetweenMonthlyAndYearly() {
        val vm = PricingViewModel()
        assertFalse(vm.uiState.value.isYearly)

        vm.toggleBillingCycle(true)
        assertTrue(vm.uiState.value.isYearly)

        vm.toggleBillingCycle(false)
        assertFalse(vm.uiState.value.isYearly)
    }

    @Test
    fun setSelectedPlanUpdatesSelectedPlan() {
        val vm = PricingViewModel()
        assertEquals(DaunPosPlan.PLUS, vm.uiState.value.selectedPlan)

        vm.setSelectedPlan(DaunPosPlan.PRO)
        assertEquals(DaunPosPlan.PRO, vm.uiState.value.selectedPlan)
    }

    @Test
    fun selectPlanTriggersPurchaseCallbackWithCorrectProduct() {
        var requestedProduct: EntitlementProduct? = null
        val vm = PricingViewModel(
            onLaunchPurchase = { product ->
                requestedProduct = product
                PurchaseLaunchResult.Success
            }
        )

        // Select Plus Yearly
        vm.toggleBillingCycle(true)
        vm.selectPlan(DaunPosPlan.PLUS)
        assertEquals(EntitlementProduct.PLUS_YEARLY, requestedProduct)

        // Select Pro Monthly
        vm.toggleBillingCycle(false)
        vm.selectPlan(DaunPosPlan.PRO)
        assertEquals(EntitlementProduct.PRO_MONTHLY, requestedProduct)

        // Select Lifetime
        vm.selectPlan(DaunPosPlan.LIFETIME)
        assertEquals(EntitlementProduct.LIFETIME, requestedProduct)
    }

    @Test
    fun selectAddOnTriggersPurchaseCallback() {
        var requestedProduct: EntitlementProduct? = null
        val vm = PricingViewModel(
            onLaunchPurchase = { product ->
                requestedProduct = product
                PurchaseLaunchResult.Success
            }
        )

        vm.selectAddOn(EntitlementProduct.REMOVE_BRANDING_YEARLY)
        assertEquals(EntitlementProduct.REMOVE_BRANDING_YEARLY, requestedProduct)
    }

    @Test
    fun restorePurchasesTriggersCallbackAndSetsFeedback() {
        var restored = false
        val vm = PricingViewModel(
            onRestorePurchases = { restored = true }
        )

        vm.restore()
        assertTrue(restored)
        assertEquals("Pemeriksaan riwayat pembelian selesai.", vm.uiState.value.feedbackMessage)
    }
}
