# DaunPOS - Implementation Roadmap Part 2
## Sections 4-5: Payment Notifications & Receipt Sharing

---

## 4. PAYMENT NOTIFICATION RECONCILIATION

### Overview
Implement bank payment notification listener and reconcile with QRIS transactions.

### Technical Specification

#### 4.1 Enhanced Payment Notification Parser
**File:** `data/notification/PaymentNotificationHandler.kt`

```kotlin
package com.daunpos.app.notification

import android.util.Log
import com.daunpos.app.data.Models
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.Instant

/**
 * Handles incoming bank payment notifications
 * Parses SMS/push notifications and reconciles with transactions
 */
class PaymentNotificationHandler(
    private val repository: DaunPOSRepository
) {
    
    companion object {
        private const val TAG = "PaymentNotification"
        
        // Bank patterns - customize based on your banks
        private const val PATTERN_BRI = "BRI"
        private const val PATTERN_BCA = "BCA"
        private const val PATTERN_MANDIRI = "MANDIRI"
        private const val PATTERN_GOPAY = "GOPAY"
        private const val PATTERN_OVO = "OVO"
    }
    
    /**
     * Parse incoming SMS notification
     * Example SMS:
     * "BRI notif: Trf masuk Rp15,000 dari CUSTOMER via QRIS at 14:30, ref: ABC123"
     */
    suspend fun parseAndReconcileSms(smsBody: String): PaymentNotificationResult {
        return withContext(Dispatchers.IO) {
            try {
                val notification = when {
                    smsBody.contains(PATTERN_BRI) -> parseBriNotification(smsBody)
                    smsBody.contains(PATTERN_BCA) -> parseBcaNotification(smsBody)
                    smsBody.contains(PATTERN_MANDIRI) -> parseMandiriNotification(smsBody)
                    smsBody.contains(PATTERN_GOPAY) -> parseGopayNotification(smsBody)
                    smsBody.contains(PATTERN_OVO) -> parseOvoNotification(smsBody)
                    else -> return@withContext PaymentNotificationResult.UnrecognizedFormat(smsBody)
                }
                
                // Reconcile with pending transaction
                val reconciled = reconcileTransaction(notification)
                reconciled
                
            } catch (e: Exception) {
                Log.e(TAG, "Error parsing SMS: ${e.message}", e)
                PaymentNotificationResult.Error(e.message ?: "Unknown error")
            }
        }
    }
    
    /**
     * Parse BRI notification format
     * BRI: "Trf Masuk Rp15.000,00 dari CUSTOMER via QRIS 14:30 WIB"
     */
    private fun parseBriNotification(sms: String): PaymentNotification {
        // Extract amount: Rp15.000,00 or Rp 15000
        val amountPattern = """Rp[\s]?([\d.]+,?\d{0,2})""".toRegex()
        val amount = amountPattern.find(sms)?.groupValues?.get(1)
            ?.replace(".", "")
            ?.replace(",", "")
            ?.toDoubleOrNull() ?: 0.0
        
        // Extract sender name
        val senderPattern = """dari\s+(\w+)""".toRegex()
        val sender = senderPattern.find(sms)?.groupValues?.get(1) ?: "Unknown"
        
        // Extract time
        val timePattern = """(\d{1,2}):(\d{2})""".toRegex()
        val timeMatch = timePattern.find(sms)
        
        return PaymentNotification(
            bank = "BRI",
            amount = amount,
            senderName = sender,
            timestamp = System.currentTimeMillis(),
            reference = generateReference(amount, timeMatch),
            rawMessage = sms
        )
    }
    
    /**
     * Parse BCA notification
     */
    private fun parseBcaNotification(sms: String): PaymentNotification {
        val amountPattern = """Rp\s?([\d.]+)""".toRegex()
        val amount = amountPattern.find(sms)?.groupValues?.get(1)
            ?.replace(".", "")
            ?.toDoubleOrNull() ?: 0.0
        
        return PaymentNotification(
            bank = "BCA",
            amount = amount,
            senderName = extractBcaSender(sms),
            timestamp = System.currentTimeMillis(),
            reference = generateReference(amount, null),
            rawMessage = sms
        )
    }
    
    /**
     * Parse GOPAY/OVO notification (usually push notification)
     */
    private fun parseGopayNotification(sms: String): PaymentNotification {
        val amountPattern = """Rp\s?([\d.]+)""".toRegex()
        val amount = amountPattern.find(sms)?.groupValues?.get(1)
            ?.replace(".", "")
            ?.toDoubleOrNull() ?: 0.0
        
        return PaymentNotification(
            bank = "GOPAY",
            amount = amount,
            senderName = "GoPay Transfer",
            timestamp = System.currentTimeMillis(),
            reference = generateReference(amount, null),
            rawMessage = sms
        )
    }
    
    private fun parseMandiriNotification(sms: String): PaymentNotification {
        val amountPattern = """Rp\s?([\d.]+)""".toRegex()
        val amount = amountPattern.find(sms)?.groupValues?.get(1)
            ?.replace(".", "")
            ?.toDoubleOrNull() ?: 0.0
        
        return PaymentNotification(
            bank = "MANDIRI",
            amount = amount,
            senderName = "Mandiri Transfer",
            timestamp = System.currentTimeMillis(),
            reference = generateReference(amount, null),
            rawMessage = sms
        )
    }
    
    private fun parseOvoNotification(sms: String): PaymentNotification {
        val amountPattern = """Rp\s?([\d.]+)""".toRegex()
        val amount = amountPattern.find(sms)?.groupValues?.get(1)
            ?.replace(".", "")
            ?.toDoubleOrNull() ?: 0.0
        
        return PaymentNotification(
            bank = "OVO",
            amount = amount,
            senderName = "OVO Transfer",
            timestamp = System.currentTimeMillis(),
            reference = generateReference(amount, null),
            rawMessage = sms
        )
    }
    
    /**
     * Reconcile notification with pending transactions
     */
    private suspend fun reconcileTransaction(
        notification: PaymentNotification
    ): PaymentNotificationResult {
        try {
            // Find matching pending transaction
            // Match by amount + time window (within 5 minutes)
            val pendingTransaction = repository.findPendingTransactionByAmount(
                amount = notification.amount,
                timeWindowMs = 5 * 60 * 1000  // 5 minute window
            )
            
            if (pendingTransaction != null) {
                // Update transaction status
                repository.markTransactionAsPaid(
                    transactionId = pendingTransaction.id,
                    paymentMethod = "qris_${notification.bank.lowercase()}",
                    reference = notification.reference,
                    notificationTime = notification.timestamp
                )
                
                Log.d(TAG, "Transaction reconciled: ${pendingTransaction.id}, amount: ${notification.amount}")
                return PaymentNotificationResult.Success(
                    transactionId = pendingTransaction.id,
                    notification = notification
                )
            } else {
                // No matching transaction, store for later matching
                Log.w(TAG, "No pending transaction found for amount: ${notification.amount}")
                return PaymentNotificationResult.PartialMatch(
                    notification = notification,
                    reason = "No matching pending transaction found"
                )
            }
            
        } catch (e: Exception) {
            Log.e(TAG, "Error reconciling transaction: ${e.message}", e)
            return PaymentNotificationResult.Error(e.message ?: "Reconciliation failed")
        }
    }
    
    private fun generateReference(amount: Double, timeMatch: MatchResult?): String {
        val timestamp = System.currentTimeMillis()
        val timeStr = timeMatch?.let { "${it.groupValues[1]}${it.groupValues[2]}" } ?: ""
        return "QRIS-${amount.toLong()}-$timeStr-${timestamp % 10000}"
    }
    
    private fun extractBcaSender(sms: String): String {
        val pattern = """dr\s+(\w+)""".toRegex()
        return pattern.find(sms)?.groupValues?.get(1) ?: "Unknown"
    }
}

/**
 * Payment notification model
 */
data class PaymentNotification(
    val bank: String,
    val amount: Double,
    val senderName: String,
    val timestamp: Long,
    val reference: String,
    val rawMessage: String
)

/**
 * Result of payment notification reconciliation
 */
sealed class PaymentNotificationResult {
    data class Success(
        val transactionId: Int,
        val notification: PaymentNotification
    ) : PaymentNotificationResult()
    
    data class PartialMatch(
        val notification: PaymentNotification,
        val reason: String
    ) : PaymentNotificationResult()
    
    data class UnrecognizedFormat(val message: String) : PaymentNotificationResult()
    data class Error(val message: String) : PaymentNotificationResult()
}
```

