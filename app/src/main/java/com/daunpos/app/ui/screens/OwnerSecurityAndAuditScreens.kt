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
import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import com.daunpos.app.data.security.AuditCameraManager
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
import java.io.File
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
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val canUseBiometric = remember(context) {
        com.daunpos.app.data.security.OwnerBiometricHelper.canAuthenticate(context)
    }
    val hasRecoveryPhrase by vm.hasOwnerRecoveryPhrase.collectAsState()
    var pinInput by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var recoveryMode by remember { mutableStateOf(false) }
    // 0 = Sidik Jari / Kunci Layar HP, 1 = Kata Rahasia, 2 = PIN Login
    var recoveryTab by remember { mutableStateOf(if (canUseBiometric) 0 else if (hasRecoveryPhrase) 1 else 2) }
    var biometricVerified by remember { mutableStateOf(false) }
    var recoveryPhraseInput by remember { mutableStateOf("") }
    var loginPinInput by remember { mutableStateOf("") }
    var newLockPinInput by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                IconSquircle(icon = Icons.Filled.Lock, size = 36.dp, iconSize = 18.dp, cornerRadius = 10.dp, useBrandGradient = true)
                Column {
                    Text(
                        if (recoveryMode) "Reset PIN Kunci Pemilik" else "PIN Pemilik Diperlukan",
                        fontWeight = FontWeight.Bold,
                        color = Ink,
                        fontSize = 16.sp
                    )
                    Text(areaLabel, style = MaterialTheme.typography.labelSmall, color = InkSoft)
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!recoveryMode) {
                    Text(
                        "Masukkan PIN Pemilik untuk membuka akses ini.",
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
                    if (canUseBiometric) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(GreenSoft)
                                .border(1.dp, Mint, RoundedCornerShape(10.dp))
                                .clickable {
                                    com.daunpos.app.data.security.OwnerBiometricHelper.authenticate(
                                        context = context,
                                        title = "Buka Akses Pemilik",
                                        subtitle = "Verifikasi sidik jari atau kunci layar HP untuk membuka $areaLabel",
                                        onSuccess = { onUnlocked() },
                                        onError = { msg -> errorMsg = msg }
                                    )
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Buka dengan Sidik Jari / Kunci Layar HP",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = GreenDeep
                            )
                        }
                    }
                    Text(
                        "Lupa PIN Kunci Pemilik? Pulihkan di sini",
                        style = MaterialTheme.typography.labelSmall,
                        color = GreenDeep,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .clickable {
                                recoveryMode = true
                                biometricVerified = false
                                errorMsg = null
                            }
                            .padding(vertical = 2.dp)
                    )
                } else {
                    // Pilihan metode pemulihan PIN (Sidik Jari / Kata Rahasia / PIN Login)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (canUseBiometric) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (recoveryTab == 0) GreenSoft else Bg)
                                    .border(1.dp, if (recoveryTab == 0) GreenDeep else Line, RoundedCornerShape(8.dp))
                                    .clickable { recoveryTab = 0; errorMsg = null }
                                    .padding(vertical = 7.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("Sidik Jari", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = if (recoveryTab == 0) GreenDeep else Ink)
                            }
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (recoveryTab == 1) GreenSoft else Bg)
                                .border(1.dp, if (recoveryTab == 1) GreenDeep else Line, RoundedCornerShape(8.dp))
                                .clickable { recoveryTab = 1; errorMsg = null }
                                .padding(vertical = 7.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Kata Rahasia", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = if (recoveryTab == 1) GreenDeep else Ink)
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (recoveryTab == 2) GreenSoft else Bg)
                                .border(1.dp, if (recoveryTab == 2) GreenDeep else Line, RoundedCornerShape(8.dp))
                                .clickable { recoveryTab = 2; errorMsg = null }
                                .padding(vertical = 7.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("PIN Login", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = if (recoveryTab == 2) GreenDeep else Ink)
                        }
                    }

                    when (recoveryTab) {
                        0 -> {
                            if (!biometricVerified) {
                                Text(
                                    "Verifikasi sidik jari atau kunci layar HP pemilik untuk langsung membuat PIN baru.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkSoft
                                )
                                DaunPOSButton(
                                    onClick = {
                                        com.daunpos.app.data.security.OwnerBiometricHelper.authenticate(
                                            context = context,
                                            title = "Reset PIN Pemilik",
                                            subtitle = "Verifikasi sidik jari / kunci layar HP untuk reset PIN",
                                            onSuccess = {
                                                biometricVerified = true
                                                errorMsg = null
                                            },
                                            onError = { msg -> errorMsg = msg }
                                        )
                                    },
                                    modifier = Modifier.fillMaxWidth().height(42.dp)
                                ) {
                                    Text("Verifikasi Sidik Jari Sekarang", fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                                }
                            } else {
                                Text(
                                    "Identitas terverifikasi! Masukkan PIN Kunci Pemilik yang baru:",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = GreenDeep,
                                    fontWeight = FontWeight.SemiBold
                                )
                                OutlinedTextField(
                                    value = newLockPinInput,
                                    onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) { newLockPinInput = it; errorMsg = null } },
                                    label = { Text("PIN Kunci Pemilik Baru (4–6 digit)") },
                                    visualTransformation = PasswordVisualTransformation(),
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                        1 -> {
                            Text(
                                if (hasRecoveryPhrase) "Masukkan Kata Rahasia Pemilik yang pernah Anda atur untuk membuat PIN baru."
                                else "Kata Rahasia belum diatur. Gunakan tab Sidik Jari atau atur Kata Rahasia di Pengaturan Keamanan.",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkSoft
                            )
                            OutlinedTextField(
                                value = recoveryPhraseInput,
                                onValueChange = { recoveryPhraseInput = it; errorMsg = null },
                                label = { Text("Kata Rahasia Pemilik") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = newLockPinInput,
                                onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) { newLockPinInput = it; errorMsg = null } },
                                label = { Text("PIN Kunci Pemilik Baru (4–6 digit)") },
                                visualTransformation = PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        else -> {
                            Text(
                                "Masukkan PIN Login Pemilik utama untuk membuat PIN Kunci Pemilik baru.",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkSoft
                            )
                            OutlinedTextField(
                                value = loginPinInput,
                                onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) { loginPinInput = it; errorMsg = null } },
                                label = { Text("PIN Login Pemilik (4–6 digit)") },
                                visualTransformation = PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = newLockPinInput,
                                onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) { newLockPinInput = it; errorMsg = null } },
                                label = { Text("PIN Kunci Pemilik Baru (4–6 digit)") },
                                visualTransformation = PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
                errorMsg?.let {
                    Text(it, color = Danger, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                }
            }
        },
        confirmButton = {
            if (!recoveryMode) {
                DaunPOSButton(
                    onClick = {
                        scope.launch {
                            if (vm.verifyOwnerLockPin(pinInput, areaLabel)) {
                                onUnlocked()
                            } else {
                                errorMsg = "PIN Pemilik salah. Percobaan dicatat di Log Aktivitas."
                                pinInput = ""
                            }
                        }
                    },
                    enabled = pinInput.length in 4..6
                ) {
                    Text("Buka Akses", fontWeight = FontWeight.Bold)
                }
            } else {
                val canSubmitReset = when (recoveryTab) {
                    0 -> biometricVerified && newLockPinInput.length in 4..6
                    1 -> recoveryPhraseInput.trim().length >= 4 && newLockPinInput.length in 4..6
                    else -> loginPinInput.length in 4..6 && newLockPinInput.length in 4..6
                }
                DaunPOSButton(
                    onClick = {
                        scope.launch {
                            val ok = when (recoveryTab) {
                                0 -> vm.resetOwnerLockWithBiometric(newLockPinInput)
                                1 -> vm.resetOwnerLockWithRecoveryPhrase(recoveryPhraseInput, newLockPinInput)
                                else -> vm.resetOwnerLockWithLoginPin(loginPinInput, newLockPinInput)
                            }
                            if (ok) {
                                onUnlocked()
                            } else {
                                errorMsg = when (recoveryTab) {
                                    1 -> "Kata Rahasia tidak cocok."
                                    2 -> "PIN Login Pemilik tidak cocok."
                                    else -> "Gagal mereset PIN."
                                }
                            }
                        }
                    },
                    enabled = canSubmitReset
                ) {
                    Text("Reset & Buka", fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = {
                if (recoveryMode) {
                    recoveryMode = false
                    biometricVerified = false
                    errorMsg = null
                } else {
                    onDismiss()
                }
            }) {
                Text(if (recoveryMode) "Kembali" else "Batal", color = InkSoft)
            }
        }
    )
}

@Composable
fun OwnerSecuritySettingsScreen(
    vm: DaunPOSViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val config by vm.ownerLockConfig.collectAsState()
    var showPinDialog by remember { mutableStateOf(false) }
    var showSelfieConsentDialog by remember { mutableStateOf(false) }
    var newPin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf<String?>(null) }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            vm.saveOwnerLockConfig(
                config.copy(selfieAuditEnabled = true),
                "Kamera Anti-Curang (Selfie Audit Log) diaktifkan"
            )
        }
    }

    if (showSelfieConsentDialog) {
        AlertDialog(
            onDismissRequest = { showSelfieConsentDialog = false },
            containerColor = Color.White,
            title = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    IconSquircle(icon = Icons.Filled.Videocam, size = 36.dp, iconSize = 18.dp, cornerRadius = 10.dp, useBrandGradient = true)
                    Text("Aktifkan Kamera Audit?", fontWeight = FontWeight.Bold, color = Ink, fontSize = 16.sp)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Fitur Keamanan Kasir memotret kamera depan secara otomatis saat aksi sensitif terjadi (pembatalan nota, hapus item, diskon manual, cetak ulang struk, ubah QRIS, dan salah PIN 2x) sebagai bukti audit internal toko.",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSoft
                    )
                    Text(
                        "• Transparan: ikon kamera audit selalu tampil di bilah atas aplikasi.\n• Privat & Offline: foto tersimpan di memori internal aplikasi (tidak muncul di Galeri) dengan watermark waktu & nominal.\n• Hemat Ruang: foto otomatis dihapus setelah ${config.retentionDays} hari.",
                        style = MaterialTheme.typography.labelSmall,
                        color = GreenDeep
                    )
                }
            },
            confirmButton = {
                DaunPOSButton(
                    onClick = {
                        showSelfieConsentDialog = false
                        if (AuditCameraManager.hasCameraPermission(context)) {
                            vm.saveOwnerLockConfig(
                                config.copy(selfieAuditEnabled = true),
                                "Kamera Anti-Curang (Selfie Audit Log) diaktifkan"
                            )
                        } else {
                            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                        }
                    }
                ) {
                    Text("Setuju & Aktifkan", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showSelfieConsentDialog = false }) {
                    Text("Batal", color = InkSoft)
                }
            }
        )
    }

    if (showPinDialog) {
        var recoveryPhrase by remember { mutableStateOf("") }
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
                    OutlinedTextField(
                        value = recoveryPhrase,
                        onValueChange = { recoveryPhrase = it; pinError = null },
                        label = { Text("Kata Rahasia Pemulihan (Opsional, min. 4 huruf)") },
                        placeholder = { Text("Mis. nama ibu / kota lahir") },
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
                            recoveryPhrase.isNotBlank() && recoveryPhrase.trim().length < 4 ->
                                pinError = "Kata rahasia minimal 4 karakter (atau kosongkan)."
                            else -> {
                                val updated = OwnerLockConfig.createWithPin(
                                    pin = newPin,
                                    enabled = true,
                                    lockedAreas = config.lockedAreas.ifEmpty { ProtectedArea.defaultLockedSet() },
                                    selfieAuditEnabled = config.selfieAuditEnabled,
                                    selfieOnCheckout = config.selfieOnCheckout,
                                    retentionDays = config.retentionDays
                                )
                                vm.saveOwnerLockConfig(updated, if (config.hasPinConfigured) "PIN Pemilik diubah" else "PIN Pemilik diaktifkan")
                                if (recoveryPhrase.trim().length >= 4) {
                                    vm.saveOwnerRecoveryPhrase(recoveryPhrase.trim())
                                }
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
                .imePadding()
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
                    val isMandatory = area == ProtectedArea.SECURITY_AND_PROFILE
                    val checked = isMandatory || area in config.lockedAreas
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = !isMandatory) {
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
                            enabled = !isMandatory,
                            onCheckedChange = { isChecked ->
                                if (!isMandatory) {
                                    val updatedAreas = if (isChecked) config.lockedAreas + area else config.lockedAreas - area
                                    vm.saveOwnerLockConfig(
                                        config.copy(lockedAreas = updatedAreas),
                                        "Area terkunci diubah: ${area.label}"
                                    )
                                }
                            },
                            colors = CheckboxDefaults.colors(checkedColor = GreenDeep)
                        )
                        Column(Modifier.weight(1f)) {
                            Text(
                                area.label + if (isMandatory) " (Wajib Terkunci)" else "",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = Ink
                            )
                            Text(area.subtitle, style = MaterialTheme.typography.labelSmall, color = InkSoft)
                        }
                    }
                }
            }

            // Kamera Anti-Curang (Selfie Audit Log) — Opt-In & Play Store Compliant
            LuxuryCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
                Text("KAMERA ANTI-CURANG (SELFIE AUDIT LOG)", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = InkSoft)
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconSquircle(
                        icon = Icons.Filled.Videocam,
                        size = 40.dp,
                        iconSize = 20.dp,
                        cornerRadius = 12.dp,
                        useBrandGradient = config.selfieAuditEnabled
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Potret Otomatis Aksi Sensitif", fontWeight = FontWeight.Bold, color = Ink, fontSize = 14.sp)
                        Text(
                            if (config.selfieAuditEnabled)
                                "Aktif · Memotret batal nota, hapus item, diskon manual, cetak ulang & salah PIN"
                            else
                                "Nonaktif · Opsional untuk bukti visual pada perangkat kasir bersama",
                            style = MaterialTheme.typography.labelSmall,
                            color = InkSoft
                        )
                    }
                    Switch(
                        checked = config.selfieAuditEnabled,
                        onCheckedChange = { turnOn ->
                            if (turnOn) {
                                showSelfieConsentDialog = true
                            } else {
                                vm.saveOwnerLockConfig(
                                    config.copy(selfieAuditEnabled = false, selfieOnCheckout = false),
                                    "Kamera Anti-Curang dinonaktifkan"
                                )
                            }
                        },
                        colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = Green)
                    )
                }
                if (config.selfieAuditEnabled) {
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Bg)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("Juga Potret Saat Transaksi Selesai", fontWeight = FontWeight.SemiBold, color = Ink, fontSize = 12.5.sp)
                            Text(
                                "Opsional (default mati agar hemat baterai & HP tetap dingin saat ramai).",
                                style = MaterialTheme.typography.labelSmall,
                                color = InkSoft
                            )
                        }
                        Switch(
                            checked = config.selfieOnCheckout,
                            onCheckedChange = { checked ->
                                vm.saveOwnerLockConfig(
                                    config.copy(selfieOnCheckout = checked),
                                    if (checked) "Selfie audit transaksi selesai diaktifkan" else "Selfie audit transaksi selesai dimatikan"
                                )
                            },
                            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = Green)
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Foto ber-watermark disimpan privat (~40 KB/foto) dan otomatis dihapus setelah ${config.retentionDays} hari. Catatan log teks tetap tersimpan permanen.",
                        style = MaterialTheme.typography.labelSmall,
                        color = GreenDeep
                    )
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
    var previewPhotoEntry by remember { mutableStateOf<com.daunpos.app.data.security.ActivityAuditEntry?>(null) }

    LaunchedEffect(Unit) { vm.refreshAuditLogs() }

    val filtered = remember(logs, filter) {
        when (filter) {
            "Berfoto" -> logs.filter { !it.photoPath.isNullOrBlank() && File(it.photoPath).exists() }
            "Krusial" -> logs.filter { it.action.severity == AuditSeverity.CRITICAL }
            "Batal & Cetak" -> logs.filter {
                it.action in setOf(
                    AuditAction.TRANSACTION_CANCELLED,
                    AuditAction.INVOICE_CANCELLED,
                    AuditAction.ITEM_VOID,
                    AuditAction.MANUAL_DISCOUNT,
                    AuditAction.RECEIPT_PRINTED,
                    AuditAction.RECEIPT_REPRINTED
                )
            }
            "Keuangan" -> logs.filter {
                it.action in setOf(
                    AuditAction.PAYMENT_CONFIG_CHANGED,
                    AuditAction.PRODUCT_MODIFIED,
                    AuditAction.PRODUCT_DELETED,
                    AuditAction.PROFILE_MODIFIED,
                    AuditAction.SECURITY_CONFIG_CHANGED,
                    AuditAction.CASHIER_MODE_CHANGED,
                    AuditAction.PIN_ACCESS_DENIED
                )
            }
            else -> logs
        }
    }

    val criticalCount = logs.count { it.action.severity == AuditSeverity.CRITICAL }
    val cancelCount = logs.count {
        it.action == AuditAction.TRANSACTION_CANCELLED ||
            it.action == AuditAction.INVOICE_CANCELLED ||
            it.action == AuditAction.ITEM_VOID
    }
    val photoCount = logs.count { !it.photoPath.isNullOrBlank() && File(it.photoPath).exists() }
    val dateFormat = remember { SimpleDateFormat("dd MMM · HH:mm:ss", Locale("id", "ID")) }

    previewPhotoEntry?.let { entry ->
        val photoFile = entry.photoPath?.let { File(it) }
        if (photoFile != null && photoFile.exists()) {
            AlertDialog(
                onDismissRequest = { previewPhotoEntry = null },
                containerColor = Color.White,
                title = {
                    Column {
                        Text(entry.action.label, fontWeight = FontWeight.Bold, color = Ink, fontSize = 15.sp)
                        Text(
                            buildString {
                                append(dateFormat.format(Date(entry.timestamp)))
                                if (entry.actorName.isNotBlank()) append(" · ${entry.actorName}")
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = InkSoft
                        )
                    }
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        AsyncImage(
                            model = photoFile,
                            contentDescription = "Foto Audit ${entry.action.label}",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 220.dp, max = 380.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.Black)
                        )
                        Text(entry.summary, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = Ink)
                        if (entry.detail.isNotBlank()) {
                            Text(entry.detail, style = MaterialTheme.typography.labelSmall, color = InkSoft)
                        }
                    }
                },
                confirmButton = {
                    DaunPOSButton(onClick = { previewPhotoEntry = null }) {
                        Text("Tutup", fontWeight = FontWeight.Bold)
                    }
                }
            )
        } else {
            previewPhotoEntry = null
        }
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
            AuditStatCard("Batal / Void", cancelCount.toString(), Danger, DangerSoft, Modifier.weight(1f))
            AuditStatCard("Bukti Foto", photoCount.toString(), GreenDeep, GreenSoft, Modifier.weight(1f))
        }

        // Filter Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("Semua", "Berfoto", "Krusial", "Batal & Cetak", "Keuangan").forEach { chip ->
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
                        if (entry.detail.isNotBlank() || entry.actorName.isNotBlank()) {
                            Spacer(Modifier.height(3.dp))
                            Text(
                                buildString {
                                    if (entry.actorName.isNotBlank()) append("${entry.actorName}")
                                    if (entry.actorName.isNotBlank() && entry.detail.isNotBlank()) append(" · ")
                                    append(entry.detail)
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = InkSoft
                            )
                        }
                        val photoFile = entry.photoPath?.let { File(it) }
                        if (photoFile != null && photoFile.exists()) {
                            Spacer(Modifier.height(8.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Bg)
                                    .border(1.dp, LineSoft, RoundedCornerShape(10.dp))
                                    .clickable { previewPhotoEntry = entry }
                                    .padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                AsyncImage(
                                    model = photoFile,
                                    contentDescription = "Thumbnail Foto Audit",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color.Black)
                                )
                                Column(Modifier.weight(1f)) {
                                    Text("Bukti Foto Kamera Audit", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = GreenDeep)
                                    Text("Ketuk untuk melihat foto ber-watermark", fontSize = 10.sp, color = InkSoft)
                                }
                                Icon(Icons.Filled.Videocam, contentDescription = null, tint = GreenDeep, modifier = Modifier.size(18.dp))
                            }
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
