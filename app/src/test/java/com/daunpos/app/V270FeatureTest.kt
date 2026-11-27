package com.daunpos.app

import com.daunpos.app.data.OrderItem
import com.daunpos.app.data.PaymentMethod
import com.daunpos.app.data.PdfLinkAnnotator
import com.daunpos.app.data.ReportAnalytics
import com.daunpos.app.data.ServiceInvoice
import com.daunpos.app.data.StoreProfile
import com.daunpos.app.data.Transaction
import com.daunpos.app.data.entitlement.ReceiptBrandingPolicy
import com.daunpos.app.ui.receipt.ReceiptSharing
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.charset.StandardCharsets
import java.util.Calendar
import java.util.TimeZone

class V270FeatureTest {

    @Test
    fun normalizeWhatsAppNumber_handlesIndonesianFormats() {
        assertEquals("6281234567890", ReceiptSharing.normalizeWhatsAppNumber("0812-3456-7890"))
        assertEquals("6281234567890", ReceiptSharing.normalizeWhatsAppNumber("+62 812 3456 7890"))
        assertEquals("6281234567890", ReceiptSharing.normalizeWhatsAppNumber("81234567890"))
        assertNull(ReceiptSharing.normalizeWhatsAppNumber("0812"))
        assertNull(ReceiptSharing.normalizeWhatsAppNumber(""))
    }

    @Test
    fun buildCompanionMessage_greetsCustomerAndMentionsTotalAndStore() {
        val tx = Transaction(
            id = "INV-001",
            dateTime = 1700000000000L,
            items = listOf(OrderItem("P1", "Es Kopi Susu", 25000, 2, "☕")),
            subtotal = 50000,
            total = 50000,
            paymentMethod = PaymentMethod.QRIS,
            customerName = "Budi",
            customerPhone = "081234567890"
        )
        val store = StoreProfile(storeName = "Kopi Daun")
        val msg = ReceiptSharing.buildCompanionMessage(tx, store)

        assertTrue(msg.contains("Kak Budi"))
        assertTrue(msg.contains("50.000"))
        assertTrue(msg.contains("Kopi Daun"))
        assertTrue(msg.contains("INV-001"))
        assertTrue(msg.contains("PDF"))
    }

    @Test
    fun topSellingProducts_andCustomerInsights_andPeakHour_aggregateCorrectly() {
        val tz = TimeZone.getTimeZone("Asia/Jakarta")
        val noon = Calendar.getInstance(tz).apply {
            set(2026, Calendar.NOVEMBER, 24, 12, 30, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val afternoon = Calendar.getInstance(tz).apply {
            set(2026, Calendar.NOVEMBER, 24, 15, 10, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val tx1 = Transaction(
            id = "T1",
            dateTime = noon,
            items = listOf(
                OrderItem("P1", "Latte", 30000, 3, "☕", category = "Kopi"),
                OrderItem("P2", "Croissant", 20000, 1, "🥐", category = "Pastry")
            ),
            subtotal = 110000,
            total = 110000,
            paymentMethod = PaymentMethod.CASH,
            customerName = "Sinta",
            customerPhone = "081234567890",
            customerEmail = "sinta@mail.com"
        )
        val tx2 = Transaction(
            id = "T2",
            dateTime = noon + 60_000L,
            items = listOf(
                OrderItem("P2", "Croissant", 20000, 4, "🥐", category = "Pastry")
            ),
            subtotal = 80000,
            total = 80000,
            paymentMethod = PaymentMethod.QRIS,
            customerName = "Sinta",
            customerPhone = "+62 812-3456-7890"
        )
        val tx3 = Transaction(
            id = "T3",
            dateTime = afternoon,
            items = listOf(
                OrderItem("P1", "Latte", 30000, 1, "☕", category = "Kopi")
            ),
            subtotal = 30000,
            total = 30000,
            paymentMethod = PaymentMethod.TRANSFER,
            customerName = "Andi",
            customerPhone = "085611112222"
        )

        val top = ReportAnalytics.topSellingProducts(listOf(tx1, tx2, tx3), limit = 5)
        assertEquals(2, top.size)
        assertEquals("Croissant", top[0].name)
        assertEquals(5L, top[0].quantitySold)
        assertEquals("Latte", top[1].name)
        assertEquals(4L, top[1].quantitySold)

        val serviceInv = ServiceInvoice(
            id = "SVC-1",
            createdAt = afternoon,
            customerName = "Andi",
            customerPhone = "085611112222",
            customerEmail = "andi@mail.com",
            items = listOf(OrderItem("S1", "Cuci AC", 100000, 1, "✦")),
            subtotal = 100000,
            total = 100000
        )

        val customers = ReportAnalytics.customerInsights(listOf(tx1, tx2, tx3), listOf(serviceInv))
        assertEquals(2, customers.size)
        assertEquals("Sinta", customers[0].name)
        assertEquals(2, customers[0].visitCount)
        assertEquals(190000L, customers[0].totalSpent)
        assertEquals("sinta@mail.com", customers[0].email)
        assertEquals("Andi", customers[1].name)
        assertEquals(2, customers[1].visitCount)
        assertEquals(130000L, customers[1].totalSpent)

        val peak = ReportAnalytics.peakHour(listOf(tx1, tx2, tx3), tz)
        assertNotNull(peak)
        assertEquals(12, peak!!.hourOfDay)
        assertEquals(2, peak.transactionCount)
        assertEquals("12:00–13:00 (2 tx)", peak.label)
    }

    @Test
    fun pdfLinkAnnotator_appendsValidUriAnnotation() {
        val samplePdf = """
            %PDF-1.4
            1 0 obj
            << /Type /Catalog /Pages 2 0 R >>
            endobj
            2 0 obj
            << /Type /Pages /Kids [3 0 R] /Count 1 >>
            endobj
            3 0 obj
            << /Type /Page /Parent 2 0 R /MediaBox [0 0 420 595] >>
            endobj
            xref
            0 4
            0000000000 65535 f 
            0000000009 00000 n 
            0000000058 00000 n 
            0000000115 00000 n 
            trailer
            << /Size 4 /Root 1 0 R >>
            startxref
            188
            %%EOF
        """.trimIndent().toByteArray(StandardCharsets.ISO_8859_1)

        val annotated = PdfLinkAnnotator.addUriLink(
            pdfBytes = samplePdf,
            rectLeft = 30f,
            rectBottomPdf = 15f,
            rectRight = 250f,
            rectTopPdf = 30f,
            uri = ReceiptBrandingPolicy.BRANDING_URL
        )
        val text = String(annotated, StandardCharsets.ISO_8859_1)

        assertTrue(text.contains("/Subtype /Link"))
        assertTrue(text.contains("/URI (${ReceiptBrandingPolicy.BRANDING_URL})"))
        assertTrue(text.contains("/Annots [4 0 R]"))
        assertTrue(text.contains("/Size 5"))
        assertTrue(text.trimEnd().endsWith("%%EOF"))
    }
}
