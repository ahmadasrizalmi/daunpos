package com.daunpos.app.data.license

import android.annotation.SuppressLint
import android.content.Context
import android.os.Build
import android.provider.Settings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.KeyFactory
import java.security.PublicKey
import java.security.Signature
import java.security.spec.X509EncodedKeySpec
import java.util.UUID

data class LicenseInfo(
    val code: String,
    val plan: String,
    val holderName: String,
    val deviceId: String,
    val issuedAt: Long,
    val expiresAt: Long
)

sealed interface LicenseState {
    data object Checking : LicenseState
    data class Active(val info: LicenseInfo) : LicenseState
    data class Inactive(val reason: String? = null) : LicenseState
}

/**
 * Verifikasi token lisensi tanpa dependensi Android agar bisa diuji di JVM.
 * Token = base64url(payload JSON) + "." + base64url(signature ECDSA P-256 raw r||s).
 */
object LicenseTokenVerifier {
    /** Public key server lisensi (SPKI, base64). Private key hanya ada di secret Cloudflare. */
    const val PUBLIC_KEY_B64 =
        "MFkwEwYHKoZIzj0CAQYIKoZIzj0DAQcDQgAE7QEIoYxziHDpAlpneTyZU7v9vragZUDGyC4aDfhUz25K/jUiQ7yqQQaV6E5PwcKnKGOgPITxkJ7Mzmx0TwmBPQ=="

    fun publicKey(b64: String = PUBLIC_KEY_B64): PublicKey =
        KeyFactory.getInstance("EC").generatePublic(X509EncodedKeySpec(base64Decode(b64)))

    /** Mengembalikan info lisensi bila tanda tangan valid dan token milik perangkat ini (tanpa cek kedaluwarsa). */
    fun verify(token: String, deviceId: String, key: PublicKey = publicKey()): LicenseInfo? = runCatching {
        val parts = token.split(".")
        if (parts.size != 2) return null
        val (payloadB64, sigB64) = parts
        val raw = base64Decode(sigB64)
        if (raw.size != 64) return null
        val verifier = Signature.getInstance("SHA256withECDSA")
        verifier.initVerify(key)
        verifier.update(payloadB64.toByteArray(Charsets.US_ASCII))
        if (!verifier.verify(rawToDer(raw))) return null
        val json = JSONObject(String(base64Decode(payloadB64), Charsets.UTF_8))
        if (json.optString("d") != deviceId) return null
        LicenseInfo(
            code = json.optString("c"),
            plan = json.optString("p", "LIFETIME"),
            holderName = json.optString("n"),
            deviceId = json.optString("d"),
            issuedAt = json.optLong("iat"),
            expiresAt = json.optLong("exp")
        )
    }.getOrNull()

    /** WebCrypto menghasilkan tanda tangan r||s (64 byte); Java butuh format DER. */
    internal fun rawToDer(raw: ByteArray): ByteArray {
        fun derInt(part: ByteArray): ByteArray {
            var start = 0
            while (start < part.size - 1 && part[start] == 0.toByte()) start++
            var bytes = part.copyOfRange(start, part.size)
            if (bytes[0].toInt() and 0x80 != 0) bytes = byteArrayOf(0) + bytes
            return byteArrayOf(0x02, bytes.size.toByte()) + bytes
        }
        val seq = derInt(raw.copyOfRange(0, 32)) + derInt(raw.copyOfRange(32, 64))
        return byteArrayOf(0x30, seq.size.toByte()) + seq
    }

    /** Dekoder base64 / base64url sendiri (java.util.Base64 baru tersedia di API 26; minSdk 24). */
    internal fun base64Decode(input: String): ByteArray {
        val alphabet = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/"
        val clean = input.trim().replace('-', '+').replace('_', '/').trimEnd('=')
        val out = ByteArrayOutputStream(clean.length * 3 / 4)
        var buffer = 0
        var bits = 0
        for (ch in clean) {
            val v = alphabet.indexOf(ch)
            require(v >= 0) { "Karakter base64 tidak valid" }
            buffer = (buffer shl 6) or v
            bits += 6
            if (bits >= 8) {
                bits -= 8
                out.write((buffer shr bits) and 0xFF)
            }
        }
        return out.toByteArray()
    }
}

/**
 * Lisensi sementara untuk APK yang dibagikan langsung (sebelum rilis Play Store).
 * - Aktivasi sekali online: kode lisensi diikat ke ID perangkat oleh server.
 * - Token berlaku 30 hari dan diverifikasi offline; diperbarui otomatis saat online.
 * - Bila kode dicabut / dipindah ke HP lain, pembaruan berikutnya mengunci aplikasi.
 */