#### 4.2 SMS Broadcast Receiver
**File:** `data/notification/SmsBroadcastReceiver.kt`

```kotlin
package com.daunpos.app.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.telephony.SmsMessage
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Listens for incoming SMS notifications from banks
 * Requires: android.permission.RECEIVE_SMS
 */
class SmsBroadcastReceiver : BroadcastReceiver() {
    
    companion object {
        private const val TAG = "SmsBroadcastReceiver"
    }
    
    override fun onReceive(context: Context?, intent: Intent?) {
        if (context == null || intent == null) return
        
        if (intent.action == "android.provider.Telephony.SMS_RECEIVED") {
            val pdus = intent.getParcelableArrayExtra("pdus") as? Array<*> ?: return
            
            for (pdu in pdus) {
                try {
                    val message = SmsMessage.createFromPdu(pdu as ByteArray)
                    handleBankSms(context, message)
                } catch (e: Exception) {
                    Log.e(TAG, "Error processing SMS: ${e.message}", e)
                }
            }
        }
    }
    
    private fun handleBankSms(context: Context, message: SmsMessage) {
        val sender = message.originatingAddress ?: return
        val body = message.messageBody
        
        // Check if from known bank numbers
        if (!isBankSender(sender)) {
            Log.d(TAG, "SMS not from bank: $sender")
            return
        }
        
        Log.d(TAG, "Bank SMS received from: $sender, body: $body")
        
        // Process in background
        CoroutineScope(Dispatchers.Default).launch {
            try {
                // Get repository instance
                val appContext = context.applicationContext
                // You might need to use Hilt or service locator for this
                // val repository = (appContext as? DaunPOSApplication)?.getRepository()
                
                // For now, this is a placeholder
                // In production, inject via Hilt or use application context
                Log.d(TAG, "Would process SMS: $body")
                
            } catch (e: Exception) {
                Log.e(TAG, "Error handling bank SMS: ${e.message}", e)
            }
        }
    }
    
    private fun isBankSender(sender: String): Boolean {
        // Add known bank SMS sender numbers
        val bankNumbers = listOf(
            "BRI",      // BRI sometimes sends with bank name
            "BCA",
            "MANDIRI",
            "GoPay",
            "OVO",
            "+62",      // Generic bank numbers
        )
        
        return bankNumbers.any { sender.contains(it, ignoreCase = true) }
    }
}
```

