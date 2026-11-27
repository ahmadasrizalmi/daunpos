package com.daunpos.app

import com.daunpos.app.data.Product
import com.daunpos.app.data.barcode.BarcodeFormatOption
import com.daunpos.app.data.barcode.BarcodeGenerator
import com.daunpos.app.data.barcode.BarcodeLabelItem
import com.daunpos.app.data.barcode.BarcodeLabelPdf
import com.daunpos.app.data.barcode.StickerPaperPreset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class V210BarcodeSprint3Test {

    @Test
    fun ean13CheckDigitAndValidation_matchesStandardProducts() {
        // Real Indonesian EAN-13 (Indomie Goreng: 8992761136024)
        assertEquals('4', BarcodeGenerator.computeEan13CheckDigit("899276113602"))
        assertTrue(BarcodeGenerator.isValidEan13("8992761136024"))
        assertFalse(BarcodeGenerator.isValidEan13("8992761136025"))
        assertFalse(BarcodeGenerator.isValidEan13("DP-000142"))
    }

    @Test
    fun nextCode_code128_avoidsCollisionsAndIncrements() {
        val first = BarcodeGenerator.nextCode(
            existingCodes = emptyList(),
            format = BarcodeFormatOption.CODE_128,
            prefix = "DP-"
        )
        assertEquals("DP-000001", first)

        val next = BarcodeGenerator.nextCode(
            existingCodes = listOf("DP-000001", "DP-000005", "8992761136024"),
            format = BarcodeFormatOption.CODE_128,
            prefix = "DP-"
        )
        assertEquals("DP-000006", next)
    }

    @Test
    fun nextCode_ean13Internal_generatesValidPrefix20CodesWithoutCollision() {
        val code1 = BarcodeGenerator.nextCode(
            existingCodes = emptyList(),
            format = BarcodeFormatOption.EAN_13
        )
        assertEquals(13, code1.length)
        assertTrue(code1.startsWith("20"))
        assertTrue(BarcodeGenerator.isValidEan13(code1))

        val code2 = BarcodeGenerator.nextCode(
            existingCodes = listOf(code1),
            format = BarcodeFormatOption.EAN_13
        )
        assertTrue(code2.startsWith("20"))
        assertTrue(BarcodeGenerator.isValidEan13(code2))
        assertFalse(code1 == code2)
    }

    @Test
    fun barcodeLabelPdf_calculatesPageCountsAndExpandsCopiesAccurately() {
        assertEquals(0, BarcodeLabelPdf.calculatePageCount(0, StickerPaperPreset.MEDIUM_50X30))
        assertEquals(1, BarcodeLabelPdf.calculatePageCount(24, StickerPaperPreset.MEDIUM_50X30))
        assertEquals(2, BarcodeLabelPdf.calculatePageCount(25, StickerPaperPreset.MEDIUM_50X30))
        assertEquals(1, BarcodeLabelPdf.calculatePageCount(40, StickerPaperPreset.SMALL_38X25))
        assertEquals(2, BarcodeLabelPdf.calculatePageCount(41, StickerPaperPreset.SMALL_38X25))
        assertEquals(2, BarcodeLabelPdf.calculatePageCount(22, StickerPaperPreset.LARGE_64X34))
        assertEquals(2, BarcodeLabelPdf.calculatePageCount(25, StickerPaperPreset.TOM_JERRY_103))

        val withSku = Product(id = "p1", name = "Croissant", category = "Pastry", price = 18000, barcodeSku = "DP-000001")
        val withoutSku = Product(id = "p2", name = "Air Mineral", category = "Minuman", price = 5000, barcodeSku = "")
        val expanded = BarcodeLabelPdf.expandStickers(
            listOf(
                BarcodeLabelItem(withSku, 3),
                BarcodeLabelItem(withoutSku, 5)
            )
        )
        assertEquals(3, expanded.size)
        assertTrue(expanded.all { it.id == "p1" })
    }

    @Test
    fun thermalBarcodeLabelHeaderLines_respectsPaperWidthAndToggles() {
        val lines58 = com.daunpos.app.printer.ThermalPrinter.buildBarcodeLabelHeaderLines(
            productName = "Croissant Butter Premium Sangat Panjang Sekali",
            sku = "DP-000142",
            priceText = "Rp 18.000",
            storeName = "Bakery Daun Wangi",
            showStoreName = true,
            showProductName = true,
            showPrice = true,
            showCodeDigits = true,
            paperWidthMm = 58
        )
        assertEquals(4, lines58.size)
        assertTrue(lines58.all { it.length <= com.daunpos.app.printer.ThermalPrinter.CHARS_58 })
        assertEquals("BAKERY DAUN WANGI", lines58[0])

        val minimal = com.daunpos.app.printer.ThermalPrinter.buildBarcodeLabelHeaderLines(
            productName = "Roti Tawar",
            sku = "DP-000143",
            priceText = "Rp 22.000",
            storeName = "Bakery Daun Wangi",
            showStoreName = false,
            showProductName = true,
            showPrice = false,
            showCodeDigits = true,
            paperWidthMm = 80
        )
        assertEquals(2, minimal.size)
        assertEquals("Roti Tawar", minimal[0])
        assertEquals("DP-000143", minimal[1])
    }
}
