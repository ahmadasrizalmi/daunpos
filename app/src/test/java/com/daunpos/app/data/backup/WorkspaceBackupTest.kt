package com.daunpos.app.data.backup

import com.daunpos.app.data.BusinessCategory
import com.daunpos.app.data.BusinessWorkspace
import com.daunpos.app.data.local.ProductEntity
import com.daunpos.app.data.local.ServiceOrderEntity
import com.daunpos.app.data.local.ServicePaymentEntity
import com.daunpos.app.data.local.ShiftEntity
import com.daunpos.app.data.local.StoreProfileEntity
import com.daunpos.app.data.local.StoreStaffEntity
import com.daunpos.app.data.local.TransactionEntity
import com.daunpos.app.data.local.UserEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class WorkspaceBackupTest {

    private val sampleWorkspace = BusinessWorkspace(
        id = "ws-fnb-01",
        storeName = "Kopi Daun Juanda",
        businessCategory = BusinessCategory.FNB,
        createdAt = 1700000000000L
    )

    private val sampleProfile = StoreProfileEntity(
        id = 1,
        storeName = "Kopi Daun Juanda",
        businessType = "FNB",
        address = "Jl. Juanda No. 12",
        phoneNumber = "08123456789",
        logoUri = "content://media/logo.png",
        taxPercentage = 11,
        staticQrisRaw = "000201010211...",
        merchantNmid = "ID10203040",
        isMultiUserEnabled = true,
        isAutoVerificationEnabled = true,
        isOnboardingCompleted = true,
        bankName = "BCA",
        bankAccountNumber = "1234567890",
        bankAccountHolder = "Kopi Daun",
        receiptPaperWidth = 80,
        receiptAutoPrint = true,
        receiptShowLogo = true,
        receiptTaxPercentage = 11,
        receiptHeaderLinesJson = "[\"Kopi Daun Juanda\", \"Spesialis Kopi Nusantara\"]",
        receiptFooterText = "Matur Nuwun!"
    )

    private val sampleProduct = ProductEntity(
        id = "PROD-001",
        name = "Es Kopi Susu Aren",
        category = "Minuman Dingin",
        price = 18000,
        costPrice = 9000,
        available = true,
        stock = 50,
        barcodeSku = "EKS-01",
        durationMinutes = 0,
        emoji = "☕",
        colorHex = 0xFF6FC08DL,
        imageUrl = "file:///storage/prod.jpg",
        description = "Kopi susu gula aren segar",
        unitLabel = "cup"
    )

    private val sampleTransaction = TransactionEntity(
        id = "TX-20261123-001",
        dateTime = 1700005000000L,
        itemsJson = "[{\"id\":\"PROD-001\",\"name\":\"Es Kopi Susu Aren\",\"price\":18000,\"qty\":2}]",
        subtotal = 36000,
        discount = 0,
        tax = 3960,
        total = 39960,
        paymentMethod = "QRIS",
        cashReceived = null,
        change = null,
        status = "SUCCESS",
        note = "Less sugar",
        tableNumber = "Meja 03"
    )

    private val sampleShift = ShiftEntity(
        id = "SHIFT-001",
        cashierName = "Budi Kasir",
        startTime = 1700000000000L,
        endTime = 1700030000000L,
        startCash = 100000,
        endCash = 450000,
        totalCashSales = 350000,
        totalQrisSales = 200000,
        totalTransferSales = 50000,
        totalTransactions = 15,
        status = "CLOSED"
    )

    private val sampleStaff = StoreStaffEntity(
        id = "STAFF-01",
        name = "Budi",
        role = "CASHIER",
        pinSalt = "salt123",
        pinHash = "hash123",
        isActive = true
    )

    private val sampleUser = UserEntity(
        username = "admin",
        pinHash = "hashAdmin",
        pinSalt = "saltAdmin",
        role = "OWNER"
    )

    private val sampleOrder = ServiceOrderEntity(
        id = "SRV-001",
        createdAt = 1700001000000L,
        customerName = "Pak Doni",
        customerPhone = "08198765432",
        itemsJson = "[{\"name\":\"Ganti Oli\",\"price\":50000,\"qty\":1}]",
        subtotal = 50000,
        discount = 0,
        tax = 0,
        total = 50000,
        note = "Motor Beat hitam",
        workStatus = "PROGRESS"
    )

    private val samplePayment = ServicePaymentEntity(
        id = "PAY-001",
        invoiceId = "SRV-001",
        paidAt = 1700002000000L,
        amount = 25000,
        paymentMethod = "CASH",
        paymentKind = "DOWN_PAYMENT",
        cashReceived = 50000,
        changeAmount = 25000,
        note = "DP 50%"
    )

    @Test
    fun singleWorkspaceRoundTrip_preservesAllEntityFields() {
        val payload = WorkspaceBackupPayload(
            workspace = sampleWorkspace,
            profile = sampleProfile,
            products = listOf(sampleProduct),
            transactions = listOf(sampleTransaction),
            shifts = listOf(sampleShift),
            staff = listOf(sampleStaff),
            users = listOf(sampleUser),
            serviceOrders = listOf(sampleOrder),
            servicePayments = listOf(samplePayment)
        )

        val json = WorkspaceBackupManager.encodeWorkspacePayload(payload)
        assertTrue(json.contains(WorkspaceBackupManager.MAGIC_HEADER_SINGLE))

        val restored = WorkspaceBackupManager.decodeWorkspacePayload(json)

        // Verify Workspace metadata
        assertEquals("ws-fnb-01", restored.workspace.id)
        assertEquals("Kopi Daun Juanda", restored.workspace.storeName)
        assertEquals(BusinessCategory.FNB, restored.workspace.businessCategory)

        // Verify Profile
        assertNotNull(restored.profile)
        assertEquals(sampleProfile.storeName, restored.profile!!.storeName)
        assertEquals(sampleProfile.bankName, restored.profile!!.bankName)
        assertEquals(sampleProfile.bankAccountNumber, restored.profile!!.bankAccountNumber)
        assertEquals(sampleProfile.receiptPaperWidth, restored.profile!!.receiptPaperWidth)
        assertEquals(sampleProfile.receiptFooterText, restored.profile!!.receiptFooterText)

        // Verify Products
        assertEquals(1, restored.products.size)
        val p = restored.products[0]
        assertEquals(sampleProduct.id, p.id)
        assertEquals(sampleProduct.name, p.name)
        assertEquals(sampleProduct.price, p.price)
        assertEquals(sampleProduct.costPrice, p.costPrice)
        assertEquals(sampleProduct.unitLabel, p.unitLabel)

        // Verify Transactions
        assertEquals(1, restored.transactions.size)
        val tx = restored.transactions[0]
        assertEquals(sampleTransaction.id, tx.id)
        assertEquals(sampleTransaction.total, tx.total)
        assertEquals(sampleTransaction.paymentMethod, tx.paymentMethod)
        assertEquals(sampleTransaction.tableNumber, tx.tableNumber)

        // Verify Shifts
        assertEquals(1, restored.shifts.size)
        assertEquals(sampleShift.cashierName, restored.shifts[0].cashierName)
        assertEquals(sampleShift.status, restored.shifts[0].status)

        // Verify Staff & Users
        assertEquals(1, restored.staff.size)
        assertEquals(sampleStaff.name, restored.staff[0].name)
        assertEquals(1, restored.users.size)
        assertEquals(sampleUser.username, restored.users[0].username)

        // Verify Service Orders & Payments
        assertEquals(1, restored.serviceOrders.size)
        assertEquals(sampleOrder.customerName, restored.serviceOrders[0].customerName)
        assertEquals(1, restored.servicePayments.size)
        assertEquals(samplePayment.amount, restored.servicePayments[0].amount)
    }

    @Test
    fun bundleRoundTrip_preservesMultipleWorkspaces() {
        val payload1 = WorkspaceBackupPayload(
            workspace = sampleWorkspace,
            profile = sampleProfile,
            products = listOf(sampleProduct)
        )
        val wsRetail = BusinessWorkspace(
            id = "ws-retail-02",
            storeName = "Toko Kelontong Berkah",
            businessCategory = BusinessCategory.RETAIL,
            createdAt = 1700010000000L
        )
        val payload2 = WorkspaceBackupPayload(
            workspace = wsRetail,
            profile = sampleProfile.copy(storeName = "Toko Kelontong Berkah", businessType = "RETAIL"),
            products = emptyList()
        )

        val bundleJson = WorkspaceBackupManager.encodeBundlePayload(listOf(payload1, payload2))
        assertTrue(bundleJson.contains(WorkspaceBackupManager.MAGIC_HEADER_BUNDLE))

        val restoredBundle = WorkspaceBackupManager.decodeBundlePayload(bundleJson)
        assertEquals(2, restoredBundle.size)
        assertEquals("ws-fnb-01", restoredBundle[0].workspace.id)
        assertEquals("Kopi Daun Juanda", restoredBundle[0].workspace.storeName)
        assertEquals("ws-retail-02", restoredBundle[1].workspace.id)
        assertEquals("Toko Kelontong Berkah", restoredBundle[1].workspace.storeName)
        assertEquals(BusinessCategory.RETAIL, restoredBundle[1].workspace.businessCategory)
    }

    @Test
    fun invalidMagicHeader_throwsIllegalArgumentException() {
        val badJson = "{\"magic\":\"CORRUPTED_HEADER\",\"version\":1}"
        try {
            WorkspaceBackupManager.decodeWorkspacePayload(badJson)
            fail("Harus melempar IllegalArgumentException ketika header tidak cocok")
        } catch (e: IllegalArgumentException) {
            assertTrue(e.message?.contains("Format file cadangan tidak valid") == true)
        }
    }
}
