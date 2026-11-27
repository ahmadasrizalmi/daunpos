package com.daunpos.app.ui.screens

import android.content.Intent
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.daunpos.app.DaunPOSViewModel
import com.daunpos.app.data.formatRupiah
import com.daunpos.app.data.security.ActivityAuditLogger
import com.daunpos.app.data.security.AuditAction
import com.daunpos.app.data.security.AuditSeverity
import com.daunpos.app.data.security.OwnerLockConfig
import com.daunpos.app.data.security.ProtectedArea
import com.daunpos.app.ui.components.CircleActionButton
import com.daunpos.app.ui.components.DaunPOSButton
import com.daunpos.app.ui.components.IconSquircle
import com.daunpos.app.ui.components.LuxuryCard
import com.daunpos.app.ui.components.SoftPillBadge
import com.daunpos.app.ui.theme.Amber
import com.daunpos.app.ui.theme.AmberSoft
import com.daunpos.app.ui.theme.Bg
import com.daunpos.app.ui.theme.Danger
import com.daunpos.app.ui.theme.DangerSoft
import com.daunpos.app.ui.theme.Green
import com.daunpos.app.ui.theme.GreenDeep
import com.daunpos.app.ui.theme.GreenSoft
import com.daunpos.app.ui.theme.Ink
import com.daunpos.app.ui.theme.InkSoft
import com.daunpos.app.ui.theme.Line
import com.daunpos.app.ui.theme.LineSoft
import com.daunpos.app.ui.theme.Mint
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun OwnerPinGateDialog(
    areaLabel: String,
    vm: DaunPOSViewModel,
    onDismiss: () -> Unit,
    onUnlocked: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var pinInput by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                IconSquircle(icon = Icons.Filled.Lock, size = 36.dp, iconSize = 18.dp, cornerRadius = 10.dp, useBrandGradient = true)
                Column {
                    Text("PIN Pemilik Diperlukan", fontWeight = FontWeight.Bold, color = Ink, fontSize = 16.sp)
                    Text(areaLabel, style = MaterialTheme.typography.labelSmall, color = InkSoft)
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Masukkan PIN Pemilik (berbeda dari PIN login kasir) untuk membuka akses ini.",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkSoft
                )
                OutlinedTextField(
                    value = pinInput,
                    onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) { pinInput = it; errorMsg = null } },
                    label = { Text("PIN Pemilik (4–6 digit)") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    isError = errorMsg != null,
                    modifier = Modifier.fillMaxWidth()
                )
                errorMsg?.let {
                    Text(it, color = Danger, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                }
            }
        },
        confirmButton = {
            DaunPOSButton(
                onClick = {
                    scope.launch {
                        if (vm.verifyOwnerLockPin(pinInput, areaLabel)) {
                            onUnlocked()
                        } else {
                            errorMsg = "PIN Pemilik salah. Percobaan dicatat di Log Aktivitas."
                        }
                    }
                },
                enabled = pinInput.length in 4..6
            ) {
                Text("Buka Akses", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal", color = InkSoft)
            }
        }
    )
}

