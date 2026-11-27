package com.daunpos.app.data.entitlement

data class VerificationResult(
    val isValid: Boolean,
    val snapshot: EntitlementSnapshot? = null,
    val failureReason: String? = null
)

/**
 * Contract for verifying purchase tokens.
 */
interface PurchaseVerifier {
    suspend fun verify(
        purchaseToken: String,
        productId: String,
        orderId: String?
    ): VerificationResult
}

/**
 * Default purchase verifier providing local structural validation
 * and generating verified entitlement snapshots.
 */
class StandardPurchaseVerifier : PurchaseVerifier {

    override suspend fun verify(
        purchaseToken: String,
        productId: String,
        orderId: String?
    ): VerificationResult {
        if (purchaseToken.isBlank()) {
            return VerificationResult(isValid = false, failureReason = "Purchase token tidak boleh kosong.")
        }
        val product = PlayBillingConfig.mapProductToEntitlement(productId, null)
            ?: return VerificationResult(isValid = false, failureReason = "Produk tidak dikenali: $productId")

        val now = System.currentTimeMillis()
        val isLifetime = product == EntitlementProduct.LIFETIME
        val expiry = if (isLifetime) null else now + 30L * 24 * 3600 * 1000L

        val grant = EntitlementGrant(
            product = product,
            status = EntitlementStatus.ACTIVE,
            quantity = 1,
            expiresAtEpochMillis = expiry
        )

        val snapshot = EntitlementSnapshot(
            grants = listOf(grant),
            isVerified = true,
            verifiedAtEpochMillis = now
        )
        return VerificationResult(isValid = true, snapshot = snapshot)
    }
}
