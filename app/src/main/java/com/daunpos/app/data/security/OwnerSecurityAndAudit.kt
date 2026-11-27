package com.daunpos.app.data.security

import com.daunpos.app.data.PinHasher
import com.daunpos.app.data.formatRupiah
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

enum class ProtectedArea(
    val id: String,
    val label: String,
    val subtitle: String,
    val defaultLocked: Boolean
) {
    PAYMENT_FINANCE(
        id = "PAYMENT_FINANCE",
        label = "QRIS & Rekening Bank",
        subtitle = "Lindungi QRIS merchant & nomor rekening tujuan pembayaran",
        defaultLocked = true
    ),
    FINANCIAL_REPORTS(
        id = "FINANCIAL_REPORTS",
        label = "Laporan Laba & HPP",
        subtitle = "Batasi akses laporan omzet, HPP, dan laba kotor",
        defaultLocked = true
    ),
    CANCEL_TRANSACTION(
        id = "CANCEL_TRANSACTION",
        label = "Pembatalan Nota / Invoice",
        subtitle = "Wajib PIN Pemilik sebelum membatalkan transaksi",
        defaultLocked = true
    ),
    SECURITY_AND_PROFILE(
        id = "SECURITY_AND_PROFILE",
        label = "Profil Toko, PIN & Log Aktivitas",
        subtitle = "Lindungi profil bisnis, ganti PIN, dan log anti-kecurangan",
        defaultLocked = true
    ),
    PRODUCT_PRICING(
        id = "PRODUCT_PRICING",
        label = "Manajemen Produk & Harga",
        subtitle = "Cegah perubahan harga jual, HPP, stok, atau hapus produk",
        defaultLocked = false
    ),
    PROMO_DISCOUNT(
        id = "PROMO_DISCOUNT",
        label = "Promo & Diskon",
        subtitle = "Lindungi pengaturan aturan diskon & paket promo",
        defaultLocked = false
    ),
    RECEIPT_AND_NOTIF(
        id = "RECEIPT_AND_NOTIF",
        label = "Struk & Notifikasi Pembayaran",
        subtitle = "Lindungi tampilan struk, WhatsApp, & deteksi pembayaran",
        defaultLocked = false
    );

    companion object {
        fun defaultLockedSet(): Set<ProtectedArea> = entries.filter { it.defaultLocked }.toSet()
        fun fromId(id: String): ProtectedArea? = entries.find { it.id == id }
    }
}

data class OwnerLockConfig(
    val enabled: Boolean = false,
    val pinHash: String = "",
    val pinSalt: String = "",
    val lockedAreas: Set<ProtectedArea> = ProtectedArea.defaultLockedSet()
) {
    val hasPinConfigured: Boolean
        get() = pinHash.isNotBlank() && pinSalt.isNotBlank()

    fun isAreaProtected(area: ProtectedArea): Boolean =
        enabled && hasPinConfigured && area in lockedAreas

    fun verifyPin(candidatePin: String): Boolean {
        if (!hasPinConfigured || candidatePin.length !in 4..6) return false
        return PinHasher.verify(candidatePin, pinSalt, pinHash)
    }

    companion object {
        fun createWithPin(
            pin: String,
            enabled: Boolean = true,
            lockedAreas: Set<ProtectedArea> = ProtectedArea.defaultLockedSet()
        ): OwnerLockConfig {
            require(pin.length in 4..6 && pin.all { it.isDigit() }) {
                "PIN Pemilik harus terdiri dari 4–6 angka."
            }
            val salt = PinHasher.generateSalt()
            val hash = PinHasher.hash(pin, salt)
            return OwnerLockConfig(
                enabled = enabled,
                pinHash = hash,
                pinSalt = salt,
                lockedAreas = lockedAreas
            )
        }
    }
}

enum class AuditSeverity(val label: String) {
    NORMAL("Normal"),
    WARNING("Peringatan"),
    CRITICAL("Krusial")
}

