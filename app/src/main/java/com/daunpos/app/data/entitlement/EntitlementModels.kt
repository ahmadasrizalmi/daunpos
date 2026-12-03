package com.daunpos.app.data.entitlement

/**
 * Product tiers approved for DaunPOS. Workspace counts are included quotas;
 * paid add-ons are resolved separately and never apply outside Pro.
 */
enum class DaunPosPlan(val includedWorkspaceCount: Int) {
    FREE(1),
    PLUS(1),
    PRO(3),
    LIFETIME(3)
}

/** Product identifiers are domain keys; Play Console IDs are configured later. */
enum class EntitlementProduct {
    PLUS_MONTHLY,
    PLUS_YEARLY,
    PRO_MONTHLY,
    PRO_YEARLY,
    LIFETIME,
    REMOVE_BRANDING_MONTHLY,
    REMOVE_BRANDING_YEARLY,
    ADDITIONAL_BUSINESS_SLOT_MONTHLY,
    ADDITIONAL_BUSINESS_SLOT_YEARLY,
    WHATSAPP_AUTOSEND_MONTHLY,
    WHATSAPP_AUTOSEND_YEARLY
}

/**
 * CANCELED_BUT_ACTIVE and GRACE_PERIOD retain access while the entitlement
 * remains valid. ACCOUNT_HOLD, pending, expired, refunded, and revoked do not.
 */
enum class EntitlementStatus {
    ACTIVE,
    CANCELED_BUT_ACTIVE,
    GRACE_PERIOD,
    ACCOUNT_HOLD,
    EXPIRED,
    REFUNDED,
    REVOKED,
    PENDING,
    UNKNOWN;

    internal fun grantsAccess(): Boolean =
        this == ACTIVE || this == CANCELED_BUT_ACTIVE || this == GRACE_PERIOD
}

data class EntitlementGrant(
    val product: EntitlementProduct,
    val status: EntitlementStatus,
    val quantity: Int = 1,
    val expiresAtEpochMillis: Long? = null
) {
    init {
        require(quantity > 0) { "Jumlah entitlement harus lebih dari nol." }
    }

    fun isEffectiveAt(nowEpochMillis: Long): Boolean {
        val notExpired = expiresAtEpochMillis?.let { it > nowEpochMillis } ?: true
        return status.grantsAccess() && notExpired
    }
}

/**
 * A paid grant is ignored unless the containing snapshot has been verified by
 * a trusted purchase-verification source. SharedPreferences flags are not proof
 * of purchase and must never be used to set isVerified.
 */
data class EntitlementSnapshot(
    val grants: List<EntitlementGrant> = emptyList(),
    val isVerified: Boolean = false,
    val verifiedAtEpochMillis: Long? = null
)

data class EffectiveEntitlements(
    val plan: DaunPosPlan = DaunPosPlan.FREE,
    val additionalBusinessSlots: Int = 0,
    val removeBrandingEnabled: Boolean = false,
    val hasLifetimeLicense: Boolean = false,
    /** Add-on kirim otomatis WhatsApp via server DaunPOS (API resmi Meta). BYOK server sendiri tetap gratis. */
    val whatsAppAutoSendEnabled: Boolean = false
) {
    val maxWorkspaces: Int
        get() = plan.includedWorkspaceCount +
            if (plan == DaunPosPlan.PRO) additionalBusinessSlots.coerceAtLeast(0) else 0

    val adsEnabled: Boolean
        get() = plan == DaunPosPlan.FREE

    val newFeatureUpdatesEnabled: Boolean
        get() = plan == DaunPosPlan.PLUS || plan == DaunPosPlan.PRO

    val brandingRequired: Boolean
        get() = !removeBrandingEnabled

    /** Core POS operations are available on every tier, including Free. */
    val corePosEnabled: Boolean
        get() = true
}