#### 4.3 AndroidManifest.xml Updates

```xml
<!-- Add these permissions -->
<uses-permission android:name="android.permission.RECEIVE_SMS" />
<uses-permission android:name="android.permission.READ_SMS" />

<!-- Register SMS receiver in manifest -->
<application>
    <!-- ... other components ... -->
    
    <receiver
        android:name=".notification.SmsBroadcastReceiver"
        android:exported="true"
        android:permission="android.permission.RECEIVE_SMS">
        <intent-filter>
            <action android:name="android.provider.Telephony.SMS_RECEIVED" />
        </intent-filter>
    </receiver>
</application>
```

#### 4.4 Payment Reconciliation Repository Methods

Add to `DaunPOSRepository.kt`:

```kotlin
/**
 * Find pending transaction by amount within time window
 */
suspend fun findPendingTransactionByAmount(
    amount: Double,
    timeWindowMs: Long = 5 * 60 * 1000
): Transaction? = withContext(Dispatchers.IO) {
    val startTime = System.currentTimeMillis() - timeWindowMs
    val endTime = System.currentTimeMillis()
    
    // Query for transactions with matching amount and time window
    transactionDao.findPendingTransactionByAmountAndTime(
        amount = amount,
        startTime = startTime,
        endTime = endTime
    )
}

/**
 * Mark transaction as paid via QRIS
 */
suspend fun markTransactionAsPaid(
    transactionId: Int,
    paymentMethod: String = "qris",
    reference: String = "",
    notificationTime: Long = System.currentTimeMillis()
): Result<Unit> = withContext(Dispatchers.IO) {
    try {
        transactionDao.updateTransactionStatus(
            transactionId = transactionId,
            status = "paid",
            paymentMethod = paymentMethod,
            paymentReference = reference,
            paidAt = notificationTime
        )
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }
}

/**
 * Store unmatched payment for manual reconciliation
 */
suspend fun storeUnmatchedPayment(
    notification: PaymentNotification
): Result<Unit> = withContext(Dispatchers.IO) {
    try {
        // Store in database for manual review
        val unmatched = UnmatchedPayment(
            amount = notification.amount,
            bank = notification.bank,
            senderName = notification.senderName,
            reference = notification.reference,
            rawMessage = notification.rawMessage,
            receivedAt = notification.timestamp,
            reconciled = false
        )
        // Save to database...
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }
}
```

---

## 5. WHATSAPP RECEIPT AS IMAGE/PDF

### Overview
Convert text receipt to image and/or PDF before sending to WhatsApp.

### Technical Specification

#### 5.1 Receipt to Image Converter
**File:** `ui/receipt/ReceiptImageGenerator.kt`

