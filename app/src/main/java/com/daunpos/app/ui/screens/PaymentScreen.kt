package com.daunpos.app.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.QrCode
import androidx.compose.material.icons.filled.TableRestaurant
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import com.daunpos.app.ui.components.DaunPOSButton as Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.daunpos.app.DaunPOSViewModel
import com.daunpos.app.data.BankAccountSettings
import com.daunpos.app.data.BusinessCategory
import com.daunpos.app.data.PaymentCompletionPolicy
import com.daunpos.app.data.PinPolicy
import com.daunpos.app.data.PaymentMethod
import com.daunpos.app.data.formatRupiah
import com.daunpos.app.data.formatDurationMinutes
import com.daunpos.app.data.qris.QrisConverter
import com.daunpos.app.notification.BankNotificationEvent
import com.daunpos.app.notification.PaymentNotificationBridge
import com.daunpos.app.ui.components.DynamicQrisPaymentCard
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
import com.daunpos.app.ui.theme.isExpandedTablet
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun PaymentScreen(
    vm: DaunPOSViewModel,
    onBack: () -> Unit,
    onSuccess: (String) -> Unit
) {
    val storeProfile by vm.storeProfile.collectAsState()
    if (storeProfile.businessCategory == BusinessCategory.SERVICE) {
        ServicePaymentScreen(vm = vm, onBack = onBack, onSuccess = onSuccess)
        return
    }

    val config = LocalConfiguration.current
    val isTablet = config.isExpandedTablet
    val compactPhone = config.screenWidthDp <= 360

    val cart by vm.cart.collectAsState()
    val tableNumber by vm.selectedTable.collectAsState()
    val compactDestination = if (compactPhone) {
        when (tableNumber) {
            "Pelanggan Umum" -> "Umum"
            "Online / Kurir" -> "Online"
            else -> tableNumber
        }
    } else tableNumber
    val total = vm.cartTotal
    val subtotal = vm.cartSubtotal
    val tax = vm.cartTax
    val discount by vm.discount.collectAsState()
    val effectiveDiscount = remember(discount, subtotal) { vm.cartDiscount }
    val receiptSettings by vm.receiptSettings.collectAsState()
    val bankAccount by vm.bankAccountSettings.collectAsState()
    val allTransactions by vm.transactions.collectAsState()
    val allServiceInvoices by vm.serviceInvoices.collectAsState()
    val knownCustomers = remember(allTransactions, allServiceInvoices) {
        com.daunpos.app.data.ReportAnalytics.customerInsights(allTransactions, allServiceInvoices).take(6)
    }

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var method by remember { mutableStateOf(PaymentMethod.CASH) }
    var cashInput by remember { mutableStateOf("") }
    var customerName by remember { mutableStateOf("") }
    var customerPhone by remember { mutableStateOf("") }
    var customerEmail by remember { mutableStateOf("") }
    val cashReceived = cashInput.toIntOrNull() ?: 0
    val change = cashReceived - total

    // Prevent double submission
    var isSubmitting by remember { mutableStateOf(false) }

    // QRIS countdown is informational only; it never marks a payment as successful.
    var qrisCountdown by remember { mutableIntStateOf(300) }

    // Notification events are candidates only. A cashier must confirm the incoming transfer.
    val invoiceOpenedTimestamp = remember { System.currentTimeMillis() }
    var pendingVerifiedEvent by remember { mutableStateOf<com.daunpos.app.notification.BankNotificationEvent?>(null) }
    var isNotificationAccessGranted by remember {
        mutableStateOf(PaymentNotificationBridge.isNotificationAccessGranted(context))
    }
    var autoVerifiedMessage by remember { mutableStateOf<String?>(null) }
    var checkoutError by remember { mutableStateOf<String?>(null) }
    var showManualVerificationDialog by remember { mutableStateOf(false) }
    var supervisorPin by remember { mutableStateOf("") }
    var manualVerifying by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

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
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(method) {
        if (method == PaymentMethod.QRIS) {
            while (qrisCountdown > 0) {
                delay(1000)
                qrisCountdown--
            }
        }
    }

    fun submitCheckout(verifiedPaymentEvent: Boolean = false) {
        if (isSubmitting) return
        if (method == PaymentMethod.TRANSFER && !bankAccount.isConfigured) {
            checkoutError = "Atur rekening bank di Pengaturan sebelum menerima transfer."
            return
        }
        val cash = if (method == PaymentMethod.CASH) cashReceived else null
        if (!PaymentCompletionPolicy.canComplete(method, total, cash, verifiedPaymentEvent)) {
            checkoutError = when (method) {
                PaymentMethod.CASH -> "Uang diterima belum mencukupi total pembayaran."
                PaymentMethod.QRIS, PaymentMethod.TRANSFER -> "Pembayaran belum diverifikasi oleh kasir."
            }
            return
        }

        checkoutError = null
        isSubmitting = true
        vm.checkout(
            paymentMethod = method,
            cashReceived = cash,
            tableNumber = tableNumber,
            verifiedPaymentEvent = verifiedPaymentEvent,
            customerName = customerName,
            customerPhone = customerPhone,
            customerEmail = customerEmail,
            onSuccess = { id ->
                pendingVerifiedEvent?.let { PaymentNotificationBridge.markConsumed(it.id) }
                isSubmitting = false
                onSuccess(id)
            },
            onError = { message ->
                isSubmitting = false
                checkoutError = message
            }
        )
    }

    fun confirmVerifiedPayment() {
        val event = pendingVerifiedEvent ?: return
        if (isSubmitting) return
        if (event.amount != total) {
            checkoutError = "Nominal notifikasi tidak lagi sama dengan total keranjang. Periksa ulang pembayaran."
            pendingVerifiedEvent = null
            return
        }
        submitCheckout(verifiedPaymentEvent = true)
    }

    fun confirmManualPayment() {
        if (manualVerifying || isSubmitting) return
        if (!PinPolicy.isAcceptableNewPin(supervisorPin)) {
            checkoutError = "Masukkan PIN pemilik (4–6 digit) yang valid."
            return
        }

        manualVerifying = true
        scope.launch {
            val ownerConfirmed = vm.verifyOwnerPin(supervisorPin)
            manualVerifying = false
            if (ownerConfirmed) {
                pendingVerifiedEvent?.takeIf { it.amount == total }?.let {
                    PaymentNotificationBridge.markConsumed(it.id)
                }
                pendingVerifiedEvent = null
                autoVerifiedMessage = null
                supervisorPin = ""
                showManualVerificationDialog = false
                submitCheckout(verifiedPaymentEvent = true)
            } else {
                checkoutError = "PIN pemilik tidak valid. Pembayaran belum disimpan."
            }
        }
    }

    fun dismissVerifiedPayment() {
        pendingVerifiedEvent = null
        autoVerifiedMessage = null
    }

    // Deteksi pembayaran via Android Notification Listener Service
    // Dilindungi: (a) jendela waktu aktif, (b) penandaan konsumsi unik notifikasi, dan (c) konfirmasi kasir
    LaunchedEffect(method, total) {
        if (method == PaymentMethod.QRIS || method == PaymentMethod.TRANSFER) {
            val windowStart = invoiceOpenedTimestamp - 60_000L
            // Cek dulu buffer notifikasi terbaru agar tidak terjadi race condition jika bayar sebelum tab dibuka
            if (pendingVerifiedEvent == null && !isSubmitting) {
                PaymentNotificationBridge.findRecentMatchingPayment(total, windowStart)?.let { matched ->
                    pendingVerifiedEvent = matched
                    autoVerifiedMessage = "✓ Notifikasi ${matched.bankName}: ${formatRupiah(matched.amount)} terdeteksi!"
                }
            }
            PaymentNotificationBridge.incomingPayments.collect { event ->
                val isRecent = event.timestamp >= windowStart
                val isNotConsumed = !PaymentNotificationBridge.isConsumed(event.id)
                if (isRecent && isNotConsumed && !isSubmitting) {
                    if (event.amount == total) {
                        pendingVerifiedEvent = event
                        autoVerifiedMessage = "✓ Notifikasi ${event.bankName}: ${formatRupiah(event.amount)} terdeteksi!"
                    } else if (pendingVerifiedEvent == null) {
                        autoVerifiedMessage = "Info: Notifikasi ${event.bankName} ${formatRupiah(event.amount)} masuk (berbeda dengan tagihan ${formatRupiah(total)})."
                    }
                }
            }
        }
    }

    if (showManualVerificationDialog) {
        AlertDialog(
            onDismissRequest = {
                if (!manualVerifying) {
                    showManualVerificationDialog = false
                    supervisorPin = ""
                }
            },
            title = { Text("Verifikasi Pembayaran Manual") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Pastikan dana benar-benar masuk pada mutasi aplikasi bank resmi. Jangan gunakan tangkapan layar pelanggan sebagai bukti. Otorisasi PIN pemilik diperlukan untuk mencatat pembayaran.",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSoft
                    )
                    OutlinedTextField(
                        value = supervisorPin,
                        onValueChange = { value ->
                            if (value.length <= 6 && value.all(Char::isDigit)) supervisorPin = value
                        },
                        label = { Text("PIN pemilik (4–6 digit)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    checkoutError?.let { Text(it, color = Danger, style = MaterialTheme.typography.bodySmall) }
                }
            },
            confirmButton = {
                Button(
                    onClick = { confirmManualPayment() },
                    enabled = !manualVerifying && PinPolicy.isAcceptableNewPin(supervisorPin),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = GreenDeep,
                        disabledContainerColor = GreenSoft,
                        disabledContentColor = InkSoft
                    )
                ) {
                    if (manualVerifying) CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White)
                    else Text("Verifikasi dan Simpan")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showManualVerificationDialog = false
                        supervisorPin = ""
                    },
                    enabled = !manualVerifying
                ) {
                    Text("Batal", color = InkSoft)
                }
            }
        )
    }

    // Guard: Jika keranjang kosong
    if (cart.isEmpty()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Bg)
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White)
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali", tint = Ink)
                }
                Text("Pembayaran", style = MaterialTheme.typography.titleLarge, color = Ink, fontWeight = FontWeight.Bold)
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("🛒", fontSize = 54.sp)
                    Spacer(Modifier.height(14.dp))
                    Text("Keranjang Masih Kosong", style = MaterialTheme.typography.titleLarge, color = Ink, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Silakan pilih menu pesanan terlebih dahulu sebelum masuk ke proses bayar.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = InkSoft,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(20.dp))
                    Button(
                        onClick = onBack,
                        colors = ButtonDefaults.buttonColors(containerColor = Green, contentColor = Color.White),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Kembali ke Kasir", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Bg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        // Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.White)
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali", tint = Ink)
            }
            Text(if (compactPhone) "Bayar" else "Pembayaran", style = MaterialTheme.typography.titleLarge, color = Ink, fontWeight = FontWeight.Bold, maxLines = 1)
            Spacer(Modifier.weight(1f))
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(GreenSoft)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Filled.TableRestaurant, contentDescription = null, tint = GreenDeep, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(compactDestination, style = MaterialTheme.typography.labelMedium, color = GreenDeep, fontWeight = FontWeight.Bold, maxLines = 1)
            }
            Spacer(Modifier.width(if (compactPhone) 4.dp else 16.dp))
        }

        if (isTablet) {
            // Tablet Landscape Dual-Pane (Compact 1-screen fit)
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Left: Order Summary & Bill
                Box(
                    modifier = Modifier
                        .weight(0.42f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color.White)
                        .border(1.dp, Line, RoundedCornerShape(18.dp))
                        .padding(16.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            // Total Tagihan Header
                            com.daunpos.app.ui.components.HeroFinancialCard(
                                modifier = Modifier.fillMaxWidth(),
                                cornerRadius = 16.dp,
                                contentPadding = PaddingValues(14.dp)
                            ) {
                                Column {
                                    Text("Total Tagihan", style = MaterialTheme.typography.bodySmall, color = Color(0xFFD8F1D2))
                                    Text(
                                        formatRupiah(total),
                                        style = MaterialTheme.typography.headlineLarge,
                                        color = Color.White,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }

                            Spacer(Modifier.height(14.dp))

                            Text("Rincian Pesanan", style = MaterialTheme.typography.titleMedium, color = Ink, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(10.dp))

                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                cart.forEach { item ->
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Row(Modifier.fillMaxWidth()) {
                                            Text(
                                                "${item.quantity} ${item.product.unitLabel} · ${item.product.name}",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = Ink,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Text(
                                                formatRupiah(item.product.price * item.quantity),
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = Ink,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                        if (item.product.durationMinutes > 0) {
                                            Text(
                                                "Durasi: ${formatDurationMinutes(item.product.durationMinutes)} per item · total ${formatDurationMinutes(item.product.durationMinutes * item.quantity)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = InkSoft
                                            )
                                        }
                                        if (item.product.description.isNotBlank()) {
                                            Text(
                                                "Detail: ${item.product.description}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = InkSoft
                                            )
                                        }
                                        if (item.note.isNotBlank()) {
                                            Text(
                                                "Catatan: ${item.note}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = GreenDeep
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Breakdown footer
                        Column(Modifier.padding(top = 16.dp)) {
                            Box(Modifier.fillMaxWidth().height(1.dp).background(Line))
                            Spacer(Modifier.height(10.dp))
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Subtotal", style = MaterialTheme.typography.bodyMedium, color = InkSoft)
                                Text(formatRupiah(subtotal), style = MaterialTheme.typography.bodyMedium, color = Ink)
                            }
                            if (effectiveDiscount > 0) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Diskon", style = MaterialTheme.typography.bodyMedium, color = Danger)
                                    Text("-" + formatRupiah(effectiveDiscount), style = MaterialTheme.typography.bodyMedium, color = Danger)
                                }
                            }
                            if (tax > 0) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Pajak (${receiptSettings.taxPercentage}%)", style = MaterialTheme.typography.bodyMedium, color = InkSoft)
                                    Text(formatRupiah(tax), style = MaterialTheme.typography.bodyMedium, color = Ink)
                                }
                            }
                        }
                    }
                }

                // Right: Payment Methods & Actions
                Box(
                    modifier = Modifier
                        .weight(0.58f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color.White)
                        .border(1.dp, Line, RoundedCornerShape(18.dp))
                        .padding(16.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CheckoutCustomerCard(
                            customerName = customerName,
                            onNameChange = { customerName = it },
                            customerPhone = customerPhone,
                            onPhoneChange = { customerPhone = it },
                            customerEmail = customerEmail,
                            onEmailChange = { customerEmail = it },
                            knownCustomers = knownCustomers
                        )
                        PaymentOptionsContent(
                            vm = vm,
                            isTablet = true,
                            bankAccount = bankAccount,
                            method = method,
                            onSelectMethod = { method = it },
                            total = total,
                            cashInput = cashInput,
                            onChangeCashInput = { cashInput = it },
                            change = change,
                            qrisCountdown = qrisCountdown,
                            isNotificationAccessGranted = isNotificationAccessGranted,
                            pendingVerifiedEvent = pendingVerifiedEvent,
                            onOpenNotificationSettings = {
                                PaymentNotificationBridge.openNotificationSettings(context)
                            },
                            onConfirmVerifiedPayment = { confirmVerifiedPayment() },
                            onDismissVerifiedPayment = { dismissVerifiedPayment() },
                            autoVerifiedMessage = autoVerifiedMessage,
                            checkoutError = checkoutError,
                            onManualVerify = {
                                if (method == PaymentMethod.TRANSFER && !bankAccount.isConfigured) {
                                    checkoutError = "Atur rekening bank di Pengaturan sebelum menerima transfer."
                                } else {
                                    checkoutError = null
                                    showManualVerificationDialog = true
                                }
                            },
                            onSubmit = { submitCheckout() }
                        )
                    }
                }
            }
        } else {
            // Phone Layout
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Unified Hero Total Card
                com.daunpos.app.ui.components.HeroFinancialCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 22.dp
                ) {
                    Text("Total Tagihan · $tableNumber", style = MaterialTheme.typography.bodySmall, color = Color(0xFFD8F1D2))
                    Spacer(Modifier.height(4.dp))
                    Text(
                        formatRupiah(total),
                        style = MaterialTheme.typography.displayMedium,
                        fontSize = 30.sp,
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                // Compact order summary
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color.White)
                        .border(1.dp, Line, RoundedCornerShape(18.dp))
                        .padding(16.dp)
                ) {
                    Column {
                        Text("Rincian Pesanan · $tableNumber", style = MaterialTheme.typography.titleMedium, color = Ink, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(8.dp))
                        cart.forEach { item ->
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Row(Modifier.fillMaxWidth()) {
                                    Text(
                                        "${item.quantity} ${item.product.unitLabel} · ${item.product.name}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Ink,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        formatRupiah(item.product.price * item.quantity),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Ink,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                if (item.product.durationMinutes > 0) {
                                    Text(
                                        "Durasi: ${formatDurationMinutes(item.product.durationMinutes)} per item · total ${formatDurationMinutes(item.product.durationMinutes * item.quantity)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = InkSoft
                                    )
                                }
                                if (item.product.description.isNotBlank()) {
                                    Text(
                                        "Detail: ${item.product.description}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = InkSoft
                                    )
                                }
                                if (item.note.isNotBlank()) {
                                    Text(
                                        "Catatan: ${item.note}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = GreenDeep
                                    )
                                }
                            }
                        }
                    }
                }

                CheckoutCustomerCard(
                    customerName = customerName,
                    onNameChange = { customerName = it },
                    customerPhone = customerPhone,
                    onPhoneChange = { customerPhone = it },
                    customerEmail = customerEmail,
                    onEmailChange = { customerEmail = it },
                    knownCustomers = knownCustomers
                )

                PaymentOptionsContent(
                    vm = vm,
                    isTablet = isTablet,
                    bankAccount = bankAccount,
                    method = method,
                    onSelectMethod = { method = it },
                    total = total,
                    cashInput = cashInput,
                    onChangeCashInput = { cashInput = it },
                    change = change,
                    qrisCountdown = qrisCountdown,
                    isNotificationAccessGranted = isNotificationAccessGranted,
                    pendingVerifiedEvent = pendingVerifiedEvent,
                    onOpenNotificationSettings = {
                        PaymentNotificationBridge.openNotificationSettings(context)
                    },
                    onConfirmVerifiedPayment = { confirmVerifiedPayment() },
                    onDismissVerifiedPayment = { dismissVerifiedPayment() },
                    autoVerifiedMessage = autoVerifiedMessage,
                    checkoutError = checkoutError,
                    onManualVerify = {
                        if (method == PaymentMethod.TRANSFER && !bankAccount.isConfigured) {
                            checkoutError = "Atur rekening bank di Pengaturan sebelum menerima transfer."
                        } else {
                            checkoutError = null
                            showManualVerificationDialog = true
                        }
                    },
                    onSubmit = { submitCheckout() }
                )
            }
        }
    }
}

