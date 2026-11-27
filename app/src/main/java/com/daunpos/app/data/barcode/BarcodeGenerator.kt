package com.daunpos.app.data.barcode

import android.graphics.Bitmap
import android.graphics.Color
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.MultiFormatWriter

enum class BarcodeFormatOption(
    val id: String,
    val label: String,
    val example: String
) {
    CODE_128("CODE_128", "Code-128 (Ringkas)", "DP-000142"),
    EAN_13("EAN_13", "EAN-13 (20...)", "2000000001426");

    companion object {
        fun fromId(id: String?): BarcodeFormatOption =
            entries.find { it.id.equals(id, ignoreCase = true) } ?: CODE_128
    }
}

/**
 * Offline internal barcode generator & ZXing 1D bitmap renderer.
 * Supports compact Code-128 (with customizable prefix) and GS1 in-store EAN-13 (prefix 20).
 */
object BarcodeGenerator {

    fun sanitizePrefix(raw: String): String {
        val cleaned = raw.uppercase()
            .filter { it.isLetterOrDigit() || it == '-' }
            .take(6)
        return cleaned.ifBlank { "DP-" }
    }

    fun computeEan13CheckDigit(first12Digits: String): Char {
        require(first12Digits.length == 12 && first12Digits.all { it.isDigit() }) {
            "EAN-13 memerlukan tepat 12 digit awal."
        }
        var sum = 0
        for (i in 0 until 12) {
            val digit = first12Digits[i] - '0'
            sum += if (i % 2 == 0) digit else digit * 3
        }
        val check = (10 - (sum % 10)) % 10
        return ('0' + check)
    }

    fun isValidEan13(code: String): Boolean {
        val trimmed = code.trim()
        if (trimmed.length != 13 || !trimmed.all { it.isDigit() }) return false
        return computeEan13CheckDigit(trimmed.substring(0, 12)) == trimmed[12]
    }

    fun nextCode(
        existingCodes: Collection<String>,
        format: BarcodeFormatOption,
        prefix: String = "DP-"
    ): String {
        val normalizedExisting = existingCodes
            .map { it.trim().uppercase() }
            .filter { it.isNotEmpty() }
            .toSet()

        when (format) {
            BarcodeFormatOption.CODE_128 -> {
                val safePrefix = sanitizePrefix(prefix)
                var seq = 1
                // Start after highest existing numeric suffix with the same prefix
                normalizedExisting.forEach { existing ->
                    if (existing.startsWith(safePrefix)) {
                        val num = existing.removePrefix(safePrefix).toIntOrNull()
                        if (num != null && num >= seq) {
                            seq = num + 1
                        }
                    }
                }
                while (true) {
                    val candidate = safePrefix + seq.toString().padStart(6, '0')
                    if (candidate.uppercase() !in normalizedExisting) return candidate
                    seq++
                }
            }

            BarcodeFormatOption.EAN_13 -> {
                var seq = 1L
                normalizedExisting.forEach { existing ->
                    if (existing.length == 13 && existing.startsWith("20") && existing.all { it.isDigit() }) {
                        val num = existing.substring(2, 12).toLongOrNull()
                        if (num != null && num >= seq) {
                            seq = num + 1L
                        }
                    }
                }
                while (true) {
                    val body12 = "20" + seq.toString().padStart(10, '0')
                    val candidate = body12 + computeEan13CheckDigit(body12)
                    if (candidate !in normalizedExisting) return candidate
                    seq++
                }
            }
        }
    }

    fun renderBarcodeBitmap(
        code: String,
        widthPx: Int = 420,
        heightPx: Int = 120
    ): Bitmap? {
        val clean = code.trim()
        if (clean.isEmpty() || widthPx <= 0 || heightPx <= 0) return null
        val format = if (isValidEan13(clean)) BarcodeFormat.EAN_13 else BarcodeFormat.CODE_128
        return runCatching {
            val hints = mapOf(EncodeHintType.MARGIN to 1)
            val bitMatrix = MultiFormatWriter().encode(clean, format, widthPx, heightPx, hints)
            val w = bitMatrix.width
            val h = bitMatrix.height
            val pixels = IntArray(w * h)
            for (y in 0 until h) {
                val offset = y * w
                for (x in 0 until w) {
                    pixels[offset + x] = if (bitMatrix.get(x, y)) Color.BLACK else Color.WHITE
                }
            }
            Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply {
                setPixels(pixels, 0, w, 0, 0, w, h)
            }
        }.getOrNull()
    }
}
