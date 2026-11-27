package com.daunpos.app.notification

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.util.Log
import androidx.core.app.NotificationManagerCompat
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow

data class BankNotificationEvent(
    val id: String = java.util.UUID.randomUUID().toString(),
    val sourcePackage: String,
    val bankName: String,
    val amount: Int,
    val senderName: String = "",
    val rawTitle: String = "",
    val rawText: String = "",
    val timestamp: Long = System.currentTimeMillis()
)

data class NotificationDiagnosticEntry(
    val id: String = java.util.UUID.randomUUID().toString(),
    val packageName: String,
    val title: String,
    val text: String,
    val status: String,
    val parsedAmount: Int? = null,
    val timestamp: Long = System.currentTimeMillis()
)

object PaymentNotificationBridge {

    private const val TAG = "DaunPOSNotifBridge"

    private val _incomingPayments = MutableSharedFlow<BankNotificationEvent>(
        replay = 0,
        extraBufferCapacity = 16,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )
    val incomingPayments: SharedFlow<BankNotificationEvent> = _incomingPayments.asSharedFlow()

    private val _isServiceConnected = MutableStateFlow(false)
    val isServiceConnected: StateFlow<Boolean> = _isServiceConnected.asStateFlow()

    private val _recentNotifications = MutableStateFlow<List<BankNotificationEvent>>(emptyList())
    val recentNotifications: StateFlow<List<BankNotificationEvent>> = _recentNotifications.asStateFlow()

    private val _diagnosticLogs = MutableStateFlow<List<NotificationDiagnosticEntry>>(emptyList())
    val diagnosticLogs: StateFlow<List<NotificationDiagnosticEntry>> = _diagnosticLogs.asStateFlow()

    // Tracking ID notifikasi yang sudah pernah dikonsumsi untuk melunasi invoice (mencegah reuse / double payment)
    private val consumedNotificationIds = java.util.Collections.synchronizedSet(mutableSetOf<String>())

    fun postPayment(event: BankNotificationEvent) {
        _incomingPayments.tryEmit(event)
        val current = _recentNotifications.value.toMutableList()
        current.add(0, event)
        _recentNotifications.value = current.take(20)
    }

    fun recordDiagnostic(entry: NotificationDiagnosticEntry) {
        val current = _diagnosticLogs.value.toMutableList()
        current.add(0, entry)
        _diagnosticLogs.value = current.take(20)
    }

    fun clearDiagnosticLogs() {
        _diagnosticLogs.value = emptyList()
    }

    /**
     * Mencari notifikasi terbaru yang belum dikonsumsi dengan nominal & jendela waktu yang cocok.
     * Mencegah race condition ketika pembayaran masuk sebelum kasir membuka tab QRIS/Transfer.
     */
    fun findRecentMatchingPayment(amount: Int, sinceTimestamp: Long): BankNotificationEvent? {
        if (amount <= 0) return null
        return _recentNotifications.value.firstOrNull { event ->
            event.amount == amount &&
                event.timestamp >= sinceTimestamp &&
                !isConsumed(event.id)
        }
    }

    fun markConsumed(eventId: String) {
        consumedNotificationIds.add(eventId)
    }

    fun isConsumed(eventId: String): Boolean {
        return consumedNotificationIds.contains(eventId)
    }

    fun clearConsumed() {
        consumedNotificationIds.clear()
    }

    fun setConnected(connected: Boolean) {
        _isServiceConnected.value = connected
    }

    /**
     * Memeriksa apakah aplikasi memiliki izin akses Notification Listener di level OS Android.
     */
    fun isNotificationAccessGranted(context: Context): Boolean {
        val enabledPackages = NotificationManagerCompat.getEnabledListenerPackages(context)
        return enabledPackages.contains(context.packageName)
    }

    /**
     * Meminta Android OS untuk me-rebind NotificationListenerService bila izin sudah diberikan
     * namun service belum terhubung (sering terjadi setelah grant izin atau update/reinstall APK).
     */
    fun requestRebind(context: Context): Boolean {
        if (!isNotificationAccessGranted(context)) {
            setConnected(false)
            return false
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            val component = ComponentName(context.applicationContext, PaymentNotificationListenerService::class.java)
            return runCatching {
                NotificationListenerService.requestRebind(component)
                true
            }.onFailure { err ->
                Log.w(TAG, "requestRebind failed: ${err.message}")
            }.getOrDefault(false)
        }
        return false
    }

    /**
     * Paksa re-register komponen NotificationListenerService via PackageManager + requestRebind.
     * Berguna di perangkat OEM (MIUI/ColorOS/OneUI) atau setelah update APK saat OS tidak otomatis re-bind.
     */
    fun forceRebindService(context: Context): Boolean {
        if (!isNotificationAccessGranted(context)) {
            setConnected(false)
            return false
        }
        val appCtx = context.applicationContext
        val component = ComponentName(appCtx, PaymentNotificationListenerService::class.java)
        runCatching {
            val pm = appCtx.packageManager
            pm.setComponentEnabledSetting(
                component,
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                PackageManager.DONT_KILL_APP
            )
            pm.setComponentEnabledSetting(
                component,
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                PackageManager.DONT_KILL_APP
            )
        }.onFailure { err ->
            Log.w(TAG, "forceRebindService toggle failed: ${err.message}")
        }
        return requestRebind(appCtx)
    }

    /**
     * Membuka halaman pengaturan sistem Android untuk mengaktifkan izin Notification Listener.
     */
    fun openNotificationSettings(context: Context) {
        try {
            val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
        } catch (_: Exception) {
            val fallback = Intent(Settings.ACTION_SETTINGS).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(fallback)
        }
    }

    /**
     * Membuka halaman Info Aplikasi DaunPOS (berguna di Android 13–15 untuk "Allow restricted settings"
     * dan mematikan pembatasan baterai).
     */
    fun openAppDetailsSettings(context: Context) {
        try {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", context.packageName, null)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
        } catch (_: Exception) {
            openNotificationSettings(context)
        }
    }
}
