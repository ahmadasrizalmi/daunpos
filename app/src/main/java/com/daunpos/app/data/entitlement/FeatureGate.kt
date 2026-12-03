package com.daunpos.app.data.entitlement

enum class MonetizedCapability {
    CORE_POS_OPERATIONS,
    AD_FREE_EXPERIENCE,
    NEW_FEATURE_UPDATES,
    REMOVE_BRANDING,
    ADDITIONAL_BUSINESS_SLOTS,
    WHATSAPP_AUTO_SEND
}

/**
 * Central feature policy. Existing POS essentials are deliberately never
 * gated by subscription status.
 */
object FeatureGate {
    fun allows(
        capability: MonetizedCapability,
        entitlements: EffectiveEntitlements
    ): Boolean = when (capability) {
        MonetizedCapability.CORE_POS_OPERATIONS -> true
        MonetizedCapability.AD_FREE_EXPERIENCE -> !entitlements.adsEnabled
        MonetizedCapability.NEW_FEATURE_UPDATES -> entitlements.newFeatureUpdatesEnabled
        MonetizedCapability.REMOVE_BRANDING -> entitlements.removeBrandingEnabled
        MonetizedCapability.ADDITIONAL_BUSINESS_SLOTS ->
            entitlements.additionalBusinessSlots > 0
        MonetizedCapability.WHATSAPP_AUTO_SEND -> entitlements.whatsAppAutoSendEnabled
    }
}
