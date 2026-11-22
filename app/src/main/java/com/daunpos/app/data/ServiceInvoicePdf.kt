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
    fun create(context: Context, invoice: ServiceInvoice, store: StoreProfile): File {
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
            color = android.graphics.Color.rgb(31, 92, 67)
            textSize = 22f
            typeface = android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.BOLD)
        }
        val heading = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.rgb(25, 43, 34)
            textSize = 12f
            typeface = android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.BOLD)
        }
        val body = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.rgb(45, 58, 50)
            textSize = 10f
        }
        val small = Paint(body).apply {
            color = android.graphics.Color.rgb(105, 119, 110)
            textSize = 8.5f
        }
        val bold = Paint(body).apply {
            typeface = android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.BOLD)
        }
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
                canvas!!.drawText("INVOICE JASA · LANJUTAN", margin.toFloat(), 44f, heading)
                canvas!!.drawText(invoice.id, margin.toFloat(), 62f, small)
                canvas!!.drawLine(margin.toFloat(), 76f, right.toFloat(), 76f, rule)
                y = 100
            } else {
                canvas!!.drawRect(0f, 0f, width.toFloat(), 7f, accent)
                canvas!!.drawText(store.storeName.ifBlank { "DaunPOS" }, margin.toFloat(), 48f, title)
                canvas!!.drawText(store.address.take(90), margin.toFloat(), 66f, small)
                canvas!!.drawText(store.phoneNumber.take(50), margin.toFloat(), 81f, small)
                canvas!!.drawText("INVOICE JASA", margin.toFloat(), 124f, heading)
                canvas!!.drawText(invoice.id, margin.toFloat(), 150f, title)
                canvas!!.drawText("Diterbitkan: ${dateTime.format(Date(invoice.createdAt))}", margin.toFloat(), 169f, small)
                canvas!!.drawText("Status pengerjaan: ${invoice.workStatus.label}", margin.toFloat(), 181f, small)
                canvas!!.drawLine(margin.toFloat(), 193f, right.toFloat(), 193f, rule)
                y = 212
            }
        }

        fun finishPage() {
            val c = canvas ?: return
            c.drawLine(margin.toFloat(), 808f, right.toFloat(), 808f, rule)
            c.drawText("DaunPOS · Dokumen invoice jasa", margin.toFloat(), 825f, small)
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
        c0.drawRoundRect(margin.toFloat(), y.toFloat(), right.toFloat(), (y + 72).toFloat(), 8f, 8f, pale)
        c0.drawText("TAGIHAN KEPADA", (margin + 14).toFloat(), (y + 21).toFloat(), small)
        c0.drawText(invoice.customerName.take(64), (margin + 14).toFloat(), (y + 41).toFloat(), heading)
        c0.drawText(invoice.customerPhone.ifBlank { "Nomor telepon tidak dicantumkan" }.take(64), (margin + 14).toFloat(), (y + 58).toFloat(), small)
        y += 94

        canvas!!.drawText("RINCIAN LAYANAN", margin.toFloat(), y.toFloat(), heading)
        y += 18
        canvas!!.drawRoundRect(margin.toFloat(), y.toFloat(), right.toFloat(), (y + 22).toFloat(), 4f, 4f, accent)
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
        canvas!!.drawRoundRect(margin.toFloat(), y.toFloat(), right.toFloat(), (y + 62).toFloat(), 8f, 8f, pale)
        canvas!!.drawText("TELAH DIBAYAR", (margin + 12).toFloat(), (y + 20).toFloat(), small)
        canvas!!.drawText(money(invoice.paidAmount), (margin + 12).toFloat(), (y + 43).toFloat(), heading)
        canvas!!.drawText("SISA TAGIHAN", (right - 190).toFloat(), (y + 20).toFloat(), small)
        canvas!!.drawText(money(invoice.balance), (right - 190).toFloat(), (y + 43).toFloat(), heading)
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
        return file
    }
}