```kotlin
package com.daunpos.app.ui.receipt

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.toArgb
import com.daunpos.app.data.Models
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

/**
 * Converts receipt to high-quality PNG/JPEG image
 * Can be shared directly on WhatsApp or other apps
 */
class ReceiptImageGenerator(private val context: Context) {
    
    companion object {
        private const val TAG = "ReceiptImageGenerator"
        const val RECEIPT_WIDTH = 400  // pixels (thermal printer width)
        const val CHARS_PER_LINE = 42   // For 58mm thermal printer
    }
    
    /**
     * Generate receipt as bitmap
     * @param transaction Transaction to render
     * @param items List of transaction items
     * @param storeName Store/business name
     * @return Bitmap or null if generation fails
     */
    suspend fun generateReceiptBitmap(
        transaction: Models.Transaction,
        items: List<Models.TransactionItem>,
        storeName: String = "DaunPOS"
    ): Bitmap? = withContext(Dispatchers.Default) {
        try {
            // Calculate bitmap height based on content
            val lineHeight = 30
            val contentLines = 25 + items.size * 2  // Estimate
            val height = contentLines * lineHeight + 100  // Add padding
            
            val bitmap = Bitmap.createBitmap(RECEIPT_WIDTH, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            
            // Fill background
            canvas.drawColor(Color.WHITE)
            
            // Create paint objects
            val titlePaint = Paint().apply {
                color = Color.BLACK
                textSize = 24f
                typeface = Typeface.DEFAULT_BOLD
                isAntiAlias = true
            }
            
            val headerPaint = Paint().apply {
                color = Color.BLACK
                textSize = 18f
                typeface = Typeface.DEFAULT_BOLD
                isAntiAlias = true
            }
            
            val normalPaint = Paint().apply {
                color = Color.BLACK
                textSize = 16f
                typeface = Typeface.DEFAULT
                isAntiAlias = true
            }
            
            val smallPaint = Paint().apply {
                color = Color.GRAY
                textSize = 12f
                typeface = Typeface.DEFAULT
                isAntiAlias = true
            }
            
            val linePaint = Paint().apply {
                color = Color.GRAY
                strokeWidth = 1f
            }
            
            var y = 30f
            val padding = 20f
            
            // Draw header
            drawCenteredText(canvas, storeName, RECEIPT_WIDTH / 2f, y, titlePaint)
            y += 40f
            
            drawLine(canvas, padding, y, RECEIPT_WIDTH - padding, y, linePaint)
            y += 20f
            
            // Draw transaction details
            drawReceiptLine(canvas, "Receipt #:", transaction.id.toString(), y, normalPaint, padding)
            y += 25f
            
            drawReceiptLine(
                canvas,
                "Date:",
                formatDate(transaction.createdAt),
                y,
                normalPaint,
                padding
            )
            y += 25f
            
            drawLine(canvas, padding, y, RECEIPT_WIDTH - padding, y, linePaint)
            y += 20f
            
            // Draw items header
            drawReceiptLine(canvas, "Item", "Qty", "Harga", "Total", y, headerPaint, padding)
            y += 25f
            
            drawLine(canvas, padding, y, RECEIPT_WIDTH - padding, y, linePaint)
            y += 15f
            
            // Draw items
            for (item in items) {
                y = drawReceiptItem(canvas, item, y, normalPaint, padding)
            }
            
            y += 10f
            drawLine(canvas, padding, y, RECEIPT_WIDTH - padding, y, linePaint)
            y += 20f
            
            // Draw totals
            val subtotal = items.sumOf { it.amount }
            drawReceiptLine(
                canvas,
                "Subtotal:",
                formatCurrency(subtotal),
                y,
                normalPaint,
                padding
            )
            y += 25f
            
            // Tax if applicable
            val tax = 0.0  // Calculate if needed
            if (tax > 0) {
                drawReceiptLine(
                    canvas,
                    "Tax (10%):",
                    formatCurrency(tax),
                    y,
                    normalPaint,
                    padding
                )
                y += 25f
            }
            
            // Total
            drawLine(canvas, padding, y, RECEIPT_WIDTH - padding, y, linePaint)
            y += 15f
            
            val totalPaint = Paint().apply {
                color = Color.BLACK
                textSize = 22f
                typeface = Typeface.DEFAULT_BOLD
                isAntiAlias = true
            }
            
            drawReceiptLine(
                canvas,
                "TOTAL:",
                formatCurrency(subtotal + tax),
                y,
                totalPaint,
                padding
            )
            y += 35f
            
            // Payment method
            drawCenteredText(
                canvas,
                "Payment: ${transaction.paymentMethod.uppercase()}",
                RECEIPT_WIDTH / 2f,
                y,
                smallPaint
            )
            y += 20f
            
            // Thank you message
            drawLine(canvas, padding, y, RECEIPT_WIDTH - padding, y, linePaint)
            y += 20f
            
            drawCenteredText(
                canvas,
                "Terima Kasih!",
                RECEIPT_WIDTH / 2f,
                y,
                titlePaint
            )
            y += 25f
            
            drawCenteredText(
                canvas,
                formatTime(System.currentTimeMillis()),
                RECEIPT_WIDTH / 2f,
                y,
                smallPaint
            )
            
            Log.d(TAG, "Receipt bitmap generated: ${RECEIPT_WIDTH}x$height")
            bitmap
            
        } catch (e: Exception) {
            Log.e(TAG, "Error generating receipt bitmap: ${e.message}", e)
            null
        }
    }
    
    /**
     * Save bitmap to file and return file path
     */
    suspend fun saveBitmapToFile(
        bitmap: Bitmap,
        fileName: String = "receipt_${System.currentTimeMillis()}.png"
    ): File? = withContext(Dispatchers.IO) {
        try {
            val file = File(context.cacheDir, fileName)
            
            FileOutputStream(file).use { fos ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, fos)
                fos.flush()
            }
            
            Log.d(TAG, "Receipt saved to: ${file.absolutePath}")
            file
            
        } catch (e: Exception) {
            Log.e(TAG, "Error saving receipt to file: ${e.message}", e)
            null
        }
    }
    
    private fun drawCenteredText(
        canvas: Canvas,
        text: String,
        x: Float,
        y: Float,
        paint: Paint
    ) {
        val bounds = android.graphics.Rect()
        paint.getTextBounds(text, 0, text.length, bounds)
        canvas.drawText(text, x - bounds.width() / 2, y, paint)
    }
    
    private fun drawReceiptLine(
        canvas: Canvas,
        label: String,
        value: String,
        y: Float,
        paint: Paint,
        padding: Float
    ) {
        canvas.drawText(label, padding, y, paint)
        canvas.drawText(value, RECEIPT_WIDTH - padding - 100, y, paint)
    }
    
    private fun drawReceiptLine(
        canvas: Canvas,
        item: String,
        qty: String,
        price: String,
        total: String,
        y: Float,
        paint: Paint,
        padding: Float
    ) {
        // 4-column layout for items
        canvas.drawText(item, padding, y, paint)
        canvas.drawText(qty, padding + 200, y, paint)
        canvas.drawText(price, padding + 280, y, paint)
        canvas.drawText(total, RECEIPT_WIDTH - padding - 100, y, paint)
    }
    
    private fun drawReceiptItem(
        canvas: Canvas,
        item: Models.TransactionItem,
        startY: Float,
        paint: Paint,
        padding: Float
    ): Float {
        var y = startY
        
        // Item name
        canvas.drawText(
            item.name.take(25),  // Truncate long names
            padding,
            y,
            paint
        )
        y += 22f
        
        // Qty x Price = Total
        val line = "  ${item.quantity} x ${formatCurrency(item.price)} = ${formatCurrency(item.amount)}"
        canvas.drawText(line, padding, y, paint)
        y += 22f
        
        return y
    }
    
    private fun drawLine(
        canvas: Canvas,
        startX: Float,
        y: Float,
        endX: Float,
        endY: Float,
        paint: Paint
    ) {
        canvas.drawLine(startX, y, endX, endY, paint)
    }
    
    private fun formatCurrency(value: Double): String {
        return "Rp ${String.format("%,.0f", value)}"
    }
    
    private fun formatDate(millis: Long): String {
        val sdf = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale("id", "ID"))
        return sdf.format(java.util.Date(millis))
    }
    
    private fun formatTime(millis: Long): String {
        val sdf = java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale("id", "ID"))
        return sdf.format(java.util.Date(millis))
    }
}
```

