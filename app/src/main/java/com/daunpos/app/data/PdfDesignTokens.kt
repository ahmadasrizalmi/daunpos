package com.daunpos.app.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import com.daunpos.app.R

/** Shared visual styling for all DaunPOS PDF documents (Sales Report, Service Invoice, Payment Receipt). */
internal object PdfDesignTokens {
    val GREEN_DEEP = Color.rgb(47, 125, 50)       // #2F7D32
    val GREEN_MID = Color.rgb(88, 174, 58)        // #58AE3A
    val GREEN_GLOW = Color.rgb(155, 212, 73)      // #9BD449
    val GREEN_SOFT = Color.rgb(240, 247, 232)     // #F0F7E8
    val MINT = Color.rgb(221, 236, 200)           // #DDECC8
    val INK = Color.rgb(31, 41, 55)               // #1F2937
    val INK_SOFT = Color.rgb(102, 112, 133)       // #667085
    val LINE_SOFT = Color.rgb(232, 236, 239)      // #E8ECEF
    val BG_ROW = Color.rgb(248, 250, 249)
    val AMBER = Color.rgb(217, 145, 33)           // #D99121
    val AMBER_SOFT = Color.rgb(255, 246, 231)     // #FFF6E7

    fun brandGradientPaint(width: Float, height: Float = 8f): Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        shader = LinearGradient(
            0f, 0f, width, height,
            intArrayOf(GREEN_GLOW, GREEN_MID, GREEN_DEEP),
            floatArrayOf(0f, 0.48f, 1f),
            Shader.TileMode.CLAMP
        )
    }

    fun drawOfficialLogo(context: Context, canvas: Canvas, left: Float, top: Float, size: Float) {
        runCatching {
            val bmp: Bitmap = BitmapFactory.decodeResource(context.resources, R.drawable.logo_daunpos) ?: return
            drawRoundedBitmap(canvas, bmp, left, top, size)
            bmp.recycle()
        }
    }

    /** Draws user's custom business logo when available, falling back to official DaunPOS logo. */
    fun drawStoreOrOfficialLogo(
        context: Context,
        canvas: Canvas,
        logoPath: String?,
        left: Float,
        top: Float,
        size: Float
    ) {
        if (!logoPath.isNullOrBlank()) {
            val drawn = runCatching {
                val file = java.io.File(logoPath)
                if (!file.exists()) return@runCatching false
                val bmp = BitmapFactory.decodeFile(file.absolutePath) ?: return@runCatching false
                drawRoundedBitmap(canvas, bmp, left, top, size)
                bmp.recycle()
                true
            }.getOrDefault(false)
            if (drawn) return
        }
        drawOfficialLogo(context, canvas, left, top, size)
    }

    private fun drawRoundedBitmap(canvas: Canvas, bmp: Bitmap, left: Float, top: Float, size: Float) {
        val rect = RectF(left, top, left + size, top + size)
        val radius = size * 0.28f
        val path = Path().apply { addRoundRect(rect, radius, radius, Path.Direction.CW) }
        canvas.save()
        canvas.clipPath(path)
        canvas.drawBitmap(bmp, null, rect, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        canvas.restore()
    }
}
