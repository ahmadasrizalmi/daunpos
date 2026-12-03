package com.daunpos.app.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class WebhookOrderItem(
    val name: String,
    val sku: String = "",
    val qty: Int = 1,
    val price: Int = 0,
    /** Link file produk digital yang disimpan di pengaturan produk (kosong = bukan produk digital). */
    val digitalUrl: String = "",
    val digitalFileName: String = ""
)

data class WebhookDeliveryResult(
    val ok: Boolean,
    val statusCode: Int,
    val message: String
)

data class DigitalFileUploadResult(
    val ok: Boolean,
    val url: String = "",
    val fileName: String = "",
    val message: String
)

/**
 * Klien BYOK (Bring Your Own Webhook / Cloudflare Worker / VPS) untuk mengirim trigger
 * pengiriman produk digital otomatis ke server milik merchant saat transaksi lunas.
 * Server meneruskan file ke email (Mailketing) dan/atau WhatsApp Cloud API resmi (Meta).
 */
object WebhookDeliveryClient {

    /** Batas ukuran upload file digital ke server (KV Cloudflare maks. 25 MB per nilai). */
    const val MAX_UPLOAD_BYTES = 20L * 1024 * 1024

    /**
     * Normalisasi nomor WhatsApp Indonesia ke format internasional tanpa "+", mis. 0812-3456 -> 628123456.
     * Mengembalikan string kosong bila nomor tidak masuk akal.
     */
    fun normalizeWhatsAppNumber(raw: String): String {
        var digits = raw.filter { it.isDigit() }
        if (digits.isEmpty()) return ""
        digits = when {
            digits.startsWith("0") -> "62" + digits.drop(1)
            digits.startsWith("8") -> "62$digits"
            else -> digits
        }
        return if (digits.length in 10..15) digits else ""
    }

    /** Basis URL server dari URL webhook, mis. https://dl.asridigital.com/api/fulfill -> https://dl.asridigital.com */
    fun serverBaseUrl(webhookUrl: String): String =
        webhookUrl.trim().removeSuffix("/").removeSuffix("/api/fulfill").removeSuffix("/")

