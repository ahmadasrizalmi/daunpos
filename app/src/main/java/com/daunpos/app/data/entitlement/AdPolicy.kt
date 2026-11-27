package com.daunpos.app.data.entitlement

enum class AppScreenArea {
    DASHBOARD,
    CATALOG,
    PRODUCTS,
    SERVICES,
    TRANSACTION_HISTORY,
    REPORTS,
    STOCK,
    SETTINGS,

    // Strictly banned from displaying any ads
    CHECKOUT,
    QRIS_PAYMENT,
    PAYMENT_CONFIRMATION,
    NOTIFICATION_MATCHING,
    RECEIPT_PRINTING,
    INVOICE_SHARE_EXPORT
}

/**
 * Central policy for ad visibility and strict placement rules.
 */
object AdPolicy {

    private val BANNED_AREAS = setOf(
        AppScreenArea.CHECKOUT,
        AppScreenArea.QRIS_PAYMENT,
        AppScreenArea.PAYMENT_CONFIRMATION,
        AppScreenArea.NOTIFICATION_MATCHING,
        AppScreenArea.RECEIPT_PRINTING,
        AppScreenArea.INVOICE_SHARE_EXPORT
    )

    fun isAdPermitted(area: AppScreenArea, entitlements: EffectiveEntitlements): Boolean {
        // Paid tiers (Plus, Pro, Lifetime) are 100% ad-free
        if (!entitlements.adsEnabled) return false

        // Free tier: strictly prohibited on sensitive operational areas
        if (area in BANNED_AREAS) return false

        return true
    }
}
