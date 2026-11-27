package com.daunpos.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream

class ExportAcceptanceTest {

    @Test
    fun csvExport_containsUtf8BomAndCorrectHeaders() {
        val csv = Exporter.buildCsvString(emptyList())
        assertTrue("CSV harus diawali UTF-8 BOM untuk kompatibilitas Excel", csv.startsWith("\uFEFF"))

        val firstLine = csv.lines().first()
        assertTrue(firstLine.contains("\"ID\""))
        assertTrue(firstLine.contains("\"Waktu\""))
        assertTrue(firstLine.contains("\"Total\""))
        assertTrue(firstLine.contains("\"HPP\""))
        assertTrue(firstLine.contains("\"Profit Kotor\""))
        assertTrue(firstLine.contains("\"Item\""))
    }

    @Test
    fun csvExport_escapesQuotesAndNewlinesProperly() {
        val sampleItem = OrderItem(
            productId = "P1",
            name = "Kopi \"Spesial\" \n Daun",
            price = 15000,
            quantity = 2,
            emoji = "☕",
            costPrice = 8000
        )
        val sampleTx = Transaction(
            id = "TX-QUOTE-01",
            dateTime = 1700000000000L,
            items = listOf(sampleItem),
            subtotal = 30000,
            discount = 0,
            tax = 0,
            total = 30000,
            paymentMethod = PaymentMethod.QRIS,
            tableNumber = "Meja 1"
        )

        val csv = Exporter.buildCsvString(listOf(sampleTx))
        val dataLine = csv.lines().find { it.contains("TX-QUOTE-01") }
        assertTrue("Data line harus ditemukan", dataLine != null)

        // RFC 4180 escaping: double quotes escaped as ""
        assertTrue("Double quotes harus di-escape sebagai double quotes ganda", dataLine!!.contains("\"\"Spesial\"\""))
        // Newlines stripped
        assertTrue("Karakter newline harus diganti spasi", !dataLine.contains("\n Daun"))

        // HPP = 8000 * 2 = 16000
        assertTrue("HPP harus 16000", dataLine.contains("\"16000\""))
        // Gross Profit = 30000 - 16000 = 14000
        assertTrue("Profit kotor harus 14000", dataLine.contains("\"14000\""))
    }

    @Test
    fun csvExport_handlesMissingHppGracefully() {
        val sampleItem = OrderItem(
            productId = "P2",
            name = "Donat Kentang",
            price = 10000,
            quantity = 1,
            emoji = "🍩",
            costPrice = null // Missing HPP
        )
        val sampleTx = Transaction(
            id = "TX-NOHPP-01",
            dateTime = 1700000000000L,
            items = listOf(sampleItem),
            subtotal = 10000,
            discount = 0,
            tax = 0,
            total = 10000,
            paymentMethod = PaymentMethod.CASH
        )

        val csv = Exporter.buildCsvString(listOf(sampleTx))
        val dataLine = csv.lines().find { it.contains("TX-NOHPP-01") }
        assertTrue("Data line harus ditemukan", dataLine != null)
        // When cost price is null, HPP & profit fields are empty quoted strings
        assertTrue(dataLine!!.contains(",\"\",\"\""))
    }

    @Test
    fun safCopy_transfersLargeDataLosslessly() {
        val testData = ByteArray(128 * 1024) { (it % 256).toByte() }
        val input = ByteArrayInputStream(testData)
        val output = ByteArrayOutputStream()

        ExportFileWriter.copy(input, output)
        val result = output.toByteArray()

        assertEquals(testData.size, result.size)
        for (i in testData.indices) {
            assertEquals("Byte pada indeks $i harus sama", testData[i], result[i])
        }
    }
}