@Composable
private fun CheckoutCustomerCard(
    customerName: String,
    onNameChange: (String) -> Unit,
    customerPhone: String,
    onPhoneChange: (String) -> Unit,
    customerEmail: String,
    onEmailChange: (String) -> Unit,
    knownCustomers: List<com.daunpos.app.data.CustomerInsightRow>
) {
    var expanded by remember { mutableStateOf(false) }
    val hasCustomerData = customerName.isNotBlank() || customerPhone.isNotBlank() || customerEmail.isNotBlank()
    val summaryText = buildList {
        if (customerName.isNotBlank()) add(customerName)
        if (customerPhone.isNotBlank()) add(customerPhone)
        if (customerEmail.isNotBlank()) add(customerEmail)
    }.joinToString(" · ")

    com.daunpos.app.ui.components.LuxuryCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = !expanded },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            com.daunpos.app.ui.components.IconSquircle(
                icon = Icons.Filled.Person,
                size = 30.dp,
                iconSize = 15.dp,
                cornerRadius = 9.dp
            )
            Column(Modifier.weight(1f)) {
                Text("Data Pelanggan", style = MaterialTheme.typography.titleSmall, color = Ink, fontWeight = FontWeight.Bold)
                Text(
                    if (hasCustomerData) summaryText else "Opsional · kirim struk PDF ke WhatsApp / Email",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (hasCustomerData) GreenDeep else InkSoft,
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(if (expanded) Color(0xFFF1F4F1) else GreenSoft)
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Text(
                    text = if (expanded) "Tutup" else if (hasCustomerData) "Ubah" else "+ Tambah",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (expanded) InkSoft else GreenDeep,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        androidx.compose.animation.AnimatedVisibility(visible = expanded) {
            Column {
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
                                    .clip(RoundedCornerShape(50))
                                    .background(if (selected) GreenSoft else Bg)
                                    .border(1.dp, if (selected) Green else Line, RoundedCornerShape(50))
                                    .clickable {
                                        onNameChange(customer.name)
                                        onPhoneChange(customer.phone)
                                        onEmailChange(customer.email)
                                    }
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = customer.name,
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
                    onValueChange = { onNameChange(it.take(60)) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Nama pelanggan (opsional)") },
                    singleLine = true,
                    shape = RoundedCornerShape(13.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Green,
                        unfocusedBorderColor = Line,
                        focusedLabelColor = GreenDeep,
                        cursorColor = GreenDeep
                    )
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = customerPhone,
                    onValueChange = { onPhoneChange(it.filter { c -> c.isDigit() || c == '+' || c == '-' || c == ' ' }.take(20)) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("No. WhatsApp (opsional)") },
                    placeholder = { Text("Contoh: 081234567890") },
                    singleLine = true,
                    shape = RoundedCornerShape(13.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Green,
                        unfocusedBorderColor = Line,
                        focusedLabelColor = GreenDeep,
                        cursorColor = GreenDeep
                    )
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = customerEmail,
                    onValueChange = { onEmailChange(it.take(80)) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Email (opsional)") },
                    singleLine = true,
                    shape = RoundedCornerShape(13.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Green,
                        unfocusedBorderColor = Line,
                        focusedLabelColor = GreenDeep,
                        cursorColor = GreenDeep
                    )
                )
            }
        }
    }
}

@Composable
private fun PaymentOptionsContent(
    vm: DaunPOSViewModel,
    isTablet: Boolean = false,
    bankAccount: BankAccountSettings,
    method: PaymentMethod,
    onSelectMethod: (PaymentMethod) -> Unit,
    total: Int,
    cashInput: String,
    onChangeCashInput: (String) -> Unit,
    change: Int,
    qrisCountdown: Int,
    isNotificationAccessGranted: Boolean,
    pendingVerifiedEvent: BankNotificationEvent?,
    onOpenNotificationSettings: () -> Unit,
    onConfirmVerifiedPayment: () -> Unit,
    onDismissVerifiedPayment: () -> Unit,
    autoVerifiedMessage: String?,
    checkoutError: String?,
    onManualVerify: () -> Unit,
    onSubmit: () -> Unit
) {
    val context = LocalContext.current
    val bluetooth by vm.bluetoothState.collectAsState()
    val staticQris by vm.staticQris.collectAsState()
    val isServiceConnected by PaymentNotificationBridge.isServiceConnected.collectAsState()
    val qrisValidation = remember(staticQris) { QrisConverter.validateQris(staticQris) }
    val qrisReady = staticQris.isNotBlank() && qrisValidation.isValid && !QrisConverter.isDemoSample(staticQris)
    var showTutorialDialog by remember { mutableStateOf(false) }
    var showNotificationNoticeDialog by remember { mutableStateOf(false) }
    var qrisScanFeedback by remember { mutableStateOf<String?>(null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            if (vm.isAreaProtected(com.daunpos.app.data.security.ProtectedArea.PAYMENT_FINANCE)) {
                qrisScanFeedback = "Pengaturan QRIS dikunci PIN Pemilik. Ubah melalui menu Pengaturan."
                return@rememberLauncherForActivityResult
            }
            val decoded = QrisConverter.decodeQrFromUri(context, uri)
            if (!decoded.isNullOrBlank()) {
                val validation = QrisConverter.validateQris(decoded)
                if (validation.isValid) {
                    vm.updateStaticQris(decoded.trim())
                    qrisScanFeedback = "QRIS valid: ${validation.merchantName} (${validation.city})"
                } else {
                    val err = validation.errors.firstOrNull() ?: "Format QRIS perlu diverifikasi"
                    qrisScanFeedback = "QRIS tidak disimpan: $err"
                }
            } else {
                qrisScanFeedback = "⚠️ QR Code tidak terdeteksi pada gambar."
            }
        }
    }

    if (showNotificationNoticeDialog) {
        NotificationNoticeDialog(
            onConfirm = {
                showNotificationNoticeDialog = false
                onOpenNotificationSettings()
            },
            onDismiss = { showNotificationNoticeDialog = false }
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(if (isTablet) 10.dp else 16.dp)) {
        Text("Metode Pembayaran", style = MaterialTheme.typography.titleMedium, color = Ink, fontWeight = FontWeight.Bold)

        checkoutError?.let { message ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFFFBEAE7))
                    .border(1.dp, Danger, RoundedCornerShape(12.dp))
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Filled.Warning, contentDescription = null, tint = Danger, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(message, style = MaterialTheme.typography.bodySmall, color = Danger, fontWeight = FontWeight.Medium)
            }
        }

        // Tabs
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PaymentMethod.values().forEach { m ->
                val active = method == m
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (active) GreenSoft else Color.White)
                        .border(1.5.dp, if (active) Green else Line, RoundedCornerShape(16.dp))
                        .clickable { onSelectMethod(m) }
                        .padding(vertical = if (isTablet) 8.dp else 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            when (m) {
                                PaymentMethod.CASH -> Icons.Filled.Payments
                                PaymentMethod.QRIS -> Icons.Filled.QrCode
                                PaymentMethod.TRANSFER -> Icons.Filled.AccountBalance
                            },
                            contentDescription = null,
                            tint = if (active) GreenDeep else InkSoft,
                            modifier = Modifier.size(if (isTablet) 20.dp else 24.dp)
                        )
                        Spacer(Modifier.height(if (isTablet) 3.dp else 6.dp))
                        Text(
                            m.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (active) GreenDeep else Ink,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }
            }
        }

        when (method) {
            PaymentMethod.CASH -> {
                OutlinedTextField(
                    value = cashInput,
                    onValueChange = { v -> onChangeCashInput(v.filter { it.isDigit() }.take(8)) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Uang diterima (Rp)") },
                    prefix = { Text("Rp ") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Green,
                        unfocusedBorderColor = Line,
                        focusedLabelColor = GreenDeep,
                        cursorColor = GreenDeep
                    )
                )

                // Quick amount buttons
                val quickAmounts = remember(total) {
                    val list = mutableListOf<Pair<String, Int>>()
                    list.add("Uang Pas" to total)
                    val next50k = (((total + 49999) / 50000) * 50000).coerceAtLeast(50000)
                    if (next50k != total && next50k > total) {
                        list.add(formatRupiah(next50k) to next50k)
                    }
                    if (total < 100000) {
                        list.add("Rp 100.000" to 100000)
                    }
                    if (total < 200000) {
                        list.add("Rp 200.000" to 200000)
                    }
                    list.distinctBy { it.second }.take(4)
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    quickAmounts.forEach { (label, amount) ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.White)
                                .border(1.dp, Line, RoundedCornerShape(12.dp))
                                .clickable { onChangeCashInput(amount.toString()) }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                label,
                                style = MaterialTheme.typography.labelSmall,
                                color = GreenDeep,
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                // Change info
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (change >= 0) GreenSoft else Color(0xFFFBEAE7))
                        .padding(16.dp)
                ) {
                    Column {
                        Text("Kembalian", style = MaterialTheme.typography.labelMedium, color = InkSoft)
                        Spacer(Modifier.height(2.dp))
                        Text(
                            if (change >= 0) formatRupiah(change) else "Uang kurang " + formatRupiah(-change),
                            style = MaterialTheme.typography.titleLarge,
                            color = if (change >= 0) GreenDeep else Danger,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            PaymentMethod.QRIS -> {
                if (!qrisReady) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(Color(0xFFFBFDFB))
                            .border(1.5.dp, Line, RoundedCornerShape(20.dp))
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFFBEAE7)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Warning,
                                    contentDescription = null,
                                    tint = Danger,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                            Text(
                                text = "QRIS Belum Siap Digunakan",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Ink
                            )
                            Text(
                                text = when {
                                    staticQris.isBlank() -> "Unggah foto QRIS merchant asli melalui menu Pengaturan."
                                    QrisConverter.isDemoSample(staticQris) -> "QRIS contoh hanya untuk simulasi dan tidak dapat menerima pembayaran."
                                    else -> "QRIS tersimpan tidak valid: " +
                                        (qrisValidation.errors.firstOrNull() ?: "periksa struktur EMVCo dan CRC16") +
                                        ". Unggah ulang foto QRIS merchant asli melalui Pengaturan."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = InkSoft,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(4.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Button(
                                    onClick = { photoPickerLauncher.launch("image/*") },
                                    colors = ButtonDefaults.buttonColors(containerColor = GreenSoft, contentColor = GreenDeep),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Filled.PhotoCamera, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Scan Foto QRIS", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }

                                OutlinedButton(
                                    onClick = { showTutorialDialog = true },
                                    shape = RoundedCornerShape(12.dp),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, Line)
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.HelpOutline, contentDescription = null, tint = InkSoft, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Panduan", color = InkSoft, fontSize = 12.sp)
                                }
                            }

                            qrisScanFeedback?.let { msg ->
                                Text(msg, fontSize = 11.sp, color = GreenDeep, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                    if (showTutorialDialog) {
                        QrisTutorialDialog(onDismiss = { showTutorialDialog = false })
                    }
                } else {
                    var qrisPrintedMessage by remember { mutableStateOf<String?>(null) }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(Color(0xFFFBFDFB))
                            .border(1.5.dp, GreenSoft, RoundedCornerShape(20.dp))
                            .padding(if (isTablet) 18.dp else 20.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            DynamicQrisPaymentCard(
                                staticQris = staticQris,
                                amount = total,
                                amountLabel = "Total tagihan",
                                isTablet = isTablet,
                                showCardContainer = false
                            )

                            // Auto-Verifikasi Bank & E-Wallet Status Banner
                            val isListenerHealthy = isNotificationAccessGranted && isServiceConnected
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isListenerHealthy) GreenSoft else Color(0xFFFFF4E5))
                                    .border(1.dp, if (isListenerHealthy) Green else Color(0xFFFFB74D), RoundedCornerShape(12.dp))
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (isListenerHealthy) Icons.Filled.NotificationsActive else Icons.Filled.Warning,
                                    contentDescription = null,
                                    tint = if (isListenerHealthy) GreenDeep else Color(0xFFE65100),
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        when {
                                            isListenerHealthy -> "Deteksi Notifikasi Aktif · Perlu Konfirmasi Kasir"
                                            isNotificationAccessGranted -> "Izin Aktif · Layanan Belum Terhubung"
                                            else -> "Izin Notifikasi Belum Aktif"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isListenerHealthy) GreenDeep else Color(0xFFE65100)
                                    )
                                    Text(
                                        when {
                                            isListenerHealthy -> "Notifikasi nominal cocok akan ditampilkan. Periksa mutasi di aplikasi bank sebelum mengonfirmasi."
                                            isNotificationAccessGranted -> "OS belum menghubungkan layanan di latar belakang. Ketuk Hubungkan untuk menyambungkan ulang."
                                            else -> "Aktifkan akses notifikasi untuk mendeteksi transaksi masuk. DaunPOS bukan payment gateway."
                                        },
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
                                } else if (!isServiceConnected) {
                                    Spacer(Modifier.width(6.dp))
                                    Button(
                                        onClick = { PaymentNotificationBridge.forceRebindService(context) },
                                        colors = ButtonDefaults.buttonColors(containerColor = GreenDeep),
                                        shape = RoundedCornerShape(8.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Text("Hubungkan", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }

                            // Feedback Banner / Konfirmasi Pembayaran Terdeteksi via Notifikasi
                            if (pendingVerifiedEvent != null) {
                                PendingNotificationConfirmationCard(
                                    event = pendingVerifiedEvent,
                                    onConfirm = onConfirmVerifiedPayment,
                                    onDismiss = onDismissVerifiedPayment
                                )
                            } else if (autoVerifiedMessage != null) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(GreenSoft)
                                        .border(1.5.dp, Green, RoundedCornerShape(12.dp))
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = GreenDeep, modifier = Modifier.size(20.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        autoVerifiedMessage,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = GreenDeep
                                    )
                                }
                            }

                            OutlinedButton(
                                onClick = onManualVerify,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                border = androidx.compose.foundation.BorderStroke(1.dp, GreenDeep)
                            ) {
                                Text("Verifikasi Manual dengan PIN Pemilik", color = GreenDeep, fontWeight = FontWeight.SemiBold)
                            }
                            Text(
                                "Notifikasi didukung: BCA, Mandiri, BRI, BNI, GoBiz, OVO, Dana, ShopeePay. Pastikan dana terlihat pada mutasi resmi.",
                                style = MaterialTheme.typography.labelSmall,
                                color = InkSoft,
                                textAlign = TextAlign.Center
                            )

                            // Tombol Cetak Struk QRIS Meja
                            OutlinedButton(
                                onClick = {
                                    if (bluetooth.connected) {
                                        vm.printQrisBill(total)
                                        qrisPrintedMessage = "Struk QRIS berhasil dikirim ke printer!"
                                    } else {
                                        qrisPrintedMessage = "Printer thermal belum terhubung! Silakan hubungkan di menu Printer."
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                border = androidx.compose.foundation.BorderStroke(1.dp, if (bluetooth.connected) Green else Line)
                            ) {
                                Icon(Icons.Filled.Print, contentDescription = null, tint = if (bluetooth.connected) GreenDeep else InkSoft, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    if (bluetooth.connected) "Cetak QR Tagihan ke Struk" else "Printer Belum Terhubung",
                                    color = if (bluetooth.connected) GreenDeep else InkSoft,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp
                                )
                            }

                            if (qrisPrintedMessage != null) {
                                Text(
                                    qrisPrintedMessage!!,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (bluetooth.connected) GreenDeep else Danger,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }

            PaymentMethod.TRANSFER -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color.White)
                        .border(1.dp, Line, RoundedCornerShape(18.dp))
                        .padding(20.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Transfer Bank", style = MaterialTheme.typography.titleMedium, color = Ink, fontWeight = FontWeight.Bold)
                        if (bankAccount.isConfigured) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(GreenSoft)
                                    .border(1.dp, Green, RoundedCornerShape(12.dp))
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text("Rekening tujuan", style = MaterialTheme.typography.labelSmall, color = InkSoft)
                                Text(bankAccount.bankName, style = MaterialTheme.typography.titleMedium, color = GreenDeep, fontWeight = FontWeight.Bold)
                                Text(
                                    bankAccount.accountNumber,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = Ink,
                                    fontWeight = FontWeight.Bold
                                )
                                Text("a.n. ${bankAccount.accountHolder}", style = MaterialTheme.typography.bodySmall, color = Ink)
                            }
                        } else {
                            Text(
                                "Rekening belum diatur. Isi di Pengaturan sebelum menerima transfer.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Danger
                            )
                        }
                        Text("Nominal transfer: " + formatRupiah(total), style = MaterialTheme.typography.bodySmall, color = GreenDeep, fontWeight = FontWeight.Bold)

                        // Auto-verifikasi transfer status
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
                                    if (isNotificationAccessGranted) "Deteksi Notifikasi Aktif · Perlu Konfirmasi Kasir" else "Izin Notifikasi Belum Aktif",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isNotificationAccessGranted) GreenDeep else Color(0xFFE65100)
                                )
                                Text(
                                    if (isNotificationAccessGranted) "Periksa mutasi sebelum konfirmasi."
                                    else "Aktifkan izin notifikasi.",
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

                        // Feedback Banner / Konfirmasi Pembayaran Terdeteksi via Notifikasi
                        if (pendingVerifiedEvent != null) {
                            PendingNotificationConfirmationCard(
                                event = pendingVerifiedEvent,
                                onConfirm = onConfirmVerifiedPayment,
                                onDismiss = onDismissVerifiedPayment
                            )
                        } else if (autoVerifiedMessage != null) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(GreenSoft)
                                    .border(1.5.dp, Green, RoundedCornerShape(12.dp))
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = GreenDeep, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    autoVerifiedMessage,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = GreenDeep
                                )
                            }
                        }

                        OutlinedButton(
                            onClick = onManualVerify,
                            enabled = bankAccount.isConfigured,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, if (bankAccount.isConfigured) GreenDeep else Line)
                        ) {
                            Text(
                                if (bankAccount.isConfigured) "Verifikasi Manual dengan PIN Pemilik" else "Atur Rekening di Pengaturan",
                                color = if (bankAccount.isConfigured) GreenDeep else InkSoft,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(4.dp))

        val isCheckoutEnabled = method == PaymentMethod.CASH && total > 0 && change >= 0

        Button(
            onClick = onSubmit,
            enabled = isCheckoutEnabled,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Green,
                contentColor = Color.White,
                disabledContainerColor = GreenSoft,
                disabledContentColor = GreenDeep
            ),
            shape = RoundedCornerShape(16.dp)
        ) {
            Text(
                when (method) {
                    PaymentMethod.CASH -> "Selesaikan Pembayaran Tunai"
                    PaymentMethod.QRIS -> "Menunggu Verifikasi QRIS"
                    PaymentMethod.TRANSFER -> "Menunggu Verifikasi Transfer"
                },
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp
            )
        }
    }
}

@Composable
private fun PendingNotificationConfirmationCard(
    event: BankNotificationEvent,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFFE8F5E9))
            .border(2.dp, Green, RoundedCornerShape(16.dp))
            .padding(14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Green),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        "Notifikasi Nominal Cocok",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = GreenDeep
                    )
                    Text(
                        "Nominal pada notifikasi cocok. Periksa mutasi di aplikasi bank sebelum konfirmasi:",
                        style = MaterialTheme.typography.bodySmall,
                        fontSize = 11.sp,
                        color = InkSoft
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.White)
                    .border(1.dp, Line, RoundedCornerShape(10.dp))
                    .padding(10.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Bank / E-Wallet:", style = MaterialTheme.typography.labelSmall, color = InkSoft)
                        Text(event.bankName, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = Ink)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Nominal Diterima:", style = MaterialTheme.typography.labelSmall, color = InkSoft)
                        Text(formatRupiah(event.amount), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = GreenDeep)
                    }
                    if (event.senderName.isNotBlank()) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Nama Pengirim:", style = MaterialTheme.typography.labelSmall, color = InkSoft)
                            Text(event.senderName, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = Ink)
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(0.38f),
                    shape = RoundedCornerShape(10.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Line)
                ) {
                    Text("Abaikan", color = InkSoft, fontSize = 12.sp)
                }

                Button(
                    onClick = onConfirm,
                    modifier = Modifier.weight(0.62f),
                    colors = ButtonDefaults.buttonColors(containerColor = Green, contentColor = Color.White),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Konfirmasi Bayar", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
fun NotificationNoticeDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFE8F5E9)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.NotificationsActive,
                    contentDescription = null,
                    tint = GreenDeep,
                    modifier = Modifier.size(28.dp)
                )
            }
        },
        title = {
            Text(
                text = "Peringatan Deteksi Pembayaran Otomatis",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                color = Ink
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "DaunPOS membaca notifikasi dari aplikasi bank/e-wallet yang didukung. Jika mode konfirmasi otomatis diaktifkan, notifikasi yang memenuhi kriteria pencocokan dapat digunakan untuk mencatat pembayaran dan menampilkan struk. Proses ini didasarkan pada isi notifikasi perangkat, bukan koneksi atau konfirmasi langsung dari bank.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Ink
                )
                Text(
                    text = "Notifikasi dapat terlambat, tidak muncul, terpotong, salah dikenali, atau memiliki nominal yang sama dengan transaksi lain. Akibatnya, pembayaran bisa salah ditandai lunas atau pembayaran yang sebenarnya masuk tidak terdeteksi.",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkSoft
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFFFFF4E5))
                        .border(1.dp, Color(0xFFFFB74D), RoundedCornerShape(10.dp))
                        .padding(10.dp)
                ) {
                    Text(
                        text = "Dengan mengaktifkan fitur ini, pemilik memahami dan menerima bahwa risiko kesalahan deteksi maupun pencatatan pembayaran ditanggung oleh pemilik usaha. Pemilik tetap bertanggung jawab memeriksa mutasi pada aplikasi bank resmi. Jika notifikasi tidak muncul, tidak cocok, atau Anda ragu, gunakan konfirmasi manual.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Ink,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Text(
                    text = "DaunPOS memproses notifikasi secara lokal dan bukan payment gateway. Akses notifikasi dapat dicabut kapan saja melalui Pengaturan Android.",
                    style = MaterialTheme.typography.labelSmall,
                    color = InkSoft
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = GreenDeep),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Saya Memahami Risiko & Buka Pengaturan", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(12.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, Line)
            ) {
                Text("Nanti Saja", color = InkSoft)
            }
        },
        shape = RoundedCornerShape(20.dp),
        containerColor = Color.White
    )
}
