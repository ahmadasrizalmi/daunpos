package com.daunpos.app.notification

import android.app.Notification
import android.content.ComponentName
import android.os.Build
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log

class PaymentNotificationListenerService : NotificationListenerService() {

    companion object {
        private const val TAG = "DaunPOSNotifListener"
        private const val DEDUP_WINDOW_MS = 5_000L
        private const val KEY_DEDUP_WINDOW_MS = 15_000L
    }

    private val recentFingerprints = LinkedHashMap<String, Long>()
    private val recentKeyAmounts = LinkedHashMap<String, Long>()

    override fun onListenerConnected() {
        super.onListenerConnected()
        PaymentNotificationBridge.ensureHydrated(applicationContext)
        PaymentNotificationBridge.setConnected(true)
        Log.i(TAG, "PaymentNotificationListenerService connected")
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        PaymentNotificationBridge.setConnected(false)
        Log.w(TAG, "PaymentNotificationListenerService disconnected, requesting rebind")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            runCatching {
                requestRebind(ComponentName(applicationContext, PaymentNotificationListenerService::class.java))
            }
        }
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        super.onNotificationPosted(sbn)
        if (sbn == null) return

        // Jika onNotificationPosted terpanggil, service pasti dalam kondisi terhubung dengan OS
        if (!PaymentNotificationBridge.isServiceConnected.value) {
            PaymentNotificationBridge.setConnected(true)
        }
        // Catat heartbeat OS tanpa membaca isi/extras notifikasi apa pun (tetap menjaga privasi)
        PaymentNotificationBridge.recordHeartbeat(applicationContext)

        val packageName = sbn.packageName ?: return

        // Privacy Guard ketat: jangan pernah baca extras atau catat log untuk app chat/SMS/email/sistem
        if (BankNotificationParser.isBlacklistedPackage(packageName)) {
            return
        }

        val prefs = applicationContext.getSharedPreferences("daunpos_workspace_registry_v1", MODE_PRIVATE)
        val universalMode = prefs.getBoolean("universal_notif_mode", true)
        val audioEnabled = prefs.getBoolean("audio_notif_enabled", true)

        val appRule = PaymentNotificationBridge.getMonitoredRule(packageName)
        val allowed = when {
            appRule != null -> appRule.enabled
            else -> BankNotificationParser.isAllowedPackage(packageName, universalMode)
        }
        if (!allowed) {
            return
        }

        val notification = sbn.notification ?: return
        val extras = notification.extras ?: return

        val textLines = extras.getCharSequenceArray(Notification.EXTRA_TEXT_LINES)
            ?.mapNotNull { it?.toString()?.trim()?.takeIf { line -> line.isNotEmpty() } }
            .orEmpty()

        // Ekstrak seluruh field teks notifikasi secara aman (menghindari ClassCastException pada SpannableString)
        val titleParts = listOfNotNull(
            extras.getCharSequence(Notification.EXTRA_TITLE_BIG)?.toString()?.trim(),
            extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim()
        ).filter { it.isNotEmpty() }.distinct()
        val title = titleParts.joinToString(" · ")

        val bodyCandidates = buildList {
            extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()?.trim()?.takeIf { it.isNotEmpty() }?.let(::add)
            extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim()?.takeIf { it.isNotEmpty() }?.let(::add)
            extras.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString()?.trim()?.takeIf { it.isNotEmpty() }?.let(::add)
            extras.getCharSequence(Notification.EXTRA_INFO_TEXT)?.toString()?.trim()?.takeIf { it.isNotEmpty() }?.let(::add)
            extras.getCharSequence(Notification.EXTRA_SUMMARY_TEXT)?.toString()?.trim()?.takeIf { it.isNotEmpty() }?.let(::add)
            textLines.forEach(::add)
            notification.tickerText?.toString()?.trim()?.takeIf { it.isNotEmpty() }?.let(::add)
        }
        val bodyParts = mutableListOf<String>()
        for (part in bodyCandidates) {
            if (bodyParts.none { existing -> existing.contains(part, ignoreCase = true) }) {
                bodyParts.add(part)
            }
        }
        val text = bodyParts.joinToString(" | ")

        // Hanya lewati group summary kosong yang tidak punya teks atau angka (hindari drop notifikasi tunggal FCM/OneSignal)
        val isGroupSummary = (notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0
        if (title.isBlank() && text.isBlank()) {
            if (BankNotificationParser.isKnownBankPackage(packageName) && !isGroupSummary) {
                PaymentNotificationBridge.recordDiagnostic(
                    NotificationDiagnosticEntry(
                        packageName = packageName,
                        title = "(Kosong / Tersedaksi OS)",
                        text = "Notifikasi diterima tanpa teks (cek visibilitas layar kunci / izin notifikasi sensitif Android 15)",
                        status = "IGNORED_EMPTY"
                    )
                )
            }
            return
        }
        if (isGroupSummary && textLines.isEmpty() && BankNotificationParser.extractAmount("$title $text") == null) {
            return
        }

        val result = BankNotificationParser.parseNotificationWithStatus(
            packageName = packageName,
            title = title,
            text = text,
            appRule = appRule
        )

        val event = result.event
        if (event != null) {
            if (isDuplicateNotification(sbn.key, event.sourcePackage, event.amount, text)) {
                Log.d(TAG, "Skip duplicate payment notification from ${event.sourcePackage} amount=${event.amount}")
                return
            }
            PaymentNotificationBridge.recordDiagnostic(
                NotificationDiagnosticEntry(
                    packageName = packageName,
                    title = title.take(80),
                    text = text.take(160),
                    status = "MATCHED",
                    parsedAmount = event.amount
                )
            )
            PaymentNotificationBridge.postPayment(event)
            Log.i(TAG, "Payment detected: ${event.bankName} Rp${event.amount} (${event.sourcePackage})")
            if (audioEnabled) {
                PaymentAudioNotifier.announcePayment(applicationContext, event.amount, event.bankName)
            }
        } else {
            // Simpan log diagnostik hanya untuk app bank dikenal atau teks yang mengandung indikasi nominal/QRIS
            val looksFinancial = BankNotificationParser.isKnownBankPackage(packageName) ||
                BankNotificationParser.looksPotentiallyFinancial("$title $text")
            if (looksFinancial) {
                PaymentNotificationBridge.recordDiagnostic(
                    NotificationDiagnosticEntry(
                        packageName = packageName,
                        title = title.take(80),
                        text = text.take(160),
                        status = result.status
                    )
                )
                Log.d(TAG, "Ignored notification [$packageName] reason=${result.status} title=$title")
            }
        }
    }

    @Synchronized
    private fun isDuplicateNotification(sbnKey: String?, packageName: String, amount: Int, text: String): Boolean {
        val now = System.currentTimeMillis()
        recentKeyAmounts.entries.removeIf { now - it.value > KEY_DEDUP_WINDOW_MS }
        recentFingerprints.entries.removeIf { now - it.value > DEDUP_WINDOW_MS }

        if (!sbnKey.isNullOrBlank()) {
            val notifKey = "$sbnKey|$amount"
            val prevByKey = recentKeyAmounts[notifKey]
            if (prevByKey != null && now - prevByKey <= KEY_DEDUP_WINDOW_MS) {
                return true
            }
            recentKeyAmounts[notifKey] = now
        }

        val key = "$packageName|$amount|${text.take(64).lowercase()}"
        val previous = recentFingerprints[key]
        if (previous != null && now - previous <= DEDUP_WINDOW_MS) {
            return true
        }
        recentFingerprints[key] = now
        return false
    }
}
