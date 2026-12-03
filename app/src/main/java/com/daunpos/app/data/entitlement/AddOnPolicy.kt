package com.daunpos.app.data.entitlement

/**
 * Validates eligibility and quota effects for Add-ons.
 * Remove Branding is only eligible for Plus (already included in Pro, unavailable on Free/Lifetime).
 * Additional Business Slot is only eligible for Pro.
 * WhatsApp Auto-Send is eligible for every paid plan (Plus, Pro, Lifetime).
 */
object AddOnPolicy {

    fun isEligible(product: EntitlementProduct, currentPlan: DaunPosPlan): Boolean = when (product) {
        EntitlementProduct.REMOVE_BRANDING_MONTHLY,
        EntitlementProduct.REMOVE_BRANDING_YEARLY -> currentPlan == DaunPosPlan.PLUS

        EntitlementProduct.ADDITIONAL_BUSINESS_SLOT_MONTHLY,
        EntitlementProduct.ADDITIONAL_BUSINESS_SLOT_YEARLY -> currentPlan == DaunPosPlan.PRO

        // WhatsApp otomatis butuh paket berbayar (Plus, Pro, atau pemilik Lifetime).
        EntitlementProduct.WHATSAPP_AUTOSEND_MONTHLY,
        EntitlementProduct.WHATSAPP_AUTOSEND_YEARLY -> currentPlan != DaunPosPlan.FREE

        else -> true // Base plans are always eligible
    }

    fun effectiveBusinessSlotQuota(plan: DaunPosPlan, additionalSlots: Int): Int {
        val base = plan.includedWorkspaceCount
        return if (plan == DaunPosPlan.PRO) {
            base + additionalSlots.coerceAtLeast(0)
        } else {
            base
        }
    }
}
