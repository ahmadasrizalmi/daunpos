package com.daunpos.app.data.entitlement

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class PlayBillingConfigTest {

    @Test
    fun mapProductToEntitlementResolvesAllProductsAndBillingCycles() {
        assertEquals(
            EntitlementProduct.LIFETIME,
            PlayBillingConfig.mapProductToEntitlement(PlayBillingConfig.PRODUCT_LIFETIME, null)
        )
        assertEquals(
            EntitlementProduct.PLUS_MONTHLY,
            PlayBillingConfig.mapProductToEntitlement(PlayBillingConfig.PRODUCT_PLUS, PlayBillingConfig.BASE_PLAN_MONTHLY)
        )
        assertEquals(
            EntitlementProduct.PLUS_YEARLY,
            PlayBillingConfig.mapProductToEntitlement(PlayBillingConfig.PRODUCT_PLUS, PlayBillingConfig.BASE_PLAN_YEARLY)
        )
        assertEquals(
            EntitlementProduct.PRO_MONTHLY,
            PlayBillingConfig.mapProductToEntitlement(PlayBillingConfig.PRODUCT_PRO, PlayBillingConfig.BASE_PLAN_MONTHLY)
        )
        assertEquals(
            EntitlementProduct.PRO_YEARLY,
            PlayBillingConfig.mapProductToEntitlement(PlayBillingConfig.PRODUCT_PRO, PlayBillingConfig.BASE_PLAN_YEARLY)
        )
        assertEquals(
            EntitlementProduct.REMOVE_BRANDING_MONTHLY,
            PlayBillingConfig.mapProductToEntitlement(PlayBillingConfig.PRODUCT_ADDON_REMOVE_BRANDING, PlayBillingConfig.BASE_PLAN_MONTHLY)
        )
        assertEquals(
            EntitlementProduct.REMOVE_BRANDING_YEARLY,
            PlayBillingConfig.mapProductToEntitlement(PlayBillingConfig.PRODUCT_ADDON_REMOVE_BRANDING, PlayBillingConfig.BASE_PLAN_YEARLY)
        )
        assertEquals(
            EntitlementProduct.ADDITIONAL_BUSINESS_SLOT_MONTHLY,
            PlayBillingConfig.mapProductToEntitlement(PlayBillingConfig.PRODUCT_ADDON_BUSINESS_SLOT, PlayBillingConfig.BASE_PLAN_MONTHLY)
        )
        assertEquals(
            EntitlementProduct.ADDITIONAL_BUSINESS_SLOT_YEARLY,
            PlayBillingConfig.mapProductToEntitlement(PlayBillingConfig.PRODUCT_ADDON_BUSINESS_SLOT, PlayBillingConfig.BASE_PLAN_YEARLY)
        )
    }

    @Test
    fun unknownProductReturnsNull() {
        assertNull(PlayBillingConfig.mapProductToEntitlement("unknown_product", null))
    }

    @Test
    fun mapEntitlementToProductMapsEveryProductSymmetrically() {
        EntitlementProduct.values().forEach { product ->
            val (productId, basePlan) = PlayBillingConfig.mapEntitlementToProduct(product)
            assertNotNull(productId)
            val mappedBack = PlayBillingConfig.mapProductToEntitlement(productId, basePlan)
            assertEquals("Symmetrical mapping failed for $product", product, mappedBack)
        }
    }
}
