package com.daunpos.app.data

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object ServiceInvoicePdf {
    fun create(
        context: Context,
        invoice: ServiceInvoice,
        store: StoreProfile,
        showBranding: Boolean = true
    ): File {
        val file = File(context.cacheDir, "Invoice-Jasa-${invoice.id.replace(Regex("[^A-Za-z0-9_-]"), "_")}.pdf")
        val width = 595
        val height = 842
        val margin = 42
        val right = width - margin
        val document = PdfDocument()
        val locale = Locale("id", "ID")
        val dateTime = SimpleDateFormat("dd MMMM yyyy, HH:mm", locale)
        val dateOnly = SimpleDateFormat("dd MMM yyyy", locale)
        val money = { value: Int -> formatRupiah(value) }

        val title = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = PdfDesignTokens.GREEN_DEEP
            textSize = 21f
            typeface = android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.BOLD)
        }
        val heading = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = PdfDesignTokens.INK
            textSize = 12f
            typeface = android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.BOLD)
        }
        val body = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = PdfDesignTokens.INK
            textSize = 10f
        }
        val small = Paint(body).apply {
            color = PdfDesignTokens.INK_SOFT
            textSize = 8.5f
        }
        val bold = Paint(body).apply {
            typeface = android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.BOLD)
        }
        val accent = PdfDesignTokens.brandGradientPaint(width.toFloat(), 8f)
        val tableHeaderFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = PdfDesignTokens.GREEN_DEEP
            style = Paint.Style.FILL
        }
        val pale = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = PdfDesignTokens.GREEN_SOFT
            style = Paint.Style.FILL
        }
        val amberFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = PdfDesignTokens.AMBER_SOFT
            style = Paint.Style.FILL
        }
        val amberText = Paint(heading).apply { color = PdfDesignTokens.AMBER }
        val rule = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = PdfDesignTokens.LINE_SOFT
            strokeWidth = 1f
        }

        var pageNumber = 0
        var page: PdfDocument.Page? = null
        var canvas: Canvas? = null
        var y = 0

        fun startPage(continuation: Boolean) {
            pageNumber += 1
            page = document.startPage(PdfDocument.PageInfo.Builder(width, height, pageNumber).create())
            canvas = page!!.canvas
            canvas!!.drawColor(android.graphics.Color.WHITE)
            if (continuation) {
                canvas!!.drawRect(0f, 0f, width.toFloat(), 5f, accent)
                canvas!!.drawText("INVOICE JASA · LANJUTAN", margin.toFloat(), 44f, heading)
                canvas!!.drawText(invoice.id, margin.toFloat(), 62f, small)
                canvas!!.drawLine(margin.toFloat(), 76f, right.toFloat(), 76f, rule)
                y = 100
            } else {
                canvas!!.drawRect(0f, 0f, width.toFloat(), 8f, accent)
                PdfDesignTokens.drawStoreOrOfficialLogo(context, canvas!!, store.logoUri, margin.toFloat(), 26f, 40f)
                val headerX = (margin + 50).toFloat()
                canvas!!.drawText(store.storeName.ifBlank { "DaunPOS" }, headerX, 46f, title)
                canvas!!.drawText(store.address.take(80), headerX, 62f, small)
                canvas!!.drawText(store.phoneNumber.take(50), headerX, 76f, small)
                canvas!!.drawText("INVOICE JASA", margin.toFloat(), 122f, heading)
                canvas!!.drawText(invoice.id, margin.toFloat(), 148f, title)
                canvas!!.drawText("Diterbitkan: ${dateTime.format(Date(invoice.createdAt))}", margin.toFloat(), 167f, small)
                canvas!!.drawText("Status pengerjaan: ${invoice.workStatus.label}", margin.toFloat(), 180f, small)
                canvas!!.drawLine(margin.toFloat(), 193f, right.toFloat(), 193f, rule)
                y = 212
            }
        }

        fun finishPage() {
            val c = canvas ?: return
            c.drawLine(margin.toFloat(), 808f, right.toFloat(), 808f, rule)
            if (showBranding) {
                val brandPaint = Paint(small).apply {
                    color = PdfDesignTokens.GREEN_DEEP
                    isUnderlineText = true
                    typeface = android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.BOLD)
                }
                c.drawText(
                    "${com.daunpos.app.data.entitlement.ReceiptBrandingPolicy.BRANDING_LINE} · ${com.daunpos.app.data.entitlement.ReceiptBrandingPolicy.BRANDING_DISPLAY_URL}",
                    margin.toFloat(),
                    825f,
                    brandPaint
                )
            } else {
                c.drawText("${store.storeName.ifBlank { "Invoice Jasa" }} · Dokumen invoice jasa", margin.toFloat(), 825f, small)
            }
            val pageText = "Halaman $pageNumber"
            c.drawText(pageText, right - small.measureText(pageText), 825f, small)
            page?.let(document::finishPage)
            page = null
            canvas = null
        }

        fun ensureSpace(points: Int) {
            if (y + points > 790) {
                finishPage()
                startPage(continuation = true)
            }
        }

        startPage(continuation = false)
        val c0 = canvas!!
        val custHeight = if (invoice.customerEmail.isNotBlank()) 84 else 72
        c0.drawRoundRect(margin.toFloat(), y.toFloat(), right.toFloat(), (y + custHeight).toFloat(), 8f, 8f, pale)
        c0.drawText("TAGIHAN KEPADA", (margin + 14).toFloat(), (y + 21).toFloat(), small)
        c0.drawText(invoice.customerName.take(64), (margin + 14).toFloat(), (y + 41).toFloat(), heading)
        c0.drawText(invoice.customerPhone.ifBlank { "Nomor WhatsApp tidak dicantumkan" }.take(64), (margin + 14).toFloat(), (y + 58).toFloat(), small)
        if (invoice.customerEmail.isNotBlank()) {
            c0.drawText(invoice.customerEmail.take(64), (margin + 14).toFloat(), (y + 73).toFloat(), small)
        }
        y += custHeight + 22

        canvas!!.drawText("RINCIAN LAYANAN", margin.toFloat(), y.toFloat(), heading)
        y += 18
        canvas!!.drawRoundRect(margin.toFloat(), y.toFloat(), right.toFloat(), (y + 24).toFloat(), 6f, 6f, tableHeaderFill)
        canvas!!.drawText("Layanan", (margin + 8).toFloat(), (y + 15).toFloat(), Paint(body).apply { color = android.graphics.Color.WHITE; typeface = bold.typeface })
        val rightPaint = Paint(body).apply { color = android.graphics.Color.WHITE; textAlign = Paint.Align.RIGHT; typeface = bold.typeface }
        canvas!!.drawText("Jumlah", (right - 8).toFloat(), (y + 15).toFloat(), rightPaint)
        y += 32

        invoice.items.forEach { item ->
            ensureSpace(48)
            canvas!!.drawText(item.name.take(64), margin.toFloat(), y.toFloat(), bold)
            canvas!!.drawText("${item.quantity} ${item.unitLabel} × ${money(item.price)}", margin.toFloat(), (y + 15).toFloat(), small)
            if (item.description.isNotBlank()) canvas!!.drawText(item.description.take(90), margin.toFloat(), (y + 29).toFloat(), small)
            canvas!!.drawText(money(item.total), right.toFloat(), y.toFloat(), Paint(bold).apply { textAlign = Paint.Align.RIGHT })
            y += if (item.description.isNotBlank()) 42 else 30
            canvas!!.drawLine(margin.toFloat(), y.toFloat(), right.toFloat(), y.toFloat(), rule)
            y += 10
        }

        ensureSpace(120)
        y += 6
        fun summaryRow(label: String, value: String, strong: Boolean = false) {
            ensureSpace(20)
            canvas!!.drawText(label, margin.toFloat(), y.toFloat(), if (strong) bold else body)
            canvas!!.drawText(value, right.toFloat(), y.toFloat(), Paint(if (strong) bold else body).apply { textAlign = Paint.Align.RIGHT })
            y += 18
        }
        summaryRow("Subtotal", money(invoice.subtotal))
        if (invoice.discount > 0) summaryRow("Diskon", "-${money(invoice.discount)}")
        if (invoice.tax > 0) summaryRow("Pajak", money(invoice.tax))
        summaryRow("TOTAL INVOICE", money(invoice.total), strong = true)
        y += 8
        ensureSpace(76)
        val halfWidth = ((right - margin) - 12) / 2f
        canvas!!.drawRoundRect(margin.toFloat(), y.toFloat(), margin + halfWidth, (y + 62).toFloat(), 10f, 10f, pale)
        canvas!!.drawText("TELAH DIBAYAR", (margin + 14).toFloat(), (y + 21).toFloat(), small)
        canvas!!.drawText(money(invoice.paidAmount), (margin + 14).toFloat(), (y + 44).toFloat(), title.apply { textSize = 15f })
        val rightBoxLeft = margin + halfWidth + 12f
        canvas!!.drawRoundRect(rightBoxLeft, y.toFloat(), right.toFloat(), (y + 62).toFloat(), 10f, 10f, if (invoice.balance > 0) amberFill else pale)
        canvas!!.drawText("SISA TAGIHAN", rightBoxLeft + 14f, (y + 21).toFloat(), small)
        canvas!!.drawText(money(invoice.balance), rightBoxLeft + 14f, (y + 44).toFloat(), if (invoice.balance > 0) amberText.apply { textSize = 15f } else title.apply { textSize = 15f })
        y += 80

        ensureSpace(50)
        canvas!!.drawText("RIWAYAT PEMBAYARAN", margin.toFloat(), y.toFloat(), heading)
        y += 18
        if (invoice.payments.isEmpty()) {
            canvas!!.drawText("Belum ada pembayaran yang dicatat.", margin.toFloat(), y.toFloat(), small)
            y += 18
        } else {
            invoice.payments.forEach { payment ->
                ensureSpace(30)
                val label = "${dateOnly.format(Date(payment.paidAt))} · ${payment.kind.label} · ${payment.method.label}"
                canvas!!.drawText(label.take(72), margin.toFloat(), y.toFloat(), small)
                canvas!!.drawText(money(payment.amount), right.toFloat(), y.toFloat(), Paint(bold).apply { textAlign = Paint.Align.RIGHT })
                y += 18
            }
        }
        if (invoice.note.isNotBlank()) {
            ensureSpace(48)
            y += 8
            canvas!!.drawText("CATATAN", margin.toFloat(), y.toFloat(), heading)
            y += 16
            canvas!!.drawText(invoice.note.take(120), margin.toFloat(), y.toFloat(), body)
        }

        finishPage()
        try {
            FileOutputStream(file).use { document.writeTo(it) }
        } finally {
            document.close()
        }
        if (showBranding) {
            PdfLinkAnnotator.annotateFile(
                file = file,
                pageHeight = height.toFloat(),
                rectLeft = margin.toFloat() - 2f,
                rectTopAndroid = 812f,
                rectRight = (margin + 250).toFloat(),
                rectBottomAndroid = 830f,
                uri = com.daunpos.app.data.entitlement.ReceiptBrandingPolicy.BRANDING_URL
            )
        }
        return file
    }
}