enum class AuditAction(
    val id: String,
    val label: String,
    val severity: AuditSeverity
) {
    SALE_COMPLETED("SALE_COMPLETED", "Transaksi Selesai", AuditSeverity.NORMAL),
    TRANSACTION_CANCELLED("TRANSACTION_CANCELLED", "Nota / Transaksi Dibatalkan", AuditSeverity.CRITICAL),
    INVOICE_CANCELLED("INVOICE_CANCELLED", "Invoice Jasa Dibatalkan", AuditSeverity.CRITICAL),
    RECEIPT_PRINTED("RECEIPT_PRINTED", "Cetak Struk / QRIS", AuditSeverity.WARNING),
    PRODUCT_MODIFIED("PRODUCT_MODIFIED", "Ubah Produk / Harga / Stok", AuditSeverity.WARNING),
    PRODUCT_DELETED("PRODUCT_DELETED", "Hapus Produk", AuditSeverity.CRITICAL),
    PAYMENT_CONFIG_CHANGED("PAYMENT_CONFIG_CHANGED", "Ubah QRIS / Rekening Bank", AuditSeverity.CRITICAL),
    SECURITY_CONFIG_CHANGED("SECURITY_CONFIG_CHANGED", "Ubah Pengaturan Keamanan", AuditSeverity.CRITICAL),
    PIN_ACCESS_DENIED("PIN_ACCESS_DENIED", "Gagal PIN Pemilik", AuditSeverity.CRITICAL);

    companion object {
        fun fromId(id: String): AuditAction =
            entries.find { it.id == id } ?: SALE_COMPLETED
    }
}

data class ActivityAuditEntry(
    val id: String = UUID.randomUUID().toString().take(12),
    val timestamp: Long = System.currentTimeMillis(),
    val action: AuditAction,
    val summary: String,
    val detail: String = "",
    val amount: Int? = null
)

/**
 * Append-only per-workspace Activity & Anti-Fraud Audit Logger.
 * Tracks cancellations, reprints, price/stock edits, payment config edits, and failed owner PIN attempts.
 */
class ActivityAuditLogger(private val auditDir: File) {

    private fun fileFor(businessId: String): File {
        val safeId = businessId.ifBlank { "default" }.replace(Regex("[^A-Za-z0-9_-]"), "_")
        return File(auditDir, "audit_log_$safeId.jsonl")
    }

    @Synchronized
    fun append(businessId: String, entry: ActivityAuditEntry) {
        runCatching {
            auditDir.mkdirs()
            val file = fileFor(businessId)
            val json = JSONObject().apply {
                put("id", entry.id)
                put("ts", entry.timestamp)
                put("action", entry.action.id)
                put("summary", entry.summary)
                put("detail", entry.detail)
                if (entry.amount != null) put("amount", entry.amount)
            }
            file.appendText(json.toString() + "\n", Charsets.UTF_8)
        }
    }

    @Synchronized
    fun loadRecent(businessId: String, limit: Int = 250): List<ActivityAuditEntry> {
        val file = fileFor(businessId)
        if (!file.exists()) return emptyList()
        return runCatching {
            file.readLines(Charsets.UTF_8)
                .asReversed()
                .asSequence()
                .mapNotNull { parseLine(it) }
                .take(limit)
                .toList()
        }.getOrDefault(emptyList())
    }

    private fun parseLine(line: String): ActivityAuditEntry? {
        if (line.isBlank()) return null
        return runCatching {
            val obj = JSONObject(line)
            ActivityAuditEntry(
                id = obj.optString("id", ""),
                timestamp = obj.optLong("ts", 0L),
                action = AuditAction.fromId(obj.optString("action", "")),
                summary = obj.optString("summary", ""),
                detail = obj.optString("detail", ""),
                amount = if (obj.has("amount")) obj.optInt("amount") else null
            )
        }.getOrNull()
    }

    companion object {
        fun formatExportReport(storeName: String, entries: List<ActivityAuditEntry>): String {
            val df = SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale("id", "ID"))
            val criticalCount = entries.count { it.action.severity == AuditSeverity.CRITICAL }
            val warningCount = entries.count { it.action.severity == AuditSeverity.WARNING }
            return buildString {
                appendLine("=== LOG AKTIVITAS & ANTI-KECURANGAN — DAUN POS ===")
                appendLine("Usaha : $storeName")
                appendLine("Total : ${entries.size} catatan (Krusial: $criticalCount | Peringatan: $warningCount)")
                appendLine("--------------------------------------------------")
                entries.forEach { e ->
                    val amt = e.amount?.let { " · ${formatRupiah(it)}" }.orEmpty()
                    appendLine("[${df.format(Date(e.timestamp))}] [${e.action.severity.label.uppercase()}] ${e.action.label}$amt")
                    appendLine("  ${e.summary}")
                    if (e.detail.isNotBlank()) appendLine("  Detail: ${e.detail}")
                }
            }
        }
    }
}
