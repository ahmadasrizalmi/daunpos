package com.daunpos.app.ui.screens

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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.daunpos.app.DaunPOSViewModel
import com.daunpos.app.data.PaymentMethod
import com.daunpos.app.data.formatRupiah
import com.daunpos.app.data.qris.QrisConverter
import com.daunpos.app.notification.BankNotificationEvent
import com.daunpos.app.notification.PaymentNotificationBridge
import com.daunpos.app.ui.components.CircleActionButton
import com.daunpos.app.ui.components.DaunPOSButton
import com.daunpos.app.ui.components.DynamicQrisPaymentCard
import com.daunpos.app.ui.components.GlassPill
import com.daunpos.app.ui.components.HeroFinancialCard
import com.daunpos.app.ui.components.IconSquircle
import com.daunpos.app.ui.components.LuxuryCard
import com.daunpos.app.ui.components.SegmentedGradientBar
import com.daunpos.app.ui.components.SoftPillBadge
import com.daunpos.app.ui.theme.Amber
import com.daunpos.app.ui.theme.AmberSoft
import com.daunpos.app.ui.theme.Bg
import com.daunpos.app.ui.theme.Danger
import com.daunpos.app.ui.theme.Green
import com.daunpos.app.ui.theme.GreenDeep
import com.daunpos.app.ui.theme.GreenSoft
import com.daunpos.app.ui.theme.Ink
import com.daunpos.app.ui.theme.InkSoft
import com.daunpos.app.ui.theme.LineSoft
import kotlinx.coroutines.launch

/**
 * Unified Checkout for Service businesses: same visual language as F&B/Retail Checkout
 * (Hero Total Card, Collapsible Details, Segmented Payment Methods, Sticky Gradient CTA),
 * with two contextual Service cards: Customer Info and Payment Scheme (Bayar Nanti / DP / Lunas).
 */