#### 5.2 Receipt PDF Generator
**File:** `ui/receipt/ReceiptPdfGenerator.kt`

```kotlin
package com.daunpos.app.ui.receipt

import android.content.Context
import android.print.PrintAttributes
import android.print.PrintManager
import android.util.Log
import android.webkit.WebView
import android.webkit.WebViewClient
import com.daunpos.app.data.Models
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

/**
 * Generates receipt as PDF using WebView rendering
 * High quality, professional layout
 */
class ReceiptPdfGenerator(private val context: Context) {
    
    companion object {
        private const val TAG = "ReceiptPdfGenerator"
    }
    
    /**
     * Generate receipt HTML
     */
    fun generateReceiptHtml(
        transaction: Models.Transaction,
        items: List<Models.TransactionItem>,
        storeName: String = "DaunPOS",
        storePhone: String? = null,
        storeAddress: String? = null
    ): String {
        val subtotal = items.sumOf { it.amount }
        val tax = 0.0  // Calculate if applicable
        val total = subtotal + tax
        
        return """
            <!DOCTYPE html>
            <html>
            <head>
                <meta charset="UTF-8">
                <meta name="viewport" content="width=device-width, initial-scale=1.0">
                <title>Receipt #$${transaction.id}</title>
                <style>
                    * { margin: 0; padding: 0; }
                    body {
                        font-family: 'Courier New', monospace;
                        background: white;
                        padding: 20px;
                        max-width: 400px;
                        margin: 0 auto;
                    }
                    .receipt {
                        border: 1px solid #ddd;
                        padding: 20px;
                        text-align: center;
                    }
                    .header {
                        margin-bottom: 20px;
                        border-bottom: 2px dashed #333;
                        padding-bottom: 15px;
                    }
                    .store-name {
                        font-size: 18px;
                        font-weight: bold;
                        margin-bottom: 5px;
                    }
                    .store-info {
                        font-size: 12px;
                        color: #666;
                        margin: 3px 0;
                    }
                    .receipt-info {
                        text-align: left;
                        margin: 15px 0;
                        font-size: 13px;
                    }
                    .info-line {
                        display: flex;
                        justify-content: space-between;
                        margin: 5px 0;
                    }
                    .items {
                        margin: 15px 0;
                        border-bottom: 2px dashed #333;
                        border-top: 2px dashed #333;
                        padding: 15px 0;
                    }
                    .item-header {
                        display: flex;
                        justify-content: space-between;
                        font-weight: bold;
                        font-size: 12px;
                        margin-bottom: 10px;
                    }
                    .item {
                        display: flex;
                        justify-content: space-between;
                        font-size: 13px;
                        margin: 8px 0;
                    }
                    .item-name {
                        flex: 1;
                        text-align: left;
                    }
                    .item-qty {
                        width: 40px;
                        text-align: center;
                    }
                    .item-price {
                        width: 60px;
                        text-align: right;
                    }
                    .item-total {
                        width: 70px;
                        text-align: right;
                        font-weight: bold;
                    }
                    .totals {
                        margin: 15px 0;
                    }
                    .total-line {
                        display: flex;
                        justify-content: space-between;
                        font-size: 13px;
                        margin: 5px 0;
                    }
                    .total-line.subtotal {
                        border-bottom: 1px solid #ccc;
                        padding-bottom: 5px;
                    }
                    .total-line.final {
                        font-size: 16px;
                        font-weight: bold;
                        border-top: 2px dashed #333;
                        padding-top: 10px;
                        margin-top: 10px;
                    }
                    .payment-method {
                        text-align: center;
                        font-size: 12px;
                        margin: 15px 0;
                        color: #666;
                    }
                    .footer {
                        text-align: center;
                        font-size: 12px;
                        margin-top: 15px;
                        color: #999;
                    }
                    .thank-you {
                        font-size: 14px;
                        font-weight: bold;
                        margin: 10px 0;
                    }
                </style>
            </head>
            <body>
                <div class="receipt">
                    <!-- Header -->
                    <div class="header">
                        <div class="store-name">$storeName</div>
                        ${if (!storeAddress.isNullOrEmpty()) "<div class=\"store-info\">$storeAddress</div>" else ""}
                        ${if (!storePhone.isNullOrEmpty()) "<div class=\"store-info\">$storePhone</div>" else ""}
                    </div>
                    
                    <!-- Receipt Info -->
                    <div class="receipt-info">
                        <div class="info-line">
                            <span>No Struk:</span>
                            <span>${transaction.id}</span>
                        </div>
                        <div class="info-line">
                            <span>Tanggal:</span>
                            <span>${formatDate(transaction.createdAt)}</span>
                        </div>
                        <div class="info-line">
                            <span>Waktu:</span>
                            <span>${formatTime(transaction.createdAt)}</span>
                        </div>
                    </div>
                    
                    <!-- Items -->
                    <div class="items">
                        <div class="item-header">
                            <div class="item-name">Item</div>
                            <div class="item-qty">Qty</div>
                            <div class="item-price">Harga</div>
                            <div class="item-total">Total</div>
                        </div>
                        ${items.joinToString("") { item ->
                            """
                            <div class="item">
                                <div class="item-name">${item.name.take(15)}</div>
                                <div class="item-qty">${item.quantity.toInt()}</div>
                                <div class="item-price">${formatCurrencyHtml(item.price)}</div>
                                <div class="item-total">${formatCurrencyHtml(item.amount)}</div>
                            </div>
                            """
                        }}
                    </div>
                    
                    <!-- Totals -->
                    <div class="totals">
                        <div class="total-line subtotal">
                            <span>Subtotal:</span>
                            <span>${formatCurrencyHtml(subtotal)}</span>
                        </div>
                        <div class="total-line final">
                            <span>TOTAL:</span>
                            <span>${formatCurrencyHtml(total)}</span>
                        </div>
                    </div>
                    
                    <!-- Payment Method -->
                    <div class="payment-method">
                        Metode: ${transaction.paymentMethod.uppercase()}
                    </div>
                    
                    <!-- Footer -->
                    <div class="footer">
                        <div class="thank-you">Terima Kasih!</div>
                        <div>${formatTime(System.currentTimeMillis())}</div>
                    </div>
                </div>
            </body>
            </html>
        """
    }
    
    /**
     * Generate PDF from HTML (using WebView)
     * Note: Requires API 19+
     */
    suspend fun generatePdfFromHtml(
        html: String,
        fileName: String = "receipt_${System.currentTimeMillis()}.pdf"
    ): File? = withContext(Dispatchers.IO) {
        try {
            val file = File(context.cacheDir, fileName)
            
            // Use system print service to convert HTML to PDF
            val printManager = context.getSystemService(Context.PRINT_SERVICE) as PrintManager
            
            // This is complex - requires WebView and print adapter
            // For now, return null - implementation needs WebView on main thread
            Log.w(TAG, "PDF generation via WebView requires main thread execution")
            null
            
        } catch (e: Exception) {
            Log.e(TAG, "Error generating PDF: ${e.message}", e)
            null
        }
    }
    
    private fun formatCurrencyHtml(value: Double): String {
        return "Rp ${String.format("%,.0f", value)}"
    }
    
    private fun formatDate(millis: Long): String {
        val sdf = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale("id", "ID"))
        return sdf.format(java.util.Date(millis))
    }
    
    private fun formatTime(millis: Long): String {
        val sdf = java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale("id", "ID"))
        return sdf.format(java.util.Date(millis))
    }
}
```

