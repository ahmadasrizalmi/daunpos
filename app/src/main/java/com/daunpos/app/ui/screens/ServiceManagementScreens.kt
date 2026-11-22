package com.daunpos.app.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Share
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.daunpos.app.DaunPOSViewModel
import com.daunpos.app.data.Exporter
import com.daunpos.app.data.PaymentMethod
import com.daunpos.app.data.ServiceInvoice
import com.daunpos.app.data.ServiceInvoicePdf
import com.daunpos.app.data.ServicePayment
import com.daunpos.app.data.ServicePaymentReceiptPdf
import com.daunpos.app.data.ServiceWorkStatus
import com.daunpos.app.data.formatDurationMinutes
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ServiceOrdersScreen(
    vm: DaunPOSViewModel,
    onOpenInvoice: (String) -> Unit
) {
    val invoices by vm.serviceInvoices.collectAsState()
    var filter by remember { mutableStateOf("Semua") }
    val visible = invoices.filter { invoice ->
        when (filter) {
            "Belum lunas" -> invoice.balance > 0
            "Dikerjakan" -> invoice.workStatus == ServiceWorkStatus.IN_PROGRESS
            "Selesai" -> invoice.workStatus == ServiceWorkStatus.COMPLETED
            else -> true
        }
    }

    Column(Modifier.fillMaxSize().background(Bg)) {
        Column(
            Modifier.fillMaxWidth().background(Color.White).padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text("Invoice jasa", style = MaterialTheme.typography.headlineSmall, color = Ink, fontWeight = FontWeight.Bold)
            Text("Kelola tagihan, pembayaran, dan status pengerjaan.", style = MaterialTheme.typography.bodySmall, color = InkSoft)
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                listOf("Semua", "Belum lunas", "Dikerjakan", "Selesai").forEach { value ->
                    val selected = filter == value
                    Box(
                        Modifier.clip(RoundedCornerShape(50)).background(if (selected) GreenDeep else Bg)
                            .border(1.dp, if (selected) GreenDeep else Line, RoundedCornerShape(50))
                            .clickable { filter = value }.padding(horizontal = 11.dp, vertical = 8.dp)
                    ) {
                        Text(value, color = if (selected) Color.White else InkSoft, style = MaterialTheme.typography.labelSmall, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium)
                    }
                }
            }
        }

        if (visible.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(28.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.Description, contentDescription = null, tint = GreenDeep, modifier = Modifier.size(42.dp))
                    Text(if (invoices.isEmpty()) "Belum ada invoice jasa" else "Tidak ada invoice pada filter ini", style = MaterialTheme.typography.titleMedium, color = Ink, fontWeight = FontWeight.Bold)
                    Text(
                        if (invoices.isEmpty()) "Pilih layanan di tab Kasir, lalu terbitkan invoice untuk pelanggan." else "Coba pilih filter yang lain.",
                        style = MaterialTheme.typography.bodySmall, color = InkSoft
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(visible, key = { it.id }) { invoice ->
                    InvoiceListCard(invoice = invoice, onClick = { onOpenInvoice(invoice.id) })
                }
            }
        }
    }
}

