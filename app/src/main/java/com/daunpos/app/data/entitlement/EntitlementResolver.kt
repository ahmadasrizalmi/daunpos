package com.daunpos.app.data.entitlement

object EntitlementResolver {

    /**
     * Resolves the highest valid base plan and eligible add-ons.
     * Paid grants are ignored until the snapshot has trusted verification.
     */
    fun resolve(
        snapshot: EntitlementSnapshot,
        nowEpochMillis: Long
    ): EffectiveEntitlements {
        val activeGrants = if (snapshot.isVerified) {
            snapshot.grants.filter { it.isEffectiveAt(nowEpochMillis) }
        } else {
            emptyList()
        }
        val activeProducts = activeGrants.map { it.product }.toSet()

        val hasPro = activeProducts.any {
            it == EntitlementProduct.PRO_MONTHLY || it == EntitlementProduct.PRO_YEARLY
        }
        val hasPlus = activeProducts.any {
            it == EntitlementProduct.PLUS_MONTHLY || it == EntitlementProduct.PLUS_YEARLY
        }
        val hasLifetime = EntitlementProduct.LIFETIME in activeProducts

        // Pro > Plus > Lifetime > Free. Lifetime remains a fallback after
        // a higher subscription expires or is revoked.
        val plan = when {
            hasPro -> DaunPosPlan.PRO
            hasPlus -> DaunPosPlan.PLUS
            hasLifetime -> DaunPosPlan.LIFETIME
            else -> DaunPosPlan.FREE
        }

        val additionalSlots = if (plan == DaunPosPlan.PRO) {
            activeGrants
                .filter {
                    it.product == EntitlementProduct.ADDITIONAL_BUSINESS_SLOT_MONTHLY ||
                        it.product == EntitlementProduct.ADDITIONAL_BUSINESS_SLOT_YEARLY
                }
                .sumOf { it.quantity.toLong() }
                .coerceAtMost(Int.MAX_VALUE.toLong())
                .toInt()
        } else {
            0
        }

        val removeBranding = plan == DaunPosPlan.PRO ||
            plan == DaunPosPlan.LIFETIME ||
            (plan == DaunPosPlan.PLUS && activeProducts.any {
                it == EntitlementProduct.REMOVE_BRANDING_MONTHLY ||
                    it == EntitlementProduct.REMOVE_BRANDING_YEARLY
            })

        return EffectiveEntitlements(
            plan = plan,
            additionalBusinessSlots = additionalSlots,
            removeBrandingEnabled = removeBranding,
            hasLifetimeLicense = hasLifetime,
            whatsAppAutoSendEnabled = plan != DaunPosPlan.FREE && activeProducts.any {
                it == EntitlementProduct.WHATSAPP_AUTOSEND_MONTHLY ||
                    it == EntitlementProduct.WHATSAPP_AUTOSEND_YEARLY
            }
        )
    }
}
