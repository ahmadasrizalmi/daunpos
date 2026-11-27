package com.daunpos.app.data.entitlement

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AdPolicyTest {

    @Test
    fun sensitiveCheckoutAndPaymentAreasAreStrictlyBannedFromAdsOnAllTiers() {
        val freeEntitlements = EffectiveEntitlements(plan = DaunPosPlan.FREE)

        assertFalse(AdPolicy.isAdPermitted(AppScreenArea.CHECKOUT, freeEntitlements))
        assertFalse(AdPolicy.isAdPermitted(AppScreenArea.QRIS_PAYMENT, freeEntitlements))
        assertFalse(AdPolicy.isAdPermitted(AppScreenArea.PAYMENT_CONFIRMATION, freeEntitlements))
        assertFalse(AdPolicy.isAdPermitted(AppScreenArea.NOTIFICATION_MATCHING, freeEntitlements))
        assertFalse(AdPolicy.isAdPermitted(AppScreenArea.RECEIPT_PRINTING, freeEntitlements))
        assertFalse(AdPolicy.isAdPermitted(AppScreenArea.INVOICE_SHARE_EXPORT, freeEntitlements))
    }

    @Test
    fun permittedAreasShowAdsOnFreeTierOnly() {
        val freeEntitlements = EffectiveEntitlements(plan = DaunPosPlan.FREE)

        assertTrue(AdPolicy.isAdPermitted(AppScreenArea.DASHBOARD, freeEntitlements))
        assertTrue(AdPolicy.isAdPermitted(AppScreenArea.CATALOG, freeEntitlements))
        assertTrue(AdPolicy.isAdPermitted(AppScreenArea.PRODUCTS, freeEntitlements))
        assertTrue(AdPolicy.isAdPermitted(AppScreenArea.SERVICES, freeEntitlements))
        assertTrue(AdPolicy.isAdPermitted(AppScreenArea.TRANSACTION_HISTORY, freeEntitlements))
        assertTrue(AdPolicy.isAdPermitted(AppScreenArea.REPORTS, freeEntitlements))
        assertTrue(AdPolicy.isAdPermitted(AppScreenArea.STOCK, freeEntitlements))
        assertTrue(AdPolicy.isAdPermitted(AppScreenArea.SETTINGS, freeEntitlements))
    }

    @Test
    fun paidTiersAreCompletelyAdFreeEverywhere() {
        val paidTiers = listOf(
            EffectiveEntitlements(plan = DaunPosPlan.PLUS),
            EffectiveEntitlements(plan = DaunPosPlan.PRO),
            EffectiveEntitlements(plan = DaunPosPlan.LIFETIME)
        )

        for (entitlements in paidTiers) {
            for (area in AppScreenArea.values()) {
                assertFalse("Area $area must be ad-free for ${entitlements.plan}", AdPolicy.isAdPermitted(area, entitlements))
            }
        }
    }
}