@Composable
fun OwnerSecuritySettingsScreen(
    vm: DaunPOSViewModel,
    onBack: () -> Unit
) {
    val config by vm.ownerLockConfig.collectAsState()
    var showPinDialog by remember { mutableStateOf(false) }
    var newPin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf<String?>(null) }

    if (showPinDialog) {
        AlertDialog(
            onDismissRequest = { showPinDialog = false; newPin = ""; confirmPin = ""; pinError = null },
            containerColor = Color.White,
            title = {
                Text(
                    if (config.hasPinConfigured) "Ubah PIN Pemilik" else "Buat PIN Pemilik",
                    fontWeight = FontWeight.Bold,
                    color = Ink
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Gunakan 4–6 angka yang berbeda dari PIN masuk aplikasi agar pengaturan keuangan aman saat HP dititipkan ke karyawan.",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSoft
                    )
                    OutlinedTextField(
                        value = newPin,
                        onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) { newPin = it; pinError = null } },
                        label = { Text("PIN Pemilik baru (4–6 angka)") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = confirmPin,
                        onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) { confirmPin = it; pinError = null } },
                        label = { Text("Ulangi PIN Pemilik") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    pinError?.let {
                        Text(it, color = Danger, style = MaterialTheme.typography.labelSmall)
                    }
                }
            },
            confirmButton = {
                DaunPOSButton(
                    onClick = {
                        when {
                            newPin.length !in 4..6 -> pinError = "PIN harus 4–6 angka."
                            newPin != confirmPin -> pinError = "Konfirmasi PIN tidak sama."
                            else -> {
                                val updated = OwnerLockConfig.createWithPin(
                                    pin = newPin,
                                    enabled = true,
                                    lockedAreas = config.lockedAreas.ifEmpty { ProtectedArea.defaultLockedSet() }
                                )
                                vm.saveOwnerLockConfig(updated, if (config.hasPinConfigured) "PIN Pemilik diubah" else "PIN Pemilik diaktifkan")
                                showPinDialog = false
                                newPin = ""
                                confirmPin = ""
                            }
                        }
                    }
                ) {
                    Text("Simpan PIN", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showPinDialog = false; newPin = ""; confirmPin = ""; pinError = null }) {
                    Text("Batal", color = InkSoft)
                }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Bg)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.White)
                .border(1.dp, LineSoft)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CircleActionButton(
                icon = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Kembali",
                onClick = onBack,
                size = 36.dp
            )
            Spacer(Modifier.width(12.dp))
            Column {
                Text("Keamanan & Kunci Pemilik", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = Ink)
                Text("PIN terpisah untuk melindungi pengaturan saat delegasi", style = MaterialTheme.typography.labelSmall, color = InkSoft)
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            LuxuryCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconSquircle(icon = Icons.Filled.Shield, size = 40.dp, iconSize = 20.dp, cornerRadius = 12.dp, useBrandGradient = config.enabled)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Aktifkan Kunci Pemilik", fontWeight = FontWeight.Bold, color = Ink, fontSize = 14.sp)
                        Text(
                            if (config.enabled && config.hasPinConfigured) "Aktif · ${config.lockedAreas.size} area terkunci PIN Pemilik"
                            else "Nonaktif · Semua pengaturan bebas dibuka (mode solo)",
                            style = MaterialTheme.typography.labelSmall,
                            color = InkSoft
                        )
                    }
                    Switch(
                        checked = config.enabled && config.hasPinConfigured,
                        onCheckedChange = { turnOn ->
                            if (turnOn && !config.hasPinConfigured) {
                                showPinDialog = true
                            } else {
                                vm.saveOwnerLockConfig(
                                    config.copy(enabled = turnOn),
                                    if (turnOn) "Kunci Pemilik diaktifkan" else "Kunci Pemilik dinonaktifkan"
                                )
                            }
                        },
                        colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = Green)
                    )
                }
                Spacer(Modifier.height(12.dp))
                OutlinedButton(
                    onClick = { showPinDialog = true },
                    modifier = Modifier.fillMaxWidth().height(42.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        if (config.hasPinConfigured) "Ubah PIN Pemilik" else "Buat PIN Pemilik (4–6 Angka)",
                        color = GreenDeep,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            LuxuryCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
                Text("PILIH AREA YANG DIKUNCI (CUSTOM)", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = InkSoft)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Printer Bluetooth tetap dapat diakses kasir agar operasional cetak struk tidak terhambat.",
                    style = MaterialTheme.typography.labelSmall,
                    color = GreenDeep
                )
                Spacer(Modifier.height(10.dp))
                ProtectedArea.entries.forEach { area ->
                    val checked = area in config.lockedAreas
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                val updatedAreas = if (checked) config.lockedAreas - area else config.lockedAreas + area
                                vm.saveOwnerLockConfig(
                                    config.copy(lockedAreas = updatedAreas),
                                    "Area terkunci diubah: ${area.label}"
                                )
                            }
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = checked,
                            onCheckedChange = { isChecked ->
                                val updatedAreas = if (isChecked) config.lockedAreas + area else config.lockedAreas - area
                                vm.saveOwnerLockConfig(
                                    config.copy(lockedAreas = updatedAreas),
                                    "Area terkunci diubah: ${area.label}"
                                )
                            },
                            colors = CheckboxDefaults.colors(checkedColor = GreenDeep)
                        )
                        Column(Modifier.weight(1f)) {
                            Text(area.label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = Ink)
                            Text(area.subtitle, style = MaterialTheme.typography.labelSmall, color = InkSoft)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ActivityAuditLogScreen(
    vm: DaunPOSViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val logs by vm.auditLogs.collectAsState()
    val storeProfile by vm.storeProfile.collectAsState()
    var filter by remember { mutableStateOf("Semua") }

    LaunchedEffect(Unit) { vm.refreshAuditLogs() }

    val filtered = remember(logs, filter) {
        when (filter) {
            "Krusial" -> logs.filter { it.action.severity == AuditSeverity.CRITICAL }
            "Batal & Cetak" -> logs.filter {
                it.action in setOf(
                    AuditAction.TRANSACTION_CANCELLED,
                    AuditAction.INVOICE_CANCELLED,
                    AuditAction.RECEIPT_PRINTED
                )
            }
            "Keuangan" -> logs.filter {
                it.action in setOf(
                    AuditAction.PAYMENT_CONFIG_CHANGED,
                    AuditAction.PRODUCT_MODIFIED,
                    AuditAction.PRODUCT_DELETED,
                    AuditAction.SECURITY_CONFIG_CHANGED,
                    AuditAction.PIN_ACCESS_DENIED
                )
            }
            else -> logs
        }
    }

    val criticalCount = logs.count { it.action.severity == AuditSeverity.CRITICAL }
    val cancelCount = logs.count { it.action == AuditAction.TRANSACTION_CANCELLED || it.action == AuditAction.INVOICE_CANCELLED }
    val printCount = logs.count { it.action == AuditAction.RECEIPT_PRINTED }
    val dateFormat = remember { SimpleDateFormat("dd MMM · HH:mm:ss", Locale("id", "ID")) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Bg)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.White)
                .border(1.dp, LineSoft)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircleActionButton(
                    icon = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Kembali",
                    onClick = onBack,
                    size = 36.dp
                )
                Spacer(Modifier.width(12.dp))
                Column {
                    Text("Log Aktivitas & Anti-Kecurangan", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = Ink)
                    Text("Catatan permanen · Tidak dapat dihapus kasir", style = MaterialTheme.typography.labelSmall, color = InkSoft)
                }
            }
            CircleActionButton(
                icon = Icons.Filled.Share,
                contentDescription = "Bagikan Log",
                tint = GreenDeep,
                onClick = {
                    val report = ActivityAuditLogger.formatExportReport(storeProfile.storeName, logs)
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_SUBJECT, "Log Aktivitas ${storeProfile.storeName}")
                        putExtra(Intent.EXTRA_TEXT, report)
                    }
                    context.startActivity(Intent.createChooser(intent, "Bagikan Log Aktivitas"))
                },
                size = 36.dp
            )
        }

        // Summary KPI Row
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AuditStatCard("Krusial", criticalCount.toString(), Danger, DangerSoft, Modifier.weight(1f))
            AuditStatCard("Nota Batal", cancelCount.toString(), Danger, DangerSoft, Modifier.weight(1f))
            AuditStatCard("Cetak Struk", printCount.toString(), Amber, AmberSoft, Modifier.weight(1f))
        }

        // Filter Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("Semua", "Krusial", "Batal & Cetak", "Keuangan").forEach { chip ->
                val active = filter == chip
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(if (active) GreenDeep else Color.White)
                        .border(1.dp, if (active) GreenDeep else Line, RoundedCornerShape(50))
                        .clickable { filter = chip }
                        .padding(horizontal = 14.dp, vertical = 7.dp)
                ) {
                    Text(
                        chip,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (active) Color.White else Ink
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text("Belum ada catatan aktivitas pada filter ini.", color = InkSoft, style = MaterialTheme.typography.bodyMedium)
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filtered, key = { "${it.id}_${it.timestamp}" }) { entry ->
                    val (badgeBg, badgeFg) = when (entry.action.severity) {
                        AuditSeverity.CRITICAL -> DangerSoft to Danger
                        AuditSeverity.WARNING -> AmberSoft to Amber
                        AuditSeverity.NORMAL -> GreenSoft to GreenDeep
                    }
                    LuxuryCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 16.dp, contentPadding = PaddingValues(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(badgeBg)
                                    .padding(horizontal = 9.dp, vertical = 3.dp)
                            ) {
                                Text(entry.action.label, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = badgeFg)
                            }
                            Text(dateFormat.format(Date(entry.timestamp)), fontSize = 10.5.sp, color = InkSoft)
                        }
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(entry.summary, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = Ink, modifier = Modifier.weight(1f))
                            entry.amount?.let { amt ->
                                Text(formatRupiah(amt), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.ExtraBold, color = badgeFg)
                            }
                        }
                        if (entry.detail.isNotBlank()) {
                            Spacer(Modifier.height(3.dp))
                            Text(entry.detail, style = MaterialTheme.typography.labelSmall, color = InkSoft)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AuditStatCard(
    label: String,
    value: String,
    fg: Color,
    bg: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White)
            .border(1.dp, LineSoft, RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Text(label, fontSize = 11.sp, color = InkSoft, fontWeight = FontWeight.Medium)
        Spacer(Modifier.height(2.dp))
        Text(value, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = fg)
    }
}