@Composable
fun ServicePaymentScreen(
    vm: DaunPOSViewModel,
    onBack: () -> Unit,
    onSuccess: (String) -> Unit
) {
    val cart by vm.cart.collectAsState()
    val bankAccount by vm.bankAccountSettings.collectAsState()
    val staticQris by vm.staticQris.collectAsState()
    val allTransactions by vm.transactions.collectAsState()
    val allServiceInvoices by vm.serviceInvoices.collectAsState()
    val knownCustomers = remember(allTransactions, allServiceInvoices) {
        com.daunpos.app.data.ReportAnalytics.customerInsights(allTransactions, allServiceInvoices).take(6)
    }
    val qrisValidation = remember(staticQris) { QrisConverter.validateQris(staticQris) }
    val qrisReady = staticQris.isNotBlank() && qrisValidation.isValid && !QrisConverter.isDemoSample(staticQris)

    val subtotal = vm.cartSubtotal
    val discount = vm.cartDiscount
    val tax = vm.cartTax
    val total = vm.cartTotal

    var customerName by remember { mutableStateOf("") }
    var customerPhone by remember { mutableStateOf("") }
    var customerEmail by remember { mutableStateOf("") }
    var invoiceNote by remember { mutableStateOf("") }
    val dateInputFmt = remember { java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale("id", "ID")) }
    var scheduleDateText by remember { mutableStateOf(dateInputFmt.format(java.util.Date())) }
    var scheduleTimeText by remember { mutableStateOf("09:00") }
    var selectedColorHex by remember { mutableStateOf(0xFFEAB308L) }
    var selectedColorLabel by remember { mutableStateOf("Pelanggan Baru") }
    var locationMapUrl by remember { mutableStateOf("") }
    var paymentScheme by remember { mutableStateOf("DP / Cicilan") }
    var dpText by remember(total) { mutableStateOf("0") }
    var method by remember { mutableStateOf(PaymentMethod.CASH) }
    var cashText by remember { mutableStateOf("") }
    var showDetails by remember { mutableStateOf(false) }

    var ownerPin by remember { mutableStateOf("") }
    var showOwnerVerification by remember { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }
    var isVerifying by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val invoiceOpenedTimestamp = remember { System.currentTimeMillis() }
    var isNotificationAccessGranted by remember {
        mutableStateOf(PaymentNotificationBridge.isNotificationAccessGranted(context))
    }
    var pendingVerifiedEvent by remember { mutableStateOf<BankNotificationEvent?>(null) }
    var showNotificationNoticeDialog by remember { mutableStateOf(false) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                isNotificationAccessGranted = PaymentNotificationBridge.isNotificationAccessGranted(context)
                if (isNotificationAccessGranted) {
                    PaymentNotificationBridge.requestRebind(context)
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val dpAmount = when (paymentScheme) {
        "Bayar Nanti" -> 0
        "Lunas" -> total
        else -> dpText.toLongOrNull()?.takeIf { it <= Int.MAX_VALUE }?.toInt()
    }
    val cashReceived = cashText.toLongOrNull()?.takeIf { it <= Int.MAX_VALUE }?.toInt()
    val isValidAmount = dpAmount != null && dpAmount in 0..total
    val needsPayment = (dpAmount ?: 0) > 0

    LaunchedEffect(method, dpAmount, needsPayment) {
        val targetAmount = dpAmount ?: 0
        if (needsPayment && targetAmount > 0 && (method == PaymentMethod.QRIS || method == PaymentMethod.TRANSFER)) {
            val windowStart = invoiceOpenedTimestamp - 60_000L
            if (pendingVerifiedEvent?.amount != targetAmount) {
                pendingVerifiedEvent = PaymentNotificationBridge.findRecentMatchingPayment(targetAmount, windowStart)
            }
            PaymentNotificationBridge.incomingPayments.collect { event ->
                val isRecent = event.timestamp >= windowStart
                val isNotConsumed = !PaymentNotificationBridge.isConsumed(event.id)
                if (event.amount == targetAmount && isRecent && isNotConsumed && !isSaving) {
                    pendingVerifiedEvent = event
                }
            }
        } else {
            pendingVerifiedEvent = null
        }
    }
    val remainingBalance = (total - (dpAmount ?: 0).coerceAtLeast(0)).coerceAtLeast(0)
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
        val parsedSchedule = runCatching {
            val fullFmt = java.text.SimpleDateFormat("dd/MM/yyyy HH:mm", java.util.Locale("id", "ID"))
            fullFmt.parse("${scheduleDateText.trim()} ${scheduleTimeText.trim().ifBlank { "09:00" }}")?.time
        }.getOrNull()
        vm.createServiceInvoice(
            customerName = customerName,
            customerPhone = customerPhone,
            customerEmail = customerEmail,
            scheduledAt = parsedSchedule,
            labelColorHex = selectedColorHex,
            labelName = selectedColorLabel,
            locationMapUrl = locationMapUrl,
            initialPaymentAmount = dpAmount ?: 0,
            paymentMethod = if (needsPayment) method else null,
            cashReceived = if (method == PaymentMethod.CASH && needsPayment) cashReceived else null,
            verifiedNonCash = verifiedNonCash,
            note = invoiceNote,
            onSuccess = { id ->
                pendingVerifiedEvent?.let { PaymentNotificationBridge.markConsumed(it.id) }
                pendingVerifiedEvent = null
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

    if (showNotificationNoticeDialog) {
        NotificationNoticeDialog(
            onConfirm = {
                showNotificationNoticeDialog = false
                PaymentNotificationBridge.openNotificationSettings(context)
            },
            onDismiss = { showNotificationNoticeDialog = false }
        )
    }

    if (showOwnerVerification) {
        AlertDialog(
            onDismissRequest = { if (!isVerifying) { showOwnerVerification = false; ownerPin = "" } },
            title = { Text("Konfirmasi pembayaran non-tunai") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Periksa dana masuk pada aplikasi bank atau merchant resmi. PIN pemilik digunakan untuk mengotorisasi pencatatan pembayaran.",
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
        // Unified Checkout Top Bar
        Column(Modifier.fillMaxWidth().background(Color.White)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CircleActionButton(
                    icon = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Kembali",
                    onClick = onBack,
                    size = 36.dp
                )
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("Checkout · Jasa", style = MaterialTheme.typography.titleMedium, color = Ink, fontWeight = FontWeight.ExtraBold)
                    Text("${cart.sumOf { it.quantity }} layanan dipilih", style = MaterialTheme.typography.labelSmall, color = InkSoft)
                }
                SoftPillBadge("Invoice Baru")
            }
            HorizontalDivider(color = LineSoft, thickness = 1.dp)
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
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Unified Hero Total Card + Collapsible Details
            HeroFinancialCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 22.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Total Invoice Jasa", style = MaterialTheme.typography.bodySmall, color = Color(0xFFD8F1D2))
                    GlassPill(
                        text = if (showDetails) "Tutup Rincian ▴" else "Lihat Rincian ▾",
                        modifier = Modifier.clickable { showDetails = !showDetails }
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    formatRupiah(total),
                    style = MaterialTheme.typography.displayMedium,
                    fontSize = 30.sp,
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            if (showDetails) {
                LuxuryCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
                    Text("Rincian Layanan", style = MaterialTheme.typography.titleSmall, color = Ink, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    cart.forEach { item ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.Top) {
                            Column(Modifier.weight(1f)) {
                                Text(item.product.name, color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
                                Text("${item.quantity} ${item.product.unitLabel} × ${formatRupiah(item.product.price)}", color = InkSoft, style = MaterialTheme.typography.labelSmall)
                                if (item.note.isNotBlank()) Text("Catatan: ${item.note}", color = GreenDeep, style = MaterialTheme.typography.labelSmall)
                            }
                            Text(formatRupiah(item.product.price * item.quantity), color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    HorizontalDivider(color = LineSoft)
                    Spacer(Modifier.height(6.dp))
                    MoneyRow("Subtotal", subtotal)
                    if (discount > 0) MoneyRow("Diskon", -discount)
                    if (tax > 0) MoneyRow("Pajak", tax)
                }
            }

            // Contextual Service Card 1: Customer Info
            LuxuryCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    IconSquircle(icon = Icons.Filled.Person, size = 32.dp, iconSize = 16.dp, cornerRadius = 10.dp)
                    Text("Informasi Pelanggan", style = MaterialTheme.typography.titleSmall, color = Ink, fontWeight = FontWeight.Bold)
                }
                if (knownCustomers.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        knownCustomers.forEach { customer ->
                            val selected = customer.phone.isNotBlank() && customer.phone == customerPhone
                            Box(
                                modifier = Modifier
                                    .background(if (selected) GreenSoft else Bg, RoundedCornerShape(50))
                                    .border(1.dp, if (selected) GreenDeep else LineSoft, RoundedCornerShape(50))
                                    .clickable {
                                        customerName = customer.name
                                        customerPhone = customer.phone
                                        customerEmail = customer.email
                                    }
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    customer.name,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) GreenDeep else Ink,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = customerName,
                    onValueChange = { customerName = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Nama pelanggan *") },
                    singleLine = true,
                    shape = RoundedCornerShape(13.dp)
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = customerPhone,
                    onValueChange = { customerPhone = it.filter { c -> c.isDigit() || c == '+' || c == '-' || c == ' ' }.take(20) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Nomor WhatsApp (opsional)") },
                    singleLine = true,
                    shape = RoundedCornerShape(13.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = customerEmail,
                    onValueChange = { customerEmail = it.take(80) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Email (opsional)") },
                    singleLine = true,
                    shape = RoundedCornerShape(13.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email)
                )
            }

            // Contextual Service Card 1B: Schedule, Client Color Tag & Google Maps Link
            LuxuryCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
                Text("Jadwal, Warna Klien & Lokasi", style = MaterialTheme.typography.titleSmall, color = Ink, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = scheduleDateText,
                        onValueChange = { scheduleDateText = it.take(10) },
                        modifier = Modifier.weight(1.3f),
                        label = { Text("Tanggal (dd/MM/yyyy)") },
                        singleLine = true,
                        shape = RoundedCornerShape(13.dp)
                    )
                    OutlinedTextField(
                        value = scheduleTimeText,
                        onValueChange = { scheduleTimeText = it.take(5) },
                        modifier = Modifier.weight(0.9f),
                        label = { Text("Jam") },
                        singleLine = true,
                        shape = RoundedCornerShape(13.dp)
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text("Label Warna Kalender", style = MaterialTheme.typography.labelSmall, color = InkSoft, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                val colorOptions = listOf(
                    Triple("Pelanggan Baru", 0xFFEAB308L, Color(0xFFEAB308)),
                    Triple("Repeat Order", 0xFF2563EBL, Color(0xFF2563EB)),
                    Triple("VIP", 0xFF2F7D32L, Color(0xFF2F7D32)),
                    Triple("Urgent", 0xFFDC2626L, Color(0xFFDC2626))
                )
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    colorOptions.forEach { (label, hex, composeColor) ->
                        val active = selectedColorHex == hex
                        Row(
                            modifier = Modifier
                                .background(if (active) composeColor.copy(alpha = 0.16f) else Bg, RoundedCornerShape(50))
                                .border(1.5.dp, if (active) composeColor else LineSoft, RoundedCornerShape(50))
                                .clickable {
                                    selectedColorHex = hex
                                    selectedColorLabel = label
                                }
                                .padding(horizontal = 11.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(Modifier.size(9.dp).background(composeColor, RoundedCornerShape(50)))
                            Text(label, fontSize = 11.sp, fontWeight = if (active) FontWeight.Bold else FontWeight.Medium, color = Ink)
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = locationMapUrl,
                    onValueChange = { locationMapUrl = it.take(300) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Link Google Maps / Alamat (opsional)") },
                    placeholder = { Text("https://maps.google.com/...") },
                    singleLine = true,
                    shape = RoundedCornerShape(13.dp)
                )
            }

            // Contextual Service Card 2: Payment Scheme
            LuxuryCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Skema Pembayaran", style = MaterialTheme.typography.titleSmall, color = Ink, fontWeight = FontWeight.Bold)
                    SoftPillBadge(
                        text = if (remainingBalance > 0) "Sisa ${formatRupiah(remainingBalance)}" else "Lunas",
                        backgroundColor = if (remainingBalance > 0) AmberSoft else GreenSoft,
                        contentColor = if (remainingBalance > 0) Amber else GreenDeep
                    )
                }
                Spacer(Modifier.height(10.dp))
                SegmentedGradientBar(
                    options = listOf("Bayar Nanti", "DP / Cicilan", "Lunas"),
                    selected = paymentScheme,
                    onSelect = { scheme ->
                        paymentScheme = scheme
                        when (scheme) {
                            "Bayar Nanti" -> dpText = "0"
                            "Lunas" -> dpText = total.toString()
                            else -> if (dpText == "0" || dpText == total.toString()) dpText = ""
                        }
                    }
                )
                if (paymentScheme == "DP / Cicilan") {
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = dpText,
                        onValueChange = { dpText = it.filter(Char::isDigit).take(10) },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Nominal DP diterima (Rp)") },
                        singleLine = true,
                        shape = RoundedCornerShape(13.dp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                }
            }

            // Unified Payment Method Card (shown whenever payment > 0)
            if (needsPayment) {
                LuxuryCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
                    Text(
                        if (paymentScheme == "Lunas") "Metode Pembayaran" else "Metode Pembayaran DP",
                        style = MaterialTheme.typography.titleSmall,
                        color = Ink,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(10.dp))
                    SegmentedGradientBar(
                        options = PaymentMethod.entries.map { it.label },
                        selected = method.label,
                        onSelect = { selectedLabel ->
                            method = PaymentMethod.entries.firstOrNull { it.label == selectedLabel } ?: PaymentMethod.CASH
                        }
                    )
                    Spacer(Modifier.height(12.dp))
                    if (method == PaymentMethod.CASH) {
                        OutlinedTextField(
                            value = cashText,
                            onValueChange = { cashText = it.filter(Char::isDigit).take(10) },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Uang diterima (Rp)") },
                            singleLine = true,
                            shape = RoundedCornerShape(13.dp),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                        )
                        if (cashReceived != null && cashReceived >= (dpAmount ?: 0)) {
                            Spacer(Modifier.height(8.dp))
                            MoneyRow("Kembalian", cashReceived - (dpAmount ?: 0))
                        }
                    } else if (method == PaymentMethod.TRANSFER) {
                        val instructions = if (bankAccount.isConfigured) {
                            "Transfer ke ${bankAccount.bankName} · ${bankAccount.accountNumber} a.n. ${bankAccount.accountHolder}."
                        } else {
                            "Rekening belum diatur. Atur rekening di Pengaturan sebelum menerima transfer."
                        }
                        Text(instructions, style = MaterialTheme.typography.bodySmall, color = InkSoft)
                        Spacer(Modifier.height(4.dp))
                        Text("Konfirmasi non-tunai memerlukan PIN pemilik.", style = MaterialTheme.typography.labelSmall, color = GreenDeep)
                    } else {
                        if (qrisReady && dpAmount != null && dpAmount > 0) {
                            DynamicQrisPaymentCard(
                                staticQris = staticQris,
                                amount = dpAmount,
                                amountLabel = if (paymentScheme == "Lunas") "Total Tagihan" else "Nominal DP"
                            )
                        } else {
                            val qrisMessage = when {
                                QrisConverter.isDemoSample(staticQris) -> "QRIS demo hanya untuk pratinjau."
                                staticQris.isBlank() -> "Atur QRIS merchant asli di Pengaturan."
                                !qrisReady -> "QRIS tidak valid: " + (qrisValidation.errors.firstOrNull() ?: "periksa checksum")
                                else -> "Masukkan nominal pembayaran yang valid."
                            }
                            Text(qrisMessage, style = MaterialTheme.typography.bodySmall, color = Danger)
                        }
                    }

                    if (method == PaymentMethod.QRIS || method == PaymentMethod.TRANSFER) {
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isNotificationAccessGranted) GreenSoft else Color(0xFFFFF4E5))
                                .border(1.dp, if (isNotificationAccessGranted) Green else Color(0xFFFFB74D), RoundedCornerShape(12.dp))
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (isNotificationAccessGranted) Icons.Filled.NotificationsActive else Icons.Filled.Warning,
                                contentDescription = null,
                                tint = if (isNotificationAccessGranted) GreenDeep else Color(0xFFE65100),
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    if (isNotificationAccessGranted) "Deteksi Notifikasi Aktif" else "Izin Notifikasi Belum Aktif",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isNotificationAccessGranted) GreenDeep else Color(0xFFE65100)
                                )
                                Text(
                                    if (isNotificationAccessGranted) "Notifikasi nominal cocok akan muncul otomatis untuk dikonfirmasi."
                                    else "Aktifkan akses notifikasi agar pembayaran QRIS/transfer terdeteksi.",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontSize = 11.sp,
                                    color = InkSoft
                                )
                            }
                            if (!isNotificationAccessGranted) {
                                Spacer(Modifier.width(6.dp))
                                Button(
                                    onClick = { showNotificationNoticeDialog = true },
                                    colors = ButtonDefaults.buttonColors(containerColor = GreenDeep),
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text("Aktifkan", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        pendingVerifiedEvent?.let { matched ->
                            Spacer(Modifier.height(10.dp))
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(GreenSoft)
                                    .border(1.5.dp, Green, RoundedCornerShape(12.dp))
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = GreenDeep, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        "Terdeteksi ${matched.bankName} · ${formatRupiah(matched.amount)}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = GreenDeep
                                    )
                                }
                                Text(
                                    matched.rawText.ifBlank { matched.rawTitle },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkSoft,
                                    maxLines = 2
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = { createInvoice(verifiedNonCash = true) },
                                        enabled = canCreate,
                                        colors = ButtonDefaults.buttonColors(containerColor = GreenDeep),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Konfirmasi & Terbitkan", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                    TextButton(onClick = { pendingVerifiedEvent = null }) {
                                        Text("Abaikan", color = InkSoft, fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Optional Note
            LuxuryCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
                Text("Catatan Invoice (Opsional)", style = MaterialTheme.typography.titleSmall, color = Ink, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = invoiceNote,
                    onValueChange = { invoiceNote = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Catatan pengerjaan / jadwal ambil") },
                    minLines = 2,
                    maxLines = 3,
                    shape = RoundedCornerShape(13.dp)
                )
            }

            errorMessage?.let { Text(it, color = Danger, style = MaterialTheme.typography.bodySmall) }
        }

        // Sticky Gradient CTA Dock
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(10.dp, RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp), ambientColor = Color(0x18101828))
                .background(Color.White)
                .border(1.dp, LineSoft)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(if (needsPayment) "Dibayar sekarang" else "Sisa tagihan", color = InkSoft, style = MaterialTheme.typography.bodySmall)
                Text(
                    formatRupiah(if (needsPayment) (dpAmount ?: 0) else total),
                    color = if (needsPayment) GreenDeep else Amber,
                    fontWeight = FontWeight.ExtraBold
                )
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
                enabled = canCreate,
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) {
                val ctaLabel = when {
                    isSaving -> "Menyimpan invoice…"
                    paymentScheme == "Lunas" -> "Terbitkan Invoice Lunas"
                    needsPayment -> "Terbitkan Invoice & Catat DP"
                    else -> "Terbitkan Invoice"
                }
                Text(ctaLabel, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, color = Color.White)
            }
        }
    }
}

@Composable
private fun MoneyRow(label: String, amount: Int) {
    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = InkSoft, style = MaterialTheme.typography.bodySmall)
        Text(formatRupiah(amount), color = Ink, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
    }
}
