package com.daunpos.app.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class TelegramPairResult(
    val ok: Boolean,
    val syncToken: String = "",
    val chatTitle: String = "",
    val message: String = ""
)

/**
 * Klien 2-Arah DaunPOS <-> @daunpos_bot (via Cloudflare Worker dl.asridigital.com).
 * Mendukung pairing 6 digit per workspace bisnis, push transaksi real-time, dan alert anti-fraud/void.
 */
object TelegramMonitorClient {

    const val DEFAULT_BASE_URL = "https://dl.asridigital.com"

    suspend fun pairWorkspace(
        pairingCode: String,
        businessId: String,
        storeName: String,
        baseUrl: String = DEFAULT_BASE_URL
    ): TelegramPairResult = withContext(Dispatchers.IO) {
        val cleanCode = pairingCode.filter(Char::isDigit)
        if (cleanCode.length != 6) {
            return@withContext TelegramPairResult(false, message = "Kode pairing harus 6 digit dari @daunpos_bot.")
        }
        runCatching {
            val payload = JSONObject().apply {
                put("pairing_code", cleanCode)
                put("business_id", businessId.ifBlank { "default" })
                put("store_name", storeName.ifBlank { "Toko DaunPOS" })
            }
            val conn = (URL("${baseUrl.trimEnd('/')}/api/telegram/pair").openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 12_000
                readTimeout = 15_000
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
            }
            conn.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }
            val code = conn.responseCode
            val body = runCatching {
                val stream = if (code in 200..299) conn.inputStream else conn.errorStream
                stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            }.getOrDefault("")
            conn.disconnect()

            val json = runCatching { JSONObject(body) }.getOrNull()
            if (code in 200..299 && json?.optBoolean("ok") == true) {
                TelegramPairResult(
                    ok = true,
                    syncToken = json.optString("sync_token"),
                    chatTitle = json.optString("chat_title", "Owner Telegram"),
                    message = "Terhubung ke Telegram (${json.optString("chat_title", "Owner")})!"
                )
            } else {
                TelegramPairResult(
                    ok = false,
                    message = json?.optString("error")?.takeIf { it.isNotBlank() }
                        ?: "Pairing gagal (HTTP $code)."
                )
            }
        }.getOrElse { err ->
            TelegramPairResult(false, message = "Gagal menghubungi server: ${err.message ?: "Periksa internet"}")
        }
    }

    suspend fun pushSale(
        syncToken: String,
        storeName: String,
        tx: Transaction,
        cashierName: String,
        baseUrl: String = DEFAULT_BASE_URL
    ): Boolean = withContext(Dispatchers.IO) {
        if (syncToken.isBlank()) return@withContext false
        val payload = JSONObject().apply {
            put("type", "SALE")
            put("store_name", storeName)
            put("order_id", tx.id)
            put("amount", tx.total)
            put("payment_method", tx.paymentMethod.label)
            put("customer_name", tx.customerName)
            put("cashier_name", cashierName)
            put("timestamp", tx.dateTime)
            put("items", JSONArray().apply {
                tx.items.forEach { item ->
                    put(JSONObject().apply {
                        put("name", item.name)
                        put("qty", item.quantity)
                        put("price", item.price)
                    })
                }
            })
        }
        postSync(syncToken, payload, baseUrl)
    }

    suspend fun pushVoidOrAudit(
        syncToken: String,
        storeName: String,
        type: String,
        orderId: String,
        summary: String,
        detail: String,
        amount: Int?,
        cashierName: String,
        baseUrl: String = DEFAULT_BASE_URL
    ): Boolean = withContext(Dispatchers.IO) {
        if (syncToken.isBlank()) return@withContext false
        val payload = JSONObject().apply {
            put("type", type)
            put("store_name", storeName)
            put("order_id", orderId)
            put("summary", summary)
            put("detail", detail)
            if (amount != null) put("amount", amount)
            put("cashier_name", cashierName)
            put("timestamp", System.currentTimeMillis())
        }
        postSync(syncToken, payload, baseUrl)
    }

    private fun postSync(syncToken: String, payload: JSONObject, baseUrl: String): Boolean {
        return runCatching {
            val conn = (URL("${baseUrl.trimEnd('/')}/api/telegram/sync").openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 10_000
                readTimeout = 12_000
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
                setRequestProperty("X-Sync-Token", syncToken.trim())
            }
            conn.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }
            val code = conn.responseCode
            conn.disconnect()
            code in 200..299
        }.getOrDefault(false)
    }
}
