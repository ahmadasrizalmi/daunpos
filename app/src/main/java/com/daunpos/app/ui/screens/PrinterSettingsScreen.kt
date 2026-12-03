package com.daunpos.app.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.QrCode
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Usb
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.WorkspacePremium
import com.daunpos.app.ui.components.DaunPOSButton as Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.daunpos.app.DaunPOSViewModel
import com.daunpos.app.data.BankAccountSettings
import com.daunpos.app.data.qris.QrisConverter
import com.daunpos.app.ui.components.InfoAction
import com.daunpos.app.ui.components.InfoDialog
import com.daunpos.app.ui.components.QrisTutorialDialog
import com.daunpos.app.ui.components.StatusBadge
import com.daunpos.app.ui.theme.Bg
import com.daunpos.app.ui.theme.Danger
import com.daunpos.app.ui.theme.DangerSoft
import com.daunpos.app.ui.theme.Green
import com.daunpos.app.ui.theme.GreenDeep
import com.daunpos.app.ui.theme.GreenSoft
import com.daunpos.app.ui.theme.Ink
import com.daunpos.app.ui.theme.InkSoft
import com.daunpos.app.ui.theme.Line
import com.daunpos.app.ui.theme.Mint
import com.daunpos.app.ui.theme.isExpandedTablet

private val connectionTypes = listOf("Bluetooth", "USB", "LAN / Wi-Fi")

