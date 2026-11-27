package com.daunpos.app

import com.daunpos.app.data.OrderItem
import com.daunpos.app.data.PaymentMethod
import com.daunpos.app.data.ReportAnalytics
import com.daunpos.app.data.Transaction
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Memastikan laporan per kategori dihitung dari snapshot kategori pada OrderItem,
 * sehingga membuat/mengubah kategori master di kemudian hari tidak mencampur
 * data laporan historis.
 */
class CategorySalesReportTest {

    private fun tx(id: String, vararg items: OrderItem) = Transaction(
        id = id,
        dateTime = System.currentTimeMillis(),
        items = items.toList(),
        subtotal = items.sumOf { it.price * it.quantity },
        total = items.sumOf { it.price * it.quantity },
        paymentMethod = PaymentMethod.CASH,
        status = "SUKSES"
    )

    private fun item(name: String, category: String, price: Int, qty: Int = 1) = OrderItem(
        productId = "P-$name",
        name = name,
        price = price,
        quantity = qty,
        emoji = "☕",
        category = category
    )

    @Test
    fun `salesByCategory menjumlahkan penjualan dari snapshot kategori item`() {
        val transactions = listOf(
            tx(
                "T1",
                item("Kopi Susu", "Kopi", 20000, 2),
                item("Nasi Goreng", "Makanan Berat", 25000)
            ),
            tx(
                "T2",
                item("Es Teh", "Non-Kopi", 8000, 3)
            )
        )

        val rows = ReportAnalytics.salesByCategory(transactions)

        assertEquals(3, rows.size)
        val kopi = rows.first { it.category == "Kopi" }
        assertEquals(40000L, kopi.amount)
        assertEquals(2L, kopi.itemSold)
        val nonKopi = rows.first { it.category == "Non-Kopi" }
        assertEquals(24000L, nonKopi.amount)
        val makanan = rows.first { it.category == "Makanan Berat" }
        assertEquals(25000L, makanan.amount)
    }

    @Test
    fun `kategori item lama tetap terpisah walau master kategori berubah`() {
        // Transaksi lama dengan snapshot kategori "Kopi"
        val oldTx = tx("T1", item("Kopi Tubruk", "Kopi", 15000))
        // Simulasi: kategori master diubah menjadi "Kopi & Non-Kopi",
        // transaksi baru menggunakan kategori baru.
        val newTx = tx("T2", item("Kopi Tubruk", "Kopi & Non-Kopi", 15000))

        val rows = ReportAnalytics.salesByCategory(listOf(oldTx, newTx))

        assertEquals(2, rows.size)
        assertTrue(rows.any { it.category == "Kopi" && it.amount == 15000L })
        assertTrue(rows.any { it.category == "Kopi & Non-Kopi" && it.amount == 15000L })
    }

    @Test
    fun `transaksi batal dan item tanpa kategori tidak merusak laporan`() {
        val cancelled = tx("T0", item("Kopi", "Kopi", 10000))
            .copy(status = "BATAL")
        val noCategory = tx(
            "T1",
            item("Tanpa Kategori", "", 5000).copy(category = "")
        )

        val rows = ReportAnalytics.salesByCategory(listOf(cancelled, noCategory))

        assertEquals(1, rows.size)
        assertEquals("Tanpa kategori", rows.first().category)
        assertEquals(5000L, rows.first().amount)
    }
}