    suspend fun sendFulfillmentWebhook(
        webhookUrl: String,
        apiKey: String,
        orderId: String,
        customerEmail: String,
        customerName: String,
        customerPhone: String = "",
        storeName: String = "",
        sendWhatsApp: Boolean = false,
        amount: Int,
        paymentMethod: String,
        items: List<WebhookOrderItem>
    ): WebhookDeliveryResult = withContext(Dispatchers.IO) {
        val cleanUrl = webhookUrl.trim()
        val cleanEmail = customerEmail.trim().takeIf { it.contains("@") }.orEmpty()
        val waNumber = if (sendWhatsApp) normalizeWhatsAppNumber(customerPhone) else ""
        if (cleanUrl.isBlank() || (!cleanUrl.startsWith("https://") && !cleanUrl.startsWith("http://"))) {
            return@withContext WebhookDeliveryResult(false, 0, "URL Webhook tidak valid")
        }
        if (cleanEmail.isBlank() && waNumber.isBlank()) {
            return@withContext WebhookDeliveryResult(false, 0, "Email / nomor WhatsApp pelanggan tidak valid")
        }

        runCatching {
            val channels = JSONArray().apply {
                if (cleanEmail.isNotBlank()) put("email")
                if (waNumber.isNotBlank()) put("whatsapp")
            }
            val payload = JSONObject().apply {
                put("order_id", orderId)
                put("customer_email", cleanEmail)
                put("customer_phone", waNumber)
                put("customer_name", customerName.ifBlank { "Pelanggan" })
                put("store_name", storeName)
                put("channels", channels)
                put("amount", amount)
                put("payment_method", paymentMethod)
                put("paid_at", System.currentTimeMillis())
                put("items", JSONArray().apply {
                    items.forEach { item ->
                        put(JSONObject().apply {
                            put("name", item.name)
                            put("sku", item.sku.ifBlank { item.name.lowercase().replace(" ", "-") })
                            put("qty", item.qty)
                            put("price", item.price)
                            if (item.digitalUrl.isNotBlank()) {
                                put("digital_url", item.digitalUrl)
                                put("digital_filename", item.digitalFileName)
                            }
                        })
                    }
                })
            }

            val conn = (URL(cleanUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 12_000
                // WhatsApp: server mengunduh file lalu mengunggahnya ke Meta sebelum mengirim.
                readTimeout = 45_000
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
                if (apiKey.isNotBlank()) {
                    setRequestProperty("X-API-Key", apiKey.trim())
                    setRequestProperty("Authorization", "Bearer ${apiKey.trim()}")
                }
            }
            conn.outputStream.use { os ->
                os.write(payload.toString().toByteArray(Charsets.UTF_8))
            }
            val code = conn.responseCode
            val body = runCatching {
                val stream = if (code in 200..299) conn.inputStream else conn.errorStream
                stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            }.getOrDefault("")
            conn.disconnect()

            val json = runCatching { JSONObject(body) }.getOrNull()
            val channelSummary = json?.optJSONObject("channels")?.let { describeChannels(it) }.orEmpty()
            if (code in 200..299) {
                WebhookDeliveryResult(
                    true,
                    code,
                    channelSummary.ifBlank { "Produk digital berhasil dikirim ke ${cleanEmail.ifBlank { waNumber }}" }
                )
            } else {
                val errMsg = json?.optString("error").orEmpty()
                WebhookDeliveryResult(
                    false,
                    code,
                    channelSummary.ifBlank { errMsg.ifBlank { "Server menolak permintaan (HTTP $code)" } }
                )
            }
        }.getOrElse { err ->
            WebhookDeliveryResult(false, -1, "Gagal menghubungi server: ${err.message ?: "Koneksi terputus"}")
        }
    }

    internal fun describeChannels(channels: JSONObject): String {
        val parts = mutableListOf<String>()
        channels.optJSONObject("email")?.let { ch ->
            parts += if (ch.optBoolean("ok")) "Email ✓ ${ch.optString("to")}"
            else "Email ✗ ${ch.optString("error").ifBlank { "gagal" }}"
        }
        channels.optJSONObject("whatsapp")?.let { ch ->
            parts += if (ch.optBoolean("ok")) "WhatsApp ✓ ${ch.optString("to")}"
            else "WhatsApp ✗ ${ch.optString("error").ifBlank { "gagal" }}"
        }
        return parts.joinToString(" · ")
    }

    /**
     * Mengunggah file produk digital (PDF/brosur/e-book) ke server BYOK agar punya link publik
     * yang stabil untuk email & WhatsApp. Mengembalikan URL file di server.
     */
    suspend fun uploadDigitalFile(
        webhookUrl: String,
        apiKey: String,
        fileName: String,
        mimeType: String,
        bytes: ByteArray
    ): DigitalFileUploadResult = withContext(Dispatchers.IO) {
        val base = serverBaseUrl(webhookUrl)
        if (!base.startsWith("https://") && !base.startsWith("http://")) {
            return@withContext DigitalFileUploadResult(false, message = "Isi URL Webhook di Pengaturan > Auto-Kirim Produk Digital dulu.")
        }
        if (apiKey.isBlank()) {
            return@withContext DigitalFileUploadResult(false, message = "Isi API Key server di Pengaturan > Auto-Kirim Produk Digital dulu.")
        }
        if (bytes.isEmpty()) {
            return@withContext DigitalFileUploadResult(false, message = "File kosong.")
        }
        if (bytes.size > MAX_UPLOAD_BYTES) {
            return@withContext DigitalFileUploadResult(false, message = "File terlalu besar (maks. 20 MB). Gunakan link Google Drive.")
        }
        val safeName = fileName.ifBlank { "file.pdf" }
        runCatching {
            val endpoint = "$base/api/files?name=" + URLEncoder.encode(safeName, "UTF-8")
            val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 12_000
                readTimeout = 60_000
                doOutput = true
                setFixedLengthStreamingMode(bytes.size)
                setRequestProperty("Content-Type", mimeType.ifBlank { "application/octet-stream" })
                setRequestProperty("X-API-Key", apiKey.trim())
            }
            conn.outputStream.use { it.write(bytes) }
            val code = conn.responseCode
            val body = runCatching {
                val stream = if (code in 200..299) conn.inputStream else conn.errorStream
                stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            }.getOrDefault("")
            conn.disconnect()
            val json = runCatching { JSONObject(body) }.getOrNull()
            val url = json?.optString("url").orEmpty()
            if (code in 200..299 && url.isNotBlank()) {
                DigitalFileUploadResult(true, url, json?.optString("name").orEmpty().ifBlank { safeName }, "File tersimpan di server.")
            } else {
                DigitalFileUploadResult(
                    false,
                    message = json?.optString("error").orEmpty().ifBlank { "Upload gagal (HTTP $code)" }
                )
            }
        }.getOrElse { err ->
            DigitalFileUploadResult(false, message = "Upload gagal: ${err.message ?: "periksa internet"}")
        }
    }

