package com.daunpos.app.data.entitlement

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PurchaseVerificationTest {

    private val verifier = StandardPurchaseVerifier()

    @Test
    fun validPurchaseTokenProducesVerifiedSnapshot() = runBlocking {
        val result = verifier.verify("valid_token_123", PlayBillingConfig.PRODUCT_PRO, "GPA.1234-5678")
        assertTrue(result.isValid)
        assertNotNull(result.snapshot)
        assertTrue(result.snapshot!!.isVerified)
        assertEquals(1, result.snapshot!!.grants.size)
        assertEquals(EntitlementProduct.PRO_MONTHLY, result.snapshot!!.grants[0].product)
    }

    @Test
    fun emptyTokenFailsVerification() = runBlocking {
        val result = verifier.verify("", PlayBillingConfig.PRODUCT_PRO, null)
        assertFalse(result.isValid)
        assertNull(result.snapshot)
        assertEquals("Purchase token tidak boleh kosong.", result.failureReason)
    }

    @Test
    fun unknownProductFailsVerification() = runBlocking {
        val result = verifier.verify("valid_token_123", "fake_product_id", null)
        assertFalse(result.isValid)
        assertNull(result.snapshot)
    }

    @Test
    fun lifetimePurchaseHasNoExpiryDate() = runBlocking {
        val result = verifier.verify("valid_token_123", PlayBillingConfig.PRODUCT_LIFETIME, null)
        assertTrue(result.isValid)
        assertNull(result.snapshot!!.grants[0].expiresAtEpochMillis)
    }
}
