package com.daunpos.app.data.entitlement

/**
 * Mapping between Google Play Billing product identifiers and internal domain models.
 */
object PlayBillingConfig {
    // One-time in-app product for Lifetime license
    const val PRODUCT_LIFETIME = "daunpos_lifetime"

    // Subscription product IDs
    const val PRODUCT_PLUS = "daunpos_plus"
    const val PRODUCT_PRO = "daunpos_pro"
    const val PRODUCT_ADDON_REMOVE_BRANDING = "daunpos_addon_remove_branding"
    const val PRODUCT_ADDON_BUSINESS_SLOT = "daunpos_addon_business_slot"
    const val PRODUCT_ADDON_WHATSAPP = "daunpos_addon_whatsapp"

    // Subscription Base Plan IDs
    const val BASE_PLAN_MONTHLY = "monthly"
    const val BASE_PLAN_YEARLY = "yearly"

    fun mapProductToEntitlement(productId: String, basePlanId: String?): EntitlementProduct? {
        return when (productId) {
            PRODUCT_LIFETIME -> EntitlementProduct.LIFETIME
            PRODUCT_PLUS -> if (basePlanId == BASE_PLAN_YEARLY) EntitlementProduct.PLUS_YEARLY else EntitlementProduct.PLUS_MONTHLY
            PRODUCT_PRO -> if (basePlanId == BASE_PLAN_YEARLY) EntitlementProduct.PRO_YEARLY else EntitlementProduct.PRO_MONTHLY
            PRODUCT_ADDON_REMOVE_BRANDING -> if (basePlanId == BASE_PLAN_YEARLY) EntitlementProduct.REMOVE_BRANDING_YEARLY else EntitlementProduct.REMOVE_BRANDING_MONTHLY
            PRODUCT_ADDON_BUSINESS_SLOT -> if (basePlanId == BASE_PLAN_YEARLY) EntitlementProduct.ADDITIONAL_BUSINESS_SLOT_YEARLY else EntitlementProduct.ADDITIONAL_BUSINESS_SLOT_MONTHLY
            PRODUCT_ADDON_WHATSAPP -> if (basePlanId == BASE_PLAN_YEARLY) EntitlementProduct.WHATSAPP_AUTOSEND_YEARLY else EntitlementProduct.WHATSAPP_AUTOSEND_MONTHLY
            else -> null
        }
    }

    fun mapEntitlementToProduct(product: EntitlementProduct): Pair<String, String?> {
        return when (product) {
            EntitlementProduct.LIFETIME -> PRODUCT_LIFETIME to null
            EntitlementProduct.PLUS_MONTHLY -> PRODUCT_PLUS to BASE_PLAN_MONTHLY
            EntitlementProduct.PLUS_YEARLY -> PRODUCT_PLUS to BASE_PLAN_YEARLY
            EntitlementProduct.PRO_MONTHLY -> PRODUCT_PRO to BASE_PLAN_MONTHLY
            EntitlementProduct.PRO_YEARLY -> PRODUCT_PRO to BASE_PLAN_YEARLY
            EntitlementProduct.REMOVE_BRANDING_MONTHLY -> PRODUCT_ADDON_REMOVE_BRANDING to BASE_PLAN_MONTHLY
            EntitlementProduct.REMOVE_BRANDING_YEARLY -> PRODUCT_ADDON_REMOVE_BRANDING to BASE_PLAN_YEARLY
            EntitlementProduct.ADDITIONAL_BUSINESS_SLOT_MONTHLY -> PRODUCT_ADDON_BUSINESS_SLOT to BASE_PLAN_MONTHLY
            EntitlementProduct.ADDITIONAL_BUSINESS_SLOT_YEARLY -> PRODUCT_ADDON_BUSINESS_SLOT to BASE_PLAN_YEARLY
            EntitlementProduct.WHATSAPP_AUTOSEND_MONTHLY -> PRODUCT_ADDON_WHATSAPP to BASE_PLAN_MONTHLY
            EntitlementProduct.WHATSAPP_AUTOSEND_YEARLY -> PRODUCT_ADDON_WHATSAPP to BASE_PLAN_YEARLY
        }
    }
}
