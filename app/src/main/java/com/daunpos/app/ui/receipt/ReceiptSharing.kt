package com.daunpos.app.ui.receipt

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.core.content.FileProvider
import com.daunpos.app.data.ReceiptSettings
import com.daunpos.app.data.StoreProfile
import com.daunpos.app.data.Transaction
import com.daunpos.app.data.TransactionReceiptPdf
import com.daunpos.app.data.formatRupiah

object ReceiptSharing {
    private const val TAG = "ReceiptSharing"
    private val whatsappPackages = listOf("com.whatsapp", "com.whatsapp.w4b")

    fun isWhatsAppAvailable(context: Context): Boolean =
        whatsappPackages.any { packageName ->
            runCatching { context.packageManager.getPackageInfo(packageName, 0) }.isSuccess
        }

    /**
     * Normalizes an Indonesian phone number to WhatsApp international format without '+'.
     * Examples: "0812-3456-7890" -> "6281234567890", "+62 812 345" -> "62812345".
     * Returns null if fewer than 9 digits remain.
     */
    fun normalizeWhatsAppNumber(raw: String): String? {
        val digits = raw.filter { it.isDigit() }
        if (digits.length < 9) return null
        return when {
            digits.startsWith("0") -> "62" + digits.drop(1)
            digits.startsWith("8") -> "62$digits"
            else -> digits
        }
    }

    /**
     * Builds a warm, polite companion message sent alongside the PDF receipt
     * (replacing the old raw ASCII invoice text).
     */
    fun buildCompanionMessage(
        transaction: Transaction,
        storeProfile: StoreProfile,
        template: String = com.daunpos.app.data.SettingsStore.DEFAULT_WHATSAPP_TEMPLATE
    ): String {
        val storeName = storeProfile.storeName.ifBlank { "Toko Kami" }
        val customerLabel = transaction.customerName.trim().ifBlank { "Pelanggan" }
        val activeTemplate = template.trim().ifBlank { com.daunpos.app.data.SettingsStore.DEFAULT_WHATSAPP_TEMPLATE }
        return activeTemplate
            .replace("{nama}", customerLabel, ignoreCase = true)
            .replace("{toko}", storeName, ignoreCase = true)
            .replace("{total}", formatRupiah(transaction.total), ignoreCase = true)
            .replace("{metode}", transaction.paymentMethod.label, ignoreCase = true)
            .replace("{invoice}", transaction.id, ignoreCase = true)
    }

    private fun copyCompanionToClipboard(context: Context, message: String) {
        runCatching {
            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
            cm?.setPrimaryClip(android.content.ClipData.newPlainText("Pesan Struk DaunPOS", message))
            android.widget.Toast.makeText(
                context,
                "Pesan pendamping disalin — tempel di WA jika caption PDF tidak otomatis terisi",
                android.widget.Toast.LENGTH_SHORT
            ).show()
        }
    }

    /** Share teks pendamping (fallback bila PDF gagal dibuat). */
    fun share(context: Context, text: String, phoneNumber: String = "") {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
            if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val targetPackage = whatsappPackages.firstOrNull { packageName ->
            runCatching { context.packageManager.getPackageInfo(packageName, 0) }.isSuccess
        }
        val normalizedPhone = normalizeWhatsAppNumber(phoneNumber)

        if (targetPackage != null) {
            if (normalizedPhone != null) {
                val directChat = Intent(shareIntent).apply {
                    setPackage(targetPackage)
                    putExtra("jid", "$normalizedPhone@s.whatsapp.net")
                }
                if (runCatching { context.startActivity(directChat) }.isSuccess) return
            }
            val directIntent = Intent(shareIntent).setPackage(targetPackage)
            if (runCatching { context.startActivity(directIntent) }.isSuccess) return
        }

        val chooser = Intent.createChooser(shareIntent, "Bagikan struk")
        if (context !is Activity) chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
    }

    /**
     * Bagikan struk sebagai DOKUMEN PDF + pesan pendamping hangat via Android Sharesheet.
     * Menyertakan ClipData + FLAG_GRANT_READ_URI_PERMISSION sesuai standar Android 10–15
     * agar aplikasi penerima (termasuk WhatsApp/Telegram/Email) dapat membaca URI & EXTRA_TEXT.
     */
    fun sharePdfToWhatsApp(
        context: Context,
        transaction: Transaction,
        storeProfile: StoreProfile,
        settings: ReceiptSettings = storeProfile.receiptSettings,
        showBranding: Boolean = true,
        template: String = com.daunpos.app.data.SettingsStore.DEFAULT_WHATSAPP_TEMPLATE
    ) {
        val companionMessage = buildCompanionMessage(transaction, storeProfile, template)
        val pdfFile = runCatching {
            TransactionReceiptPdf.create(
                context = context,
                transaction = transaction,
                store = storeProfile,
                settings = settings,
                showBranding = showBranding
            )
        }.onFailure {
            Log.e(TAG, "Pembuatan PDF struk gagal: ${it.message}")
        }.getOrNull()

        if (pdfFile == null) {
            share(context, companionMessage, transaction.customerPhone)
            return
        }

        val uri: Uri = try {
            FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                pdfFile
            )
        } catch (e: Exception) {
            Log.e(TAG, "FileProvider gagal: ${e.message}")
            share(context, companionMessage, transaction.customerPhone)
            return
        }

        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Struk ${transaction.id} · ${storeProfile.storeName}")
            putExtra(Intent.EXTRA_TEXT, companionMessage)
            clipData = android.content.ClipData.newRawUri("Struk ${transaction.id}", uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        val chooser = Intent.createChooser(shareIntent, "Bagikan struk PDF").apply {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    /** Legacy wrapper preserved for binary/source compatibility — routes to PDF sharing. */
    fun shareWithImage(
        context: Context,
        transaction: Transaction,
        storeProfile: StoreProfile,
        @Suppress("UNUSED_PARAMETER") receiptText: String
    ) {
        sharePdfToWhatsApp(context, transaction, storeProfile)
    }
}
