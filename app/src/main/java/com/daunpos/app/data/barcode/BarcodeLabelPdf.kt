package com.daunpos.app.data.barcode

import android.content.Context
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.daunpos.app.data.PdfDesignTokens
import com.daunpos.app.data.Product
import com.daunpos.app.data.StoreProfile
import com.daunpos.app.data.entitlement.ReceiptBrandingPolicy
import com.daunpos.app.data.formatRupiah
import java.io.File
import java.io.FileOutputStream
import kotlin.math.ceil

enum class StickerPaperPreset(
    val id: String,
    val title: String,
    val dimensionLabel: String,
    val subtitle: String,
    val labelWidthMm: Float,
    val labelHeightMm: Float,
    val columns: Int,
    val rows: Int
) {
    SMALL_38X25(
        id = "SMALL_38X25",
        title = "Kecil",
        dimensionLabel = "38×25mm",
        subtitle = "40 label/A4 · Roti satuan",
        labelWidthMm = 38f,
        labelHeightMm = 25f,
        columns = 5,
        rows = 8
    ),
    MEDIUM_50X30(
        id = "MEDIUM_50X30",
        title = "Sedang",
        dimensionLabel = "50×30mm",
        subtitle = "24 label/A4 · Standar toko",
        labelWidthMm = 50f,
        labelHeightMm = 30f,
        columns = 3,
        rows = 8
    ),
    LARGE_64X34(
        id = "LARGE_64X34",
        title = "Besar",
        dimensionLabel = "64×34mm",
        subtitle = "21 label/A4 · Nama panjang",
        labelWidthMm = 64f,
        labelHeightMm = 34f,
        columns = 3,
        rows = 7
    ),
    TOM_JERRY_103(
        id = "TOM_JERRY_103",
        title = "Tom & Jerry",
        dimensionLabel = "No.103",
        subtitle = "24 label/A4 · 64×32mm",
        labelWidthMm = 64f,
        labelHeightMm = 32f,
        columns = 3,
        rows = 8
    );

    val labelsPerPage: Int get() = columns * rows
}

data class BarcodeLabelItem(
    val product: Product,
    val copies: Int
)

data class BarcodeLabelOptions(
    val preset: StickerPaperPreset = StickerPaperPreset.MEDIUM_50X30,
    val showCutLines: Boolean = true,
    val showStoreName: Boolean = true,
    val showProductName: Boolean = true,
    val showPrice: Boolean = true,
    val showCodeDigits: Boolean = true
)

/**
 * Generates multi-page A4 PDF sticker sheets ready for home/print-shop printing and manual cutting.
 * 1 mm = 2.83465 PostScript points; A4 = 210 × 297 mm = 595 × 842 pt.
 */
object BarcodeLabelPdf {

    private const val MM_TO_PT = 2.83465f
    private const val A4_WIDTH_PT = 595
    private const val A4_HEIGHT_PT = 842

    fun calculatePageCount(totalStickers: Int, preset: StickerPaperPreset): Int {
        if (totalStickers <= 0) return 0
        return ceil(totalStickers.toDouble() / preset.labelsPerPage.toDouble()).toInt()
    }

    fun expandStickers(items: List<BarcodeLabelItem>): List<Product> = buildList {
        items.forEach { item ->
            if (item.copies > 0 && item.product.barcodeSku.isNotBlank()) {
                repeat(item.copies) { add(item.product) }
            }
        }
    }

