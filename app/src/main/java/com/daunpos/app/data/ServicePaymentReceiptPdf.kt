package com.daunpos.app.data

import android.content.Context
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object ServicePaymentReceiptPdf {
    fun create(
        context: Context,
        invoice: ServiceInvoice,
        payment: ServicePayment,
        store: StoreProfile,
        showBranding: Boolean = true
    ): File {
        val safeId = payment.id.replace(Regex("[^A-Za-z0-9_-]"), "_")
        val file = File(context.cacheDir, "Bukti-Pembayaran-$safeId.pdf")
        val document = PdfDocument()
        val width = 420
        val height = 595
        val margin = 34
        val right = width - margin
        val date = SimpleDateFormat("dd MMMM yyyy · HH:mm", Locale("id", "ID"))
        val title = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = PdfDesignTokens.GREEN_DEEP
            textSize = 18f
            typeface = android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.BOLD)
        }
        val heading = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = PdfDesignTokens.INK
            textSize = 11f
            typeface = android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.BOLD)
        }
        val body = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = PdfDesignTokens.INK
            textSize = 10f
        }
        val muted = Paint(body).apply {
            color = PdfDesignTokens.INK_SOFT
            textSize = 8.5f
        }
        val total = Paint(title).apply { textSize = 23f }
        val accent = PdfDesignTokens.brandGradientPaint(width.toFloat(), 8f)
        val pale = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = PdfDesignTokens.GREEN_SOFT
            style = Paint.Style.FILL
        }
        val paleBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = PdfDesignTokens.MINT
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        val rule = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = PdfDesignTokens.LINE_SOFT
            strokeWidth = 1f
        }

        val page = document.startPage(PdfDocument.PageInfo.Builder(width, height, 1).create())
        val canvas = page.canvas
        canvas.drawColor(android.graphics.Color.WHITE)
        canvas.drawRect(0f, 0f, width.toFloat(), 8f, accent)
        PdfDesignTokens.drawStoreOrOfficialLogo(context, canvas, store.logoUri, margin.toFloat(), 26f, 34f)
        val textStartX = (margin + 44).toFloat()
        canvas.drawText(store.storeName.ifBlank { "DaunPOS" }, textStartX, 43f, title)
        canvas.drawText(store.address.take(62), textStartX, 58f, muted)
        canvas.drawText(store.phoneNumber.take(40), textStartX, 71f, muted)
        canvas.drawLine(margin.toFloat(), 90f, right.toFloat(), 90f, rule)
        canvas.drawText("BUKTI PEMBAYARAN", margin.toFloat(), 120f, heading)
        canvas.drawText(payment.id, margin.toFloat(), 141f, muted)
        canvas.drawText("Terkait invoice: ${invoice.id}", margin.toFloat(), 160f, body)
        canvas.drawText("Tanggal: ${date.format(Date(payment.paidAt))}", margin.toFloat(), 177f, muted)

        canvas.drawRoundRect(margin.toFloat(), 200f, right.toFloat(), 278f, 12f, 12f, pale)
        canvas.drawRoundRect(margin.toFloat(), 200f, right.toFloat(), 278f, 12f, 12f, paleBorder)
        canvas.drawText("JUMLAH DITERIMA", (margin + 16).toFloat(), 225f, muted)
        canvas.drawText(formatRupiah(payment.amount), (margin + 16).toFloat(), 258f, total)

        var y = 315
        fun row(label: String, value: String, strong: Boolean = false) {
            canvas.drawText(label, margin.toFloat(), y.toFloat(), if (strong) heading else body)
            val valuePaint = Paint(if (strong) heading else body).apply { textAlign = Paint.Align.RIGHT }
            canvas.drawText(value, right.toFloat(), y.toFloat(), valuePaint)
            y += 24
        }
        row("Pelanggan", invoice.customerName)
        row("Jenis pembayaran", payment.kind.label)
        row("Metode", payment.method.label)
        if (payment.cashReceived != null) row("Uang diterima", formatRupiah(payment.cashReceived))
        if (payment.change != null && payment.change > 0) row("Kembalian", formatRupiah(payment.change))

        val orderedPayments = invoice.payments.sortedWith(compareBy<ServicePayment> { it.paidAt }.thenBy { it.id })
        val paymentIndex = orderedPayments.indexOfFirst { it.id == payment.id }
        require(paymentIndex >= 0) { "Pembayaran tidak ditemukan dalam riwayat invoice." }
        val paymentsBefore = orderedPayments.take(paymentIndex).sumOf { it.amount.toLong() }
        val paidAfter = paymentsBefore + payment.amount
        val remainingAfter = (invoice.total.toLong() - paidAfter).coerceAtLeast(0L)
        y += 8
        canvas.drawLine(margin.toFloat(), y.toFloat(), right.toFloat(), y.toFloat(), rule)
        y += 26
        row("Total invoice", formatRupiah(invoice.total))
        row("Total dibayar setelah transaksi ini", formatRupiah(paidAfter))
        row("Sisa tagihan", formatRupiah(remainingAfter.toInt()), strong = true)

        if (payment.note.isNotBlank()) {
            y += 8
            canvas.drawText("Catatan: ${payment.note.take(90)}", margin.toFloat(), y.toFloat(), muted)
        }
        canvas.drawLine(margin.toFloat(), 540f, right.toFloat(), 540f, rule)
        canvas.drawText("Dokumen ini merupakan bukti penerimaan pembayaran, bukan invoice tagihan.", margin.toFloat(), 556f, muted)
        if (showBranding) {
            val linkPaint = Paint(muted).apply {
                color = PdfDesignTokens.GREEN_DEEP
                isUnderlineText = true
                typeface = android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.BOLD)
            }
            canvas.drawText(
                "${com.daunpos.app.data.entitlement.ReceiptBrandingPolicy.BRANDING_LINE} · ${com.daunpos.app.data.entitlement.ReceiptBrandingPolicy.BRANDING_DISPLAY_URL}",
                margin.toFloat(),
                574f,
                linkPaint
            )
        }
        document.finishPage(page)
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
                rectTopAndroid = 562f,
                rectRight = (margin + 240).toFloat(),
                rectBottomAndroid = 580f,
                uri = com.daunpos.app.data.entitlement.ReceiptBrandingPolicy.BRANDING_URL
            )
        }
        return file
    }
}
