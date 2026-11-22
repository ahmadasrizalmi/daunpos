package com.daunpos.app.ui.receipt

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.core.content.FileProvider
import com.daunpos.app.data.StoreProfile
import com.daunpos.app.data.Transaction

object ReceiptSharing {
    private const val TAG = "ReceiptSharing"
    private val whatsappPackages = listOf("com.whatsapp", "com.whatsapp.w4b")

    fun isWhatsAppAvailable(context: Context): Boolean =
        whatsappPackages.any { packageName ->
            runCatching { context.packageManager.getPackageInfo(packageName, 0) }.isSuccess
        }

    /** Share legacy teks (fallback bila gambar gagal dirender). */
    fun share(context: Context, receiptText: String) {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, receiptText)
        }
        val targetPackage = whatsappPackages.firstOrNull { packageName ->
            runCatching { context.packageManager.getPackageInfo(packageName, 0) }.isSuccess
        }

        if (targetPackage != null) {
            val directIntent = Intent(shareIntent).setPackage(targetPackage)
            if (runCatching { context.startActivity(directIntent) }.isSuccess) return
        }

        context.startActivity(Intent.createChooser(shareIntent, "Bagikan struk"))
    }

    /**
     * Bagikan struk sebagai GAMBAR PNG + ringkasan teks ke WhatsApp.
     * Bila render gambar gagal, otomatis fallback ke share teks.
     */
    fun shareWithImage(
        context: Context,
        transaction: Transaction,
        storeProfile: StoreProfile,
        receiptText: String
    ) {
        val bitmap = ReceiptImageGenerator.generateReceiptBitmap(transaction, storeProfile)
        val imageFile = bitmap?.let {
            ReceiptImageGenerator.saveBitmapToFile(
                context,
                it,
                "struk_${transaction.id}_${System.currentTimeMillis()}.png"
            )
        }

        if (imageFile == null) {
            Log.w(TAG, "Render gambar struk gagal; fallback ke teks.")
            share(context, receiptText)
            return
        }

        val uri: Uri = try {
            FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                imageFile
            )
        } catch (e: Exception) {
            Log.e(TAG, "FileProvider gagal: ${e.message}")
            share(context, receiptText)
            return
        }

        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, receiptText)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        val targetPackage = whatsappPackages.firstOrNull { packageName ->
            runCatching { context.packageManager.getPackageInfo(packageName, 0) }.isSuccess
        }

        if (targetPackage != null) {
            val directIntent = Intent(shareIntent).setPackage(targetPackage)
            if (runCatching { context.startActivity(directIntent) }.isSuccess) return
        }

        context.startActivity(Intent.createChooser(shareIntent, "Bagikan struk"))
    }
}