@SuppressLint("MissingPermission")
@Composable
fun PrinterSettingsScreen(
    vm: DaunPOSViewModel,
    onOpenReceiptCustomization: () -> Unit,
    onEditStoreProfile: () -> Unit = {},
    onOpenPricing: () -> Unit = {},
    onOpenWhatsappTemplate: () -> Unit = {},
    onOpenTablesTiers: () -> Unit = {},
    onOpenPromos: () -> Unit = {},
    onOpenNotifAudio: () -> Unit = {},
    onOpenOwnerSecurity: () -> Unit = {},
    onOpenAuditLog: () -> Unit = {}
) {
    val context = LocalContext.current
    val config = LocalConfiguration.current
    val isExpanded = config.isExpandedTablet
    var qrisUnlockedInTablet by remember { mutableStateOf(false) }

    val bluetooth by vm.bluetoothState.collectAsState()
    val receipt by vm.receiptSettings.collectAsState()
    val storeProfile by vm.storeProfile.collectAsState()
    val fnbTrackStock by vm.fnbTrackStock.collectAsState()
    val fnbBarcodeEnabled by vm.fnbBarcodeEnabled.collectAsState()
    val barcodeFormat by vm.barcodeFormat.collectAsState()
    val onlineBarcodeLookup by vm.onlineBarcodeLookupEnabled.collectAsState()
    val offlineCatalogStatus by vm.offlineCatalogStatus.collectAsState()
    val fnbTables by vm.fnbTables.collectAsState()
    val retailTiers by vm.retailCustomerTiers.collectAsState()
    val promoRules by vm.promoRules.collectAsState()
    val audioEnabled by vm.audioNotifEnabled.collectAsState()
    val universalNotif by vm.universalNotifMode.collectAsState()
    val ownerLock by vm.ownerLockConfig.collectAsState()

    var pendingGuardedAction by remember { mutableStateOf<Pair<String, () -> Unit>?>(null) }

    fun runGuarded(area: com.daunpos.app.data.security.ProtectedArea, label: String, action: () -> Unit) {
        if (vm.isAreaProtected(area)) {
            pendingGuardedAction = label to action
        } else {
            action()
        }
    }

    pendingGuardedAction?.let { (label, action) ->
        OwnerPinGateDialog(
            areaLabel = label,
            vm = vm,
            onDismiss = { pendingGuardedAction = null },
            onUnlocked = {
                pendingGuardedAction = null
                action()
            }
        )
    }

    var selectedType by remember { mutableStateOf("Bluetooth") }
    var pendingScan by remember { mutableStateOf(false) }
    // Phone Hub sub-page: null = Grouped Menu Hub, "printer" = Printer & Kertas, "payment" = QRIS & Bank
    var activeSubSection by remember { mutableStateOf<String?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val allGranted = grants.values.all { it }
        if (allGranted && pendingScan) {
            vm.startBluetoothDiscovery()
        }
        pendingScan = false
    }

    fun requestBluetoothPermissions() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.BLUETOOTH_SCAN,
                    Manifest.permission.BLUETOOTH_CONNECT
                )
            )
        } else {
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.BLUETOOTH,
                    Manifest.permission.BLUETOOTH_ADMIN,
                    Manifest.permission.ACCESS_FINE_LOCATION
                )
            )
        }
    }

    fun onScanClick() {
        if (!vm.printerManager.hasBluetoothPermission()) {
            pendingScan = true
            requestBluetoothPermissions()
        } else {
            vm.startBluetoothDiscovery()
        }
    }

    LaunchedEffect(Unit) {
        vm.printerManager.refreshBonded()
    }

    val devices: List<BluetoothDevice> = (bluetooth.bonded + bluetooth.discovered)
        .distinctBy { it.address }

    val isFnbTablet = storeProfile.businessCategory == com.daunpos.app.data.BusinessCategory.FNB
    val isRetailTablet = storeProfile.businessCategory == com.daunpos.app.data.BusinessCategory.RETAIL

    if (isExpanded) {
        // Tablet Landscape Dual-Pane Layout (>= 840dp, compact showcase density)
        Row(
            modifier = Modifier
                .fillMaxSize()
                .background(Bg)
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Left Column: Scanner & Devices
            Column(
                modifier = Modifier
                    .weight(0.52f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Printer & Struk", style = MaterialTheme.typography.headlineSmall, color = Ink, fontWeight = FontWeight.Bold)

                SubscriptionPlanCard(onOpenPricing = onOpenPricing)

                // Status card
                PrinterStatusCard(bluetooth = bluetooth, onDisconnect = { vm.disconnectPrinter() })

                // Connection tabs (Bluetooth, USB, LAN)
                ConnectionTypeTabs(selectedType = selectedType, onSelect = { selectedType = it })

                // Scanner section
                ScannerCard(
                    bluetooth = bluetooth,
                    devices = devices,
                    selectedType = selectedType,
                    onScanClick = { onScanClick() },
                    onConnect = { vm.connectPrinter(it) },
                    onOpenSettings = { context.startActivity(Intent(android.provider.Settings.ACTION_BLUETOOTH_SETTINGS)) }
                )
            }

            // Right Column: Preferences, Security & Customization (Parity with Phone + OwnerLock Guarded)
            Column(
                modifier = Modifier
                    .weight(0.45f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                StoreProfileSummaryCard(
                    vm = vm,
                    onEditProfile = {
                        runGuarded(com.daunpos.app.data.security.ProtectedArea.SECURITY_AND_PROFILE, "Ubah Profil Toko") {
                            onEditStoreProfile()
                        }
                    }
                )

                com.daunpos.app.ui.components.LuxuryCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(14.dp)) {
                    Text("OPERASIONAL, PEMBAYARAN & KEAMANAN", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = InkSoft)
                    Spacer(Modifier.height(6.dp))
                    if (storeProfile.businessCategory != com.daunpos.app.data.BusinessCategory.SERVICE) {
                        SettingsHubRow(
                            icon = Icons.Filled.Storefront,
                            title = if (storeProfile.businessCategory == com.daunpos.app.data.BusinessCategory.RETAIL) "Tipe Pelanggan" else "Meja & Area Pesanan",
                            subtitle = "Atur meja atau kategori pelanggan",
                            onClick = onOpenTablesTiers
                        )
                        SettingsHubRow(
                            icon = Icons.Filled.LocalOffer,
                            title = "Promo & Diskon",
                            subtitle = "${promoRules.count { it.isActive }} promo aktif",
                            onClick = {
                                runGuarded(com.daunpos.app.data.security.ProtectedArea.PROMO_DISCOUNT, "Promo & Diskon") {
                                    onOpenPromos()
                                }
                            }
                        )
                    }
                    if (isFnbTablet) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            com.daunpos.app.ui.components.IconSquircle(icon = Icons.Filled.Inventory2, size = 34.dp, iconSize = 17.dp, cornerRadius = 10.dp)
                            Spacer(Modifier.width(11.dp))
                            Column(Modifier.weight(1f)) {
                                Text("Lacak Stok Menu (F&B)", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = Ink)
                                Text("Opsional · Matikan jika tanpa batas stok", style = MaterialTheme.typography.labelSmall, color = InkSoft)
                            }
                            Switch(
                                checked = fnbTrackStock,
                                onCheckedChange = { next ->
                                    runGuarded(com.daunpos.app.data.security.ProtectedArea.PRODUCT_PRICING, "Lacak Stok Menu") {
                                        vm.setFnbTrackStock(next)
                                    }
                                },
                                colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = Green)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            com.daunpos.app.ui.components.IconSquircle(icon = Icons.Filled.QrCodeScanner, size = 34.dp, iconSize = 17.dp, cornerRadius = 10.dp)
                            Spacer(Modifier.width(11.dp))
                            Column(Modifier.weight(1f)) {
                                Text("Mode Barcode / SKU (F&B)", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = Ink)
                                Text("Opsional · Ideal untuk bakery & produk kemasan", style = MaterialTheme.typography.labelSmall, color = InkSoft)
                            }
                            Switch(
                                checked = fnbBarcodeEnabled,
                                onCheckedChange = { vm.setFnbBarcodeEnabled(it) },
                                colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = Green)
                            )
                        }
                    }
                    if (isRetailTablet || (isFnbTablet && fnbBarcodeEnabled)) {
                        Spacer(Modifier.height(6.dp))
                        Text("Format Barcode Buatan Sendiri", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = Ink)
                        Spacer(Modifier.height(4.dp))
                        com.daunpos.app.ui.components.SegmentedGradientBar(
                            options = com.daunpos.app.data.barcode.BarcodeFormatOption.entries.map { it.label },
                            selected = barcodeFormat.label,
                            onSelect = { chosen ->
                                com.daunpos.app.data.barcode.BarcodeFormatOption.entries
                                    .firstOrNull { it.label == chosen }
                                    ?.let { vm.setBarcodeFormat(it) }
                            }
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            com.daunpos.app.ui.components.IconSquircle(icon = Icons.Filled.QrCode, size = 34.dp, iconSize = 17.dp, cornerRadius = 10.dp)
                            Spacer(Modifier.width(11.dp))
                            Column(Modifier.weight(1f)) {
                                Text("Auto-Fill Barcode Online", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = Ink)
                                Text("Cari detail produk otomatis via Open Food Facts", style = MaterialTheme.typography.labelSmall, color = InkSoft)
                            }
                            Switch(
                                checked = onlineBarcodeLookup,
                                onCheckedChange = { vm.setOnlineBarcodeLookupEnabled(it) },
                                colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = Green)
                            )
                        }
                    }
                    SettingsHubRow(
                        icon = Icons.Filled.NotificationsActive,
                        title = "Notifikasi Pembayaran & Suara",
                        subtitle = (if (universalNotif) "Semua Bank & E-Wallet" else "Bank Terdaftar") +
                            " · Suara " + (if (audioEnabled) "Aktif" else "Nonaktif"),
                        onClick = {
                            runGuarded(com.daunpos.app.data.security.ProtectedArea.RECEIPT_AND_NOTIF, "Notifikasi Pembayaran") {
                                onOpenNotifAudio()
                            }
                        }
                    )
                    SettingsHubRow(
                        icon = Icons.AutoMirrored.Filled.Chat,
                        title = "Template Pesan WhatsApp",
                        subtitle = "Atur pesan pendamping struk & invoice PDF",
                        onClick = {
                            runGuarded(com.daunpos.app.data.security.ProtectedArea.RECEIPT_AND_NOTIF, "Template WhatsApp") {
                                onOpenWhatsappTemplate()
                            }
                        }
                    )
                    SettingsHubRow(
                        icon = Icons.Filled.Shield,
                        title = "Keamanan & Kunci Pemilik",
                        subtitle = if (ownerLock.enabled && ownerLock.hasPinConfigured)
                            "Aktif · ${ownerLock.lockedAreas.size} area terkunci" + if (ownerLock.selfieAuditEnabled) " · Kamera Audit" else ""
                        else "Atur PIN Pemilik & Kamera Anti-Curang",
                        onClick = {
                            runGuarded(com.daunpos.app.data.security.ProtectedArea.SECURITY_AND_PROFILE, "Keamanan & Kunci Pemilik") {
                                onOpenOwnerSecurity()
                            }
                        }
                    )
                    SettingsHubRow(
                        icon = Icons.Filled.History,
                        title = "Log Aktivitas & Anti-Kecurangan",
                        subtitle = "Pantau pembatalan, cetak ulang, salah PIN & foto audit",
                        onClick = {
                            runGuarded(com.daunpos.app.data.security.ProtectedArea.SECURITY_AND_PROFILE, "Log Aktivitas") {
                                onOpenAuditLog()
                            }
                        }
                    )
                }

                if (!vm.isAreaProtected(com.daunpos.app.data.security.ProtectedArea.PAYMENT_FINANCE) || qrisUnlockedInTablet) {
                    QrisSettingsCard(vm = vm)
                    BankAccountSettingsCard(vm = vm)
                } else {
                    com.daunpos.app.ui.components.LuxuryCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(14.dp)) {
                        SettingsHubRow(
                            icon = Icons.Filled.QrCode,
                            title = "QRIS & Rekening Bank (Terkunci PIN)",
                            subtitle = "Ketuk untuk membuka dengan PIN Pemilik",
                            onClick = {
                                runGuarded(com.daunpos.app.data.security.ProtectedArea.PAYMENT_FINANCE, "QRIS & Rekening Bank") {
                                    qrisUnlockedInTablet = true
                                }
                            }
                        )
                    }
                }

                PaperAndPreferencesCard(
                    receipt = receipt,
                    onUpdateReceipt = { vm.updateReceiptSettings(it) }
                )

                OutlinedButton(
                    onClick = {
                        runGuarded(com.daunpos.app.data.security.ProtectedArea.RECEIPT_AND_NOTIF, "Kustomisasi Struk") {
                            onOpenReceiptCustomization()
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    shape = RoundedCornerShape(14.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Green)
                ) {
                    Text("Kustomisasi Tampilan Struk", color = GreenDeep, fontWeight = FontWeight.SemiBold)
                }

                OutlinedButton(
                    onClick = { vm.testPrint() },
                    enabled = bluetooth.connected,
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    shape = RoundedCornerShape(14.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, if (bluetooth.connected) Green else Line)
                ) {
                    Icon(Icons.Filled.Print, contentDescription = null, tint = if (bluetooth.connected) GreenDeep else InkSoft, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (bluetooth.printing) "Mencetak..." else "Uji Cetak Struk",
                        color = if (bluetooth.connected) GreenDeep else InkSoft,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    } else {
        // Phone Layout: Opsi A · Grouped Menu Hub (anti-scroll panjang) + Focused Sub-Pages
        if (activeSubSection == "printer") {
            LazyColumn(
                modifier = Modifier.fillMaxSize().background(Bg),
                contentPadding = PaddingValues(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable { activeSubSection = null }) {
                        Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = GreenDeep, modifier = Modifier.rotate(180f))
                        Spacer(Modifier.width(4.dp))
                        Text("Kembali ke Pengaturan", color = GreenDeep, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text("Printer Thermal & Kertas", style = MaterialTheme.typography.headlineSmall, color = Ink, fontWeight = FontWeight.Bold)
                }
                item { PrinterStatusCard(bluetooth = bluetooth, onDisconnect = { vm.disconnectPrinter() }) }
                item { ConnectionTypeTabs(selectedType = selectedType, onSelect = { selectedType = it }) }
                item {
                    ScannerCard(
                        bluetooth = bluetooth,
                        devices = devices,
                        selectedType = selectedType,
                        onScanClick = { onScanClick() },
                        onConnect = { vm.connectPrinter(it) },
                        onOpenSettings = { context.startActivity(Intent(android.provider.Settings.ACTION_BLUETOOTH_SETTINGS)) }
                    )
                }
                item { PaperAndPreferencesCard(receipt = receipt, onUpdateReceipt = { vm.updateReceiptSettings(it) }) }
                item {
                    OutlinedButton(
                        onClick = { vm.testPrint() },
                        enabled = bluetooth.connected,
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                        shape = RoundedCornerShape(14.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, if (bluetooth.connected) Green else Line)
                    ) {
                        Icon(Icons.Filled.Print, contentDescription = null, tint = if (bluetooth.connected) GreenDeep else InkSoft, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (bluetooth.printing) "Mencetak..." else "Uji Cetak Struk",
                            color = if (bluetooth.connected) GreenDeep else InkSoft,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        } else if (activeSubSection == "payment") {
            LazyColumn(
                modifier = Modifier.fillMaxSize().background(Bg),
                contentPadding = PaddingValues(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable { activeSubSection = null }) {
                        Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = GreenDeep, modifier = Modifier.rotate(180f))
                        Spacer(Modifier.width(4.dp))
                        Text("Kembali ke Pengaturan", color = GreenDeep, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text("QRIS & Rekening Bank", style = MaterialTheme.typography.headlineSmall, color = Ink, fontWeight = FontWeight.Bold)
                }
                item { QrisSettingsCard(vm = vm) }
                item { BankAccountSettingsCard(vm = vm) }
            }
        } else {
            val isFnb = storeProfile.businessCategory == com.daunpos.app.data.BusinessCategory.FNB
            val isRetail = storeProfile.businessCategory == com.daunpos.app.data.BusinessCategory.RETAIL
            LazyColumn(
                modifier = Modifier.fillMaxSize().background(Bg),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Pengaturan", style = MaterialTheme.typography.headlineSmall, color = Ink, fontWeight = FontWeight.ExtraBold)
                            Text("Kelola toko, pembayaran & perangkat", style = MaterialTheme.typography.bodySmall, color = InkSoft)
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(GreenSoft)
                                .border(1.dp, Mint, RoundedCornerShape(50))
                                .clickable(onClick = onOpenPricing)
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text("Paket Pro", color = GreenDeep, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // Store Profile + User Logo Card
                item {
                    com.daunpos.app.ui.components.LuxuryCard(
                        modifier = Modifier.fillMaxWidth(),
                        containerColor = Color(0xFFF6FBF2),
                        borderColor = Mint,
                        contentPadding = PaddingValues(14.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(com.daunpos.app.ui.theme.DaunBrandGradientBrush),
                                contentAlignment = Alignment.Center
                            ) {
                                val logo = storeProfile.logoUri
                                if (!logo.isNullOrBlank() && java.io.File(logo).exists()) {
                                    coil.compose.AsyncImage(
                                        model = java.io.File(logo),
                                        contentDescription = "Logo Usaha",
                                        modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(14.dp)),
                                        contentScale = androidx.compose.ui.layout.ContentScale.Crop
                                    )
                                } else {
                                    Icon(Icons.Filled.Storefront, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
                                }
                            }
                            Column(Modifier.weight(1f)) {
                                Text(storeProfile.storeName.ifBlank { "Toko Anda" }, style = MaterialTheme.typography.titleMedium, color = Ink, fontWeight = FontWeight.ExtraBold)
                                Text(
                                    "${storeProfile.businessCategory.title}" + if (!storeProfile.logoUri.isNullOrBlank()) " · Logo Aktif" else "",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = InkSoft
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color.White)
                                    .border(1.dp, Mint, RoundedCornerShape(10.dp))
                                    .clickable {
                                        runGuarded(com.daunpos.app.data.security.ProtectedArea.SECURITY_AND_PROFILE, "Ubah Profil Toko") {
                                            onEditStoreProfile()
                                        }
                                    }
                                    .padding(horizontal = 10.dp, vertical = 7.dp)
                            ) {
                                Text("Ubah Profil", color = GreenDeep, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // Group 1: Toko & Operasional
                item {
                    com.daunpos.app.ui.components.LuxuryCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(14.dp)) {
                        Text("TOKO & OPERASIONAL", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = InkSoft)
                        Spacer(Modifier.height(6.dp))
                        if (isFnb || isRetail) {
                            SettingsHubRow(
                                icon = Icons.Filled.Storefront,
                                title = if (isRetail) "Tipe Pelanggan" else "Meja & Area Pesanan",
                                subtitle = if (isRetail) "${retailTiers.size} tipe pelanggan aktif" else "${fnbTables.size} meja / area pesanan",
                                onClick = onOpenTablesTiers
                            )
                            SettingsHubRow(
                                icon = Icons.Filled.LocalOffer,
                                title = "Promo & Diskon",
                                subtitle = "${promoRules.count { it.isActive }} promo aktif (Bundle, Beli X Gratis Y, Member)",
                                onClick = {
                                    runGuarded(com.daunpos.app.data.security.ProtectedArea.PROMO_DISCOUNT, "Promo & Diskon") {
                                        onOpenPromos()
                                    }
                                }
                            )
                        }
                        if (isFnb) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                com.daunpos.app.ui.components.IconSquircle(icon = Icons.Filled.Inventory2, size = 34.dp, iconSize = 17.dp, cornerRadius = 10.dp)
                                Spacer(Modifier.width(11.dp))
                                Column(Modifier.weight(1f)) {
                                    Text("Lacak Stok Menu (F&B)", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = Ink)
                                    Text("Opsional · Matikan jika tanpa batas stok", style = MaterialTheme.typography.labelSmall, color = InkSoft)
                                }
                                Switch(
                                    checked = fnbTrackStock,
                                    onCheckedChange = { next ->
                                        runGuarded(com.daunpos.app.data.security.ProtectedArea.PRODUCT_PRICING, "Lacak Stok Menu") {
                                            vm.setFnbTrackStock(next)
                                        }
                                    },
                                    colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = Green)
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                com.daunpos.app.ui.components.IconSquircle(icon = Icons.Filled.QrCodeScanner, size = 34.dp, iconSize = 17.dp, cornerRadius = 10.dp)
                                Spacer(Modifier.width(11.dp))
                                Column(Modifier.weight(1f)) {
                                    Text("Mode Barcode / SKU (F&B)", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = Ink)
                                    Text("Opsional · Ideal untuk bakery & produk kemasan", style = MaterialTheme.typography.labelSmall, color = InkSoft)
                                }
                                Switch(
                                    checked = fnbBarcodeEnabled,
                                    onCheckedChange = { vm.setFnbBarcodeEnabled(it) },
                                    colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = Green)
                                )
                            }
                        }
                        if (isRetail || (isFnb && fnbBarcodeEnabled)) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "Format Barcode Buatan Sendiri",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = Ink
                            )
                            Spacer(Modifier.height(4.dp))
                            com.daunpos.app.ui.components.SegmentedGradientBar(
                                options = com.daunpos.app.data.barcode.BarcodeFormatOption.entries.map { it.label },
                                selected = barcodeFormat.label,
                                onSelect = { chosen ->
                                    com.daunpos.app.data.barcode.BarcodeFormatOption.entries
                                        .firstOrNull { it.label == chosen }
                                        ?.let { vm.setBarcodeFormat(it) }
                                }
                            )
                            Spacer(Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                com.daunpos.app.ui.components.IconSquircle(icon = Icons.Filled.QrCode, size = 34.dp, iconSize = 17.dp, cornerRadius = 10.dp)
                                Spacer(Modifier.width(11.dp))
                                Column(Modifier.weight(1f)) {
                                    Text("Auto-Fill Barcode Online", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = Ink)
                                    Text("Cari detail produk otomatis via Open Food Facts & simpan ke cache", style = MaterialTheme.typography.labelSmall, color = InkSoft)
                                }
                                Switch(
                                    checked = onlineBarcodeLookup,
                                    onCheckedChange = { vm.setOnlineBarcodeLookupEnabled(it) },
                                    colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = Green)
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(GreenSoft)
                                    .border(1.dp, Mint, RoundedCornerShape(14.dp))
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "Katalog Barcode Indonesia (Offline)",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = GreenDeep
                                    )
                                }
                                when (val st = offlineCatalogStatus) {
                                    is com.daunpos.app.data.barcode.OfflineCatalogStatus.NotInstalled -> {
                                        Text(
                                            "Belum diunduh. Unduh 1 kali (~5 MB) agar scan produk 899 terisi otomatis tanpa internet.",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = InkSoft
                                        )
                                        Button(
                                            onClick = { vm.downloadOfflineBarcodeCatalog() },
                                            modifier = Modifier.fillMaxWidth().height(42.dp)
                                        ) {
                                            Text("Unduh Katalog Offline", fontWeight = FontWeight.Bold)
                                        }
                                    }
                                    is com.daunpos.app.data.barcode.OfflineCatalogStatus.Downloading -> {
                                        Text(
                                            "Mengunduh katalog offline... ${st.progressPercent}%",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = GreenDeep
                                        )
                                        androidx.compose.material3.LinearProgressIndicator(
                                            progress = { (st.progressPercent / 100f).coerceIn(0f, 1f) },
                                            modifier = Modifier.fillMaxWidth(),
                                            color = GreenDeep,
                                            trackColor = Color.White
                                        )
                                    }
                                    is com.daunpos.app.data.barcode.OfflineCatalogStatus.Ready -> {
                                        val sizeMb = String.format(java.util.Locale("id", "ID"), "%.1f MB", st.sizeBytes / (1024.0 * 1024.0))
                                        Text(
                                            "Tersedia · ${com.daunpos.app.data.formatNumber(st.productCount)} produk ($sizeMb)",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = GreenDeep
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Button(
                                                onClick = { vm.downloadOfflineBarcodeCatalog() },
                                                modifier = Modifier.weight(1f).height(40.dp)
                                            ) {
                                                Text("Perbarui", fontWeight = FontWeight.Bold)
                                            }
                                            OutlinedButton(
                                                onClick = { vm.deleteOfflineBarcodeCatalog() },
                                                modifier = Modifier.height(40.dp)
                                            ) {
                                                Text("Hapus", color = Danger)
                                            }
                                        }
                                    }
                                    is com.daunpos.app.data.barcode.OfflineCatalogStatus.Error -> {
                                        Text(
                                            st.message,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Danger
                                        )
                                        Button(
                                            onClick = { vm.downloadOfflineBarcodeCatalog() },
                                            modifier = Modifier.fillMaxWidth().height(42.dp)
                                        ) {
                                            Text("Coba Unduh Lagi", fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Group 2: Pembayaran & Notifikasi
                item {
                    com.daunpos.app.ui.components.LuxuryCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(14.dp)) {
                        Text("PEMBAYARAN & NOTIFIKASI", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = InkSoft)
                        Spacer(Modifier.height(6.dp))
                        SettingsHubRow(
                            icon = Icons.Filled.QrCode,
                            title = "QRIS & Rekening Bank",
                            subtitle = if (storeProfile.staticQris.isNotBlank()) "QRIS aktif · Rekening transfer" else "Atur QRIS merchant & rekening",
                            onClick = {
                                runGuarded(com.daunpos.app.data.security.ProtectedArea.PAYMENT_FINANCE, "QRIS & Rekening Bank") {
                                    activeSubSection = "payment"
                                }
                            }
                        )
                        SettingsHubRow(
                            icon = Icons.Filled.NotificationsActive,
                            title = "Notifikasi Pembayaran & Suara",
                            subtitle = (if (universalNotif) "Semua Bank & E-Wallet" else "Bank Terdaftar") +
                                " · Suara " + (if (audioEnabled) "Aktif" else "Nonaktif"),
                            onClick = {
                                runGuarded(com.daunpos.app.data.security.ProtectedArea.RECEIPT_AND_NOTIF, "Notifikasi Pembayaran") {
                                    onOpenNotifAudio()
                                }
                            }
                        )
                    }
                }

                // Group 3: Printer, Struk & WhatsApp
                item {
                    com.daunpos.app.ui.components.LuxuryCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(14.dp)) {
                        Text("PRINTER, STRUK & WHATSAPP", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = InkSoft)
                        Spacer(Modifier.height(6.dp))
                        SettingsHubRow(
                            icon = Icons.Filled.Print,
                            title = "Printer Thermal Bluetooth",
                            subtitle = if (bluetooth.connected) "${bluetooth.deviceName} · ${receipt.paperWidth}mm Terhubung" else "Belum terhubung · ${receipt.paperWidth}mm",
                            onClick = { activeSubSection = "printer" }
                        )
                        SettingsHubRow(
                            icon = Icons.AutoMirrored.Filled.ReceiptLong,
                            title = "Kustomisasi Tampilan Struk",
                            subtitle = "Header toko, footer & tarif pajak (${receipt.taxPercentage}%)",
                            onClick = {
                                runGuarded(com.daunpos.app.data.security.ProtectedArea.RECEIPT_AND_NOTIF, "Kustomisasi Struk") {
                                    onOpenReceiptCustomization()
                                }
                            }
                        )
                        SettingsHubRow(
                            icon = Icons.AutoMirrored.Filled.Chat,
                            title = "Template Pesan WhatsApp",
                            subtitle = "Atur pesan pendamping struk & invoice PDF",
                            onClick = {
                                runGuarded(com.daunpos.app.data.security.ProtectedArea.RECEIPT_AND_NOTIF, "Template WhatsApp") {
                                    onOpenWhatsappTemplate()
                                }
                            }
                        )
                    }
                }

                // Group 4: Keamanan & Log Anti-Kecurangan
                item {
                    com.daunpos.app.ui.components.LuxuryCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(14.dp)) {
                        Text("KEAMANAN & LOG ANTI-KECURANGAN", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = InkSoft)
                        Spacer(Modifier.height(6.dp))
                        SettingsHubRow(
                            icon = Icons.Filled.Shield,
                            title = "Keamanan & Kunci Pemilik",
                            subtitle = if (ownerLock.enabled && ownerLock.hasPinConfigured)
                                "Aktif · ${ownerLock.lockedAreas.size} area terkunci PIN Pemilik"
                            else "Nonaktif · Tambahkan PIN terpisah saat delegasi",
                            onClick = {
                                runGuarded(com.daunpos.app.data.security.ProtectedArea.SECURITY_AND_PROFILE, "Keamanan & Kunci Pemilik") {
                                    onOpenOwnerSecurity()
                                }
                            }
                        )
                        SettingsHubRow(
                            icon = Icons.Filled.History,
                            title = "Log Aktivitas & Anti-Kecurangan",
                            subtitle = "Pantau pembatalan nota, cetak ulang struk, & ubah harga",
                            onClick = {
                                runGuarded(com.daunpos.app.data.security.ProtectedArea.SECURITY_AND_PROFILE, "Log Aktivitas") {
                                    onOpenAuditLog()
                                }
                            }
                        )
                    }
                }

                // App Version Footer
                item {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Daun POS v${com.daunpos.app.BuildConfig.VERSION_NAME} (Build ${com.daunpos.app.BuildConfig.VERSION_CODE})",
                            style = MaterialTheme.typography.labelMedium,
                            color = InkSoft,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = com.daunpos.app.data.entitlement.ReceiptBrandingPolicy.BRANDING_DISPLAY_URL,
                            style = MaterialTheme.typography.labelSmall,
                            color = GreenDeep,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsHubRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        com.daunpos.app.ui.components.IconSquircle(icon = icon, size = 34.dp, iconSize = 17.dp, cornerRadius = 10.dp)
        Spacer(Modifier.width(11.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = Ink)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = InkSoft, maxLines = 1)
        }
        Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = InkSoft, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun ConnectionTypeTabs(selectedType: String, onSelect: (String) -> Unit) {
    com.daunpos.app.ui.components.SegmentedGradientBar(
        options = connectionTypes,
        selected = selectedType,
        onSelect = onSelect
    )
}

@Composable
private fun PrinterStatusCard(
    bluetooth: com.daunpos.app.printer.BluetoothPrinterState,
    onDisconnect: () -> Unit
) {
    com.daunpos.app.ui.components.LuxuryCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 18.dp,
        contentPadding = PaddingValues(16.dp)
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (bluetooth.connected) GreenSoft else Color(0xFFF5F6F7)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Filled.Print,
                        contentDescription = null,
                        tint = if (bluetooth.connected) GreenDeep else InkSoft,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        if (bluetooth.connected) (bluetooth.deviceName.ifBlank { "RPP02N Bluetooth Printer" }) else "Belum terhubung",
                        style = MaterialTheme.typography.titleSmall,
                        color = Ink,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.height(4.dp))
                    if (bluetooth.connected) {
                        StatusBadge("Terhubung", positive = true)
                    } else {
                        Box(Modifier.clip(RoundedCornerShape(50)).background(Color(0xFFF5F6F7)).padding(horizontal = 10.dp, vertical = 4.dp)) {
                            Text("Belum dihubungkan", style = MaterialTheme.typography.labelSmall, color = InkSoft, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
                if (bluetooth.connected) {
                    OutlinedButton(
                        onClick = onDisconnect,
                        shape = RoundedCornerShape(12.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Line)
                    ) {
                        Text("Putuskan", color = InkSoft, fontSize = 12.sp)
                    }
                }
            }
            bluetooth.error?.let { err ->
                Spacer(Modifier.height(10.dp))
                Text(err, style = MaterialTheme.typography.labelSmall, color = Danger)
            }
        }
    }
}

@SuppressLint("MissingPermission")
@Composable
private fun ScannerCard(
    bluetooth: com.daunpos.app.printer.BluetoothPrinterState,
    devices: List<BluetoothDevice>,
    selectedType: String,
    onScanClick: () -> Unit,
    onConnect: (String) -> Unit,
    onOpenSettings: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Color.White)
            .border(1.dp, Line, RoundedCornerShape(18.dp))
            .padding(18.dp)
    ) {
        Column {
            var showConnectionInfo by remember(selectedType) { mutableStateOf(false) }
            if (showConnectionInfo) {
                InfoDialog(
                    title = "Koneksi $selectedType",
                    message = when (selectedType) {
                        "Bluetooth" -> "Nyalakan printer dan Bluetooth perangkat. Aktifkan mode pairing, tekan Cari Perangkat, lalu pilih Hubungkan."
                        "USB" -> "Sambungkan printer thermal yang mendukung USB menggunakan kabel dan adaptor OTG yang sesuai. Pastikan printer menyala."
                        else -> "Gunakan printer yang mendukung LAN/Wi-Fi. Sambungkan printer dan perangkat ke jaringan yang sama, lalu siapkan alamat IP serta port printer."
                    },
                    onDismiss = { showConnectionInfo = false }
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Pemindai Perangkat $selectedType",
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium,
                    color = Ink,
                    fontWeight = FontWeight.Bold
                )
                InfoAction(contentDescription = "Info koneksi $selectedType") {
                    showConnectionInfo = true
                }
            }
            Spacer(Modifier.height(12.dp))

            if (selectedType == "Bluetooth") {
                Button(
                    onClick = onScanClick,
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Green, contentColor = Color.White),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    if (bluetooth.discovering) {
                        val transition = rememberInfiniteTransition(label = "scan")
                        val angle by transition.animateFloat(
                            initialValue = 0f,
                            targetValue = 360f,
                            animationSpec = infiniteRepeatable(tween(1200, easing = LinearEasing), RepeatMode.Restart),
                            label = "radar"
                        )
                        Icon(
                            Icons.Filled.Radar,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp).rotate(angle),
                            tint = Color.White
                        )
                    } else {
                        Icon(Icons.Filled.Radar, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(if (bluetooth.discovering) "Memindai perangkat sekitar..." else "Cari Perangkat", fontWeight = FontWeight.Bold)
                }

                Spacer(Modifier.height(12.dp))

                if (devices.isEmpty() && !bluetooth.discovering) {
                    Text(
                        "Belum ada perangkat. Periksa Bluetooth dan mode pairing.",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSoft
                    )
                }

                devices.forEach { device ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(if (bluetooth.connected && device.name == bluetooth.deviceName) Green else GreenSoft)
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(device.name ?: "Printer Bluetooth", style = MaterialTheme.typography.bodyMedium, color = Ink, fontWeight = FontWeight.SemiBold)
                            Text(device.address, style = MaterialTheme.typography.labelSmall, color = InkSoft)
                        }
                        if (bluetooth.connected && device.name == bluetooth.deviceName) {
                            Text("Terhubung", style = MaterialTheme.typography.labelSmall, color = GreenDeep, fontWeight = FontWeight.Bold)
                        } else {
                            OutlinedButton(
                                onClick = { onConnect(device.address) },
                                shape = RoundedCornerShape(10.dp),
                                border = androidx.compose.foundation.BorderStroke(1.dp, Green),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                            ) {
                                Text("Hubungkan", fontSize = 12.sp, color = GreenDeep, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }

                if (!bluetooth.enabled) {
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Buka Pengaturan Bluetooth HP/Tablet", color = GreenDeep, fontWeight = FontWeight.SemiBold)
                    }
                }
            } else if (selectedType == "USB") {
                Column(
                    modifier = Modifier.padding(vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(Icons.Filled.Usb, contentDescription = null, tint = InkSoft, modifier = Modifier.size(36.dp))
                    Spacer(Modifier.height(8.dp))
                    Text("Koneksi printer melalui USB OTG.", style = MaterialTheme.typography.bodySmall, color = InkSoft)
                }
            } else {
                Column(
                    modifier = Modifier.padding(vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(Icons.Filled.Wifi, contentDescription = null, tint = InkSoft, modifier = Modifier.size(36.dp))
                    Spacer(Modifier.height(8.dp))
                    Text("Koneksi printer melalui jaringan lokal.", style = MaterialTheme.typography.bodySmall, color = InkSoft)
                }
            }
        }
    }
}

@Composable
private fun PaperAndPreferencesCard(
    receipt: com.daunpos.app.data.ReceiptSettings,
    onUpdateReceipt: (com.daunpos.app.data.ReceiptSettings) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Color.White)
            .border(1.dp, Line, RoundedCornerShape(18.dp))
            .padding(18.dp)
    ) {
        Column {
            Text("Ukuran Kertas & Pencetakan", style = MaterialTheme.typography.titleMedium, color = Ink, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(12.dp))

            Text("Ukuran kertas thermal", style = MaterialTheme.typography.labelMedium, color = InkSoft)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(58, 80).forEach { w ->
                    val active = receipt.paperWidth == w
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (active) GreenSoft else Bg)
                            .border(1.5.dp, if (active) Green else Line, RoundedCornerShape(12.dp))
                            .clickable { onUpdateReceipt(receipt.copy(paperWidth = w)) }
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("${w}mm", style = MaterialTheme.typography.titleSmall, color = if (active) GreenDeep else Ink, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            ToggleRow(
                title = "Cetak Struk Otomatis",
                subtitle = "Setelah pembayaran",
                checked = receipt.autoPrint,
                onChecked = { onUpdateReceipt(receipt.copy(autoPrint = it)) }
            )
            // Cash drawer control intentionally excluded for the single-owner product scope.
        }
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onChecked: (Boolean) -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, color = Ink, fontWeight = FontWeight.SemiBold)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = InkSoft)
        }
        Switch(
            checked = checked,
            onCheckedChange = onChecked,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = Green,
                uncheckedThumbColor = Color.White,
                uncheckedTrackColor = Line
            )
        )
    }
}

@Composable
private fun QrisSettingsCard(
    vm: DaunPOSViewModel
) {
    val context = LocalContext.current
    val staticQris by vm.staticQris.collectAsState()
    val bluetooth by vm.bluetoothState.collectAsState()
    var input by remember(staticQris) { mutableStateOf(staticQris) }
    var saveMessage by remember { mutableStateOf<String?>(null) }
    var showTutorialDialog by remember { mutableStateOf(false) }
    var showQrisInfo by remember { mutableStateOf(false) }

    if (showQrisInfo) {
        InfoDialog(
            title = "QRIS Statis Merchant",
            message = "DaunPOS menampilkan QRIS merchant asli tanpa mengubah payload. Setelah memindai, pelanggan memasukkan nominal tagihan secara manual. QRIS dinamis harus diterbitkan melalui integrasi resmi PJP/acquirer.",
            onDismiss = { showQrisInfo = false }
        )
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            val decoded = QrisConverter.decodeQrFromUri(context, uri)
            if (!decoded.isNullOrBlank()) {
                val normalized = QrisConverter.normalizeRawQris(decoded)
                val validation = QrisConverter.validateQris(normalized)
                input = normalized
                if (validation.isValid) {
                    vm.updateStaticQris(normalized)
                    saveMessage = "✅ QRIS valid & tersimpan: " + validation.merchantName + " - " + validation.city
                } else {
                    val err = validation.errors.firstOrNull() ?: "Format QRIS perlu diverifikasi"
                    saveMessage = "⚠️ QRIS terbaca tetapi tidak disimpan: " + err
                }
            } else {
                saveMessage = "⚠️ QR Code tidak terdeteksi pada gambar. Pastikan foto jelas dan berlogo QRIS."
            }
        }
    }

    val merchantInfo = remember(input) {
        if (input.isNotBlank()) QrisConverter.parseMerchantInfo(input.trim()) else null
    }

    val staticPreview = remember(input, merchantInfo) {
        if (merchantInfo?.isValidCrc == true) {
            runCatching {
                QrisConverter.generateQrBitmap(QrisConverter.normalizeRawQris(input), 320)
            }.getOrNull()
        } else null
    }

    if (showTutorialDialog) {
        QrisTutorialDialog(onDismiss = { showTutorialDialog = false })
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Color.White)
            .border(1.dp, Line, RoundedCornerShape(18.dp))
            .padding(18.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(GreenSoft),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Filled.QrCode,
                        contentDescription = null,
                        tint = GreenDeep,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        "QRIS Statis Merchant",
                        style = MaterialTheme.typography.titleMedium,
                        color = Ink,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "Pelanggan memasukkan nominal manual",
                        style = MaterialTheme.typography.labelSmall,
                        color = InkSoft
                    )
                }
                InfoAction(contentDescription = "Info QRIS") {
                    showQrisInfo = true
                }
            }

            // Tombol Shortcut: Scan Foto QRIS & Panduan Tutorial
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = { photoPickerLauncher.launch("image/*") },
                    modifier = Modifier.weight(1f).height(42.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = GreenSoft, contentColor = GreenDeep),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Filled.PhotoCamera, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Scan / Pilih Foto QRIS", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }

                OutlinedButton(
                    onClick = { showTutorialDialog = true },
                    modifier = Modifier.height(42.dp),
                    shape = RoundedCornerShape(12.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Line)
                ) {
                    Icon(Icons.AutoMirrored.Filled.HelpOutline, contentDescription = null, tint = InkSoft, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Panduan", color = InkSoft, fontSize = 12.sp)
                }
            }

            // Merchant status badge
            if (merchantInfo?.isValidCrc == true && !QrisConverter.isDemoSample(input)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(GreenSoft)
                        .border(1.dp, Green.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
                        .padding(12.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = GreenDeep, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("EMVCo QRIS Valid & Siap Digunakan", style = MaterialTheme.typography.labelMedium, color = GreenDeep, fontWeight = FontWeight.Bold)
                        }
                        if (merchantInfo.merchantName.isNotBlank()) {
                            Text("Nama Merchant: ${merchantInfo.merchantName}", style = MaterialTheme.typography.bodySmall, color = Ink, fontWeight = FontWeight.SemiBold)
                        }
                        if (merchantInfo.city.isNotBlank()) {
                            Text("Kota: ${merchantInfo.city}", style = MaterialTheme.typography.labelSmall, color = InkSoft)
                        }
                        if (merchantInfo.nmid.isNotBlank()) {
                            Text("NMID: ${merchantInfo.nmid}", style = MaterialTheme.typography.labelSmall, color = InkSoft)
                        }
                    }
                }
            } else if (input.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(DangerSoft)
                        .border(1.dp, Danger.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
                        .padding(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Warning, contentDescription = null, tint = Danger, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (QrisConverter.isDemoSample(input)) {
                                "QRIS contoh hanya untuk pratinjau; tidak dapat menerima pembayaran."
                            } else {
                                "Format QRIS atau Checksum CRC16 tidak valid. Pastikan string EMVCo lengkap."
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = Danger,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            OutlinedTextField(
                value = input,
                onValueChange = {
                    input = it
                    saveMessage = null
                },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("String EMVCo QRIS Statis") },
                placeholder = { Text("00020101021126...") },
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(12.dp)
            )

            saveMessage?.let { msg ->
                Text(
                    msg,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (msg.startsWith("⚠")) Danger else GreenDeep,
                    fontWeight = FontWeight.Bold
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        val normalized = QrisConverter.normalizeRawQris(input)
                        if (normalized.isBlank()) {
                            vm.updateStaticQris("")
                            input = ""
                            saveMessage = "QRIS toko dihapus."
                        } else {
                            val validation = QrisConverter.validateQris(normalized)
                            if (validation.isValid) {
                                vm.updateStaticQris(normalized)
                                input = normalized
                                saveMessage = "QRIS valid & tersimpan: " + validation.merchantName
                            } else {
                                saveMessage = "QRIS tidak disimpan: " +
                                    (validation.errors.firstOrNull() ?: "struktur EMVCo/CRC16 tidak valid")
                            }
                        }
                    },
                    modifier = Modifier.weight(1f).height(44.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Green, contentColor = Color.White),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Simpan QRIS", fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = {
                        input = QrisConverter.DEFAULT_SAMPLE_STATIC_QRIS
                        vm.updateStaticQris(input)
                        saveMessage = "QRIS contoh diterapkan untuk pratinjau saja; bukan untuk pembayaran."
                    },
                    modifier = Modifier.height(44.dp),
                    shape = RoundedCornerShape(12.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Line)
                ) {
                    Text("Pakai Demo", color = InkSoft, fontSize = 12.sp)
                }
            }

            // Preview QRIS statis asli & test print
            staticPreview?.let { bmp ->
                Spacer(Modifier.height(4.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Bg)
                        .border(1.dp, Line, RoundedCornerShape(14.dp))
                        .padding(12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            "Pratinjau QRIS Statis Merchant",
                            style = MaterialTheme.typography.labelMedium,
                            color = Ink,
                            fontWeight = FontWeight.Bold
                        )
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "Simulasi QRIS",
                            modifier = Modifier
                                .size(140.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color.White)
                                .padding(6.dp)
                        )
                        if (bluetooth.connected && !QrisConverter.isDemoSample(input)) {
                            OutlinedButton(
                                onClick = { vm.printQrisBill(10000) },
                                shape = RoundedCornerShape(10.dp),
                                border = androidx.compose.foundation.BorderStroke(1.dp, Green),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Icon(Icons.Filled.Print, contentDescription = null, tint = GreenDeep, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Tes Cetak QRIS Statis", fontSize = 12.sp, color = GreenDeep, fontWeight = FontWeight.SemiBold)
                            }
                        } else if (QrisConverter.isDemoSample(input)) {
                            Text(
                                "QRIS demo tidak dicetak untuk transaksi nyata.",
                                style = MaterialTheme.typography.labelSmall,
                                color = InkSoft
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StoreProfileSummaryCard(
    vm: DaunPOSViewModel,
    onEditProfile: () -> Unit
) {
    val profile by vm.storeProfile.collectAsState()

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Color.White)
            .border(1.dp, Line, RoundedCornerShape(18.dp))
            .padding(18.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(GreenSoft),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Storefront,
                            contentDescription = null,
                            tint = GreenDeep,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = profile.storeName,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = Ink
                        )
                        val profileDetails = listOf(profile.address, profile.phoneNumber)
                            .filter { it.isNotBlank() }
                            .joinToString(" · ")
                        if (profileDetails.isNotBlank()) {
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = profileDetails,
                                fontSize = 11.sp,
                                color = InkSoft,
                                maxLines = 1
                            )
                        }
                    }
                }

                Spacer(Modifier.width(8.dp))

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(30.dp))
                        .background(GreenDeep)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = profile.businessCategory.title,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            OutlinedButton(
                onClick = onEditProfile,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 42.dp),
                shape = RoundedCornerShape(10.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, Green)
            ) {
                Text(
                    text = "Ubah Profil Toko & Kategori Usaha",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = GreenDeep
                )
            }
        }
    }
}

@Composable
private fun BankAccountSettingsCard(vm: DaunPOSViewModel) {
    val saved by vm.bankAccountSettings.collectAsState()
    var bankName by remember(saved) { mutableStateOf(saved.bankName) }
    var accountNumber by remember(saved) { mutableStateOf(saved.accountNumber) }
    var accountHolder by remember(saved) { mutableStateOf(saved.accountHolder) }
    var feedback by remember { mutableStateOf<String?>(null) }
    var feedbackIsError by remember { mutableStateOf(false) }
    var showInfo by remember { mutableStateOf(false) }

    if (showInfo) {
        InfoDialog(
            title = "Rekening Transfer",
            message = "Isi rekening bank milik usaha. Informasi ini disimpan di perangkat dan hanya ditampilkan pada checkout saat metode Transfer Bank dipilih.",
            onDismiss = { showInfo = false }
        )
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Color.White)
            .border(1.dp, Line, RoundedCornerShape(18.dp))
            .padding(18.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(GreenSoft),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.AccountBalance,
                        contentDescription = null,
                        tint = GreenDeep,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        "Rekening Bank",
                        style = MaterialTheme.typography.titleMedium,
                        color = Ink,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        if (saved.isConfigured) "Siap untuk pembayaran transfer" else "Belum diatur",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (saved.isConfigured) GreenDeep else InkSoft
                    )
                }
                InfoAction(contentDescription = "Info rekening bank") {
                    showInfo = true
                }
            }

            OutlinedTextField(
                value = bankName,
                onValueChange = {
                    bankName = it.take(40)
                    feedback = null
                },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Nama Bank") },
                placeholder = { Text("Contoh: BCA") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp)
            )

            OutlinedTextField(
                value = accountNumber,
                onValueChange = {
                    accountNumber = it.filter(Char::isDigit).take(30)
                    feedback = null
                },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Nomor Rekening") },
                placeholder = { Text("Masukkan nomor rekening") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                shape = RoundedCornerShape(12.dp)
            )

            OutlinedTextField(
                value = accountHolder,
                onValueChange = {
                    accountHolder = it.take(60)
                    feedback = null
                },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Atas Nama") },
                placeholder = { Text("Nama pemilik rekening") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp)
            )

            feedback?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (feedbackIsError) Danger else GreenDeep,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Button(
                onClick = {
                    val candidate = BankAccountSettings(
                        bankName = bankName,
                        accountNumber = accountNumber,
                        accountHolder = accountHolder
                    )
                    val validation = candidate.validationError()
                    if (validation != null) {
                        feedback = validation
                        feedbackIsError = true
                    } else {
                        vm.updateBankAccountSettings(candidate)
                        feedback = "Rekening berhasil disimpan."
                        feedbackIsError = false
                    }
                },
                modifier = Modifier.fillMaxWidth().height(46.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = GreenDeep,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Simpan Rekening", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun BankNotificationListenerCard(
    context: android.content.Context
) {
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    var isGranted by remember {
        mutableStateOf(com.daunpos.app.notification.PaymentNotificationBridge.isNotificationAccessGranted(context))
    }
    val isConnected by com.daunpos.app.notification.PaymentNotificationBridge.isServiceConnected.collectAsState()
    val recentList by com.daunpos.app.notification.PaymentNotificationBridge.recentNotifications.collectAsState()
    var showBankInfo by remember { mutableStateOf(false) }

    if (showBankInfo) {
        InfoDialog(
            title = "Verifikasi Pembayaran",
            message = "DaunPOS dapat membaca notifikasi pembayaran dari aplikasi bank dan e-wallet yang didukung, seperti BCA, Mandiri, BRI, BNI, GoBiz, DANA, OVO, dan ShopeePay. Fitur ini bukan payment gateway. Notifikasi hanya membantu pencocokan; kasir tetap harus memeriksa mutasi resmi dan mengonfirmasi pembayaran.",
            onDismiss = { showBankInfo = false }
        )
    }

    androidx.compose.runtime.DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                isGranted = com.daunpos.app.notification.PaymentNotificationBridge.isNotificationAccessGranted(context)
                if (isGranted) {
                    com.daunpos.app.notification.PaymentNotificationBridge.requestRebind(context)
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Color.White)
            .border(1.dp, Line, RoundedCornerShape(18.dp))
            .padding(18.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isGranted) GreenSoft else DangerSoft),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.NotificationsActive,
                        contentDescription = null,
                        tint = if (isGranted) GreenDeep else Danger,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Auto-Verifikasi Bank & QRIS",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Ink
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "Deteksi notifikasi pembayaran",
                        fontSize = 11.sp,
                        color = InkSoft
                    )
                }
                InfoAction(contentDescription = "Info verifikasi bank") {
                    showBankInfo = true
                }
            }

            Spacer(Modifier.height(14.dp))

            var showNoticeDialog by remember { mutableStateOf(false) }

            if (showNoticeDialog) {
                NotificationNoticeDialog(
                    onConfirm = {
                        showNoticeDialog = false
                        com.daunpos.app.notification.PaymentNotificationBridge.openNotificationSettings(context)
                    },
                    onDismiss = { showNoticeDialog = false }
                )
            }

            // Status chip & actions
            val isHealthy = isGranted && isConnected
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        when {
                            isHealthy -> GreenSoft
                            isGranted -> Color(0xFFFFF4E5)
                            else -> Color(0xFFFBEAE7)
                        }
                    )
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(
                        imageVector = if (isHealthy) Icons.Filled.CheckCircle else Icons.Filled.Warning,
                        contentDescription = null,
                        tint = when {
                            isHealthy -> GreenDeep
                            isGranted -> Color(0xFFE65100)
                            else -> Danger
                        },
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = when {
                            isHealthy -> "Layanan Aktif & Terhubung di Latar Belakang"
                            isGranted -> "Izin Aktif · Layanan Belum Terhubung"
                            else -> "Izin Akses Notifikasi Belum Diaktifkan"
                        },
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = when {
                            isHealthy -> GreenDeep
                            isGranted -> Ink
                            else -> Danger
                        }
                    )
                }

                if (!isGranted) {
                    Button(
                        onClick = { showNoticeDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = Danger),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text("Aktifkan", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                } else if (!isConnected) {
                    Button(
                        onClick = { com.daunpos.app.notification.PaymentNotificationBridge.forceRebindService(context) },
                        colors = ButtonDefaults.buttonColors(containerColor = GreenDeep),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text("Hubungkan", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // Recent detected notifications
            Text(
                text = "Notifikasi terbaru",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = Ink
            )
            Spacer(Modifier.height(6.dp))

            if (recentList.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFFF7F9F7))
                        .padding(12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "Belum ada notifikasi.",
                        fontSize = 11.sp,
                        color = InkSoft
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    recentList.take(3).forEach { notif ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(GreenSoft)
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "${notif.bankName} ${if (notif.senderName.isNotBlank()) "· " + notif.senderName else ""}",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = GreenDeep
                                )
                                Text(
                                    notif.rawTitle.ifBlank { notif.rawText },
                                    fontSize = 10.sp,
                                    color = InkSoft,
                                    maxLines = 1
                                )
                            }
                            Text(
                                com.daunpos.app.data.formatRupiah(notif.amount),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = GreenDeep
                            )
                        }
                    }
                }
            }

            if (com.daunpos.app.BuildConfig.DEBUG) {
                Spacer(Modifier.height(10.dp))
                // Debug-only simulation button — hidden in production release builds
                OutlinedButton(
                    onClick = {
                        val simulated = com.daunpos.app.notification.BankNotificationParser.parseNotification(
                            packageName = "id.co.bri.brimo",
                            title = "Transfer Masuk Berhasil",
                            text = "Dana masuk sebesar Rp 25.000 dari Budi Santoso"
                        )
                        if (simulated != null) {
                            com.daunpos.app.notification.PaymentNotificationBridge.postPayment(simulated)
                            com.daunpos.app.notification.PaymentAudioNotifier.announcePayment(
                                context,
                                simulated.amount,
                                simulated.bankName
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(38.dp),
                    shape = RoundedCornerShape(10.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Line)
                ) {
                    Text("Debug: Simulasi Notifikasi", fontSize = 11.sp, color = InkSoft)
                }
            }
        }
    }
}

@Composable
fun SubscriptionPlanCard(
    onOpenPricing: () -> Unit,
    modifier: Modifier = Modifier
) {
    com.daunpos.app.ui.components.HeroFinancialCard(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenPricing),
        cornerRadius = 20.dp,
        contentPadding = PaddingValues(18.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            com.daunpos.app.ui.components.DaunPOSLogoMark(size = 44.dp)
            Spacer(Modifier.width(13.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Upgrade ke DaunPOS Pro",
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold,
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "3 Workspace bisnis, bebas iklan & tanpa watermark",
                    color = Color(0xFFD8F1D2),
                    style = MaterialTheme.typography.bodySmall,
                    lineHeight = 16.sp
                )
            }
            Spacer(Modifier.width(8.dp))
            com.daunpos.app.ui.components.GlassPill("Lihat →")
        }
    }
}
