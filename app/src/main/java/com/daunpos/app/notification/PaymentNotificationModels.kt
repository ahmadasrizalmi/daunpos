package com.daunpos.app.notification

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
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
import org.json.JSONArray
import org.json.JSONObject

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

data class MonitoredAppRule(
    val packageName: String,
    val displayName: String,
    val enabled: Boolean = true,
    val customKeywords: String = "",
    val excludeKeywords: String = "",
    val isCustom: Boolean = false
)

data class InstalledAppInfo(
    val packageName: String,
    val appName: String
)

object PaymentNotificationBridge {

    private const val TAG = "DaunPOSNotifBridge"
    private const val DIAG_PREFS_NAME = "daunpos_notif_diag_v1"
    private const val KEY_DIAG_LOGS = "diagnostic_logs_json"
    private const val KEY_LAST_HEARTBEAT = "last_heartbeat_at"
    private const val KEY_OBSERVED_COUNT = "observed_count"
    private const val KEY_MONITORED_APPS = "monitored_apps_json"

    val DEFAULT_MONITORED_APPS: List<MonitoredAppRule> = listOf(
        MonitoredAppRule("id.co.bankbsi.byondmerchant", "BYOND Merchant BSI", enabled = true),
        MonitoredAppRule("com.bankbsi.merchant", "BSI Merchant", enabled = true),
        MonitoredAppRule("co.id.bankbsi.superapp", "BYOND by BSI", enabled = true),
        MonitoredAppRule("id.dana", "DANA", enabled = true),
        MonitoredAppRule("com.bca", "BCA mobile", enabled = true),
        MonitoredAppRule("id.co.bri.brimo", "BRImo", enabled = true),
        MonitoredAppRule("com.gojek.gobiz", "GoBiz", enabled = true),
        MonitoredAppRule("com.gojek.gopay", "GoPay", enabled = true),
        MonitoredAppRule("com.jago.digitalBanking", "Jago", enabled = true),
        MonitoredAppRule("id.bmri.livin", "Livin' Mandiri", enabled = true),
        MonitoredAppRule("id.bmri.livinmerchant", "Livin' Merchant", enabled = true),
        MonitoredAppRule("ovo.id", "OVO", enabled = true),
        MonitoredAppRule("id.co.seabank.android", "SeaBank", enabled = true),
        MonitoredAppRule("com.shopeepay.id", "ShopeePay", enabled = true)
    )

    @Volatile
    private var appContext: Context? = null

    @Volatile
    private var isHydrated: Boolean = false

    private val _incomingPayments = MutableSharedFlow<BankNotificationEvent>(
        replay = 0,
        extraBufferCapacity = 16,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )
    val incomingPayments: SharedFlow<BankNotificationEvent> = _incomingPayments.asSharedFlow()

    private val _isServiceConnected = MutableStateFlow(false)
    val isServiceConnected: StateFlow<Boolean> = _isServiceConnected.asStateFlow()

    private val _lastHeartbeatAt = MutableStateFlow<Long?>(null)
    val lastHeartbeatAt: StateFlow<Long?> = _lastHeartbeatAt.asStateFlow()

    private val _totalObservedNotifications = MutableStateFlow(0)
    val totalObservedNotifications: StateFlow<Int> = _totalObservedNotifications.asStateFlow()

    private val _recentNotifications = MutableStateFlow<List<BankNotificationEvent>>(emptyList())
    val recentNotifications: StateFlow<List<BankNotificationEvent>> = _recentNotifications.asStateFlow()

    private val _diagnosticLogs = MutableStateFlow<List<NotificationDiagnosticEntry>>(emptyList())
    val diagnosticLogs: StateFlow<List<NotificationDiagnosticEntry>> = _diagnosticLogs.asStateFlow()

    private val _monitoredApps = MutableStateFlow<List<MonitoredAppRule>>(DEFAULT_MONITORED_APPS)
    val monitoredApps: StateFlow<List<MonitoredAppRule>> = _monitoredApps.asStateFlow()

    // Tracking ID notifikasi yang sudah pernah dikonsumsi untuk melunasi invoice (mencegah reuse / double payment)
    private val consumedNotificationIds = java.util.Collections.synchronizedSet(mutableSetOf<String>())

