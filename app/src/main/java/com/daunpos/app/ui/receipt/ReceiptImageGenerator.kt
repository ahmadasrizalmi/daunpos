package com.daunpos.app.ui.receipt

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.util.Log
import com.daunpos.app.data.StoreProfile
import com.daunpos.app.data.Transaction
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Merender struk (atau invoice jasa) menjadi gambar PNG berkualitas tinggi
 * untuk dibagikan ke WhatsApp/email, menggantikan share teks mentah.
 *
 * Desain: kartu putih lebar 576px (setara 80mm thermal @ ~180dpi), font monospace
 * untuk kesan struk asli, aksen hijau brand DaunPOS pada header dan total.
 */
object ReceiptImageGenerator {

    private const val TAG = "ReceiptImageGenerator"

    // Lebar dasar mengikuti printer thermal 80mm; skala 2x untuk ketajaman.
    private const val WIDTH = 576
    private const val MARGIN = 32f
    private const val LINE = 34f

    private val sdfDateTime = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale("id", "ID"))

    /** Warna brand */
    private const val BRAND = 0xFF2FA36B.toInt()
    private const val INK = 0xFF1B2B24.toInt()
    private const val INK_SOFT = 0xFF6B7A72.toInt()

    fun generateReceiptBitmap(
        transaction: Transaction,
        storeProfile: StoreProfile
    ): Bitmap? {
        return try {
            val lines = buildReceiptLines(transaction, storeProfile)
            val height = (MARGIN * 2 + lines.size * LINE + 60f).toInt()
            val bitmap = Bitmap.createBitmap(WIDTH, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            canvas.drawColor(Color.WHITE)

            val border = Paint().apply {
                color = 0xFFE3E8E5.toInt()
                style = Paint.Style.STROKE
                strokeWidth = 2f
            }
            canvas.drawRoundRect(8f, 8f, WIDTH - 8f, height - 8f, 24f, 24f, border)

            var y = MARGIN + LINE

            for (line in lines) {
                when (line) {
                    is ReceiptLine.Center -> drawCenter(canvas, line.text, y, line.style)
                    is ReceiptLine.Left -> drawLeft(canvas, line.text, y, line.style)
                    is ReceiptLine.Row -> drawRow(canvas, line.left, line.right, y, line.style)
                    is ReceiptLine.Divider -> drawDivider(canvas, y)
                }
                y += LINE
            }

            bitmap
        } catch (e: Exception) {
            Log.e(TAG, "Gagal merender struk ke gambar: ${e.message}", e)
            null
        }
    }

    fun saveBitmapToFile(context: Context, bitmap: Bitmap, fileName: String): File? {
        return try {
            val receiptDir = File(context.cacheDir, "receipts").apply { mkdirs() }
            val file = File(receiptDir, fileName)
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                out.flush()
            }
            file
        } catch (e: Exception) {
            Log.e(TAG, "Gagal menyimpan gambar struk: ${e.message}", e)
            null
        }
    }

    // ---- Struktur baris ----

    private sealed interface ReceiptLine {
        data class Center(val text: String, val style: Style) : ReceiptLine
        data class Left(val text: String, val style: Style) : ReceiptLine
        data class Row(val left: String, val right: String, val style: Style) : ReceiptLine
        object Divider : ReceiptLine
    }

    private enum class Style { TITLE, HEADER, BODY, SOFT, BOLD, TOTAL }

    private fun buildReceiptLines(tx: Transaction, store: StoreProfile): List<ReceiptLine> {
        val lines = mutableListOf<ReceiptLine>()
        val currency = java.text.NumberFormat.getNumberInstance(Locale("id", "ID"))

        fun rp(value: Int) = "Rp ${currency.format(value.toLong())}"

        lines.add(ReceiptLine.Center(store.storeName.ifBlank { "DaunPOS" }, Style.TITLE))
        if (store.address.isNotBlank()) lines.add(ReceiptLine.Center(store.address, Style.SOFT))
        if (store.phoneNumber.isNotBlank()) lines.add(ReceiptLine.Center(store.phoneNumber, Style.SOFT))
        lines.add(ReceiptLine.Divider)
        lines.add(ReceiptLine.Row("No. Struk", tx.id, Style.BODY))
        lines.add(ReceiptLine.Row("Waktu", sdfDateTime.format(Date(tx.dateTime)), Style.BODY))
        lines.add(ReceiptLine.Row("Pelanggan", tx.tableNumber, Style.BODY))
        lines.add(ReceiptLine.Divider)

        for (item in tx.items) {
            lines.add(ReceiptLine.Left("${item.emoji} ${item.name}", Style.HEADER))
            val detail = buildString {
                append("${item.quantity} ${item.unitLabel} x ${rp(item.price)}")
                if (item.note.isNotBlank()) append("  • ${item.note}")
            }
            lines.add(ReceiptLine.Row(detail, rp(item.total), Style.SOFT))
        }

        lines.add(ReceiptLine.Divider)
        lines.add(ReceiptLine.Row("Subtotal", rp(tx.subtotal), Style.BODY))
        if (tx.discount > 0) lines.add(ReceiptLine.Row("Diskon", "-${rp(tx.discount)}", Style.BODY))
        if (tx.tax > 0) lines.add(ReceiptLine.Row("Pajak", rp(tx.tax), Style.BODY))
        lines.add(ReceiptLine.Row("TOTAL", rp(tx.total), Style.TOTAL))
        lines.add(ReceiptLine.Row("Metode", tx.paymentMethod.label, Style.BODY))
        tx.cashReceived?.let { lines.add(ReceiptLine.Row("Tunai", rp(it), Style.SOFT)) }
        tx.change?.let { lines.add(ReceiptLine.Row("Kembalian", rp(it), Style.SOFT)) }
        if (tx.note.isNotBlank()) {
            lines.add(ReceiptLine.Divider)
            lines.add(ReceiptLine.Left("Catatan: ${tx.note}", Style.SOFT))
        }
        lines.add(ReceiptLine.Divider)
        lines.add(ReceiptLine.Center("Terima kasih telah berbelanja!", Style.HEADER))
        lines.add(ReceiptLine.Center("Dibuat dengan DaunPOS", Style.SOFT))

        return lines
    }

    // ---- Renderer ----

    private fun paintFor(style: Style): Paint = Paint().apply {
        isAntiAlias = true
        color = INK
        textSize = 20f
        when (style) {
            Style.TITLE -> { textSize = 30f; typeface = Typeface.DEFAULT_BOLD; color = BRAND }
            Style.HEADER -> { textSize = 21f; typeface = Typeface.DEFAULT_BOLD }
            Style.BODY -> { textSize = 20f }
            Style.SOFT -> { textSize = 18f; color = INK_SOFT }
            Style.BOLD -> { textSize = 20f; typeface = Typeface.DEFAULT_BOLD }
            Style.TOTAL -> { textSize = 24f; typeface = Typeface.DEFAULT_BOLD; color = BRAND }
        }
    }

    private fun drawCenter(canvas: Canvas, text: String, y: Float, style: Style) {
        val paint = paintFor(style)
        val width = paint.measureText(text)
        canvas.drawText(text, (WIDTH - width) / 2f, y, paint)
    }

    private fun drawLeft(canvas: Canvas, text: String, y: Float, style: Style) {
        canvas.drawText(text, MARGIN, y, paintFor(style))
    }

    private fun drawRow(canvas: Canvas, left: String, right: String, y: Float, style: Style) {
        val paint = paintFor(style)
        canvas.drawText(left, MARGIN, y, paint)
        val rightWidth = paint.measureText(right)
        canvas.drawText(right, WIDTH - MARGIN - rightWidth, y, paint)
    }

    private fun drawDivider(canvas: Canvas, y: Float) {
        val paint = Paint().apply {
            color = 0xFFD9E0DB.toInt()
            strokeWidth = 2f
        }
        canvas.drawLine(MARGIN, y - LINE / 2, WIDTH - MARGIN, y - LINE / 2, paint)
    }
}
