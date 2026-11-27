package com.daunpos.app.ui

import android.app.Activity
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.RestaurantMenu
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.daunpos.app.AppRoutes
import com.daunpos.app.DaunPOSViewModel
import com.daunpos.app.data.BusinessCategory
import com.daunpos.app.data.UserRole
import com.daunpos.app.ui.components.DaunPOSLogoMark
import com.daunpos.app.ui.screens.MenuManagementScreen
import com.daunpos.app.ui.screens.POSScreen
import com.daunpos.app.ui.screens.PrinterSettingsScreen
import com.daunpos.app.ui.screens.ReportsScreen
import com.daunpos.app.ui.screens.ServiceOrdersScreen
import com.daunpos.app.ui.theme.Green
import com.daunpos.app.ui.theme.GreenDeep
import com.daunpos.app.ui.theme.GreenSoft
import com.daunpos.app.ui.theme.Ink
import com.daunpos.app.ui.theme.InkSoft
import com.daunpos.app.ui.theme.Line
import com.daunpos.app.ui.theme.LineSoft
import com.daunpos.app.ui.theme.Mint
import com.daunpos.app.ui.theme.isTablet

private data class Tab(
    val key: String,
    val label: String,
    val icon: ImageVector
)

private val standardTabs = listOf(
    Tab("cashier", "Kasir", Icons.Outlined.Storefront),
    Tab("reports", "Laporan", Icons.Outlined.BarChart),
    Tab("catalog", "Menu", Icons.Outlined.RestaurantMenu),
    Tab("settings", "Pengaturan", Icons.Outlined.Settings)
)

private val serviceTabs = listOf(
    Tab("cashier", "Kasir", Icons.Outlined.Storefront),
    Tab("invoices", "Invoice", Icons.AutoMirrored.Outlined.ReceiptLong),
    Tab("catalog", "Layanan", Icons.Outlined.Build),
    Tab("reports", "Laporan", Icons.Outlined.BarChart),
    Tab("settings", "Pengaturan", Icons.Outlined.Settings)
)

