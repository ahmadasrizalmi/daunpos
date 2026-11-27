package com.daunpos.app.printer

import android.graphics.Bitmap
import com.daunpos.app.data.PaymentMethod
import com.daunpos.app.data.ReceiptSettings
import com.daunpos.app.data.Transaction
import com.daunpos.app.data.formatRupiah
import com.daunpos.app.data.formatDurationMinutes
import com.daunpos.app.data.qris.QrisConverter
import java.io.ByteArrayOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Generator perintah ESC/POS untuk printer thermal 58mm / 80mm.
 * Menggunakan charset US-ASCII agar aman untuk mayoritas printer SPP.
 */
object ThermalPrinter {

    const val CHARS_58 = 32
    const val CHARS_80 = 48

    fun init() = byteArrayOf(0x1B, 0x40)
    fun alignLeft() = byteArrayOf(0x1B, 0x61, 0x00)
    fun alignCenter() = byteArrayOf(0x1B, 0x61, 0x01)
    fun bold(on: Boolean) = byteArrayOf(0x1B, 0x45, (if (on) 1 else 0).toByte())
    fun doubleHeightWidth(on: Boolean) = byteArrayOf(0x1D, 0x21, (if (on) 0x11 else 0x00).toByte())
    fun feed(lines: Int) = ByteArray(lines) { 0x0A }
    fun cut() = byteArrayOf(0x1D, 0x56, 0x42, 0x00)
    fun buildReceiptBytes(
        tx: Transaction,
        settings: ReceiptSettings,
        showBranding: Boolean = true,
        logoPath: String? = null
    ): ByteArray {
        val chars = if (settings.paperWidth == 80) CHARS_80 else CHARS_58
        val out = ByteArrayOutputStream()

        fun w(bytes: ByteArray) = out.write(bytes)
        fun text(s: String) = w(ascii(s).toByteArray(Charsets.US_ASCII))
        fun line(s: String = "") { text(s); w(byteArrayOf(0x0A)) }
        fun wrapText(s: String, maxCols: Int): List<String> {
            val trimmed = s.trim()
            if (trimmed.isEmpty()) return emptyList()
            val result = mutableListOf<String>()
            var rem = trimmed
            while (rem.length > maxCols) {
                var split = rem.lastIndexOf(' ', maxCols)
                if (split <= 0) split = maxCols
                result += rem.substring(0, split).trimEnd()
                rem = rem.substring(split).trimStart()
            }
            if (rem.isNotEmpty()) result += rem
            return result
        }
        // Hardware ESC a 1 already centers text; never add manual space padding when centered!
        fun centerNormal(s: String) {
            w(alignCenter())
            wrapText(s, chars).forEach { line(it) }
        }
        fun centerDouble(s: String) {
            w(alignCenter())
            w(doubleHeightWidth(true))
            w(bold(true))
            wrapText(s, (chars / 2).coerceAtLeast(12)).forEach { line(it) }
            w(doubleHeightWidth(false))
            w(bold(false))
        }
        fun right(s: String) {
            w(alignLeft())
            line(s.padStart(chars))
        }

        val date = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale("id", "ID")).format(Date(tx.dateTime))

        w(init())
        w(alignCenter())

        // Optional User Business Logo (monochrome ESC/POS bitmap)
        if (!logoPath.isNullOrBlank()) {
            runCatching {
                val file = java.io.File(logoPath)
                if (file.exists()) {
                    val rawBmp = android.graphics.BitmapFactory.decodeFile(file.absolutePath)
                    if (rawBmp != null) {
                        val targetW = if (settings.paperWidth == 80) 220 else 160
                        val targetH = ((rawBmp.height.toFloat() / rawBmp.width.coerceAtLeast(1)) * targetW).toInt().coerceIn(40, 160)
                        val scaled = Bitmap.createScaledBitmap(rawBmp, targetW, targetH, true)
                        w(rasterBitImage(scaled))
                        w(feed(1))
                        if (scaled !== rawBmp) scaled.recycle()
                        rawBmp.recycle()
                    }
                }
            }
        }