@Composable
private fun InvoiceListCard(invoice: ServiceInvoice, onClick: () -> Unit) {
    val date = remember(invoice.createdAt) {
        SimpleDateFormat("dd MMM yyyy · HH:mm", Locale("id", "ID")).format(Date(invoice.createdAt))
    }
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color.White)
            .border(1.dp, Line, RoundedCornerShape(16.dp)).clickable(onClick = onClick).padding(15.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f)) {
                Text(invoice.id, style = MaterialTheme.typography.titleSmall, color = GreenDeep, fontWeight = FontWeight.Bold)
                Text(invoice.customerName, style = MaterialTheme.typography.bodyLarge, color = Ink, fontWeight = FontWeight.SemiBold)
                Text(date, style = MaterialTheme.typography.labelSmall, color = InkSoft)
            }
            Column(horizontalAlignment = Alignment.End) {
                StatusPill(invoice.paymentStatus, invoice.balance == 0)
                Spacer(Modifier.height(5.dp))
                StatusPill(invoice.workStatus.label, invoice.workStatus == ServiceWorkStatus.COMPLETED)
            }
        }
        Text(invoice.items.joinToString(" · ") { "${it.quantity} ${it.unitLabel} ${it.name}" }, style = MaterialTheme.typography.bodySmall, color = InkSoft, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Column {
                Text("Total invoice", style = MaterialTheme.typography.labelSmall, color = InkSoft)
                Text(formatRupiah(invoice.total), style = MaterialTheme.typography.titleMedium, color = Ink, fontWeight = FontWeight.Bold)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("Sisa tagihan", style = MaterialTheme.typography.labelSmall, color = InkSoft)
                Text(formatRupiah(invoice.balance), style = MaterialTheme.typography.titleMedium, color = if (invoice.balance > 0) Danger else GreenDeep, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun StatusPill(label: String, positive: Boolean) {
    Box(
        Modifier.clip(RoundedCornerShape(50)).background(if (positive) GreenSoft else Color(0xFFFFF4E5))
            .padding(horizontal = 9.dp, vertical = 5.dp)
    ) {
        Text(label, color = if (positive) GreenDeep else Color(0xFF98621B), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun ServiceInvoiceScreen(
    vm: DaunPOSViewModel,
    invoiceId: String,
    onBack: () -> Unit,
    onNewInvoice: () -> Unit
) {
    val context = LocalContext.current
    val invoices by vm.serviceInvoices.collectAsState()
    val store by vm.storeProfile.collectAsState()
    val bankAccount by vm.bankAccountSettings.collectAsState()
    val staticQris by vm.staticQris.collectAsState()
    val qrisValidation = remember(staticQris) { QrisConverter.validateQris(staticQris) }
    val qrisReady = staticQris.isNotBlank() && qrisValidation.isValid && !QrisConverter.isDemoSample(staticQris)
    val scope = rememberCoroutineScope()
    var databaseInvoice by remember(invoiceId) { mutableStateOf<ServiceInvoice?>(null) }
    var loading by remember(invoiceId) { mutableStateOf(true) }
    var showPaymentDialog by remember { mutableStateOf(false) }
    var paymentAmount by remember { mutableStateOf("") }
    var paymentMethod by remember { mutableStateOf(PaymentMethod.CASH) }
    var cashReceived by remember { mutableStateOf("") }
    var ownerPin by remember { mutableStateOf("") }
    var paymentNote by remember { mutableStateOf("") }
    var savingPayment by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var feedback by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(invoiceId) {
        databaseInvoice = runCatching { vm.getServiceInvoiceFromDatabase(invoiceId) }.getOrNull()
        loading = false
    }
    val invoice = invoices.find { it.id == invoiceId } ?: databaseInvoice

    val savePdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { destination ->
        if (destination != null && invoice != null) {
            scope.launch {
                runCatching {
                    val file = withContext(Dispatchers.IO) { ServiceInvoicePdf.create(context, invoice, store) }
                    try {
                        withContext(Dispatchers.IO) { Exporter.saveToUri(context, file, destination) }
                    } finally {
                        withContext(Dispatchers.IO) { file.delete() }
                    }
                }.onSuccess { feedback = "Invoice PDF berhasil disimpan." }
                    .onFailure { feedback = it.message ?: "Gagal menyimpan invoice PDF." }
            }
        }
    }

    fun shareInvoicePdf(current: ServiceInvoice) {
        scope.launch {
            runCatching {
                val file = withContext(Dispatchers.IO) { ServiceInvoicePdf.create(context, current, store) }
                val phone = current.customerPhone.filter { it.isDigit() } // wa.me butuh format digit tanpa '+'.
                if (phone.length >= 9) {
                    val message = "Halo ${current.customerName}, berikut invoice ${current.id} untuk layanan Anda. Total tagihan ${formatRupiah(current.total)}, sisa tagihan ${formatRupiah(current.balance)}. Terima kasih."
                    Exporter.shareFileToWhatsApp(context, file, "application/pdf", message)
                } else {
                    Exporter.shareFile(context, file, "application/pdf")
                }
            }.onFailure { feedback = it.message ?: "Invoice gagal dibagikan." }
        }
    }

    fun sharePaymentReceipt(current: ServiceInvoice, payment: ServicePayment) {
        scope.launch {
            runCatching {
                val file = withContext(Dispatchers.IO) {
                    ServicePaymentReceiptPdf.create(context, current, payment, store)
                }
                Exporter.shareFile(context, file, "application/pdf")
            }.onFailure { feedback = it.message ?: "Bukti pembayaran gagal dibuat." }
        }
    }

    fun submitPayment(verifiedNonCash: Boolean) {
        val current = invoice ?: return
        val amount = paymentAmount.toLongOrNull()?.takeIf { it <= Int.MAX_VALUE }?.toInt()
        val cash = cashReceived.toLongOrNull()?.takeIf { it <= Int.MAX_VALUE }?.toInt()
        if (amount == null || amount <= 0 || amount > current.balance) {
            errorMessage = "Nominal pembayaran harus lebih dari nol dan tidak melebihi sisa tagihan."
            return
        }
        if (paymentMethod == PaymentMethod.CASH && (cash == null || cash < amount)) {
            errorMessage = "Uang diterima belum mencukupi."
            return
        }
        if (paymentMethod == PaymentMethod.TRANSFER && !bankAccount.isConfigured) {
            errorMessage = "Atur rekening bank di Pengaturan sebelum menerima transfer."
            return
        }
        if (paymentMethod == PaymentMethod.QRIS && !qrisReady) {
            errorMessage = "QRIS merchant belum valid. Unggah ulang QRIS asli melalui Pengaturan."
            return
        }
        savingPayment = true
        vm.addServicePayment(
            invoiceId = current.id,
            amount = amount,
            method = paymentMethod,
            cashReceived = if (paymentMethod == PaymentMethod.CASH) cash else null,
            verifiedNonCash = verifiedNonCash,
            note = paymentNote,
            onDone = {
                savingPayment = false
                showPaymentDialog = false
                paymentAmount = ""
                cashReceived = ""
                ownerPin = ""
                paymentNote = ""
                errorMessage = null
                feedback = "Pembayaran berhasil dicatat."
            },
            onError = {
                savingPayment = false
                errorMessage = it
            }
        )
    }

    if (showPaymentDialog && invoice != null) {
        AlertDialog(
            onDismissRequest = { if (!savingPayment) { showPaymentDialog = false; errorMessage = null } },
            title = { Text("Catat pembayaran") },
            text = {
                Column(
                    Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    Text("Sisa tagihan: ${formatRupiah(invoice.balance)}", color = GreenDeep, fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = paymentAmount,
                        onValueChange = { paymentAmount = it.filter(Char::isDigit).take(10) },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Nominal diterima (Rp)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        PaymentMethod.entries.forEach { option ->
                            val selected = paymentMethod == option
                            Box(
                                Modifier.weight(1f).clip(RoundedCornerShape(10.dp))
                                    .background(if (selected) GreenSoft else Bg)
                                    .border(1.dp, if (selected) Green else Line, RoundedCornerShape(10.dp))
                                    .clickable { paymentMethod = option }.padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(option.label, color = if (selected) GreenDeep else InkSoft, style = MaterialTheme.typography.labelSmall, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium)
                            }
                        }
                    }
                    if (paymentMethod == PaymentMethod.CASH) {
                        OutlinedTextField(
                            value = cashReceived,
                            onValueChange = { cashReceived = it.filter(Char::isDigit).take(10) },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Uang diterima (Rp)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true
                        )
                    } else if (paymentMethod == PaymentMethod.TRANSFER) {
                        Text(
                            if (bankAccount.isConfigured)
                                "Transfer ke ${bankAccount.bankName} · ${bankAccount.accountNumber} a.n. ${bankAccount.accountHolder}. Verifikasi dana masuk sebelum menyimpan."
                            else "Rekening belum diatur. Lengkapi rekening di Pengaturan.",
                            style = MaterialTheme.typography.bodySmall, color = InkSoft
                        )
                        OutlinedTextField(
                            value = ownerPin,
                            onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) ownerPin = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("PIN pemilik (4–6 digit)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true
                        )
                    } else {
                        val amount = paymentAmount.toLongOrNull()?.takeIf { it in 1..Int.MAX_VALUE.toLong() }?.toInt()
                        val payload = remember(staticQris, qrisReady) {
                            if (qrisReady) QrisConverter.normalizeRawQris(staticQris) else null
                        }
                        val qrBitmap = remember(payload) { payload?.let { runCatching { QrisConverter.generateQrBitmap(it, 360) }.getOrNull() } }
                        if (qrBitmap != null && amount != null) {
                            Image(
                                bitmap = qrBitmap.asImageBitmap(),
                                contentDescription = "QRIS Statis Merchant",
                                modifier = Modifier.size(170.dp).align(Alignment.CenterHorizontally)
                            )
                            Text("Nominal diterima: " + formatRupiah(amount), color = GreenDeep, fontWeight = FontWeight.Bold)
                            Text(
                                "Pelanggan memindai QRIS lalu memasukkan nominal tersebut secara manual.",
                                color = InkSoft,
                                style = MaterialTheme.typography.bodySmall
                            )
                        } else {
                            val qrisMessage = when {
                                QrisConverter.isDemoSample(staticQris) -> "QRIS demo hanya untuk pratinjau, bukan untuk menerima pembayaran."
                                staticQris.isBlank() -> "Atur QRIS merchant asli di Pengaturan."
                                amount == null -> "Masukkan nominal pembayaran yang valid."
                                else -> "QRIS tidak valid: " + (qrisValidation.errors.firstOrNull() ?: "periksa checksum") + ". Unggah ulang QRIS merchant."
                            }
                            Text(qrisMessage, color = Danger, style = MaterialTheme.typography.bodySmall)
                        }
                        OutlinedTextField(
                            value = ownerPin,
                            onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) ownerPin = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("PIN pemilik (4–6 digit)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true
                        )
                    }
                    if (paymentMethod != PaymentMethod.CASH) {
                        Text("Verifikasi dana masuk pada aplikasi bank/merchant sebelum konfirmasi.", color = InkSoft, style = MaterialTheme.typography.labelSmall)
                    }
                    OutlinedTextField(
                        value = paymentNote,
                        onValueChange = { paymentNote = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Catatan pembayaran (opsional)") },
                        minLines = 1,
                        maxLines = 3
                    )
                    errorMessage?.let { Text(it, color = Danger, style = MaterialTheme.typography.bodySmall) }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !savingPayment &&
                        (paymentMethod == PaymentMethod.CASH || ownerPin.length in 4..6) &&
                        (paymentMethod != PaymentMethod.QRIS || qrisReady),
                    onClick = {
                        if (paymentMethod == PaymentMethod.CASH) {
                            submitPayment(verifiedNonCash = false)
                        } else {
                            savingPayment = true
                            scope.launch {
                                val valid = vm.verifyOwnerPin(ownerPin)
                                savingPayment = false
                                if (valid) submitPayment(verifiedNonCash = true)
                                else errorMessage = "PIN pemilik tidak valid. Pembayaran belum dicatat."
                            }
                        }
                    }
                ) { Text(if (savingPayment) "Memproses…" else "Simpan pembayaran") }
            },
            dismissButton = {
                TextButton(onClick = { showPaymentDialog = false; errorMessage = null }) { Text("Batal") }
            }
        )
    }

    if (invoice == null) {
        Box(Modifier.fillMaxSize().background(Bg).padding(24.dp), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(if (loading) "Memuat invoice…" else "Invoice tidak ditemukan", color = Ink, fontWeight = FontWeight.Bold)
                Text(invoiceId, color = InkSoft, style = MaterialTheme.typography.bodySmall)
                OutlinedButton(onClick = onBack) { Text("Kembali") }
            }
        }
        return
    }

    Column(Modifier.fillMaxSize().background(Bg)) {
        Row(
            Modifier.fillMaxWidth().background(Color.White).padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali", tint = Ink) }
            Column(Modifier.weight(1f)) {
                Text("Detail invoice", style = MaterialTheme.typography.titleLarge, color = Ink, fontWeight = FontWeight.Bold)
                Text(invoice.id, style = MaterialTheme.typography.bodySmall, color = InkSoft)
            }
            IconButton(onClick = { savePdfLauncher.launch("Invoice-${invoice.id.replace(Regex("[^A-Za-z0-9_-]"), "_")}.pdf") }) {
                Icon(Icons.Filled.Download, contentDescription = "Simpan PDF", tint = GreenDeep)
            }
            IconButton(onClick = { shareInvoicePdf(invoice) }) {
                Icon(Icons.Filled.Share, contentDescription = "Bagikan invoice", tint = GreenDeep)
            }
        }

        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            feedback?.let { Text(it, color = GreenDeep, style = MaterialTheme.typography.bodySmall) }
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Color.White)
                    .border(1.dp, Line, RoundedCornerShape(18.dp)).padding(17.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Text(store.storeName, style = MaterialTheme.typography.titleMedium, color = GreenDeep, fontWeight = FontWeight.Bold)
                Text("INVOICE JASA", style = MaterialTheme.typography.labelLarge, color = InkSoft, fontWeight = FontWeight.Bold)
                Text(invoice.id, style = MaterialTheme.typography.headlineSmall, color = Ink, fontWeight = FontWeight.Bold)
                Text(SimpleDateFormat("dd MMMM yyyy · HH:mm", Locale("id", "ID")).format(Date(invoice.createdAt)), color = InkSoft, style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(5.dp))
                Box(Modifier.fillMaxWidth().height(1.dp).background(Line))
                Text("DITAGIHKAN KEPADA", style = MaterialTheme.typography.labelSmall, color = InkSoft)
                Text(invoice.customerName, style = MaterialTheme.typography.titleMedium, color = Ink, fontWeight = FontWeight.Bold)
                if (invoice.customerPhone.isNotBlank()) Text(invoice.customerPhone, color = InkSoft, style = MaterialTheme.typography.bodySmall)
            }

            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Color.White)
                    .border(1.dp, Line, RoundedCornerShape(18.dp)).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Rincian layanan", style = MaterialTheme.typography.titleMedium, color = Ink, fontWeight = FontWeight.Bold)
                invoice.items.forEach { item ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                        Column(Modifier.weight(1f)) {
                            Text(item.name, color = Ink, fontWeight = FontWeight.SemiBold)
                            Text("${item.quantity} ${item.unitLabel} × ${formatRupiah(item.price)}", color = InkSoft, style = MaterialTheme.typography.bodySmall)
                            if (item.description.isNotBlank()) Text(item.description, color = InkSoft, style = MaterialTheme.typography.labelSmall)
                            if (item.durationMinutes > 0) Text("Estimasi: ${formatDurationMinutes(item.durationMinutes)}", color = InkSoft, style = MaterialTheme.typography.labelSmall)
                            if (item.note.isNotBlank()) Text("Permintaan: ${item.note}", color = GreenDeep, style = MaterialTheme.typography.labelSmall)
                        }
                        Text(formatRupiah(item.total), color = Ink, fontWeight = FontWeight.SemiBold)
                    }
                }
                Box(Modifier.fillMaxWidth().height(1.dp).background(Line))
                InvoiceMoneyRow("Subtotal", invoice.subtotal)
                if (invoice.discount > 0) InvoiceMoneyRow("Diskon", -invoice.discount)
                if (invoice.tax > 0) InvoiceMoneyRow("Pajak", invoice.tax)
                InvoiceMoneyRow("Total invoice", invoice.total, strong = true)
            }

            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Color.White)
                    .border(1.dp, Line, RoundedCornerShape(18.dp)).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                Text("Status tagihan", style = MaterialTheme.typography.titleMedium, color = Ink, fontWeight = FontWeight.Bold)
                InvoiceMoneyRow("Total tagihan", invoice.total)
                InvoiceMoneyRow("Sudah dibayar", invoice.paidAmount)
                InvoiceMoneyRow("Sisa tagihan", invoice.balance, strong = true)
                StatusPill(invoice.paymentStatus, invoice.balance == 0)
                Spacer(Modifier.height(2.dp))
                if (invoice.balance > 0 && invoice.workStatus != ServiceWorkStatus.CANCELLED) {
                    DaunPOSButton(
                        onClick = { paymentAmount = invoice.balance.toString(); cashReceived = ""; showPaymentDialog = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.Payments, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Catat pembayaran / pelunasan")
                    }
                }
            }

            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Color.White)
                    .border(1.dp, Line, RoundedCornerShape(18.dp)).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                Text("Status pengerjaan", style = MaterialTheme.typography.titleMedium, color = Ink, fontWeight = FontWeight.Bold)
                StatusPill(invoice.workStatus.label, invoice.workStatus == ServiceWorkStatus.COMPLETED)
                when (invoice.workStatus) {
                    ServiceWorkStatus.WAITING -> {
                        DaunPOSButton(onClick = { vm.updateServiceWorkStatus(invoice.id, ServiceWorkStatus.IN_PROGRESS, onError = { feedback = it }) }, modifier = Modifier.fillMaxWidth()) {
                            Text("Mulai pengerjaan")
                        }
                        OutlinedButton(onClick = { vm.updateServiceWorkStatus(invoice.id, ServiceWorkStatus.CANCELLED, onError = { feedback = it }) }, modifier = Modifier.fillMaxWidth()) {
                            Text("Batalkan order", color = Danger)
                        }
                    }
                    ServiceWorkStatus.IN_PROGRESS -> {
                        DaunPOSButton(onClick = { vm.updateServiceWorkStatus(invoice.id, ServiceWorkStatus.COMPLETED, onError = { feedback = it }) }, modifier = Modifier.fillMaxWidth()) {
                            Text("Tandai selesai")
                        }
                        OutlinedButton(onClick = { vm.updateServiceWorkStatus(invoice.id, ServiceWorkStatus.CANCELLED, onError = { feedback = it }) }, modifier = Modifier.fillMaxWidth()) {
                            Text("Batalkan order", color = Danger)
                        }
                    }
                    ServiceWorkStatus.COMPLETED -> Text("Pengerjaan telah selesai.", color = GreenDeep, style = MaterialTheme.typography.bodySmall)
                    ServiceWorkStatus.CANCELLED -> Text("Order dibatalkan. Riwayat pembayaran tetap tersimpan.", color = Danger, style = MaterialTheme.typography.bodySmall)
                }
            }

            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Color.White)
                    .border(1.dp, Line, RoundedCornerShape(18.dp)).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                Text("Riwayat pembayaran", style = MaterialTheme.typography.titleMedium, color = Ink, fontWeight = FontWeight.Bold)
                if (invoice.payments.isEmpty()) {
                    Text("Belum ada pembayaran. Invoice masih menunggu pembayaran.", color = InkSoft, style = MaterialTheme.typography.bodySmall)
                } else {
                    invoice.payments.forEach { payment ->
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(payment.kind.label, color = Ink, fontWeight = FontWeight.SemiBold)
                                Text(formatRupiah(payment.amount), color = GreenDeep, fontWeight = FontWeight.Bold)
                            }
                            Text(
                                "${SimpleDateFormat("dd MMM yyyy · HH:mm", Locale("id", "ID")).format(Date(payment.paidAt))} · ${payment.method.label}",
                                color = InkSoft, style = MaterialTheme.typography.labelSmall
                            )
                            if (payment.note.isNotBlank()) Text(payment.note, color = InkSoft, style = MaterialTheme.typography.labelSmall)
                            OutlinedButton(
                                onClick = { sharePaymentReceipt(invoice, payment) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Filled.Description, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(7.dp))
                                Text("Bagikan bukti pembayaran")
                            }
                        }
                        Box(Modifier.fillMaxWidth().height(1.dp).background(Line))
                    }
                }
            }

            if (invoice.note.isNotBlank()) {
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Color.White)
                        .border(1.dp, Line, RoundedCornerShape(18.dp)).padding(16.dp)
                ) {
                    Text("Catatan invoice", color = Ink, fontWeight = FontWeight.Bold)
                    Text(invoice.note, color = InkSoft, style = MaterialTheme.typography.bodySmall)
                }
            }
            OutlinedButton(onClick = onNewInvoice, modifier = Modifier.fillMaxWidth()) { Text("Kembali ke kasir") }
        }
    }
}

@Composable
private fun InvoiceMoneyRow(label: String, amount: Int, strong: Boolean = false) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = if (strong) Ink else InkSoft, style = MaterialTheme.typography.bodySmall, fontWeight = if (strong) FontWeight.Bold else FontWeight.Normal)
        Text(formatRupiah(amount), color = if (strong) GreenDeep else Ink, style = MaterialTheme.typography.bodySmall, fontWeight = if (strong) FontWeight.Bold else FontWeight.Medium)
    }
}
