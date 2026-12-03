package com.daunpos.app.data.entitlement

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EntitlementPolicyTest {
    private val now = 1_800_000_000_000L

    private fun grant(
        product: EntitlementProduct,
        status: EntitlementStatus = EntitlementStatus.ACTIVE,
        quantity: Int = 1,
        expiresAt: Long? = null
    ) = EntitlementGrant(product, status, quantity, expiresAt)

    @Test fun unverifiedSnapshotAlwaysFallsBackToFree() {
        val result = EntitlementResolver.resolve(
            EntitlementSnapshot(
                grants = listOf(grant(EntitlementProduct.PRO_MONTHLY)),
                isVerified = false
            ),
            now
        )
        assertEquals(DaunPosPlan.FREE, result.plan)
        assertEquals(1, result.maxWorkspaces)
        assertTrue(result.adsEnabled)
        assertTrue(result.brandingRequired)
    }

    @Test fun planPriorityIsProThenPlusThenLifetimeThenFree() {
        val all = EntitlementSnapshot(
            listOf(
                grant(EntitlementProduct.LIFETIME),
                grant(EntitlementProduct.PLUS_MONTHLY),
                grant(EntitlementProduct.PRO_YEARLY)
            ),
            isVerified = true
        )
        assertEquals(DaunPosPlan.PRO, EntitlementResolver.resolve(all, now).plan)
        val plus = all.copy(grants = all.grants.filter { it.product != EntitlementProduct.PRO_YEARLY })
        assertEquals(DaunPosPlan.PLUS, EntitlementResolver.resolve(plus, now).plan)
        val lifetime = plus.copy(grants = plus.grants.filter { it.product == EntitlementProduct.LIFETIME })
        assertEquals(DaunPosPlan.LIFETIME, EntitlementResolver.resolve(lifetime, now).plan)
    }

    @Test fun canceledButActiveAndGracePeriodKeepAccessUntilExpiry() {
        val snapshot = EntitlementSnapshot(
            listOf(
                grant(EntitlementProduct.PLUS_MONTHLY, EntitlementStatus.CANCELED_BUT_ACTIVE),
                grant(EntitlementProduct.PRO_YEARLY, EntitlementStatus.GRACE_PERIOD, expiresAt = now + 1)
            ),
            isVerified = true
        )
        assertEquals(DaunPosPlan.PRO, EntitlementResolver.resolve(snapshot, now).plan)
        assertEquals(DaunPosPlan.PLUS, EntitlementResolver.resolve(snapshot, now + 2).plan)
    }

    @Test fun accountHoldRefundAndRevokedDoNotGrantAccess() {
        listOf(
            EntitlementStatus.ACCOUNT_HOLD,
            EntitlementStatus.REFUNDED,
            EntitlementStatus.REVOKED,
            EntitlementStatus.EXPIRED,
            EntitlementStatus.PENDING,
            EntitlementStatus.UNKNOWN
        ).forEach { status ->
            val result = EntitlementResolver.resolve(
                EntitlementSnapshot(listOf(grant(EntitlementProduct.PRO_MONTHLY, status)), true),
                now
            )
            assertEquals(status.name, DaunPosPlan.FREE, result.plan)
        }
    }

    @Test fun lifetimeRemainsFallbackWhenSubscriptionExpires() {
        val snapshot = EntitlementSnapshot(
            listOf(
                grant(EntitlementProduct.LIFETIME),
                grant(EntitlementProduct.PRO_MONTHLY, expiresAt = now - 1)
            ),
            true
        )
        val result = EntitlementResolver.resolve(snapshot, now)
        assertEquals(DaunPosPlan.LIFETIME, result.plan)
        assertTrue(result.hasLifetimeLicense)
    }

    @Test fun addOnsOnlyApplyToEligibleBasePlan() {
        val plus = EntitlementSnapshot(
            listOf(
                grant(EntitlementProduct.PLUS_MONTHLY),
                grant(EntitlementProduct.REMOVE_BRANDING_YEARLY)
            ),
            true
        )
        val plusResult = EntitlementResolver.resolve(plus, now)
        assertTrue(plusResult.removeBrandingEnabled)
        assertEquals(1, plusResult.maxWorkspaces)

        val pro = EntitlementSnapshot(
            listOf(
                grant(EntitlementProduct.PRO_MONTHLY),
                grant(EntitlementProduct.REMOVE_BRANDING_MONTHLY),
                grant(EntitlementProduct.ADDITIONAL_BUSINESS_SLOT_YEARLY, quantity = 2)
            ),
            true
        )
        val proResult = EntitlementResolver.resolve(pro, now)
        assertTrue(proResult.removeBrandingEnabled)
        assertEquals(5, proResult.maxWorkspaces)

        val lifetime = EntitlementSnapshot(
            listOf(grant(EntitlementProduct.LIFETIME), grant(EntitlementProduct.ADDITIONAL_BUSINESS_SLOT_MONTHLY)),
            true
        )
        assertEquals(3, EntitlementResolver.resolve(lifetime, now).maxWorkspaces)
    }

    @Test fun corePosAlwaysAvailableButPremiumGatesFollowPlan() {
        val free = EffectiveEntitlements()
        assertTrue(FeatureGate.allows(MonetizedCapability.CORE_POS_OPERATIONS, free))
        assertFalse(FeatureGate.allows(MonetizedCapability.AD_FREE_EXPERIENCE, free))
        assertFalse(FeatureGate.allows(MonetizedCapability.NEW_FEATURE_UPDATES, free))

        val pro = EntitlementResolver.resolve(
            EntitlementSnapshot(listOf(grant(EntitlementProduct.PRO_MONTHLY)), true),
            now
        )
        assertTrue(FeatureGate.allows(MonetizedCapability.CORE_POS_OPERATIONS, pro))
        assertTrue(FeatureGate.allows(MonetizedCapability.AD_FREE_EXPERIENCE, pro))
        assertTrue(FeatureGate.allows(MonetizedCapability.NEW_FEATURE_UPDATES, pro))
    }

    @Test fun workspaceQuotaRetainsSelectedWorkspaceAndNeverDeletesData() {
        val pro = EntitlementResolver.resolve(
            EntitlementSnapshot(listOf(grant(EntitlementProduct.PRO_MONTHLY)), true),
            now
        )
        val proDecision = WorkspaceQuotaPolicy.evaluate(listOf("a", "b", "c", "d"), "c", pro)
        assertEquals(setOf("a", "b", "c"), proDecision.writableWorkspaceIds)
        assertEquals(setOf("d"), proDecision.readOnlyWorkspaceIds)
        assertEquals("c", proDecision.selectedWorkspaceId)

        val freeDecision = WorkspaceQuotaPolicy.evaluate(
            listOf("a", "b", "c"),
            "b",
            EffectiveEntitlements()
        )
        assertEquals(setOf("b"), freeDecision.writableWorkspaceIds)
        assertEquals(setOf("a", "c"), freeDecision.readOnlyWorkspaceIds)
        assertEquals("b", freeDecision.selectedWorkspaceId)
        assertNull(WorkspaceQuotaPolicy.evaluate(emptyList(), null, pro).selectedWorkspaceId)
    }

    @Test fun brandingIsFooterOnlyAndPreservesMerchantFooter() {
        val free = ReceiptBrandingPolicy.footerLines(listOf("Terima kasih"), EffectiveEntitlements())
        assertEquals(listOf("Terima kasih", "Powered by DaunPOS"), free)

        val pro = EntitlementResolver.resolve(
            EntitlementSnapshot(listOf(grant(EntitlementProduct.PRO_MONTHLY)), true),
            now
        )
        assertEquals(listOf("Terima kasih"), ReceiptBrandingPolicy.footerLines(listOf("Terima kasih"), pro))
    }
}
