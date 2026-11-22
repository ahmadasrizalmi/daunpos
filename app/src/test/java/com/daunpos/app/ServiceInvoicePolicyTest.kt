package com.daunpos.app

import com.daunpos.app.data.ServiceInvoicePolicy
import com.daunpos.app.data.ServicePaymentKind
import com.daunpos.app.data.ServiceWorkStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ServiceInvoicePolicyTest {
    @Test
    fun flexibleInitialPaymentAllowsNoDpPartialAndFullPayment() {
        assertEquals(0, ServiceInvoicePolicy.normalizeInitialPayment(0, 2_000_000))
        assertEquals(600_000, ServiceInvoicePolicy.normalizeInitialPayment(600_000, 2_000_000))
        assertEquals(2_000_000, ServiceInvoicePolicy.normalizeInitialPayment(2_000_000, 2_000_000))
    }

    @Test(expected = IllegalArgumentException::class)
    fun initialPaymentCannotExceedInvoiceTotal() {
        ServiceInvoicePolicy.normalizeInitialPayment(2_000_001, 2_000_000)
    }

    @Test
    fun installmentKindIsDerivedFromRunningBalance() {
        assertEquals(ServicePaymentKind.DP, ServiceInvoicePolicy.paymentKind(0, 300_000, 1_000_000))
        assertEquals(ServicePaymentKind.INSTALLMENT, ServiceInvoicePolicy.paymentKind(300_000, 200_000, 1_000_000))
        assertEquals(ServicePaymentKind.SETTLEMENT, ServiceInvoicePolicy.paymentKind(500_000, 500_000, 1_000_000))
    }

    @Test
    fun remainingBalanceCannotBecomeNegative() {
        assertEquals(700_000, ServiceInvoicePolicy.remaining(1_000_000, 300_000))
        assertEquals(0, ServiceInvoicePolicy.remaining(1_000_000, 1_000_000))
    }

    @Test
    fun workStatusFollowsOperationalLifecycleWithoutBooking() {
        assertTrue(ServiceInvoicePolicy.canMoveStatus(ServiceWorkStatus.WAITING, ServiceWorkStatus.IN_PROGRESS))
        assertTrue(ServiceInvoicePolicy.canMoveStatus(ServiceWorkStatus.IN_PROGRESS, ServiceWorkStatus.COMPLETED))
        assertTrue(ServiceInvoicePolicy.canMoveStatus(ServiceWorkStatus.WAITING, ServiceWorkStatus.CANCELLED))
        assertFalse(ServiceInvoicePolicy.canMoveStatus(ServiceWorkStatus.COMPLETED, ServiceWorkStatus.IN_PROGRESS))
        assertFalse(ServiceInvoicePolicy.canMoveStatus(ServiceWorkStatus.CANCELLED, ServiceWorkStatus.WAITING))
    }
}