    /**
     * Kirim link hasil pekerjaan jasa (mis. folder Google Drive) ke WhatsApp dan/atau email pelanggan
     * lewat endpoint server `/api/service-result`.
     */
    suspend fun sendServiceResult(
        webhookUrl: String,
        apiKey: String,
        orderId: String,
        customerName: String,
        customerPhone: String,
        customerEmail: String,
        sendWhatsApp: Boolean,
        sendEmail: Boolean,
        storeName: String,
        serviceName: String,
        resultUrl: String,
        note: String,
        balance: Int
    ): WebhookDeliveryResult = withContext(Dispatchers.IO) {
        val base = serverBaseUrl(webhookUrl)
        if (!base.startsWith("https://") && !base.startsWith("http://")) {
            return@withContext WebhookDeliveryResult(false, 0, "Isi URL server di Pengaturan > Auto-Kirim Produk Digital dulu.")
        }
        val cleanLink = resultUrl.trim()
        if (!cleanLink.startsWith("https://")) {
            return@withContext WebhookDeliveryResult(false, 0, "Link hasil harus diawali https:// (mis. link folder Google Drive).")
        }
        val waNumber = if (sendWhatsApp) normalizeWhatsAppNumber(customerPhone) else ""
        val email = if (sendEmail) customerEmail.trim().takeIf { it.contains("@") }.orEmpty() else ""
        if (waNumber.isBlank() && email.isBlank()) {
            return@withContext WebhookDeliveryResult(false, 0, "No. WhatsApp / email pelanggan di invoice belum diisi atau tidak valid.")
        }
        runCatching {
            val payload = JSONObject().apply {
                put("order_id", orderId)
                put("customer_name", customerName.ifBlank { "Pelanggan" })
                put("customer_phone", waNumber)
                put("customer_email", email)
                put("channels", JSONArray().apply {
                    if (waNumber.isNotBlank()) put("whatsapp")
                    if (email.isNotBlank()) put("email")
                })
                put("store_name", storeName)
                put("service_name", serviceName)
                put("gallery_url", cleanLink)
                put("note", note.trim())
                put("balance", balance)
            }
            val conn = (URL("$base/api/service-result").openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 12_000
                readTimeout = 30_000
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
                setRequestProperty("X-API-Key", apiKey.trim())
            }
            conn.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }
            val code = conn.responseCode
            val body = runCatching {
                val stream = if (code in 200..299) conn.inputStream else conn.errorStream
                stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            }.getOrDefault("")
            conn.disconnect()
            val json = runCatching { JSONObject(body) }.getOrNull()
            val summary = json?.optJSONObject("channels")?.let { describeChannels(it) }.orEmpty()
            WebhookDeliveryResult(
                code in 200..299,
                code,
                summary.ifBlank { json?.optString("error").orEmpty().ifBlank { "Server merespons HTTP $code" } }
            )
        }.getOrElse { err ->
            WebhookDeliveryResult(false, -1, "Gagal menghubungi server: ${err.message ?: "periksa internet"}")
        }
    }

    suspend fun testConnection(webhookUrl: String, apiKey: String): WebhookDeliveryResult = withContext(Dispatchers.IO) {
        val cleanUrl = webhookUrl.trim()
        if (cleanUrl.isBlank() || (!cleanUrl.startsWith("https://") && !cleanUrl.startsWith("http://"))) {
            return@withContext WebhookDeliveryResult(false, 0, "Masukkan URL Webhook (https://...)")
        }
        val baseHealthUrl = serverBaseUrl(cleanUrl) + "/health"
        runCatching {
            val conn = (URL(baseHealthUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8_000
                readTimeout = 8_000
                if (apiKey.isNotBlank()) {
                    setRequestProperty("X-API-Key", apiKey.trim())
                }
            }
            val code = conn.responseCode
            val body = runCatching {
                conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            }.getOrDefault("")
            conn.disconnect()
            if (code in 200..299) {
                val wa = runCatching { JSONObject(body).optJSONObject("whatsapp") }.getOrNull()
                val waNote = when {
                    wa == null -> ""
                    wa.optBoolean("configured") -> " · WhatsApp API siap (template: ${wa.optString("template")})"
                    else -> " · WhatsApp API belum dikonfigurasi di server"
                }
                WebhookDeliveryResult(true, code, "Terhubung ke server webhook (HTTP $code)$waNote")
            } else {
                WebhookDeliveryResult(false, code, "Server merespons HTTP $code")
            }
        }.getOrElse { err ->
            WebhookDeliveryResult(false, -1, "Tidak dapat terhubung: ${err.message ?: "Periksa URL/internet"}")
        }
    }
}