    fun ensureHydrated(context: Context) {
        val ctx = context.applicationContext
        appContext = ctx
        if (isHydrated) return
        synchronized(this) {
            if (isHydrated) return
            runCatching {
                val prefs = ctx.getSharedPreferences(DIAG_PREFS_NAME, Context.MODE_PRIVATE)
                val savedHeartbeat = prefs.getLong(KEY_LAST_HEARTBEAT, 0L)
                if (savedHeartbeat > 0L && _lastHeartbeatAt.value == null) {
                    _lastHeartbeatAt.value = savedHeartbeat
                }
                val savedCount = prefs.getInt(KEY_OBSERVED_COUNT, 0)
                if (savedCount > _totalObservedNotifications.value) {
                    _totalObservedNotifications.value = savedCount
                }
                val raw = prefs.getString(KEY_DIAG_LOGS, null)
                if (!raw.isNullOrBlank() && _diagnosticLogs.value.isEmpty()) {
                    val arr = JSONArray(raw)
                    val loaded = buildList {
                        for (i in 0 until arr.length()) {
                            val obj = arr.optJSONObject(i) ?: continue
                            add(
                                NotificationDiagnosticEntry(
                                    id = obj.optString("id").ifBlank { java.util.UUID.randomUUID().toString() },
                                    packageName = obj.optString("packageName"),
                                    title = obj.optString("title"),
                                    text = obj.optString("text"),
                                    status = obj.optString("status"),
                                    parsedAmount = if (obj.has("parsedAmount") && !obj.isNull("parsedAmount")) obj.optInt("parsedAmount") else null,
                                    timestamp = obj.optLong("timestamp", System.currentTimeMillis())
                                )
                            )
                        }
                    }
                    _diagnosticLogs.value = loaded.take(20)
                }
                val rawApps = prefs.getString(KEY_MONITORED_APPS, null)
                if (!rawApps.isNullOrBlank()) {
                    val arr = JSONArray(rawApps)
                    val loadedApps = buildList {
                        for (i in 0 until arr.length()) {
                            val obj = arr.optJSONObject(i) ?: continue
                            val pkg = obj.optString("packageName").trim()
                            if (pkg.isBlank()) continue
                            add(
                                MonitoredAppRule(
                                    packageName = pkg,
                                    displayName = obj.optString("displayName").ifBlank { pkg },
                                    enabled = obj.optBoolean("enabled", true),
                                    customKeywords = obj.optString("customKeywords", ""),
                                    excludeKeywords = obj.optString("excludeKeywords", ""),
                                    isCustom = obj.optBoolean("isCustom", false)
                                )
                            )
                        }
                    }
                    if (loadedApps.isNotEmpty()) {
                        _monitoredApps.value = loadedApps
                    }
                }
            }
            isHydrated = true
        }
    }

    /**
     * Mencatat heartbeat bahwa OS Android benar-benar memanggil onNotificationPosted().
     * Tidak membaca isi notifikasi apa pun sehingga tetap menjaga privasi app chat/SMS.
     */
    fun recordHeartbeat(context: Context? = null) {
        context?.let { ensureHydrated(it) }
        val now = System.currentTimeMillis()
        val nextCount = _totalObservedNotifications.value + 1
        _lastHeartbeatAt.value = now
        _totalObservedNotifications.value = nextCount
        appContext?.let { ctx ->
            runCatching {
                ctx.getSharedPreferences(DIAG_PREFS_NAME, Context.MODE_PRIVATE)
                    .edit()
                    .putLong(KEY_LAST_HEARTBEAT, now)
                    .putInt(KEY_OBSERVED_COUNT, nextCount)
                    .apply()
            }
        }
    }

    fun postPayment(event: BankNotificationEvent) {
        _incomingPayments.tryEmit(event)
        val current = _recentNotifications.value.toMutableList()
        current.add(0, event)
        _recentNotifications.value = current.take(20)
    }

    fun recordDiagnostic(entry: NotificationDiagnosticEntry) {
        val current = _diagnosticLogs.value.toMutableList()
        current.add(0, entry)
        val trimmed = current.take(20)
        _diagnosticLogs.value = trimmed
        persistDiagnostics(trimmed)
    }

    fun clearDiagnosticLogs() {
        _diagnosticLogs.value = emptyList()
        persistDiagnostics(emptyList())
    }

    fun getMonitoredRule(packageName: String): MonitoredAppRule? {
        return _monitoredApps.value.firstOrNull { it.packageName.equals(packageName, ignoreCase = true) }
    }

    fun toggleMonitoredApp(context: Context, packageName: String, enabled: Boolean) {
        ensureHydrated(context)
        val updated = _monitoredApps.value.map {
            if (it.packageName.equals(packageName, ignoreCase = true)) it.copy(enabled = enabled) else it
        }
        _monitoredApps.value = updated
        persistMonitoredApps(updated)
    }

    fun addOrUpdateMonitoredApp(context: Context, rule: MonitoredAppRule) {
        ensureHydrated(context)
        val cleanPkg = rule.packageName.trim()
        if (cleanPkg.isBlank()) return
        val cleanRule = rule.copy(
            packageName = cleanPkg,
            displayName = rule.displayName.trim().ifBlank { cleanPkg }
        )
        val current = _monitoredApps.value.toMutableList()
        val idx = current.indexOfFirst { it.packageName.equals(cleanPkg, ignoreCase = true) }
        if (idx >= 0) {
            current[idx] = cleanRule
        } else {
            current.add(0, cleanRule)
        }
        _monitoredApps.value = current
        persistMonitoredApps(current)
    }

