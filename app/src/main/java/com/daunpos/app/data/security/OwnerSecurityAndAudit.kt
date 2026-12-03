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
    val lockedAreas: Set<ProtectedArea> = ProtectedArea.defaultLockedSet(),
    val selfieAuditEnabled: Boolean = false,
    val selfieOnCheckout: Boolean = false,
    val retentionDays: Int = 60
) {
    val hasPinConfigured: Boolean
        get() = pinHash.isNotBlank() && pinSalt.isNotBlank()

    fun isAreaProtected(area: ProtectedArea, isCashierMode: Boolean = false): Boolean {
        if (isCashierMode) {
            // Di Mode Kasir, Keamanan & Log Aktivitas WAJIB terkunci agar tidak bisa dimatikan kasir
            if (area == ProtectedArea.SECURITY_AND_PROFILE) return true
            return area in lockedAreas
        }
        if (!enabled || !hasPinConfigured) return false
        if (area == ProtectedArea.SECURITY_AND_PROFILE) return true
        return area in lockedAreas
    }

    fun verifyPin(candidatePin: String): Boolean {
        if (!hasPinConfigured || candidatePin.length !in 4..6) return false
        return PinHasher.verify(candidatePin, pinSalt, pinHash)
    }

    companion object {
        fun createWithPin(
            pin: String,
            enabled: Boolean = true,
            lockedAreas: Set<ProtectedArea> = ProtectedArea.defaultLockedSet(),
            selfieAuditEnabled: Boolean = false,
            selfieOnCheckout: Boolean = false,
            retentionDays: Int = 60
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
                lockedAreas = lockedAreas + ProtectedArea.SECURITY_AND_PROFILE,
                selfieAuditEnabled = selfieAuditEnabled,
                selfieOnCheckout = selfieOnCheckout,
                retentionDays = retentionDays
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
    ITEM_VOID("ITEM_VOID", "Hapus Item / Keranjang", AuditSeverity.WARNING),
    MANUAL_DISCOUNT("MANUAL_DISCOUNT", "Diskon Manual", AuditSeverity.WARNING),
    TRANSACTION_CANCELLED("TRANSACTION_CANCELLED", "Nota / Transaksi Dibatalkan", AuditSeverity.CRITICAL),
    INVOICE_CANCELLED("INVOICE_CANCELLED", "Invoice Jasa Dibatalkan", AuditSeverity.CRITICAL),
    RECEIPT_PRINTED("RECEIPT_PRINTED", "Cetak Struk / QRIS", AuditSeverity.NORMAL),
    RECEIPT_REPRINTED("RECEIPT_REPRINTED", "Cetak Ulang Struk", AuditSeverity.WARNING),
    PRODUCT_MODIFIED("PRODUCT_MODIFIED", "Ubah Produk / Harga / Stok", AuditSeverity.WARNING),
    PRODUCT_DELETED("PRODUCT_DELETED", "Hapus Produk", AuditSeverity.CRITICAL),
    PAYMENT_CONFIG_CHANGED("PAYMENT_CONFIG_CHANGED", "Ubah QRIS / Rekening Bank", AuditSeverity.CRITICAL),
    PROFILE_MODIFIED("PROFILE_MODIFIED", "Ubah Profil Toko", AuditSeverity.WARNING),
    SECURITY_CONFIG_CHANGED("SECURITY_CONFIG_CHANGED", "Ubah Pengaturan Keamanan", AuditSeverity.CRITICAL),
    CASHIER_MODE_CHANGED("CASHIER_MODE_CHANGED", "Ganti Mode Pemilik / Kasir", AuditSeverity.NORMAL),
    PIN_ACCESS_DENIED("PIN_ACCESS_DENIED", "Gagal PIN Pemilik", AuditSeverity.CRITICAL);

    fun shouldTriggerSelfie(selfieOnCheckout: Boolean): Boolean = when (this) {
        TRANSACTION_CANCELLED,
        INVOICE_CANCELLED,
        PAYMENT_CONFIG_CHANGED,
        PRODUCT_DELETED,
        PIN_ACCESS_DENIED,
        RECEIPT_REPRINTED,
        ITEM_VOID,
        MANUAL_DISCOUNT -> true
        SALE_COMPLETED -> selfieOnCheckout
        else -> false
    }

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
    val amount: Int? = null,
    val actorName: String = "",
    val photoPath: String? = null
)

/**
 * Append-only per-workspace Activity & Anti-Fraud Audit Logger.
 * Tracks cancellations, reprints, voids, manual discounts, price/stock edits,
 * payment config edits, failed owner PIN attempts, and optional selfie audit photos.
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
            file.appendText(toJsonLine(entry) + "\n", Charsets.UTF_8)
        }
    }

    @Synchronized
    fun attachPhoto(businessId: String, entryId: String, photoPath: String): Boolean {
        val file = fileFor(businessId)
        if (!file.exists()) return false
        return runCatching {
            val lines = file.readLines(Charsets.UTF_8).toMutableList()
            var updated = false
            for (i in lines.indices.reversed()) {
                val parsed = parseLine(lines[i]) ?: continue
                if (parsed.id == entryId) {
                    lines[i] = toJsonLine(parsed.copy(photoPath = photoPath))
                    updated = true
                    break
                }
            }
            if (updated) {
                file.writeText(lines.joinToString("\n") + "\n", Charsets.UTF_8)
            }
            updated
        }.getOrDefault(false)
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

    private fun toJsonLine(entry: ActivityAuditEntry): String = JSONObject().apply {
        put("id", entry.id)
        put("ts", entry.timestamp)
        put("action", entry.action.id)
        put("summary", entry.summary)
        put("detail", entry.detail)
        if (entry.amount != null) put("amount", entry.amount)
        if (entry.actorName.isNotBlank()) put("actor", entry.actorName)
        if (!entry.photoPath.isNullOrBlank()) put("photo", entry.photoPath)
    }.toString()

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
                amount = if (obj.has("amount")) obj.optInt("amount") else null,
                actorName = obj.optString("actor", ""),
                photoPath = obj.optString("photo", "").takeIf { it.isNotBlank() }
            )
        }.getOrNull()
    }

    companion object {
        /**
         * Menghapus file foto audit yang usianya melebihi retentionDays (default 60 hari)
         * tanpa menghapus catatan teks di log audit.
         */
        fun cleanupExpiredPhotos(photosRootDir: File, retentionDays: Int = 60, nowMs: Long = System.currentTimeMillis()): Int {
            if (!photosRootDir.exists()) return 0
            val cutoffMs = nowMs - retentionDays.coerceAtLeast(7).toLong() * 24L * 60L * 60L * 1000L
            var deletedCount = 0
            runCatching {
                photosRootDir.walkBottomUp().forEach { file ->
                    if (file.isFile && file.name.endsWith(".jpg", ignoreCase = true) && file.lastModified() < cutoffMs) {
                        if (file.delete()) deletedCount++
                    } else if (file.isDirectory && file != photosRootDir && file.listFiles()?.isEmpty() == true) {
                        file.delete()
                    }
                }
            }
            return deletedCount
        }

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
                    val actor = if (e.actorName.isNotBlank()) " [${e.actorName}]" else ""
                    val photoTag = if (!e.photoPath.isNullOrBlank()) " [FOTO]" else ""
                    appendLine("[${df.format(Date(e.timestamp))}] [${e.action.severity.label.uppercase()}] ${e.action.label}$actor$amt$photoTag")
                    appendLine("  ${e.summary}")
                    if (e.detail.isNotBlank()) appendLine("  Detail: ${e.detail}")
                }
            }
        }
    }
}
