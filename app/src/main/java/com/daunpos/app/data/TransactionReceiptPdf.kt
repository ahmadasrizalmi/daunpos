package com.daunpos.app.data

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import com.daunpos.app.data.entitlement.ReceiptBrandingPolicy
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Generates a clean, luxury PDF digital receipt for F&B and Retail transactions
 * with an active clickable hyperlink on the DaunPOS branding footer (when branding is enabled).
 */
object TransactionReceiptPdf {

    fun create(
        context: Context,
        transaction: Transaction,
        store: StoreProfile,
        settings: ReceiptSettings = store.receiptSettings,
        showBranding: Boolean = true
    ): File {
        val safeId = transaction.id.replace(Regex("[^A-Za-z0-9_-]"), "_")
        val file = File(context.cacheDir, "Struk-$safeId.pdf")

        val width = 420
        val margin = 30
        val right = width - margin
        val hasCustomer = transaction.customerName.isNotBlank() ||
            transaction.customerPhone.isNotBlank() ||
            transaction.customerEmail.isNotBlank()

        // Estimate dynamic page height so long orders fit cleanly on 1 sleek digital receipt page
        val estimatedHeight = 380 +
            (if (hasCustomer) 58 else 0) +
            (transaction.items.size * 38) +
            (if (transaction.discount > 0) 20 else 0) +
            (if (transaction.tax > 0) 20 else 0) +
            (if (transaction.cashReceived != null) 42 else 0) +
            (if (settings.footerText.isNotBlank()) 32 else 0) +
            (if (showBranding) 36 else 12)
        val height = estimatedHeight.coerceAtLeast(595)

        val locale = Locale("id", "ID")
        val dateFormat = SimpleDateFormat("dd MMMM yyyy · HH:mm", locale)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = PdfDesignTokens.GREEN_DEEP
            textSize = 17f
            typeface = android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.BOLD)
        }
        val headingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = PdfDesignTokens.INK
            textSize = 10.5f
            typeface = android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = PdfDesignTokens.INK
            textSize = 9.5f
        }
        val boldPaint = Paint(bodyPaint).apply {
            typeface = android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.BOLD)
        }
        val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = PdfDesignTokens.INK_SOFT
            textSize = 8.5f
        }
        val totalBigPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = PdfDesignTokens.GREEN_DEEP
            textSize = 21f
            typeface = android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.BOLD)
        }
        val linkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = PdfDesignTokens.GREEN_DEEP
            textSize = 8.5f
            isUnderlineText = true
            typeface = android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.BOLD)
        }
        val accentPaint = PdfDesignTokens.brandGradientPaint(width.toFloat(), 8f)
        val paleFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = PdfDesignTokens.GREEN_SOFT
            style = Paint.Style.FILL
        }
        val paleStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = PdfDesignTokens.MINT
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        val rulePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = PdfDesignTokens.LINE_SOFT
            strokeWidth = 1f
        }
        val badgeFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = PdfDesignTokens.GREEN_DEEP
            style = Paint.Style.FILL
        }
        val badgeText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 8f
            typeface = android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.BOLD)
        }

        val document = PdfDocument()
        val page = document.startPage(PdfDocument.PageInfo.Builder(width, height, 1).create())
        val canvas = page.canvas

        fun drawRight(text: String, baselineY: Float, paint: Paint) {
            canvas.drawText(text, right - paint.measureText(text), baselineY, paint)
        }

        canvas.drawColor(Color.WHITE)
        canvas.drawRect(0f, 0f, width.toFloat(), 8f, accentPaint)

        // Store Header
        PdfDesignTokens.drawStoreOrOfficialLogo(context, canvas, store.logoUri, margin.toFloat(), 24f, 36f)
        val headerX = (margin + 46).toFloat()
        val storeTitle = store.storeName.ifBlank { settings.headerLines.firstOrNull().orEmpty().ifBlank { "DaunPOS" } }
        canvas.drawText(storeTitle.take(32), headerX, 41f, titlePaint)
        if (store.address.isNotBlank()) {
            canvas.drawText(store.address.take(54), headerX, 55f, mutedPaint)
        }
        if (store.phoneNumber.isNotBlank()) {
            canvas.drawText(store.phoneNumber.take(36), headerX, 68f, mutedPaint)
        }

        canvas.drawLine(margin.toFloat(), 82f, right.toFloat(), 82f, rulePaint)

        // Receipt Metadata
        var y = 104f
        canvas.drawText("STRUK PEMBAYARAN DIGITAL", margin.toFloat(), y, headingPaint)
        val statusText = if (transaction.status == "BATAL") "DIBATALKAN" else "LUNAS"
        val badgeW = badgeText.measureText(statusText) + 18f
        canvas.drawRoundRect(right - badgeW, y - 12f, right.toFloat(), y + 5f, 9f, 9f, badgeFill)
        canvas.drawText(statusText, right - badgeW + 9f, y - 1f, badgeText)

        y += 18f
        canvas.drawText(transaction.id, margin.toFloat(), y, boldPaint)
        drawRight(dateFormat.format(Date(transaction.dateTime)), y, mutedPaint)

        y += 15f
        canvas.drawText("${transaction.destinationLabel}: ${transaction.tableNumber}", margin.toFloat(), y, mutedPaint)
        drawRight("Metode: ${transaction.paymentMethod.label}", y, mutedPaint)

        // Customer Block (if provided)
        if (hasCustomer) {
            y += 14f
            val custBoxHeight = if (transaction.customerEmail.isNotBlank()) 52f else 40f
            canvas.drawRoundRect(margin.toFloat(), y, right.toFloat(), y + custBoxHeight, 10f, 10f, paleFill)
            canvas.drawRoundRect(margin.toFloat(), y, right.toFloat(), y + custBoxHeight, 10f, 10f, paleStroke)
            val custLabel = transaction.customerName.ifBlank { "Pelanggan" }
            canvas.drawText("Pelanggan: ${custLabel.take(40)}", (margin + 12).toFloat(), y + 16f, boldPaint)
            if (transaction.customerPhone.isNotBlank()) {
                canvas.drawText("WhatsApp: ${transaction.customerPhone.take(28)}", (margin + 12).toFloat(), y + 30f, mutedPaint)
            }
            if (transaction.customerEmail.isNotBlank()) {
                canvas.drawText("Email: ${transaction.customerEmail.take(44)}", (margin + 12).toFloat(), y + 43f, mutedPaint)
            }
            y += custBoxHeight + 10f
        } else {
            y += 14f
        }

        // Hero Total Box
        canvas.drawRoundRect(margin.toFloat(), y, right.toFloat(), y + 60f, 12f, 12f, paleFill)
        canvas.drawRoundRect(margin.toFloat(), y, right.toFloat(), y + 60f, 12f, 12f, paleStroke)
        canvas.drawText("TOTAL DIBAYAR", (margin + 14).toFloat(), y + 20f, mutedPaint)
        canvas.drawText(formatRupiah(transaction.total), (margin + 14).toFloat(), y + 46f, totalBigPaint)
        y += 78f

        // Items Table Header
        canvas.drawText("RINCIAN PESANAN", margin.toFloat(), y, headingPaint)
        drawRight("${transaction.items.sumOf { it.quantity }} item", y, mutedPaint)
        y += 10f
        canvas.drawLine(margin.toFloat(), y, right.toFloat(), y, rulePaint)
        y += 16f

        transaction.items.forEach { item ->
            canvas.drawText(item.name.take(36), margin.toFloat(), y, boldPaint)
            drawRight(formatRupiah(item.total), y, boldPaint)
            y += 13f
            val sub = "${item.quantity} ${item.unitLabel} × ${formatRupiah(item.price)}"
            canvas.drawText(sub, margin.toFloat(), y, mutedPaint)
            y += 12f
            if (item.note.isNotBlank()) {
                canvas.drawText("Catatan: ${item.note.take(48)}", margin.toFloat(), y, mutedPaint)
                y += 11f
            }
            canvas.drawLine(margin.toFloat(), y, right.toFloat(), y, rulePaint)
            y += 11f
        }

        // Totals Summary
        y += 4f
        fun summaryRow(label: String, value: String, bold: Boolean = false) {
            val p = if (bold) headingPaint else bodyPaint
            canvas.drawText(label, margin.toFloat(), y, p)
            drawRight(value, y, p)
            y += 17f
        }
        summaryRow("Subtotal", formatRupiah(transaction.subtotal))
        if (transaction.discount > 0) summaryRow("Diskon", "-${formatRupiah(transaction.discount)}")
        if (transaction.tax > 0) summaryRow("Pajak", formatRupiah(transaction.tax))
        summaryRow("Total Akhir", formatRupiah(transaction.total), bold = true)
        transaction.cashReceived?.let { summaryRow("Tunai Diterima", formatRupiah(it)) }
        transaction.change?.let { if (it > 0) summaryRow("Kembalian", formatRupiah(it)) }

        // Footer
        val footerTop = (height - if (showBranding) 56 else 34).toFloat().coerceAtLeast(y + 12f)
        canvas.drawLine(margin.toFloat(), footerTop, right.toFloat(), footerTop, rulePaint)
        val merchantFooter = settings.footerText.ifBlank { "Terima kasih telah berbelanja!" }
        canvas.drawText(merchantFooter.take(64), margin.toFloat(), footerTop + 16f, mutedPaint)

        var linkRectLeft = 0f
        var linkRectTop = 0f
        var linkRectRight = 0f
        var linkRectBottom = 0f
        if (showBranding) {
            val brandLabel = "${ReceiptBrandingPolicy.BRANDING_LINE} · ${ReceiptBrandingPolicy.BRANDING_DISPLAY_URL}"
            val brandY = footerTop + 34f
            val brandWidth = linkPaint.measureText(brandLabel)
            canvas.drawText(brandLabel, margin.toFloat(), brandY, linkPaint)
            linkRectLeft = margin.toFloat() - 2f
            linkRectTop = brandY - 12f
            linkRectRight = margin.toFloat() + brandWidth + 4f
            linkRectBottom = brandY + 4f
        }

        document.finishPage(page)
        try {
            FileOutputStream(file).use { document.writeTo(it) }
        } finally {
            document.close()
        }

        if (showBranding && linkRectRight > linkRectLeft) {
            PdfLinkAnnotator.annotateFile(
                file = file,
                pageHeight = height.toFloat(),
                rectLeft = linkRectLeft,
                rectTopAndroid = linkRectTop,
                rectRight = linkRectRight,
                rectBottomAndroid = linkRectBottom,
                uri = ReceiptBrandingPolicy.BRANDING_URL
            )
        }

        return file
    }
}
