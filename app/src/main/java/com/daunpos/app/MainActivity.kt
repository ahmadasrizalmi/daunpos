package com.daunpos.app

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.fragment.app.FragmentActivity
import com.daunpos.app.notification.PaymentNotificationBridge
import com.daunpos.app.ui.theme.DaunPOSTheme

class MainActivity : FragmentActivity() {

    private val viewModel: DaunPOSViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        com.daunpos.app.data.security.AuditCameraManager.attachLifecycleOwner(this)
        enableEdgeToEdge()
        setContent {
            DaunPOSTheme {
                DaunPOSApp(viewModel)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        com.daunpos.app.data.security.AuditCameraManager.attachLifecycleOwner(this)
        // Pastikan NotificationListenerService ter-rebind saat kembali dari Pengaturan atau setelah update APK
        PaymentNotificationBridge.requestRebind(this)
    }

    override fun onDestroy() {
        com.daunpos.app.data.security.AuditCameraManager.detachLifecycleOwner(this)
        super.onDestroy()
    }
}