@Composable
fun MainScreen(
    vm: DaunPOSViewModel,
    onNavigate: (String) -> Unit
) {
    val config = LocalConfiguration.current
    val context = androidx.compose.ui.platform.LocalContext.current
    val isTablet = config.isTablet
    var selectedKey by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("cashier") }
    var lastBackPressedAt by remember { mutableStateOf(0L) }

    BackHandler {
        if (selectedKey != "cashier") {
            selectedKey = "cashier"
        } else {
            val now = System.currentTimeMillis()
            if (now - lastBackPressedAt <= 2000L) {
                (context as? Activity)?.finish()
            } else {
                lastBackPressedAt = now
                Toast.makeText(context, "Tekan sekali lagi untuk keluar dari DaunPOS", Toast.LENGTH_SHORT).show()
            }
        }
    }
    val bluetooth by vm.bluetoothState.collectAsState()
    val cashier by vm.cashier.collectAsState()
    val currentUser by vm.currentUser.collectAsState()
    val canManageWorkspaces = currentUser?.role == UserRole.OWNER
    val storeProfile by vm.storeProfile.collectAsState()
    val businesses by vm.businesses.collectAsState()
    var showBusinessSwitcher by remember { mutableStateOf(false) }
    var businessSwitchError by remember { mutableStateOf<String?>(null) }
    val isService = storeProfile.businessCategory == BusinessCategory.SERVICE
    val currentTabs = if (isService) serviceTabs else standardTabs
    val itemTabLabel = storeProfile.businessCategory.itemLabel
    val itemTabIcon = when (storeProfile.businessCategory) {
        BusinessCategory.FNB -> Icons.Outlined.RestaurantMenu
        BusinessCategory.RETAIL -> Icons.Outlined.Inventory2
        BusinessCategory.SERVICE -> Icons.Outlined.Build
    }

    if (showBusinessSwitcher && canManageWorkspaces) {
        AlertDialog(
            onDismissRequest = { showBusinessSwitcher = false },
            title = {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text("Pilih workspace bisnis", fontWeight = FontWeight.Bold, color = Ink)
                    Text(
                        "Setiap bisnis memiliki data dan pengaturan sendiri.",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSoft
                    )
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    businessSwitchError?.let {
                        Text(it, color = Color(0xFFC9483C), style = MaterialTheme.typography.bodySmall)
                    }
                    businesses.forEach { workspace ->
                        val isActive = workspace.id == storeProfile.businessId
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isActive) GreenSoft else Color(0xFFF7F8F5))
                                .clickable {
                                    if (isActive) {
                                        showBusinessSwitcher = false
                                    } else {
                                        vm.switchBusiness(
                                            workspace.id,
                                            onDone = {
                                                selectedKey = "cashier"
                                                businessSwitchError = null
                                                showBusinessSwitcher = false
                                            },
                                            onError = { businessSwitchError = it }
                                        )
                                    }
                                }
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    workspace.storeName,
                                    color = Ink,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    workspace.businessCategory.title,
                                    color = InkSoft,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                            if (isActive) {
                                Text("Aktif", color = GreenDeep, fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showBusinessSwitcher = false }) {
                    Text("Tutup", color = InkSoft)
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(
                        onClick = {
                            showBusinessSwitcher = false
                            businessSwitchError = null
                            onNavigate(AppRoutes.PRICING)
                        }
                    ) {
                        Text("Pilihan Paket", color = GreenDeep, fontWeight = FontWeight.SemiBold)
                    }
                    TextButton(
                        onClick = {
                            showBusinessSwitcher = false
                            businessSwitchError = null
                            onNavigate("business_category")
                        }
                    ) {
                        Text("Tambah bisnis", color = GreenDeep, fontWeight = FontWeight.Bold)
                    }
                }
            }
        )
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            if (isTablet) {
                Row(
                    modifier = Modifier.fillMaxWidth().statusBarsPadding().height(68.dp).background(Color.White)
                        .border(1.dp, Line).padding(horizontal = 20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable { selectedKey = "cashier" }) {
                        DaunPOSLogoMark(size = 40.dp)
                        Spacer(Modifier.width(9.dp))
                        Column(modifier = Modifier.clickable(enabled = canManageWorkspaces) {
                            if (canManageWorkspaces) showBusinessSwitcher = true
                        }) {
                            Text("DaunPOS", style = MaterialTheme.typography.titleMedium, color = Ink, fontWeight = FontWeight.Bold)
                            Text(
                                storeProfile.storeName.ifBlank { "Pilih bisnis" },
                                style = MaterialTheme.typography.labelSmall,
                                color = InkSoft,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    Spacer(Modifier.width(20.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        currentTabs.forEach { tab ->
                            val active = selectedKey == tab.key
                            Box(
                                modifier = Modifier.clip(RoundedCornerShape(12.dp))
                                    .background(if (active) GreenSoft else Color.Transparent)
                                    .clickable { selectedKey = tab.key }
                                    .padding(horizontal = 10.dp, vertical = 9.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        if (tab.key == "catalog") itemTabIcon else tab.icon,
                                        contentDescription = tab.label,
                                        tint = if (active) GreenDeep else InkSoft,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        if (tab.key == "catalog") itemTabLabel else tab.label,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (active) GreenDeep else InkSoft,
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.weight(1f))
                    Box(
                        modifier = Modifier.clip(RoundedCornerShape(50))
                            .background(if (bluetooth.connected) GreenSoft else Color(0xFFF5F6F7))
                            .border(1.dp, if (bluetooth.connected) Green else Line, RoundedCornerShape(50))
                            .clickable { selectedKey = "settings" }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(8.dp).clip(CircleShape).background(if (bluetooth.connected) GreenDeep else InkSoft))
                            Spacer(Modifier.width(7.dp))
                            Text(
                                if (bluetooth.connected) (bluetooth.deviceName.ifBlank { "Printer" } + " · Siap") else "Printer belum terhubung",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (bluetooth.connected) GreenDeep else InkSoft,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Spacer(Modifier.width(10.dp))
                    Box(Modifier.size(36.dp).clip(CircleShape).background(Mint), contentAlignment = Alignment.Center) {
                        Text(cashier.firstOrNull()?.toString() ?: "A", style = MaterialTheme.typography.titleSmall, color = GreenDeep, fontWeight = FontWeight.Bold)
                    }
                }
            } else {
                Column(modifier = Modifier.fillMaxWidth().background(Color.White).statusBarsPadding()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().height(60.dp).padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        DaunPOSLogoMark(size = 36.dp)
                        Spacer(Modifier.width(11.dp))
                        Column(
                            modifier = Modifier.weight(1f).clickable(enabled = canManageWorkspaces) {
                                if (canManageWorkspaces) showBusinessSwitcher = true
                            },
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                storeProfile.storeName.ifBlank { "Pilih bisnis" },
                                style = MaterialTheme.typography.titleSmall,
                                color = Ink,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1
                            )
                            Text(
                                storeProfile.businessCategory.title,
                                style = MaterialTheme.typography.labelSmall,
                                color = InkSoft,
                                maxLines = 1
                            )
                        }
                        if (canManageWorkspaces) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(GreenSoft)
                                    .clickable { showBusinessSwitcher = true }
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text("Ganti", color = GreenDeep, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    HorizontalDivider(color = LineSoft, thickness = 1.dp)
                }
            }
        },
        bottomBar = {
            if (!isTablet) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.White)
                        .navigationBarsPadding()
                ) {
                    HorizontalDivider(color = LineSoft, thickness = 1.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                            .padding(bottom = 8.dp),
                        horizontalArrangement = Arrangement.SpaceAround,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        currentTabs.forEach { tab ->
                            val active = selectedKey == tab.key
                            val labelText = if (tab.key == "catalog") itemTabLabel else tab.label
                            val iconVec = if (tab.key == "catalog") itemTabIcon else tab.icon
                            val topBarWidth by androidx.compose.animation.core.animateDpAsState(
                                targetValue = if (active) 28.dp else 0.dp,
                                label = "tabTopBar"
                            )
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { selectedKey = tab.key }
                                    .padding(vertical = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(topBarWidth)
                                        .height(3.dp)
                                        .clip(RoundedCornerShape(50))
                                        .background(com.daunpos.app.ui.theme.DaunBrandGradientBrush)
                                )
                                Box(
                                    modifier = Modifier
                                        .width(42.dp)
                                        .height(32.dp)
                                        .clip(RoundedCornerShape(11.dp))
                                        .background(if (active) GreenSoft else Color.Transparent),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = iconVec,
                                        contentDescription = labelText,
                                        tint = if (active) GreenDeep else InkSoft,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Text(
                                    text = labelText,
                                    color = if (active) GreenDeep else InkSoft,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding)
        ) {
            when (selectedKey) {
                "cashier" -> POSScreen(
                    vm = vm,
                    onCheckout = { onNavigate("payment") },
                    onPrinterSettings = { selectedKey = "settings" }
                )
                "invoices" -> ServiceOrdersScreen(
                    vm = vm,
                    onOpenInvoice = { id -> onNavigate(AppRoutes.serviceInvoice(id)) }
                )
                "reports" -> ReportsScreen(
                    vm = vm,
                    onOpenDetail = { id -> onNavigate(AppRoutes.detail(id)) }
                )
                "catalog" -> MenuManagementScreen(
                    vm = vm,
                    onOpenBarcodeLabels = { onNavigate(AppRoutes.BARCODE_LABELS) }
                )
                "settings" -> PrinterSettingsScreen(
                    vm = vm,
                    onOpenReceiptCustomization = { onNavigate("receipt") },
                    onEditStoreProfile = { onNavigate("edit_business_setup/${storeProfile.businessCategory.id}") },
                    onOpenPricing = { onNavigate(AppRoutes.PRICING) },
                    onOpenWhatsappTemplate = { onNavigate("wa_template") },
                    onOpenTablesTiers = { onNavigate("tables_tiers") },
                    onOpenPromos = { onNavigate("promo_rules") },
                    onOpenNotifAudio = { onNavigate("notif_audio") },
                    onOpenOwnerSecurity = { onNavigate(AppRoutes.OWNER_SECURITY) },
                    onOpenAuditLog = { onNavigate(AppRoutes.AUDIT_LOG) }
                )
            }
        }
    }
}