        val headers = settings.headerLines.filter { it.isNotBlank() }
        if (headers.isNotEmpty()) {
            centerDouble(headers.first())
            headers.drop(1).forEach { centerNormal(it) }
        }
        centerNormal("-".repeat(chars))
        w(alignLeft())
        line("No    : ${tx.id}")
        val destLabel = when {
            tx.tableNumber.startsWith("Staf:") || tx.tableNumber.startsWith("Staff:") || tx.tableNumber.startsWith("Petugas:") -> "Staf  "
            tx.tableNumber.startsWith("Retail") || tx.tableNumber == "Pelanggan Umum" || tx.tableNumber == "Member" || tx.tableNumber == "Grosir" -> "Tipe  "
            else -> "Meja  "
        }
        val destValue = if (destLabel == "Staf  ") tx.tableNumber.substringAfter(":").trim() else tx.tableNumber
        line("$destLabel: $destValue")
        line("Waktu : $date")
        if (tx.customerName.isNotBlank()) {
            line("Klien : ${ascii(tx.customerName).take(chars - 8)}")
        }
        centerNormal("-".repeat(chars))
        w(alignLeft())
        tx.items.forEach { item ->
            line(ascii(item.name).take(chars - 6) + " x" + item.quantity + " " + ascii(item.unitLabel).take(10))
            if (item.staffName.isNotBlank() && !destValue.contains(item.staffName, ignoreCase = true)) {
                line("  * Staf: " + ascii(item.staffName).take(chars - 10))
            }
            if (item.description.isNotBlank()) {
                line("  * Detail: " + ascii(item.description).take(chars - 10))
            }
            if (item.durationMinutes > 0) {
                line("  * Durasi: " + ascii(formatDurationMinutes(item.durationMinutes)))
            }
            if (item.note.isNotBlank()) {
                line("  * Ket : " + ascii(item.note).take(chars - 10))
            }
            right(formatRupiah(item.total))
        }
        centerNormal("-".repeat(chars))
        w(alignLeft())
        if (tx.note.isNotBlank()) {
            wrapText("Catatan: ${tx.note}", chars).forEach { line(it) }
        }
        line("Subtotal".padEnd(chars - 14) + formatRupiah(tx.subtotal).padStart(14))
        if (tx.discount > 0) {
            line("Diskon".padEnd(chars - 14) + ("-" + formatRupiah(tx.discount)).padStart(14))
        }
        if (tx.tax > 0) {
            line("Pajak".padEnd(chars - 14) + formatRupiah(tx.tax).padStart(14))
        }
        w(bold(true))
        line("TOTAL".padEnd(chars - 14) + formatRupiah(tx.total).padStart(14))
        w(bold(false))
        centerNormal("=".repeat(chars))
        w(alignLeft())
        line("Bayar  : ${tx.paymentMethod.label}")
        tx.cashReceived?.let { line("Tunai  : ${formatRupiah(it)}") }
        tx.change?.let { line("Kembali: ${formatRupiah(it)}") }
        centerNormal("-".repeat(chars))
        settings.footerText.split("\n").filter { it.isNotBlank() }.forEach { centerNormal(it) }
        if (showBranding) {
            line("")
            centerNormal(com.daunpos.app.data.entitlement.ReceiptBrandingPolicy.BRANDING_LINE)
            centerNormal(com.daunpos.app.data.entitlement.ReceiptBrandingPolicy.BRANDING_DISPLAY_URL)
        }
        w(feed(4))
        w(cut())
        return out.toByteArray()
    }

    fun buildQrisBillBytes(
        invoiceId: String,
        tableNumber: String,
        amount: Int,
        qrisPayload: String,
        settings: ReceiptSettings
    ): ByteArray {
        val chars = if (settings.paperWidth == 80) CHARS_80 else CHARS_58
        val out = ByteArrayOutputStream()
        fun w(bytes: ByteArray) = out.write(bytes)
        fun text(s: String) = w(ascii(s).toByteArray(Charsets.US_ASCII))
        fun line(s: String = "") { text(s); w(byteArrayOf(0x0A)) }
        fun center(s: String) = line(s.padStart((chars + s.length) / 2).padEnd(chars))

        val date = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale("id", "ID")).format(Date())

        w(init())
        w(alignCenter())
        w(bold(true))
        center("TAGIHAN PEMBAYARAN")
        w(doubleHeightWidth(true))
        center("QRIS STATIS")
        w(doubleHeightWidth(false))
        w(bold(false))
        center("-".repeat(chars))
        w(alignLeft())
        line("No. Inv: $invoiceId")
        line("Meja   : $tableNumber")
        line("Waktu  : $date")
        center("-".repeat(chars))
        w(alignCenter())
        w(bold(true))
        line("TOTAL BAYAR:")
        w(doubleHeightWidth(true))
        line(formatRupiah(amount))
        w(doubleHeightWidth(false))
        w(bold(false))
        center("-".repeat(chars))

        // Cetak QR Bitmap (ukuran 240px lebar untuk 58mm, 320px untuk 80mm)
        runCatching {
            val qrSize = if (settings.paperWidth == 80) 320 else 240
            val bitmap = QrisConverter.generateQrBitmap(qrisPayload, qrSize)
            w(alignCenter())
            w(rasterBitImage(bitmap))
            w(feed(1))
        }

        center("Scan via BCA, Mandiri, GoPay,")
        center("OVO, DANA, ShopeePay, dsb.")
        center("Masukkan nominal tagihan")
        center("secara manual saat membayar.")
        center("-".repeat(chars))
        w(feed(4))
        w(cut())
        return out.toByteArray()
    }

    /**
     * Mengonversi Android Bitmap menjadi perintah ESC/POS Raster Bit Image (GS v 0).
     * Didukung oleh 100% printer thermal generic (RPP02N, ZJ-58, Panda, dll).
     */
    fun rasterBitImage(bitmap: Bitmap): ByteArray {
        val width = bitmap.width
        val height = bitmap.height
        val widthBytes = (width + 7) / 8

        val out = ByteArrayOutputStream()
        // Header ESC/POS GS v 0 m xL xH yL yH
        out.write(byteArrayOf(
            0x1D, 0x76, 0x30, 0x00,
            (widthBytes % 256).toByte(),
            (widthBytes / 256).toByte(),
            (height % 256).toByte(),
            (height / 256).toByte()
        ))

        for (y in 0 until height) {
            for (x in 0 until widthBytes) {
                var byteVal = 0
                for (bit in 0 until 8) {
                    val px = x * 8 + bit
                    if (px < width) {
                        val pixel = bitmap.getPixel(px, y)
                        // Ambil luminance: jika gelap, set bit = 1 (hitam pada thermal)
                        val r = (pixel shr 16) and 0xFF
                        val g = (pixel shr 8) and 0xFF
                        val b = pixel and 0xFF
                        val luminance = (r * 299 + g * 587 + b * 114) / 1000
                        if (luminance < 160) {
                            byteVal = byteVal or (1 shl (7 - bit))
                        }
                    }
                }
                out.write(byteVal)
            }
        }
        return out.toByteArray()
    }

    fun buildTestPrintBytes(settings: ReceiptSettings): ByteArray {
        val chars = if (settings.paperWidth == 80) CHARS_80 else CHARS_58
        val out = ByteArrayOutputStream()
        fun w(bytes: ByteArray) = out.write(bytes)
        fun text(s: String) = w(ascii(s).toByteArray(Charsets.US_ASCII))
        fun line(s: String = "") { text(s); w(byteArrayOf(0x0A)) }
        fun center(s: String) = line(s.padStart((chars + s.length) / 2).padEnd(chars))

        w(init())
        w(alignCenter())
        w(bold(true))
        center("DAUNPOS")
        w(bold(false))
        center("TEST PRINT")
        center("-".repeat(chars))
        w(alignLeft())
        line("Koneksi printer berhasil.")
        line("Ukuran kertas: ${settings.paperWidth}mm")
        line("")
        line("Jika struk ini tercetak, berarti")
        line("printer siap digunakan di POS.")
        w(feed(4))
        w(cut())
        return out.toByteArray()
    }

    fun buildBarcodeLabelHeaderLines(
        productName: String,
        sku: String,
        priceText: String,
        storeName: String,
        showStoreName: Boolean,
        showProductName: Boolean,
        showPrice: Boolean,
        showCodeDigits: Boolean,
        paperWidthMm: Int = 58
    ): List<String> {
        val chars = if (paperWidthMm == 80) CHARS_80 else CHARS_58
        return buildList {
            if (showStoreName && storeName.isNotBlank()) add(ascii(storeName.uppercase()).take(chars))
            if (showProductName && productName.isNotBlank()) add(ascii(productName).take(chars))
            if (showCodeDigits && sku.isNotBlank()) add(ascii(sku).take(chars))
            if (showPrice && priceText.isNotBlank()) add(ascii(priceText).take(chars))
        }
    }

    /**
     * Membangun byte ESC/POS untuk mencetak batch label stiker barcode pada kertas thermal roll 58mm / 80mm.
     */
    fun buildBarcodeLabelBytes(
        items: List<com.daunpos.app.data.barcode.BarcodeLabelItem>,
        storeName: String,
        options: com.daunpos.app.data.barcode.BarcodeLabelOptions,
        paperWidthMm: Int = 58
    ): ByteArray {
        val chars = if (paperWidthMm == 80) CHARS_80 else CHARS_58
        val barcodeWidthPx = if (paperWidthMm == 80) 384 else 288
        val out = ByteArrayOutputStream()
        fun w(bytes: ByteArray) = out.write(bytes)
        fun text(s: String) = w(ascii(s).toByteArray(Charsets.US_ASCII))
        fun line(s: String = "") { text(s); w(byteArrayOf(0x0A)) }

        val expanded = com.daunpos.app.data.barcode.BarcodeLabelPdf.expandStickers(items)
        if (expanded.isEmpty()) return ByteArray(0)

        val bitmapCache = HashMap<String, Bitmap?>()
        try {
            w(init())
            expanded.forEachIndexed { idx, product ->
                val sku = product.barcodeSku.trim()
                w(alignCenter())
                if (options.showStoreName && storeName.isNotBlank()) {
                    line(storeName.trim().uppercase().take(chars))
                }
                if (options.showProductName && product.name.isNotBlank()) {
                    w(bold(true))
                    line(product.name.trim().take(chars))
                    w(bold(false))
                }
                val bmp = bitmapCache.getOrPut(sku) {
                    com.daunpos.app.data.barcode.BarcodeGenerator.renderBarcodeBitmap(sku, barcodeWidthPx, 96)
                }
                if (bmp != null) {
                    w(rasterBitImage(bmp))
                }
                if (options.showCodeDigits) {
                    line(sku.take(chars))
                }
                if (options.showPrice) {
                    w(bold(true))
                    line(formatRupiah(product.price).take(chars))
                    w(bold(false))
                }
                if (options.showCutLines && idx < expanded.lastIndex) {
                    line("- ".repeat(chars / 2).take(chars))
                }
                w(feed(2))
            }
            w(feed(2))
            w(cut())
        } finally {
            bitmapCache.values.forEach { runCatching { it?.recycle() } }
        }
        return out.toByteArray()
    }

    private fun ascii(s: String): String =
        s.map { ch -> if (ch.code in 32..126) ch else '?' }.joinToString("")
}
