package com.daunpos.app.data.security

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Typeface
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object AuditWatermarkUtils {

    fun formatWatermarkTimestamp(epochMs: Long): String {
        val df = SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale("id", "ID"))
        return df.format(Date(epochMs))
    }

    fun buildAuditPhotoFile(photosRootDir: File, timestampMs: Long, entryId: String): File {
        val monthFolder = SimpleDateFormat("yyyy-MM", Locale.US).format(Date(timestampMs))
        val dir = File(photosRootDir, monthFolder)
        if (!dir.exists()) dir.mkdirs()
        val safeId = entryId.replace(Regex("[^A-Za-z0-9_-]"), "").take(12).ifBlank { "log" }
        return File(dir, "AUDIT_${timestampMs}_$safeId.jpg")
    }

    fun rotateAndResizeBitmap(
        source: Bitmap,
        rotationDegrees: Int,
        maxDimension: Int = 640
    ): Bitmap {
        val matrix = Matrix().apply {
            if (rotationDegrees != 0) {
                postRotate(rotationDegrees.toFloat())
            }
        }
        val rotated = if (rotationDegrees != 0) {
            Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
        } else {
            source
        }

        val maxSide = maxOf(rotated.width, rotated.height)
        if (maxSide <= maxDimension) {
            return if (rotated === source) rotated.copy(Bitmap.Config.ARGB_8888, true) else rotated
        }

        val scale = maxDimension.toFloat() / maxSide.toFloat()
        val targetW = (rotated.width * scale).toInt().coerceAtLeast(1)
        val targetH = (rotated.height * scale).toInt().coerceAtLeast(1)
        val scaled = Bitmap.createScaledBitmap(rotated, targetW, targetH, true)
        if (rotated !== source && rotated !== scaled) {
            rotated.recycle()
        }
        return scaled
    }

    fun addAuditWatermark(
        original: Bitmap,
        timestampText: String,
        eventLabel: String,
        actorName: String,
        amountText: String
    ): Bitmap {
        val result = if (original.isMutable && original.config == Bitmap.Config.ARGB_8888) {
            original
        } else {
            original.copy(Bitmap.Config.ARGB_8888, true)
        }
        val canvas = Canvas(result)

        val bgPaint = Paint().apply {
            color = Color.argb(175, 0, 0, 0)
            style = Paint.Style.FILL
        }
        val barHeight = (result.height * 0.17f).coerceIn(58f, 120f)
        canvas.drawRect(
            0f,
            result.height - barHeight,
            result.width.toFloat(),
            result.height.toFloat(),
            bgPaint
        )

        val textSizePx = (result.width * 0.032f).coerceIn(13f, 22f)
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = textSizePx
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(210, 245, 200)
            textSize = (textSizePx * 0.92f).coerceAtLeast(12f)
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
        }

        val padding = 14f
        val actorPart = actorName.trim().takeIf { it.isNotBlank() }?.let { " | $it" }.orEmpty()
        val line1 = "DaunPOS | $timestampText$actorPart"
        val line2 = buildString {
            append(eventLabel)
            if (amountText.isNotBlank()) {
                append(" - ")
                append(amountText)
            }
        }

        val line1Y = result.height - barHeight + textSizePx + 10f
        val line2Y = line1Y + textSizePx + 8f

        canvas.drawText(line1.take(48), padding, line1Y, textPaint)
        canvas.drawText(line2.take(48), padding, line2Y, subPaint)

        return result
    }
}
