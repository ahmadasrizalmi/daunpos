package com.daunpos.app.data.entitlement

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AddOnPolicyTest {

    @Test
    fun removeBrandingIsOnlyEligibleForPlus() {
        assertTrue(AddOnPolicy.isEligible(EntitlementProduct.REMOVE_BRANDING_MONTHLY, DaunPosPlan.PLUS))
        assertTrue(AddOnPolicy.isEligible(EntitlementProduct.REMOVE_BRANDING_YEARLY, DaunPosPlan.PLUS))

        assertFalse(AddOnPolicy.isEligible(EntitlementProduct.REMOVE_BRANDING_MONTHLY, DaunPosPlan.FREE))
        assertFalse(AddOnPolicy.isEligible(EntitlementProduct.REMOVE_BRANDING_MONTHLY, DaunPosPlan.PRO))
        assertFalse(AddOnPolicy.isEligible(EntitlementProduct.REMOVE_BRANDING_MONTHLY, DaunPosPlan.LIFETIME))
    }

    @Test
    fun additionalBusinessSlotIsOnlyEligibleForPro() {
        assertTrue(AddOnPolicy.isEligible(EntitlementProduct.ADDITIONAL_BUSINESS_SLOT_MONTHLY, DaunPosPlan.PRO))
        assertTrue(AddOnPolicy.isEligible(EntitlementProduct.ADDITIONAL_BUSINESS_SLOT_YEARLY, DaunPosPlan.PRO))

        assertFalse(AddOnPolicy.isEligible(EntitlementProduct.ADDITIONAL_BUSINESS_SLOT_MONTHLY, DaunPosPlan.FREE))
        assertFalse(AddOnPolicy.isEligible(EntitlementProduct.ADDITIONAL_BUSINESS_SLOT_MONTHLY, DaunPosPlan.PLUS))
        assertFalse(AddOnPolicy.isEligible(EntitlementProduct.ADDITIONAL_BUSINESS_SLOT_MONTHLY, DaunPosPlan.LIFETIME))
    }

    @Test
    fun whatsAppAutoSendIsEligibleForEveryPaidPlan() {
        assertTrue(AddOnPolicy.isEligible(EntitlementProduct.WHATSAPP_AUTOSEND_MONTHLY, DaunPosPlan.PLUS))
        assertTrue(AddOnPolicy.isEligible(EntitlementProduct.WHATSAPP_AUTOSEND_YEARLY, DaunPosPlan.PRO))
        assertTrue(AddOnPolicy.isEligible(EntitlementProduct.WHATSAPP_AUTOSEND_MONTHLY, DaunPosPlan.LIFETIME))
        assertFalse(AddOnPolicy.isEligible(EntitlementProduct.WHATSAPP_AUTOSEND_MONTHLY, DaunPosPlan.FREE))
    }

    @Test
    fun whatsAppAutoSendResolvesOnlyWithPaidPlanAndVerifiedGrant() {
        val now = 1_000L
        val withPlus = EntitlementSnapshot(
            grants = listOf(
                EntitlementGrant(EntitlementProduct.PLUS_MONTHLY, EntitlementStatus.ACTIVE),
                EntitlementGrant(EntitlementProduct.WHATSAPP_AUTOSEND_MONTHLY, EntitlementStatus.ACTIVE)
            ),
            isVerified = true
        )
        assertTrue(EntitlementResolver.resolve(withPlus, now).whatsAppAutoSendEnabled)

        val addOnOnly = EntitlementSnapshot(
            grants = listOf(EntitlementGrant(EntitlementProduct.WHATSAPP_AUTOSEND_MONTHLY, EntitlementStatus.ACTIVE)),
            isVerified = true
        )
        assertFalse(EntitlementResolver.resolve(addOnOnly, now).whatsAppAutoSendEnabled)

        assertFalse(EntitlementResolver.resolve(withPlus.copy(isVerified = false), now).whatsAppAutoSendEnabled)
    }

    @Test
    fun effectiveBusinessSlotQuotaExpandsOnlyForPro() {
        assertEquals(1, AddOnPolicy.effectiveBusinessSlotQuota(DaunPosPlan.FREE, 5))
        assertEquals(1, AddOnPolicy.effectiveBusinessSlotQuota(DaunPosPlan.PLUS, 5))
        assertEquals(3, AddOnPolicy.effectiveBusinessSlotQuota(DaunPosPlan.LIFETIME, 5))

        // Pro includes 3 workspaces base, plus add-on slots
        assertEquals(3, AddOnPolicy.effectiveBusinessSlotQuota(DaunPosPlan.PRO, 0))
        assertEquals(4, AddOnPolicy.effectiveBusinessSlotQuota(DaunPosPlan.PRO, 1))
        assertEquals(7, AddOnPolicy.effectiveBusinessSlotQuota(DaunPosPlan.PRO, 4))
    }
}
