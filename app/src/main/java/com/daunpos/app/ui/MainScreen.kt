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
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Videocam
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
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.daunpos.app.AppRoutes
import com.daunpos.app.DaunPOSViewModel
import com.daunpos.app.data.BusinessCategory
import com.daunpos.app.data.UserRole
import com.daunpos.app.data.security.ProtectedArea
import com.daunpos.app.ui.components.DaunPOSLogoMark
import com.daunpos.app.ui.screens.MenuManagementScreen
import com.daunpos.app.ui.screens.OwnerPinGateDialog
import com.daunpos.app.ui.screens.POSScreen
import com.daunpos.app.ui.screens.PrinterSettingsScreen
import com.daunpos.app.ui.screens.ReportsScreen
import com.daunpos.app.ui.screens.ServiceOrdersScreen
import kotlinx.coroutines.launch
import com.daunpos.app.ui.theme.Green
import com.daunpos.app.ui.theme.GreenDeep
import com.daunpos.app.ui.theme.GreenSoft
import com.daunpos.app.ui.theme.Ink
import com.daunpos.app.ui.theme.InkSoft
import com.daunpos.app.ui.theme.Line
import com.daunpos.app.ui.theme.LineSoft
import com.daunpos.app.ui.theme.Mint
import com.daunpos.app.ui.theme.isExpandedTablet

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
    val isExpanded = config.isExpandedTablet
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
    val ownerLock by vm.ownerLockConfig.collectAsState()
    val isCashierMode by vm.isCashierMode.collectAsState()
    val activeCashierName by vm.activeCashierName.collectAsState()
    val canManageWorkspaces = currentUser?.role == UserRole.OWNER && !isCashierMode
    val storeProfile by vm.storeProfile.collectAsState()
    val businesses by vm.businesses.collectAsState()
    val scope = rememberCoroutineScope()
    var showBusinessSwitcher by remember { mutableStateOf(false) }
    var businessSwitchError by remember { mutableStateOf<String?>(null) }
    var showEnterCashierDialog by remember { mutableStateOf(false) }
    var cashierNameInput by remember(activeCashierName) { mutableStateOf(activeCashierName) }
    var showExitCashierPinDialog by remember { mutableStateOf(false) }
    var pendingGuardedLabel by remember { mutableStateOf<String?>(null) }
    var pendingGuardedAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    fun runGuardedMain(area: ProtectedArea, label: String, action: () -> Unit) {
        if (vm.isAreaProtected(area)) {
            pendingGuardedLabel = label
            pendingGuardedAction = action
        } else {
            action()
        }
    }

    fun selectTab(tabKey: String) {
        when (tabKey) {
            "reports" -> runGuardedMain(ProtectedArea.FINANCIAL_REPORTS, "Laporan Laba & HPP") {
                selectedKey = tabKey
            }
            "catalog" -> runGuardedMain(ProtectedArea.PRODUCT_PRICING, "Manajemen Produk & Harga") {
                selectedKey = tabKey
            }
            else -> selectedKey = tabKey
        }
    }

    fun openBusinessSwitcherGuarded() {
        if (!canManageWorkspaces) return
        runGuardedMain(ProtectedArea.SECURITY_AND_PROFILE, "Ganti Workspace Bisnis") {
            showBusinessSwitcher = true
        }
    }

    if (pendingGuardedLabel != null && pendingGuardedAction != null) {
        OwnerPinGateDialog(
            vm = vm,
            areaLabel = pendingGuardedLabel!!,
            onUnlocked = {
                val action = pendingGuardedAction
                pendingGuardedLabel = null
                pendingGuardedAction = null
                action?.invoke()
            },
            onDismiss = {
                pendingGuardedLabel = null
                pendingGuardedAction = null
            }
        )
    }

    if (showEnterCashierDialog) {
        AlertDialog(
            onDismissRequest = { showEnterCashierDialog = false },
            containerColor = Color.White,
            title = { Text("Aktifkan Mode Kasir (Delegasi)", fontWeight = FontWeight.Bold, color = Ink) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Saat Mode Kasir aktif, area sensitif (Laporan Laba, QRIS, Pengaturan Keamanan & Log) dikunci PIN Pemilik dan semua aksi tercatat atas nama kasir ini.",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSoft
                    )
                    OutlinedTextField(
                        value = cashierNameInput,
                        onValueChange = { if (it.length <= 28) cashierNameInput = it },
                        label = { Text("Nama Kasir / Shift Aktif") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        vm.enterCashierMode(cashierNameInput)
                        selectedKey = "cashier"
                        showEnterCashierDialog = false
                    }
                ) {
                    Text("Kunci ke Mode Kasir", color = GreenDeep, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEnterCashierDialog = false }) {
                    Text("Batal", color = InkSoft)
                }
            }
        )
    }

    if (showExitCashierPinDialog) {
        OwnerPinGateDialog(
            vm = vm,
            areaLabel = "Keluar Mode Kasir",
            onUnlocked = {
                showExitCashierPinDialog = false
                // Sudah terverifikasi via OwnerPinGateDialog; keluar dari Mode Kasir
                scope.launch {
                    val prevName = activeCashierName
                    vm.settingsStoreExitCashierAfterVerified(prevName)
                }
            },
            onDismiss = { showExitCashierPinDialog = false }
        )
    }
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
            if (isExpanded) {
                Row(
                    modifier = Modifier.fillMaxWidth().statusBarsPadding().height(68.dp).background(Color.White)
                        .border(1.dp, Line).padding(horizontal = 18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.clickable { selectedKey = "cashier" }) {
                            DaunPOSLogoMark(size = 40.dp)
                        }
                        Spacer(Modifier.width(9.dp))
                        Column(
                            modifier = Modifier.clickable(enabled = canManageWorkspaces) {
                                openBusinessSwitcherGuarded()
                            }
                        ) {
                            Text(
                                "DaunPOS",
                                style = MaterialTheme.typography.titleMedium,
                                color = Ink,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false
                            )
                            Text(
                                storeProfile.storeName.ifBlank { "Pilih bisnis" },
                                style = MaterialTheme.typography.labelSmall,
                                color = InkSoft,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                softWrap = false,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(Modifier.width(16.dp))
                    Row(
                        modifier = Modifier.selectableGroup(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        currentTabs.forEach { tab ->
                            val active = selectedKey == tab.key
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (active) GreenSoft else Color.Transparent)
                                    .selectable(
                                        selected = active,
                                        role = Role.Tab,
                                        onClick = { selectTab(tab.key) }
                                    )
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
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.weight(1f))
                    if (ownerLock.selfieAuditEnabled) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(GreenSoft)
                                .border(1.dp, Mint, RoundedCornerShape(50))
                                .padding(horizontal = 8.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(Modifier.size(7.dp).clip(CircleShape).background(GreenDeep))
                            Icon(Icons.Filled.Videocam, contentDescription = "Kamera Audit Aktif", tint = GreenDeep, modifier = Modifier.size(14.dp))
                        }
                        Spacer(Modifier.width(8.dp))
                    }
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(if (isCashierMode) Color(0xFFFFF4E5) else GreenSoft)
                            .border(1.dp, if (isCashierMode) Color(0xFFFFB74D) else Mint, RoundedCornerShape(50))
                            .clickable {
                                if (isCashierMode) showExitCashierPinDialog = true else showEnterCashierDialog = true
                            }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = if (isCashierMode) Icons.Filled.Lock else Icons.Filled.Shield,
                            contentDescription = null,
                            tint = if (isCashierMode) Color(0xFFE65100) else GreenDeep,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            if (isCashierMode) "Kasir: ${activeCashierName.take(10)}" else "Mode Pemilik",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isCashierMode) Color(0xFFE65100) else GreenDeep,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Box(
                        modifier = Modifier.clip(RoundedCornerShape(50))
                            .background(if (bluetooth.connected) GreenSoft else Color(0xFFF5F6F7))
                            .border(1.dp, if (bluetooth.connected) Green else Line, RoundedCornerShape(50))
                            .clickable { selectedKey = "settings" }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(8.dp).clip(CircleShape).background(if (bluetooth.connected) GreenDeep else InkSoft))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                if (bluetooth.connected) (bluetooth.deviceName.ifBlank { "Printer" }.take(12) + " · Siap") else "Printer Off",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (bluetooth.connected) GreenDeep else InkSoft,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                    if (canManageWorkspaces) {
                        Spacer(Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(50))
                                .background(GreenSoft)
                                .border(1.dp, Mint, RoundedCornerShape(50))
                                .clickable(role = Role.Button) { openBusinessSwitcherGuarded() }
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "Ganti Bisnis",
                                color = GreenDeep,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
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
                                openBusinessSwitcherGuarded()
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
                        if (ownerLock.selfieAuditEnabled) {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(GreenSoft)
                                    .border(1.dp, Mint, RoundedCornerShape(50))
                                    .padding(horizontal = 7.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Box(Modifier.size(6.dp).clip(CircleShape).background(GreenDeep))
                                Icon(Icons.Filled.Videocam, contentDescription = "Kamera Audit Aktif", tint = GreenDeep, modifier = Modifier.size(13.dp))
                            }
                            Spacer(Modifier.width(6.dp))
                        }
                        Row(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(50))
                                .background(if (isCashierMode) Color(0xFFFFF4E5) else Color(0xFFF3F6F3))
                                .border(1.dp, if (isCashierMode) Color(0xFFFFB74D) else Line, RoundedCornerShape(50))
                                .clickable(role = Role.Button) {
                                    if (isCashierMode) showExitCashierPinDialog = true else showEnterCashierDialog = true
                                }
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = if (isCashierMode) Icons.Filled.Lock else Icons.Filled.Shield,
                                contentDescription = null,
                                tint = if (isCashierMode) Color(0xFF9A5B00) else GreenDeep,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                if (isCashierMode) "Kasir" else "Pemilik",
                                color = if (isCashierMode) Color(0xFF9A5B00) else GreenDeep,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        if (canManageWorkspaces) {
                            Spacer(Modifier.width(4.dp))
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(50))
                                    .background(GreenSoft)
                                    .clickable(role = Role.Button) { openBusinessSwitcherGuarded() }
                                    .padding(horizontal = 10.dp, vertical = 7.dp),
                                contentAlignment = Alignment.Center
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
            if (!isExpanded) {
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
                            .selectableGroup()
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
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(12.dp))
                                    .selectable(
                                        selected = active,
                                        role = Role.Tab,
                                        onClick = { selectTab(tab.key) }
                                    )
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
