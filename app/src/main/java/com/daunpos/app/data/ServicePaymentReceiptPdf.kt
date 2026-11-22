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
        store: StoreProfile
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
            color = android.graphics.Color.rgb(31, 92, 67)
            textSize = 19f
            typeface = android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.BOLD)
        }
        val heading = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.rgb(30, 45, 36)
            textSize = 11f
            typeface = android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.BOLD)
        }
        val body = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.rgb(48, 61, 53)
            textSize = 10f
        }
        val muted = Paint(body).apply {
            color = android.graphics.Color.rgb(105, 119, 110)
            textSize = 8.5f
        }
        val total = Paint(title).apply { textSize = 23f }
        val accent = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.rgb(31, 92, 67)
            style = Paint.Style.FILL
        }
        val pale = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.rgb(239, 247, 241)
            style = Paint.Style.FILL
        }
        val rule = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.rgb(218, 228, 220)
            strokeWidth = 1f
        }

        val page = document.startPage(PdfDocument.PageInfo.Builder(width, height, 1).create())
        val canvas = page.canvas
        canvas.drawColor(android.graphics.Color.WHITE)
        canvas.drawRect(0f, 0f, width.toFloat(), 7f, accent)
        canvas.drawText(store.storeName.ifBlank { "DaunPOS" }, margin.toFloat(), 44f, title)
        canvas.drawText(store.address.take(70), margin.toFloat(), 61f, muted)
        canvas.drawText(store.phoneNumber.take(40), margin.toFloat(), 76f, muted)
        canvas.drawLine(margin.toFloat(), 94f, right.toFloat(), 94f, rule)
        canvas.drawText("BUKTI PEMBAYARAN", margin.toFloat(), 124f, heading)
        canvas.drawText(payment.id, margin.toFloat(), 145f, muted)
        canvas.drawText("Terkait invoice: ${invoice.id}", margin.toFloat(), 164f, body)
        canvas.drawText("Tanggal: ${date.format(Date(payment.paidAt))}", margin.toFloat(), 181f, muted)

        canvas.drawRoundRect(margin.toFloat(), 205f, right.toFloat(), 283f, 9f, 9f, pale)
        canvas.drawText("JUMLAH DITERIMA", (margin + 14).toFloat(), 229f, muted)
        canvas.drawText(formatRupiah(payment.amount), (margin + 14).toFloat(), 261f, total)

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

        val paymentsBefore = invoice.payments.takeWhile { it.id != payment.id }.sumOf { it.amount.toLong() }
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
        canvas.drawLine(margin.toFloat(), 550f, right.toFloat(), 550f, rule)
        canvas.drawText("Dokumen ini merupakan bukti penerimaan pembayaran, bukan invoice tagihan.", margin.toFloat(), 568f, muted)
        document.finishPage(page)
        try {
            FileOutputStream(file).use { document.writeTo(it) }
        } finally {
            document.close()
        }
        return file
    }
}