class LicenseManager(context: Context, private val serverUrl: String) {

    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences("daunpos_license_v1", Context.MODE_PRIVATE)
    private val _state = MutableStateFlow<LicenseState>(LicenseState.Checking)
    val state: StateFlow<LicenseState> = _state.asStateFlow()

    val deviceId: String by lazy { resolveDeviceId() }

    @SuppressLint("HardwareIds")
    private fun resolveDeviceId(): String {
        val androidId = runCatching {
            Settings.Secure.getString(appContext.contentResolver, Settings.Secure.ANDROID_ID)
        }.getOrNull().orEmpty()
        if (androidId.length >= 8 && androidId != "9774d56d682e549c") return "a-$androidId"
        val stored = prefs.getString("fallback_device_id", null)
        if (stored != null) return stored
        val generated = "u-" + UUID.randomUUID().toString()
        prefs.edit().putString("fallback_device_id", generated).apply()
        return generated
    }

    /** Cek token tersimpan (offline). */
    fun loadCached(now: Long = System.currentTimeMillis()) {
        val token = prefs.getString("token", null)
        val info = token?.let { LicenseTokenVerifier.verify(it, deviceId) }
        _state.value = when {
            info == null -> LicenseState.Inactive()
            now > info.expiresAt -> LicenseState.Inactive("Lisensi perlu diperbarui. Sambungkan internet lalu buka ulang aplikasi.")
            else -> LicenseState.Active(info)
        }
    }

    /** Perbarui token saat online bila sudah lebih dari 3 hari, atau bila token sudah kedaluwarsa. */
    suspend fun refreshIfNeeded(now: Long = System.currentTimeMillis()) {
        val code = prefs.getString("code", null) ?: return
        val current = (state.value as? LicenseState.Active)?.info
        if (current != null && now - current.issuedAt < 3L * 24 * 3600 * 1000) return
        when (val res = callServer("/api/license/refresh", code)) {
            is ServerResult.Ok -> store(code, res.token)
            is ServerResult.Rejected -> {
                prefs.edit().remove("token").apply()
                _state.value = LicenseState.Inactive(res.message)
            }
            is ServerResult.NetworkError -> Unit // tetap pakai token lama sampai kedaluwarsa
        }
    }

    suspend fun activate(rawCode: String): String? {
        val code = rawCode.trim().uppercase()
        if (code.isBlank()) return "Masukkan kode lisensi."
        return when (val res = callServer("/api/license/activate", code)) {
            is ServerResult.Ok -> if (store(code, res.token)) null else "Token lisensi tidak valid untuk perangkat ini."
            is ServerResult.Rejected -> res.message
            is ServerResult.NetworkError -> "Tidak bisa terhubung ke server lisensi. Periksa internet. (${res.message})"
        }
    }

    private fun store(code: String, token: String): Boolean {
        val info = LicenseTokenVerifier.verify(token, deviceId) ?: return false
        prefs.edit().putString("code", code).putString("token", token).apply()
        _state.value = LicenseState.Active(info)
        return true
    }

    private sealed interface ServerResult {
        data class Ok(val token: String) : ServerResult
        data class Rejected(val message: String) : ServerResult
        data class NetworkError(val message: String) : ServerResult
    }

    private suspend fun callServer(path: String, code: String): ServerResult = withContext(Dispatchers.IO) {
        runCatching {
            val payload = JSONObject().apply {
                put("code", code)
                put("device_id", deviceId)
                put("device_model", "${Build.MANUFACTURER} ${Build.MODEL}".trim())
                put("app_version", com.daunpos.app.BuildConfig.VERSION_NAME)
            }
            val conn = (URL(serverUrl.trimEnd('/') + path).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 10_000
                readTimeout = 15_000
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
            }
            conn.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }
            val status = conn.responseCode
            val body = runCatching {
                val stream = if (status in 200..299) conn.inputStream else conn.errorStream
                stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            }.getOrDefault("")
            conn.disconnect()
            val json = runCatching { JSONObject(body) }.getOrNull()
            val token = json?.optString("token").orEmpty()
            when {
                status in 200..299 && token.isNotBlank() -> ServerResult.Ok(token)
                status in 400..499 -> ServerResult.Rejected(json?.optString("error").orEmpty().ifBlank { "Lisensi ditolak (HTTP $status)." })
                else -> ServerResult.NetworkError("HTTP $status")
            }
        }.getOrElse { ServerResult.NetworkError(it.message ?: "koneksi gagal") }
    }
}