    fun removeMonitoredApp(context: Context, packageName: String) {
        ensureHydrated(context)
        val updated = _monitoredApps.value.filterNot { it.packageName.equals(packageName, ignoreCase = true) }
        _monitoredApps.value = updated
        persistMonitoredApps(updated)
    }

    private fun persistMonitoredApps(rules: List<MonitoredAppRule>) {
        val ctx = appContext ?: return
        runCatching {
            val arr = JSONArray()
            rules.forEach { r ->
                arr.put(JSONObject().apply {
                    put("packageName", r.packageName)
                    put("displayName", r.displayName)
                    put("enabled", r.enabled)
                    put("customKeywords", r.customKeywords)
                    put("excludeKeywords", r.excludeKeywords)
                    put("isCustom", r.isCustom)
                })
            }
            ctx.getSharedPreferences(DIAG_PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_MONITORED_APPS, arr.toString())
                .apply()
        }
    }

    fun isIgnoringBatteryOptimizations(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return true
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return false
        return runCatching { pm.isIgnoringBatteryOptimizations(context.packageName) }.getOrDefault(false)
    }

    fun openBatteryOptimizationSettings(context: Context) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                    data = Uri.parse("package:${context.packageName}")
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                context.startActivity(intent)
                return
            }
        } catch (_: Exception) {
            // Fallback ke halaman daftar optimasi baterai / info aplikasi
        }
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                val intent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                context.startActivity(intent)
                return
            }
        } catch (_: Exception) {
            openAppDetailsSettings(context)
        }
    }

    fun listInstalledLauncherApps(context: Context): List<InstalledAppInfo> {
        return runCatching {
            val pm = context.packageManager
            val mainIntent = Intent(Intent.ACTION_MAIN, null).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
            }
            val resolved = pm.queryIntentActivities(mainIntent, 0)
            resolved
                .mapNotNull { info ->
                    val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
                    if (pkg == context.packageName || BankNotificationParser.isBlacklistedPackage(pkg)) {
                        return@mapNotNull null
                    }
                    val label = info.loadLabel(pm)?.toString()?.trim().orEmpty().ifBlank { pkg }
                    InstalledAppInfo(packageName = pkg, appName = label)
                }
                .distinctBy { it.packageName }
                .sortedBy { it.appName.lowercase() }
        }.getOrDefault(emptyList())
    }

    private fun persistDiagnostics(entries: List<NotificationDiagnosticEntry>) {
        val ctx = appContext ?: return
        runCatching {
            val arr = JSONArray()
            entries.forEach { entry ->
                arr.put(JSONObject().apply {
                    put("id", entry.id)
                    put("packageName", entry.packageName)
                    put("title", entry.title)
                    put("text", entry.text)
                    put("status", entry.status)
                    if (entry.parsedAmount != null) put("parsedAmount", entry.parsedAmount)
                    put("timestamp", entry.timestamp)
                })
            }
            ctx.getSharedPreferences(DIAG_PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_DIAG_LOGS, arr.toString())
                .apply()
        }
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
        ensureHydrated(context)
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
     * Paksa re-register komponen NotificationListenerService via PackageManager dengan jeda asinkron
     * agar PackageManagerService & NotificationManagerService benar-benar memproses transisi
     * DISABLED -> ENABLED (tidak di-coalesce di Android 12-15 / MIUI / ColorOS / OneUI).
     */
    fun forceRebindService(context: Context): Boolean {
        ensureHydrated(context)
        if (!isNotificationAccessGranted(context)) {
            setConnected(false)
            return false
        }
        val appCtx = context.applicationContext
        val component = ComponentName(appCtx, PaymentNotificationListenerService::class.java)
        val mainHandler = Handler(Looper.getMainLooper())
        runCatching {
            val pm = appCtx.packageManager
            pm.setComponentEnabledSetting(
                component,
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                PackageManager.DONT_KILL_APP
            )
            mainHandler.postDelayed({
                runCatching {
                    pm.setComponentEnabledSetting(
                        component,
                        PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                        PackageManager.DONT_KILL_APP
                    )
                }.onFailure { err ->
                    Log.w(TAG, "forceRebindService enable failed: ${err.message}")
                }
                mainHandler.postDelayed({
                    requestRebind(appCtx)
                }, 200L)
            }, 350L)
        }.onFailure { err ->
            Log.w(TAG, "forceRebindService toggle failed: ${err.message}")
            requestRebind(appCtx)
        }
        return true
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
