package com.daunpos.app.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.daunpos.app.DaunPOSViewModel
import com.daunpos.app.data.PaymentMethod
import com.daunpos.app.data.formatRupiah
import com.daunpos.app.data.qris.QrisConverter
import com.daunpos.app.ui.components.DaunPOSButton
import com.daunpos.app.ui.theme.Bg
import com.daunpos.app.ui.theme.Danger
import com.daunpos.app.ui.theme.Green
import com.daunpos.app.ui.theme.GreenDeep
import com.daunpos.app.ui.theme.GreenSoft
import com.daunpos.app.ui.theme.Ink
import com.daunpos.app.ui.theme.InkSoft
import com.daunpos.app.ui.theme.Line
import kotlinx.coroutines.launch

@Composable
fun ServicePaymentScreen(
    vm: DaunPOSViewModel,
    onBack: () -> Unit,
    onSuccess: (String) -> Unit
) {
    val cart by vm.cart.collectAsState()
    val bankAccount by vm.bankAccountSettings.collectAsState()
    val staticQris by vm.staticQris.collectAsState()
    val qrisValidation = remember(staticQris) { QrisConverter.validateQris(staticQris) }
    val qrisReady = staticQris.isNotBlank() && qrisValidation.isValid && !QrisConverter.isDemoSample(staticQris)
    val subtotal = vm.cartSubtotal
    val discount = vm.cartDiscount
    val tax = vm.cartTax
    val total = vm.cartTotal
    var customerName by remember { mutableStateOf("") }
    var customerPhone by remember { mutableStateOf("") }
    var invoiceNote by remember { mutableStateOf("") }
    var dpText by remember(total) { mutableStateOf(((total.toLong() * 30L) / 100L).toInt().toString()) }
    var method by remember { mutableStateOf(PaymentMethod.CASH) }
    var cashText by remember { mutableStateOf("") }
    var ownerPin by remember { mutableStateOf("") }
    var showOwnerVerification by remember { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }
    var isVerifying by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    val dpAmount = dpText.toLongOrNull()?.takeIf { it <= Int.MAX_VALUE }?.toInt()
    val cashReceived = cashText.toLongOrNull()?.takeIf { it <= Int.MAX_VALUE }?.toInt()
    val isValidAmount = dpAmount != null && dpAmount in 0..total
    val needsPayment = (dpAmount ?: 0) > 0
    val cashValid = !needsPayment || method != PaymentMethod.CASH || (cashReceived != null && cashReceived >= (dpAmount ?: 0))
    val nonCashReady = when (method) {
        PaymentMethod.QRIS -> qrisReady
        PaymentMethod.TRANSFER -> bankAccount.isConfigured
        PaymentMethod.CASH -> true
    }
    val canCreate = cart.isNotEmpty() && customerName.isNotBlank() && isValidAmount &&
        cashValid && (!needsPayment || nonCashReady) && !isSaving

    fun createInvoice(verifiedNonCash: Boolean) {
        if (!canCreate) return
        isSaving = true
        errorMessage = null
        vm.createServiceInvoice(
            customerName = customerName,
            customerPhone = customerPhone,
            initialPaymentAmount = dpAmount ?: 0,
            paymentMethod = if (needsPayment) method else null,
            cashReceived = if (method == PaymentMethod.CASH && needsPayment) cashReceived else null,
            verifiedNonCash = verifiedNonCash,
            note = invoiceNote,
            onSuccess = { id ->
                isSaving = false
                showOwnerVerification = false
                ownerPin = ""
                onSuccess(id)
            },
            onError = { message ->
                isSaving = false
                errorMessage = message
            }
        )
    }

    if (showOwnerVerification) {
        AlertDialog(
            onDismissRequest = { if (!isVerifying) { showOwnerVerification = false; ownerPin = "" } },
            title = { Text("Konfirmasi pembayaran non-tunai") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Periksa dana masuk pada aplikasi bank atau merchant resmi. Jangan menerima screenshot pelanggan sebagai bukti. PIN pemilik digunakan untuk mengotorisasi pencatatan pembayaran.",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSoft
                    )
                    OutlinedTextField(
                        value = ownerPin,
                        onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) ownerPin = it },
                        label = { Text("PIN pemilik (4–6 digit)") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        modifier = Modifier.fillMaxWidth()
                    )
                    errorMessage?.let { Text(it, color = Danger, style = MaterialTheme.typography.bodySmall) }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = ownerPin.length in 4..6 && !isVerifying,
                    onClick = {
                        isVerifying = true
                        scope.launch {
                            val valid = vm.verifyOwnerPin(ownerPin)
                            isVerifying = false
                            if (valid) createInvoice(verifiedNonCash = true)
                            else errorMessage = "PIN pemilik tidak valid. Pembayaran belum dicatat."
                        }
                    }
                ) { Text(if (isVerifying) "Memeriksa…" else "Verifikasi & terbitkan") }
            },
            dismissButton = {
                TextButton(onClick = { showOwnerVerification = false; ownerPin = "" }) { Text("Batal") }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Bg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().background(Color.White).padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali", tint = Ink)
            }
            Column(Modifier.weight(1f)) {
                Text("Terbitkan invoice jasa", style = MaterialTheme.typography.titleLarge, color = Ink, fontWeight = FontWeight.Bold)
                Text("Tagihan pelanggan dan pembayaran awal", style = MaterialTheme.typography.bodySmall, color = InkSoft)
            }
            Icon(Icons.Filled.Description, contentDescription = null, tint = GreenDeep, modifier = Modifier.padding(end = 12.dp))
        }

        if (cart.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Keranjang layanan kosong", style = MaterialTheme.typography.titleLarge, color = Ink, fontWeight = FontWeight.Bold)
                    Text("Tambahkan layanan sebelum membuat invoice.", color = InkSoft, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(16.dp))
                    DaunPOSButton(onClick = onBack) { Text("Kembali ke layanan") }
                }
            }
            return
        }

        Column(
            modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Color.White)
                    .border(1.dp, Line, RoundedCornerShape(18.dp)).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Person, contentDescription = null, tint = GreenDeep)
                    Spacer(Modifier.width(8.dp))
                    Text("Informasi pelanggan", style = MaterialTheme.typography.titleMedium, color = Ink, fontWeight = FontWeight.Bold)
                }
                OutlinedTextField(
                    value = customerName,
                    onValueChange = { customerName = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Nama pelanggan *") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = customerPhone,
                    onValueChange = { customerPhone = it.filter { c -> c.isDigit() || c == '+' || c == '-' || c == ' ' }.take(20) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Nomor telepon (opsional)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
                )
            }

            Column(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Color.White)
                    .border(1.dp, Line, RoundedCornerShape(18.dp)).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Rincian layanan", style = MaterialTheme.typography.titleMedium, color = Ink, fontWeight = FontWeight.Bold)
                cart.forEach { item ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                        Column(Modifier.weight(1f)) {
                            Text(item.product.name, color = Ink, fontWeight = FontWeight.SemiBold)
                            Text("${item.quantity} ${item.product.unitLabel} × ${formatRupiah(item.product.price)}", color = InkSoft, style = MaterialTheme.typography.bodySmall)
                            if (item.product.durationMinutes > 0) {
                                Text("Estimasi ${item.product.durationMinutes} menit per layanan", color = InkSoft, style = MaterialTheme.typography.labelSmall)
                            }
                            if (item.note.isNotBlank()) Text("Catatan: ${item.note}", color = GreenDeep, style = MaterialTheme.typography.labelSmall)
                        }
                        Text(formatRupiah(item.product.price * item.quantity), color = Ink, fontWeight = FontWeight.SemiBold)
                    }
                }
                Box(Modifier.fillMaxWidth().height(1.dp).background(Line))
                MoneyRow("Subtotal", subtotal)
                if (discount > 0) MoneyRow("Diskon", -discount)
                if (tax > 0) MoneyRow("Pajak", tax)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Total invoice", color = Ink, fontWeight = FontWeight.Bold)
                    Text(formatRupiah(total), color = GreenDeep, fontWeight = FontWeight.Bold)
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Color.White)
                    .border(1.dp, Line, RoundedCornerShape(18.dp)).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Pembayaran awal / DP", style = MaterialTheme.typography.titleMedium, color = Ink, fontWeight = FontWeight.Bold)
                Text("Masukkan nominal sesuai kesepakatan. Bisa 0 jika invoice diterbitkan tanpa DP.", style = MaterialTheme.typography.bodySmall, color = InkSoft)
                OutlinedTextField(
                    value = dpText,
                    onValueChange = { dpText = it.filter(Char::isDigit).take(10) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Nominal DP (Rp)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { dpText = "0" }, modifier = Modifier.weight(1f)) { Text("Tanpa DP") }
                    OutlinedButton(onClick = { dpText = ((total.toLong() * 30L) / 100L).toInt().toString() }, modifier = Modifier.weight(1f)) { Text("30%") }
                    OutlinedButton(onClick = { dpText = total.toString() }, modifier = Modifier.weight(1f)) { Text("Lunas") }
                }
                if (needsPayment) {
                    Text("Metode pembayaran DP", style = MaterialTheme.typography.labelLarge, color = Ink)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PaymentMethod.entries.forEach { option ->
                            val selected = method == option
                            Box(
                                modifier = Modifier.weight(1f).clip(RoundedCornerShape(12.dp))
                                    .background(if (selected) GreenSoft else Color.White)
                                    .border(1.dp, if (selected) Green else Line, RoundedCornerShape(12.dp))
                                    .clickable { method = option }.padding(vertical = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(option.label, color = if (selected) GreenDeep else InkSoft, style = MaterialTheme.typography.labelMedium, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium)
                            }
                        }
                    }
                    if (method == PaymentMethod.CASH) {
                        OutlinedTextField(
                            value = cashText,
                            onValueChange = { cashText = it.filter(Char::isDigit).take(10) },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Uang diterima (Rp)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                        )
                        if (cashReceived != null && cashReceived >= (dpAmount ?: 0)) {
                            MoneyRow("Kembalian", cashReceived - (dpAmount ?: 0))
                        }
                    } else if (method == PaymentMethod.TRANSFER) {
                        val instructions = if (bankAccount.isConfigured) {
                            "Transfer ke ${bankAccount.bankName} · ${bankAccount.accountNumber} a.n. ${bankAccount.accountHolder}. Dana harus diperiksa sebelum dicatat."
                        } else {
                            "Rekening belum diatur. Atur rekening pada Pengaturan sebelum menerima transfer."
                        }
                        Text(instructions, style = MaterialTheme.typography.bodySmall, color = InkSoft)
                        Text("Konfirmasi pembayaran non-tunai memerlukan PIN pemilik.", style = MaterialTheme.typography.labelSmall, color = GreenDeep)
                    } else {
                        val qrisPayload = remember(staticQris, qrisReady) {
                            if (qrisReady) QrisConverter.normalizeRawQris(staticQris) else null
                        }
                        val qrBitmap = remember(qrisPayload) {
                            qrisPayload?.let { runCatching { QrisConverter.generateQrBitmap(it, 420) }.getOrNull() }
                        }
                        if (qrBitmap != null) {
                            Image(
                                bitmap = qrBitmap.asImageBitmap(),
                                contentDescription = "QRIS Statis untuk DP",
                                modifier = Modifier.size(210.dp).align(Alignment.CenterHorizontally)
                            )
                            Text("Nominal DP: " + formatRupiah(dpAmount ?: 0), style = MaterialTheme.typography.bodyMedium, color = GreenDeep, fontWeight = FontWeight.Bold)
                            Text(
                                "Pelanggan memindai QRIS lalu memasukkan nominal DP tersebut secara manual.",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkSoft,
                                textAlign = TextAlign.Center
                            )
                        } else {
                            val qrisMessage = when {
                                QrisConverter.isDemoSample(staticQris) -> "QRIS demo hanya untuk pratinjau, bukan untuk menerima pembayaran."
                                staticQris.isBlank() -> "Atur QRIS merchant asli di Pengaturan."
                                qrisReady -> "Masukkan nominal DP yang valid."
                                else -> "QRIS tidak valid: " + (qrisValidation.errors.firstOrNull() ?: "periksa checksum") + ". Unggah ulang QRIS merchant."
                            }
                            Text(qrisMessage, style = MaterialTheme.typography.bodySmall, color = Danger)
                        }
                        Text("Periksa dana masuk pada aplikasi merchant atau mutasi bank. Konfirmasi non-tunai memerlukan PIN pemilik.", style = MaterialTheme.typography.labelSmall, color = InkSoft)
                    }
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Color.White)
                    .border(1.dp, Line, RoundedCornerShape(18.dp)).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Catatan invoice", style = MaterialTheme.typography.titleMedium, color = Ink, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = invoiceNote,
                    onValueChange = { invoiceNote = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Catatan tambahan (opsional)") },
                    minLines = 2,
                    maxLines = 4
                )
            }
            errorMessage?.let { Text(it, color = Danger, style = MaterialTheme.typography.bodySmall) }
        }

        Column(
            modifier = Modifier.fillMaxWidth().background(Color.White).border(1.dp, Line)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(if (needsPayment) "Dibayar sekarang" else "Pembayaran awal", color = InkSoft, style = MaterialTheme.typography.bodySmall)
                Text(formatRupiah(dpAmount ?: 0), color = Ink, fontWeight = FontWeight.Bold)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Sisa tagihan", color = InkSoft, style = MaterialTheme.typography.bodySmall)
                Text(formatRupiah((total - (dpAmount ?: 0).coerceAtLeast(0)).coerceAtLeast(0)), color = GreenDeep, fontWeight = FontWeight.Bold)
            }
            DaunPOSButton(
                onClick = {
                    if (needsPayment && method != PaymentMethod.CASH) {
                        if (method == PaymentMethod.TRANSFER && !bankAccount.isConfigured) {
                            errorMessage = "Atur rekening bank di Pengaturan sebelum menerima transfer."
                        } else {
                            showOwnerVerification = true
                        }
                    } else {
                        createInvoice(verifiedNonCash = false)
                    }
                },
                enabled = canCreate
            ) {
                Text(if (isSaving) "Menyimpan invoice…" else "Terbitkan invoice", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun MoneyRow(label: String, amount: Int) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = InkSoft, style = MaterialTheme.typography.bodySmall)
        Text(formatRupiah(amount), color = Ink, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
    }
}