#### 5.3 Updated ReceiptSharing.kt

```kotlin
package com.daunpos.app.ui.receipt

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import androidx.core.content.FileProvider
import com.daunpos.app.data.Models
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Handle sharing receipts via various channels
 * Support: WhatsApp, Email, SMS, etc.
 */
class ReceiptSharing(private val context: Context) {
    
    companion object {
        private const val TAG = "ReceiptSharing"
    }
    
    private val imageGenerator = ReceiptImageGenerator(context)
    private val pdfGenerator = ReceiptPdfGenerator(context)
    
    /**
     * Share receipt to WhatsApp (image + text)
     */
    suspend fun shareToWhatsApp(
        transaction: Models.Transaction,
        items: List<Models.TransactionItem>,
        storeName: String = "DaunPOS",
        phoneNumber: String? = null
    ): Result<Unit> = withContext(Dispatchers.Main) {
        try {
            // Generate receipt image
            val bitmap = imageGenerator.generateReceiptBitmap(transaction, items, storeName)
                ?: return@withContext Result.failure(Exception("Failed to generate receipt image"))
            
            // Save to file
            val imageFile = imageGenerator.saveBitmapToFile(bitmap)
                ?: return@withContext Result.failure(Exception("Failed to save receipt image"))
            
            // Get URI
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                imageFile
            )
            
            // Generate text message
            val textMessage = generateReceiptText(transaction, items)
            
            // Create WhatsApp intent
            val whatsappIntent = Intent(Intent.ACTION_SEND).apply {
                type = "image/*"
                `package` = "com.whatsapp"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, textMessage)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            
            // Check if WhatsApp is installed
            if (whatsappIntent.resolveActivity(context.packageManager) != null) {
                context.startActivity(whatsappIntent)
                Log.d(TAG, "Shared to WhatsApp")
                Result.success(Unit)
            } else {
                Result.failure(Exception("WhatsApp not installed"))
            }
            
        } catch (e: Exception) {
            Log.e(TAG, "Error sharing to WhatsApp: ${e.message}", e)
            Result.failure(e)
        }
    }
    
    /**
     * Share receipt to Email (PDF + text)
     */
    suspend fun shareToEmail(
        transaction: Models.Transaction,
        items: List<Models.TransactionItem>,
        storeName: String = "DaunPOS",
        recipientEmail: String
    ): Result<Unit> = withContext(Dispatchers.Main) {
        try {
            // Generate receipt HTML
            val html = pdfGenerator.generateReceiptHtml(transaction, items, storeName)
            
            // TODO: Convert HTML to PDF and attach
            // For now, share as text
            
            val emailIntent = Intent(Intent.ACTION_SEND).apply {
                type = "message/rfc822"
                putExtra(Intent.EXTRA_EMAIL, arrayOf(recipientEmail))
                putExtra(Intent.EXTRA_SUBJECT, "Receipt #${transaction.id}")
                putExtra(Intent.EXTRA_TEXT, generateReceiptText(transaction, items))
            }
            
            context.startActivity(Intent.createChooser(emailIntent, "Send Receipt"))
            Result.success(Unit)
            
        } catch (e: Exception) {
            Log.e(TAG, "Error sharing to Email: ${e.message}", e)
            Result.failure(e)
        }
    }
    
    /**
     * Share receipt to SMS (text only)
     */
    suspend fun shareToSms(
        transaction: Models.Transaction,
        items: List<Models.TransactionItem>,
        phoneNumber: String
    ): Result<Unit> = withContext(Dispatchers.Main) {
        try {
            val textMessage = generateReceiptText(transaction, items)
            
            val smsIntent = Intent(Intent.ACTION_SENDTO).apply {
                data = Uri.parse("smsto:$phoneNumber")
                putExtra("sms_body", textMessage)
            }
            
            context.startActivity(smsIntent)
            Result.success(Unit)
            
        } catch (e: Exception) {
            Log.e(TAG, "Error sharing to SMS: ${e.message}", e)
            Result.failure(e)
        }
    }
    
    /**
     * Save receipt as image for offline sharing
     */
    suspend fun saveReceiptAsImage(
        transaction: Models.Transaction,
        items: List<Models.TransactionItem>,
        storeName: String = "DaunPOS"
    ): Result<File> = withContext(Dispatchers.IO) {
        try {
            val bitmap = imageGenerator.generateReceiptBitmap(transaction, items, storeName)
                ?: return@withContext Result.failure(Exception("Failed to generate bitmap"))
            
            val file = imageGenerator.saveBitmapToFile(bitmap)
                ?: return@withContext Result.failure(Exception("Failed to save file"))
            
            Result.success(file)
            
        } catch (e: Exception) {
            Log.e(TAG, "Error saving receipt image: ${e.message}", e)
            Result.failure(e)
        }
    }
    
    private fun generateReceiptText(
        transaction: Models.Transaction,
        items: List<Models.TransactionItem>
    ): String {
        val subtotal = items.sumOf { it.amount }
        val total = subtotal  // Add tax if applicable
        
        val itemsText = items.joinToString("\n") { item ->
            "${item.name}\n  ${item.quantity}x @ Rp ${String.format("%,.0f", item.price)} = Rp ${String.format("%,.0f", item.amount)}"
        }
        
        return """
            ===== STRUK PEMBAYARAN =====
            No: ${transaction.id}
            Waktu: ${formatDateTime(transaction.createdAt)}
            
            DAFTAR ITEM:
            $itemsText
            
            ===== TOTAL =====
            Subtotal: Rp ${String.format("%,.0f", subtotal)}
            TOTAL: Rp ${String.format("%,.0f", total)}
            
            Metode: ${transaction.paymentMethod.uppercase()}
            
            Terima Kasih!
        """.trimIndent()
    }
    
    private fun formatDateTime(millis: Long): String {
        val sdf = java.text.SimpleDateFormat("dd/MM/yyyy HH:mm:ss", java.util.Locale("id", "ID"))
        return sdf.format(java.util.Date(millis))
    }
}
```

