package com.daunpos.app.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.QrCode
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Store
import com.daunpos.app.ui.components.DaunPOSButton as Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.daunpos.app.BuildConfig
import com.daunpos.app.DaunPOSViewModel
import com.daunpos.app.data.BusinessCategory
import com.daunpos.app.data.PinPolicy
import com.daunpos.app.data.qris.QrisConverter
import com.daunpos.app.ui.components.LuxuryCard
import com.daunpos.app.ui.components.QrisTutorialDialog
import com.daunpos.app.ui.theme.Bg
import com.daunpos.app.ui.theme.Danger
import com.daunpos.app.ui.theme.Green
import com.daunpos.app.ui.theme.GreenDeep
import com.daunpos.app.ui.theme.GreenSoft
import com.daunpos.app.ui.theme.Ink
import com.daunpos.app.ui.theme.InkSoft
import com.daunpos.app.ui.theme.Line
import com.daunpos.app.ui.theme.Mint

@Composable
fun StoreSetupScreen(
    vm: DaunPOSViewModel,
    category: BusinessCategory,
    onBack: () -> Unit,
    onSetupCompleted: () -> Unit,
    isAdditionalBusiness: Boolean = false,
    isEditingBusiness: Boolean = false,
    onChangeCategory: (() -> Unit)? = null
) {
    val scrollState = rememberScrollState()
    val currentProfile by vm.storeProfile.collectAsState()

    var storeName by remember(isEditingBusiness, currentProfile.storeName) {
        mutableStateOf(
            if (isEditingBusiness) currentProfile.storeName
            else if (BuildConfig.DEBUG && !isAdditionalBusiness) "DaunPOS Test Store"
            else ""
        )
    }
    var address by remember(isEditingBusiness, currentProfile.address) {
        mutableStateOf(if (isEditingBusiness) currentProfile.address else "")
    }
    var phone by remember(isEditingBusiness, currentProfile.phoneNumber) {
        mutableStateOf(if (isEditingBusiness) currentProfile.phoneNumber else "")
    }

    var staticQris by remember(isEditingBusiness, currentProfile.staticQris) {
        mutableStateOf(if (isEditingBusiness) currentProfile.staticQris else "")
    }
    var isQrisExpanded by remember(staticQris) {
        mutableStateOf(staticQris.isNotBlank())
    }
    // Debug-only seed keeps local UI testing moving after pm clear; release builds still require a user-created PIN.
    var ownerPin by remember {
        mutableStateOf(if (BuildConfig.DEBUG && !isAdditionalBusiness && !isEditingBusiness) "567890" else "")
    }

    var isSubmitting by remember { mutableStateOf(false) }
    var setupError by remember { mutableStateOf<String?>(null) }

    val context = LocalContext.current
    val compactPhone = LocalConfiguration.current.screenWidthDp <= 360
    var showTutorialDialog by remember { mutableStateOf(false) }
    var scanFeedback by remember { mutableStateOf<String?>(null) }
    var logoPath by remember(isEditingBusiness, currentProfile.logoUri) {
        mutableStateOf(if (isEditingBusiness) currentProfile.logoUri else null)
    }

    val logoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                val targetFile = java.io.File(
                    context.filesDir,
                    "store_logo_${currentProfile.businessId.ifBlank { "active" }}.png"
                )
                context.contentResolver.openInputStream(uri)?.use { input ->
                    targetFile.outputStream().use { output -> input.copyTo(output) }
                }
                logoPath = targetFile.absolutePath
                if (isEditingBusiness) {
                    vm.updateStoreLogo(targetFile.absolutePath)
                }
            }
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            val decoded = QrisConverter.decodeQrFromUri(context, uri)
            if (!decoded.isNullOrBlank()) {
                val validation = QrisConverter.validateQris(decoded)
                staticQris = decoded.trim()
                if (validation.isValid) {
                    scanFeedback = "✅ Valid: ${validation.merchantName} (${validation.city})"
                } else {
                    val err = validation.errors.firstOrNull() ?: "Format QRIS perlu diverifikasi"
                    scanFeedback = "⚠️ QRIS Terbaca: $err"
                }
            } else {
                scanFeedback = "⚠️ QR Code tidak terdeteksi pada gambar. Pastikan foto QRIS jelas."
            }
        }
    }

    // Parse QRIS info
    val merchantInfo = remember(staticQris) {
        if (staticQris.isBlank()) null
        else QrisConverter.parseMerchantInfo(staticQris)
    }

    if (showTutorialDialog) {
        QrisTutorialDialog(onDismiss = { showTutorialDialog = false })
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Bg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Top Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Color.White)
                            .border(1.dp, Line, CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Kembali",
                            tint = Ink
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(GreenSoft)
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = when {
                            isAdditionalBusiness -> "Tambah Bisnis · ${category.title}"
                            isEditingBusiness -> "Edit Bisnis · ${category.title}"
                            else -> "Langkah 2 dari 2 · ${category.title}"
                        },
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = GreenDeep
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                Text(
                    text = when {
                        isAdditionalBusiness -> "Tambah Workspace Bisnis"
                        isEditingBusiness -> "Edit Profil Bisnis"
                        else -> "Setup Profil Usaha"
                    },
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = Ink
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = when {
                        isAdditionalBusiness -> "Buat workspace baru. Katalog, transaksi, QRIS, rekening, dan laporan bisnis ini akan disimpan terpisah dari bisnis lainnya."
                        isEditingBusiness -> "Perbarui identitas dan QRIS untuk workspace bisnis yang sedang aktif."
                        else -> "Lengkapi identitas usaha dan QRIS merchant jika tersedia. Anda dapat mulai menggunakan kasir setelah menyimpan PIN pemilik."
                    },
                    fontSize = 14.sp,
                    color = InkSoft,
                    lineHeight = 20.sp
                )

                Spacer(modifier = Modifier.height(24.dp))

                // Section 1: Profil Toko
                SectionCard(title = "Identitas & Logo Toko", icon = Icons.Filled.Store) {
                    if (isEditingBusiness) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(GreenSoft)
                                .border(1.dp, Mint, RoundedCornerShape(14.dp))
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color.White)
                                    .border(1.dp, Mint, RoundedCornerShape(12.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                if (!logoPath.isNullOrBlank() && java.io.File(logoPath!!).exists()) {
                                    coil.compose.AsyncImage(
                                        model = java.io.File(logoPath!!),
                                        contentDescription = "Logo Usaha",
                                        modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(12.dp)),
                                        contentScale = androidx.compose.ui.layout.ContentScale.Crop
                                    )
                                } else {
                                    Icon(Icons.Filled.PhotoCamera, contentDescription = null, tint = GreenDeep)
                                }
                            }
                            Column(Modifier.weight(1f)) {
                                Text("Logo Bisnis Anda", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Ink)
                                Text("Tampil di profil, PDF & struk thermal", fontSize = 11.sp, color = InkSoft)
                            }
                            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = if (logoPath.isNullOrBlank()) "Unggah" else "Ganti",
                                    color = GreenDeep,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color.White)
                                        .clickable { logoPickerLauncher.launch("image/*") }
                                        .padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                                if (!logoPath.isNullOrBlank()) {
                                    Text(
                                        text = "Hapus",
                                        color = Danger,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.clickable {
                                            logoPath = null
                                            vm.updateStoreLogo(null)
                                        }
                                    )
                                }
                            }
                        }
                        if (onChangeCategory != null) {
                            Spacer(Modifier.height(8.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onChangeCategory() }
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Kategori: ${category.title}", fontSize = 12.sp, color = InkSoft, fontWeight = FontWeight.Medium)
                                Text("Ubah Kategori ›", fontSize = 12.sp, color = GreenDeep, fontWeight = FontWeight.Bold)
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                    }

                    OutlinedTextField(
                        value = storeName,
                        onValueChange = { storeName = it },
                        label = { Text("Nama Toko / Brand") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        colors = outlinedColors()
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = address,
                        onValueChange = { address = it },
                        label = { Text("Alamat Singkat") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        leadingIcon = { Icon(Icons.Filled.Place, null, tint = InkSoft) },
                        colors = outlinedColors()
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("No. WhatsApp / Telepon") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        leadingIcon = { Icon(Icons.Filled.Phone, null, tint = InkSoft) },
                        colors = outlinedColors()
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Section 2: QRIS Mandiri
                SectionCard(
                    title = if (staticQris.isNotBlank()) "QRIS Statis Merchant (Aktif)" else "QRIS Statis Merchant (Opsional)",
                    icon = Icons.Filled.QrCode,
                    trailing = {
                        IconButton(
                            onClick = { isQrisExpanded = !isQrisExpanded },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(
                                imageVector = if (isQrisExpanded) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                                contentDescription = if (isQrisExpanded) "Ciutkan" else "Perluas",
                                tint = GreenDeep
                            )
                        }
                    }
                ) {
                    if (!isQrisExpanded) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { isQrisExpanded = true }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (staticQris.isNotBlank()) {
                                    "✅ QRIS tersimpan: ${merchantInfo?.merchantName ?: "Valid"}. Ketuk untuk mengubah."
                                } else {
                                    "Belum diatur. Ketuk untuk mengunggah atau memasukkan stiker QRIS."
                                },
                                fontSize = 12.sp,
                                color = if (staticQris.isNotBlank()) GreenDeep else InkSoft
                            )
                        }
                    } else {
                        Text(
                            text = "Unggah stiker QRIS statis resmi merchant Anda. DaunPOS akan menampilkan kode asli tanpa mengubahnya; pelanggan memasukkan nominal tagihan secara manual pada aplikasi bank/e-wallet.",
                            fontSize = 12.sp,
                            color = InkSoft,
                            lineHeight = 16.sp
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        // Shortcut: Scan Foto & Panduan
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { photoPickerLauncher.launch("image/*") },
                                modifier = Modifier.weight(1f).height(40.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = GreenSoft, contentColor = GreenDeep),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(Icons.Filled.PhotoCamera, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (compactPhone) "Scan QRIS" else "Scan Foto QRIS", fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1)
                            }

                            OutlinedButton(
                                onClick = { showTutorialDialog = true },
                                modifier = Modifier.height(40.dp),
                                shape = RoundedCornerShape(10.dp),
                                border = androidx.compose.foundation.BorderStroke(1.dp, Line)
                            ) {
                                Icon(Icons.AutoMirrored.Filled.HelpOutline, contentDescription = null, tint = InkSoft, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Panduan", color = InkSoft, fontSize = 11.sp)
                            }
                        }

                        scanFeedback?.let { msg ->
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(msg, fontSize = 11.sp, color = GreenDeep, fontWeight = FontWeight.SemiBold)
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        OutlinedTextField(
                            value = staticQris,
                            onValueChange = {
                                staticQris = it
                                scanFeedback = null
                            },
                            label = { Text("String QRIS Statis Merchant (EMVCo)") },
                            modifier = Modifier.fillMaxWidth(),
                            maxLines = 3,
                            colors = outlinedColors()
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        if (merchantInfo != null && merchantInfo.isValidCrc) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(GreenSoft)
                                    .border(1.dp, Green.copy(alpha = 0.3f), RoundedCornerShape(10.dp))
                                    .padding(10.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.CheckCircle, null, tint = GreenDeep, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Valid: ${merchantInfo.merchantName.ifBlank { "Toko" }} (${merchantInfo.city.ifBlank { "ID" }})",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = GreenDeep
                                    )
                                }
                            }
                        } else if (staticQris.isNotBlank()) {
                            Text(
                                text = "Format QRIS tidak valid atau checksum salah.",
                                fontSize = 11.sp,
                                color = Danger
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Credentials belong to the owner account and are copied into new workspace databases.
                if (!isAdditionalBusiness && !isEditingBusiness) {
                    SectionCard(title = "Akun Pemilik", icon = Icons.Filled.Lock) {
                        OutlinedTextField(
                            value = ownerPin,
                            onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) ownerPin = it },
                            label = { Text("Buat PIN Pemilik (4–6 digit)") },
                            supportingText = { Text("PIN digunakan untuk membuka aplikasi dan mengotorisasi pembatalan transaksi.") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            visualTransformation = PasswordVisualTransformation(),
                            leadingIcon = { Icon(Icons.Filled.Lock, null, tint = InkSoft) },
                            colors = outlinedColors()
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            setupError?.let { message ->
                Text(
                    text = message,
                    color = Danger,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)
                )
            }

            // Action Button
            Button(
                onClick = {
                    if (isSubmitting) return@Button
                    setupError = when {
                        storeName.isBlank() -> "Nama bisnis wajib diisi."
                        !isAdditionalBusiness && !isEditingBusiness &&
                            !PinPolicy.isAcceptableNewPin(ownerPin) ->
                            "PIN pemilik harus 4–6 digit dan bukan PIN bawaan."
                        staticQris.isNotBlank() && merchantInfo?.isValidCrc != true ->
                            "QRIS tidak valid. Perbaiki atau kosongkan QRIS terlebih dahulu."
                        else -> null
                    }
                    if (setupError != null) return@Button

                    isSubmitting = true
                    val done: () -> Unit = {
                        isSubmitting = false
                        onSetupCompleted()
                    }
                    val failed: (String) -> Unit = { message ->
                        isSubmitting = false
                        setupError = message
                    }

                    when {
                        isAdditionalBusiness -> vm.createAdditionalBusiness(
                            name = storeName.trim(),
                            category = category,
                            address = address.trim(),
                            phone = phone.trim(),
                            staticQris = staticQris.trim(),
                            onDone = done,
                            onError = failed
                        )
                        isEditingBusiness -> vm.updateActiveBusinessProfile(
                            name = storeName.trim(),
                            category = category,
                            address = address.trim(),
                            phone = phone.trim(),
                            staticQris = staticQris.trim(),
                            onDone = done,
                            onError = failed
                        )
                        else -> vm.completeOnboarding(
                            name = storeName.trim(),
                            category = category,
                            address = address.trim(),
                            phone = phone.trim(),
                            staticQris = staticQris.trim(),
                            isMultiUser = false,
                            ownerPin = ownerPin,
                            cashierPin = null,
                            onDone = done,
                            onError = failed
                        )
                    }
                },
                enabled = !isSubmitting,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = GreenDeep,
                    contentColor = Color.White
                ),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp)
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp))
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.RocketLaunch,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                            tint = Mint
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = when {
                                isAdditionalBusiness -> "Buat Bisnis"
                                isEditingBusiness -> "Simpan Perubahan"
                                else -> "Simpan & Mulai Kasir"
                            },
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionCard(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    trailing: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit
) {
    LuxuryCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 20.dp,
        contentPadding = androidx.compose.foundation.layout.PaddingValues(18.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(GreenSoft),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = GreenDeep,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = title,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = Ink,
                    modifier = Modifier.weight(1f)
                )
                trailing?.invoke()
            }

            Spacer(modifier = Modifier.height(14.dp))

            content()
        }
    }
}

@Composable
private fun outlinedColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = GreenDeep,
    unfocusedBorderColor = Line,
    focusedLabelColor = GreenDeep,
    unfocusedLabelColor = InkSoft
)