    fun createA4Pdf(
        context: Context,
        items: List<BarcodeLabelItem>,
        store: StoreProfile,
        options: BarcodeLabelOptions,
        showBranding: Boolean = true
    ): File {
        val expanded = expandStickers(items)
        require(expanded.isNotEmpty()) { "Pilih minimal 1 produk yang memiliki barcode untuk dicetak." }

        val preset = options.preset
        val labelW = preset.labelWidthMm * MM_TO_PT
        val labelH = preset.labelHeightMm * MM_TO_PT
        val gapX = (2.5f * MM_TO_PT)
        val gapY = (2.5f * MM_TO_PT)

        val gridW = preset.columns * labelW + (preset.columns - 1) * gapX
        val gridH = preset.rows * labelH + (preset.rows - 1) * gapY
        val startX = ((A4_WIDTH_PT - gridW) / 2f).coerceAtLeast(14f)
        val startY = ((A4_HEIGHT_PT - gridH - if (showBranding) 18f else 0f) / 2f).coerceAtLeast(18f)

        val isSmall = preset == StickerPaperPreset.SMALL_38X25
        val storePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = PdfDesignTokens.INK_SOFT
            textSize = if (isSmall) 5.5f else 6.5f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
        }
        val namePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = PdfDesignTokens.INK
            textSize = if (isSmall) 6.8f else 8.2f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
        }
        val codePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = PdfDesignTokens.INK
            textSize = if (isSmall) 6.0f else 7.0f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create("monospace", Typeface.BOLD)
        }
        val pricePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = PdfDesignTokens.GREEN_DEEP
            textSize = if (isSmall) 7.5f else 9.0f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
        }
        val cutPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#B8C0CC")
            style = Paint.Style.STROKE
            strokeWidth = 0.65f
            pathEffect = DashPathEffect(floatArrayOf(3f, 2.5f), 0f)
        }
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = PdfDesignTokens.INK_SOFT
            textSize = 7.5f
            textAlign = Paint.Align.CENTER
        }

        // Cache generated ZXing bitmaps per unique SKU for fast multi-copy rendering
        val bitmapCache = HashMap<String, android.graphics.Bitmap?>()
        val storeTitle = store.storeName.trim().uppercase().take(24)

        val document = PdfDocument()
        val pageCount = calculatePageCount(expanded.size, preset)
        val file = File(context.cacheDir, "Stiker-Barcode-${preset.id}-${System.currentTimeMillis()}.pdf")

        try {
            for (pageIdx in 0 until pageCount) {
                val page = document.startPage(
                    PdfDocument.PageInfo.Builder(A4_WIDTH_PT, A4_HEIGHT_PT, pageIdx + 1).create()
                )
                val canvas = page.canvas
                canvas.drawColor(Color.WHITE)

                val sliceStart = pageIdx * preset.labelsPerPage
                val sliceEnd = (sliceStart + preset.labelsPerPage).coerceAtMost(expanded.size)

                for (i in sliceStart until sliceEnd) {
                    val slot = i - sliceStart
                    val col = slot % preset.columns
                    val row = slot / preset.columns
                    val left = startX + col * (labelW + gapX)
                    val top = startY + row * (labelH + gapY)
                    val right = left + labelW
                    val bottom = top + labelH
                    val centerX = (left + right) / 2f

                    if (options.showCutLines) {
                        canvas.drawRoundRect(RectF(left, top, right, bottom), 3f, 3f, cutPaint)
                    }

                    val product = expanded[i]
                    val sku = product.barcodeSku.trim()
                    val padX = 5f
                    var cursorY = top + (if (isSmall) 8.5f else 10.5f)

                    if (options.showStoreName && storeTitle.isNotBlank()) {
                        canvas.drawText(ellipsize(storeTitle, storePaint, labelW - padX * 2), centerX, cursorY, storePaint)
                        cursorY += if (isSmall) 7.5f else 9f
                    }
                    if (options.showProductName) {
                        canvas.drawText(ellipsize(product.name, namePaint, labelW - padX * 2), centerX, cursorY, namePaint)
                        cursorY += if (isSmall) 4f else 5f
                    }

                    val bottomReserve = (if (options.showCodeDigits) (if (isSmall) 8.5f else 10f) else 0f) +
                        (if (options.showPrice) (if (isSmall) 9.5f else 11.5f) else 0f) + 4f
                    val barcodeTop = cursorY
                    val barcodeBottom = (bottom - bottomReserve).coerceAtLeast(barcodeTop + 14f)
                    val barcodeRect = RectF(left + padX, barcodeTop, right - padX, barcodeBottom)

                    val bmp = bitmapCache.getOrPut(sku) {
                        BarcodeGenerator.renderBarcodeBitmap(sku, widthPx = 440, heightPx = 120)
                    }
                    if (bmp != null) {
                        canvas.drawBitmap(bmp, null, barcodeRect, null)
                    }

                    var bottomY = barcodeBottom + (if (isSmall) 7.5f else 8.5f)
                    if (options.showCodeDigits) {
                        canvas.drawText(ellipsize(sku, codePaint, labelW - padX * 2), centerX, bottomY, codePaint)
                        bottomY += if (isSmall) 8.5f else 10.5f
                    }
                    if (options.showPrice) {
                        canvas.drawText(formatRupiah(product.price), centerX, bottomY, pricePaint)
                    }
                }

                // Subtle branding strictly in the A4 bottom margin (outside all sticker boxes)
                if (showBranding) {
                    val brandText = "${ReceiptBrandingPolicy.BRANDING_LINE} · ${ReceiptBrandingPolicy.BRANDING_DISPLAY_URL} · Hal ${pageIdx + 1}/$pageCount"
                    canvas.drawText(brandText, A4_WIDTH_PT / 2f, A4_HEIGHT_PT - 10f, footerPaint)
                }

                document.finishPage(page)
            }

            FileOutputStream(file).use { document.writeTo(it) }
        } finally {
            document.close()
            bitmapCache.values.forEach { runCatching { it?.recycle() } }
        }
        return file
    }

    private fun ellipsize(text: String, paint: Paint, maxWidth: Float): String {
        if (paint.measureText(text) <= maxWidth) return text
        var trimmed = text
        while (trimmed.length > 2 && paint.measureText("$trimmed…") > maxWidth) {
            trimmed = trimmed.dropLast(1)
        }
        return "$trimmed…"
    }
}