#### 5.4 Update Screens to Use New Receipt Features

**File Update:** `ui/screens/SuccessScreen.kt`

```kotlin
// In SuccessScreen composable, add sharing options:

Row(
    modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
    horizontalArrangement = Arrangement.spacedBy(8.dp)
) {
    Button(
        onClick = { 
            viewModelScope.launch {
                receiptSharing.shareToWhatsApp(
                    transaction = transaction,
                    items = items
                )
            }
        },
        modifier = Modifier.weight(1f)
    ) {
        Text("📱 WhatsApp")
    }
    
    Button(
        onClick = {
            viewModelScope.launch {
                receiptSharing.shareToEmail(
                    transaction = transaction,
                    items = items,
                    recipientEmail = "customer@example.com"
                )
            }
        },
        modifier = Modifier.weight(1f)
    ) {
        Text("✉️ Email")
    }
    
    Button(
        onClick = {
            viewModelScope.launch {
                val result = receiptSharing.saveReceiptAsImage(
                    transaction = transaction,
                    items = items
                )
                // Show saved location
            }
        },
        modifier = Modifier.weight(1f)
    ) {
        Text("💾 Save")
    }
}
```

**Add to build.gradle.kts:**
```gradle
dependencies {
    // File sharing
    implementation 'androidx.core:core:1.10.1'
    
    // PDF generation (optional)
    // implementation 'com.tom-roush:pdfbox-android:2.0.27.0'
}
```

**Add to AndroidManifest.xml:**
```xml
<!-- FileProvider for sharing -->
<provider
    android:name="androidx.core.content.FileProvider"
    android:authorities="${applicationId}.fileprovider"
    android:exported="false">
    <meta-data
        android:name="android.support.FILE_PROVIDER_PATHS"
        android:resource="@xml/file_paths" />
</provider>
```

**Create file:** `app/src/main/res/xml/file_paths.xml`

```xml
<?xml version="1.0" encoding="utf-8"?>
<paths xmlns:android="http://schemas.android.com/apk/res/android">
    <cache-path
        android:name="receipt_images"
        android:path="/" />
    <files-path
        android:name="receipt_files"
        android:path="/" />
</paths>
```

---

**Continue to Part 3: Security, UI/UX, Testing**

