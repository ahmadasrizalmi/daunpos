package com.daunpos.app.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.daunpos.app.DaunPOSViewModel
import com.daunpos.app.data.BusinessCategory
import com.daunpos.app.data.Exporter
import com.daunpos.app.data.PaymentMethod
import com.daunpos.app.data.ReportAnalytics
import com.daunpos.app.data.Transaction
import com.daunpos.app.data.formatRupiah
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
import com.daunpos.app.ui.theme.DangerSoft
import com.daunpos.app.ui.theme.GreenAccent
import com.daunpos.app.ui.theme.GreenDeep
import com.daunpos.app.ui.theme.GreenGlow
import com.daunpos.app.ui.theme.GreenMid
import com.daunpos.app.ui.theme.GreenSoft
import com.daunpos.app.ui.theme.Ink
import com.daunpos.app.ui.theme.InkSoft
import com.daunpos.app.ui.theme.LineSoft
import com.daunpos.app.ui.theme.Mint
import com.daunpos.app.ui.theme.ReceiptFontFamily
import com.daunpos.app.ui.theme.isExpandedTablet
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private val filters = listOf("Hari Ini", "Minggu Ini", "Bulan Ini")

private val categoryColors = listOf(
    Color(0xFF2F7D32),
    Color(0xFF1F7A8C),
    Color(0xFFD99121),
    Color(0xFF8E7CC3),
    Color(0xFFE76F51),
    Color(0xFF5C946E),
    Color(0xFF4C7A9D),
    Color(0xFFC29B6B)
)

@Composable
fun ReportsScreen(
    vm: DaunPOSViewModel,
    onOpenDetail: (String) -> Unit
) {
    val config = LocalConfiguration.current
    val isTablet = config.isExpandedTablet

    val transactions by vm.transactions.collectAsState()
    val serviceInvoices by vm.serviceInvoices.collectAsState()
    val storeProfile by vm.storeProfile.collectAsState()
    val isService = storeProfile.businessCategory == BusinessCategory.SERVICE
    var filter by remember { mutableStateOf("Hari Ini") }
    var useCustomRange by remember { mutableStateOf(false) }
    var showCustomRangeDialog by remember { mutableStateOf(false) }
    var customStartMillis by remember {
        mutableStateOf(
            Calendar.getInstance().apply {
                set(Calendar.DAY_OF_YEAR, 1)
                set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
            }.timeInMillis
        )
    }
    var customEndMillis by remember { mutableStateOf(System.currentTimeMillis()) }
    var exportMenu by remember { mutableStateOf(false) }
    var exportFeedback by remember { mutableStateOf<String?>(null) }
    var exportFeedbackIsError by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val nowMillis = System.currentTimeMillis()
    val periodStart = if (useCustomRange) customStartMillis else Calendar.getInstance().apply {
        when (filter) {
            "Hari Ini" -> Unit
            "Minggu Ini" -> {
                firstDayOfWeek = Calendar.MONDAY
                set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
            }
            else -> set(Calendar.DAY_OF_MONTH, 1)
        }
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis
    val periodEnd = if (useCustomRange) customEndMillis else nowMillis
    val shortDateFmt = remember { SimpleDateFormat("dd MMM yyyy", Locale("id", "ID")) }
    val activePeriodLabel = if (useCustomRange) {
        "${shortDateFmt.format(Date(periodStart))} – ${shortDateFmt.format(Date(periodEnd))}"
    } else filter

    val filtered = transactions.filter { it.dateTime in periodStart..periodEnd }
    val filteredServiceInvoices = serviceInvoices.filter { it.createdAt in periodStart..periodEnd }
    val servicePaymentsInPeriod = serviceInvoices.flatMap { it.payments }.filter { it.paidAt in periodStart..periodEnd }
    val serviceInvoiceValue = filteredServiceInvoices.sumOf { it.total.toLong() }
    val serviceOutstanding = filteredServiceInvoices.sumOf { it.balance.toLong() }
    val serviceCollected = servicePaymentsInPeriod.sumOf { it.amount.toLong() }
    val allCustomers = remember(transactions, serviceInvoices) {
        ReportAnalytics.customerInsights(transactions, serviceInvoices)
    }
    val topProducts = remember(filtered) {
        ReportAnalytics.topSellingProducts(filtered, limit = 5)
    }
    val peakHour = remember(filtered) {
        ReportAnalytics.peakHour(filtered)
    }

    val summary = remember(filtered) { ReportAnalytics.summarize(filtered) }
    val totalRevenue = summary.revenue
    val grossProfitLabel = summary.grossProfit?.let { formatRupiah(it) } ?: "Belum lengkap"
    val marginPercent = remember(totalRevenue, summary.grossProfit) {
        val gp = summary.grossProfit
        if (gp != null && totalRevenue > 0L) ((gp * 100L) / totalRevenue).toInt() else null
    }
    val txCount = summary.successfulTransactions
    val avgOrder = if (txCount > 0) totalRevenue / txCount else 0L
    val itemsSold = summary.itemsSold
    val avgItemsPerTx = if (txCount > 0) String.format(Locale("id", "ID"), "%.1f / tx", itemsSold.toDouble() / txCount) else "0 / tx"
    val itemLabel = storeProfile.businessCategory.itemLabel
    val todayLabel = remember {
        SimpleDateFormat("EEEE, dd MMM yyyy", Locale("id", "ID")).format(Date())
    }

    val pdfSaveLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { destination ->
        if (destination != null) {
            scope.launch {
                runCatching {
                    val file = withContext(Dispatchers.IO) {
                        Exporter.exportPdf(context, filtered, storeProfile.storeName, filter)
                    }
                    try {
                        withContext(Dispatchers.IO) {
                            Exporter.saveToUri(context, file, destination)
                        }
                    } finally {
                        withContext(Dispatchers.IO) { file.delete() }
                    }
                }.onSuccess {
                    exportFeedback = "PDF berhasil disimpan ke lokasi yang dipilih."
                    exportFeedbackIsError = false
                }.onFailure { error ->
                    exportFeedback = error.message ?: "PDF gagal disimpan."
                    exportFeedbackIsError = true
                }
            }
        }
    }

    val csvSaveLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { destination ->
        if (destination != null) {
            scope.launch {
                runCatching {
                    val file = withContext(Dispatchers.IO) {
                        Exporter.exportCsv(context, filtered)
                    }
                    try {
                        withContext(Dispatchers.IO) {
                            Exporter.saveToUri(context, file, destination)
                        }
                    } finally {
                        withContext(Dispatchers.IO) { file.delete() }
                    }
                }.onSuccess {
                    exportFeedback = "CSV berhasil disimpan dan dapat dibuka dengan Excel."
                    exportFeedbackIsError = false
                }.onFailure { error ->
                    exportFeedback = error.message ?: "CSV gagal disimpan."
                    exportFeedbackIsError = true
                }
            }
        }
    }

    val customersCsvSaveLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { destination ->
        if (destination != null) {
            scope.launch {
                runCatching {
                    val file = withContext(Dispatchers.IO) {
                        Exporter.exportCustomersCsv(context, allCustomers)
                    }
                    try {
                        withContext(Dispatchers.IO) {
                            Exporter.saveToUri(context, file, destination)
                        }
                    } finally {
                        withContext(Dispatchers.IO) { file.delete() }
                    }
                }.onSuccess {
                    exportFeedback = "Database pelanggan (CSV) berhasil disimpan."
                    exportFeedbackIsError = false
                }.onFailure { error ->
                    exportFeedback = error.message ?: "Database pelanggan gagal disimpan."
                    exportFeedbackIsError = true
                }
            }
        }
    }

    if (showCustomRangeDialog) {
        val inputFmt = remember { SimpleDateFormat("dd/MM/yyyy", Locale("id", "ID")) }
        var startInput by remember(customStartMillis) { mutableStateOf(inputFmt.format(Date(customStartMillis))) }
        var endInput by remember(customEndMillis) { mutableStateOf(inputFmt.format(Date(customEndMillis))) }
        var rangeErr by remember { mutableStateOf<String?>(null) }
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showCustomRangeDialog = false },
            title = { Text("Pilih Rentang Tanggal", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Tahun Ini" to 365, "90 Hari" to 90, "30 Hari" to 30).forEach { (presetLabel, daysBack) ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(GreenSoft)
                                    .border(1.dp, Mint, RoundedCornerShape(50))
                                    .clickable {
                                        val endCal = Calendar.getInstance()
                                        val startCal = Calendar.getInstance().apply {
                                            if (daysBack == 365) {
                                                set(Calendar.DAY_OF_YEAR, 1)
                                            } else {
                                                add(Calendar.DAY_OF_YEAR, -daysBack)
                                            }
                                            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
                                        }
                                        startInput = inputFmt.format(startCal.time)
                                        endInput = inputFmt.format(endCal.time)
                                        rangeErr = null
                                    }
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Text(presetLabel, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = GreenDeep)
                            }
                        }
                    }
                    androidx.compose.material3.OutlinedTextField(
                        value = startInput,
                        onValueChange = { startInput = it.take(10) },
                        label = { Text("Tanggal Mulai (dd/MM/yyyy)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    androidx.compose.material3.OutlinedTextField(
                        value = endInput,
                        onValueChange = { endInput = it.take(10) },
                        label = { Text("Tanggal Akhir (dd/MM/yyyy)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    rangeErr?.let { Text(it, color = Danger, style = MaterialTheme.typography.labelSmall) }
                }
            },
            confirmButton = {
                androidx.compose.material3.TextButton(
                    onClick = {
                        val s = runCatching { inputFmt.parse(startInput.trim())?.time }.getOrNull()
                        val eRaw = runCatching { inputFmt.parse(endInput.trim())?.time }.getOrNull()
                        if (s == null || eRaw == null) {
                            rangeErr = "Format tanggal harus dd/MM/yyyy (contoh: 01/01/2026)."
                        } else {
                            val eEnd = Calendar.getInstance().apply {
                                timeInMillis = eRaw
                                set(Calendar.HOUR_OF_DAY, 23); set(Calendar.MINUTE, 59); set(Calendar.SECOND, 59); set(Calendar.MILLISECOND, 999)
                            }.timeInMillis
                            if (s > eEnd) {
                                rangeErr = "Tanggal mulai tidak boleh lebih besar dari tanggal akhir."
                            } else {
                                customStartMillis = s
                                customEndMillis = eEnd
                                useCustomRange = true
                                showCustomRangeDialog = false
                            }
                        }
                    }
                ) { Text("Terapkan", color = GreenDeep, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { showCustomRangeDialog = false }) {
                    Text("Batal", color = InkSoft)
                }
            }
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Bg),
        contentPadding = PaddingValues(horizontal = if (isTablet) 24.dp else 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header & Export Pill
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        if (isService) "Laporan Jasa" else "Laporan Penjualan",
                        style = MaterialTheme.typography.headlineSmall,
                        color = Ink,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        if (isService) "Ringkasan invoice, pembayaran & piutang"
                        else "${storeProfile.storeName.ifBlank { "Toko Anda" }} · $todayLabel",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSoft,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Box {
                    Row(
                        modifier = Modifier
                            .shadow(3.dp, RoundedCornerShape(50), ambientColor = Color(0x14101828))
                            .clip(RoundedCornerShape(50))
                            .background(Color.White)
                            .border(1.dp, LineSoft, RoundedCornerShape(50))
                            .clickable { exportMenu = true }
                            .padding(horizontal = 14.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Filled.Download, contentDescription = "Ekspor", tint = GreenDeep, modifier = Modifier.size(16.dp))
                        Text("Ekspor", color = GreenDeep, style = MaterialTheme.typography.labelLarge, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                    }
                    DropdownMenu(
                        expanded = exportMenu,
                        onDismissRequest = { exportMenu = false }
                    ) {
                        if (!isService) {
                            DropdownMenuItem(
                                text = { Text("Simpan PDF ke perangkat") },
                                onClick = {
                                    exportMenu = false
                                    exportFeedback = null
                                    val timestamp = SimpleDateFormat("yyyyMMdd-HHmm", Locale.US).format(Date())
                                    pdfSaveLauncher.launch("DaunPOS-Laporan-$timestamp.pdf")
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Bagikan PDF") },
                                onClick = {
                                    exportMenu = false
                                    scope.launch {
                                        runCatching {
                                            val file = withContext(Dispatchers.IO) {
                                                Exporter.exportPdf(context, filtered, storeProfile.storeName, filter)
                                            }
                                            Exporter.shareFile(context, file, "application/pdf")
                                        }.onFailure { error ->
                                            exportFeedback = error.message ?: "PDF gagal dibuat."
                                            exportFeedbackIsError = true
                                        }
                                    }
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Simpan CSV Transaksi") },
                                onClick = {
                                    exportMenu = false
                                    exportFeedback = null
                                    val timestamp = SimpleDateFormat("yyyyMMdd-HHmm", Locale.US).format(Date())
                                    csvSaveLauncher.launch("DaunPOS-Laporan-$timestamp.csv")
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Bagikan CSV Transaksi") },
                                onClick = {
                                    exportMenu = false
                                    scope.launch {
                                        runCatching {
                                            val file = withContext(Dispatchers.IO) {
                                                Exporter.exportCsv(context, filtered)
                                            }
                                            Exporter.shareFile(context, file, "text/csv")
                                        }.onFailure { error ->
                                            exportFeedback = error.message ?: "CSV gagal dibuat."
                                            exportFeedbackIsError = true
                                        }
                                    }
                                }
                            )
                        }
                        DropdownMenuItem(
                            text = { Text("Simpan Database Pelanggan (CSV)") },
                            onClick = {
                                exportMenu = false
                                exportFeedback = null
                                val timestamp = SimpleDateFormat("yyyyMMdd-HHmm", Locale.US).format(Date())
                                customersCsvSaveLauncher.launch("DaunPOS-Pelanggan-$timestamp.csv")
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Bagikan Database Pelanggan (CSV)") },
                            onClick = {
                                exportMenu = false
                                scope.launch {
                                    runCatching {
                                        val file = withContext(Dispatchers.IO) {
                                            Exporter.exportCustomersCsv(context, allCustomers)
                                        }
                                        Exporter.shareFile(context, file, "text/csv")
                                    }.onFailure { error ->
                                        exportFeedback = error.message ?: "CSV pelanggan gagal dibuat."
                                        exportFeedbackIsError = true
                                    }
                                }
                            }
                        )
                    }
                }
            }
        }

        exportFeedback?.let { message ->
            item {
                SoftPillBadge(
                    text = message,
                    backgroundColor = if (exportFeedbackIsError) DangerSoft else GreenSoft,
                    contentColor = if (exportFeedbackIsError) Danger else GreenDeep
                )
            }
        }

        // Existing Segmented Gradient Period Filter + Custom Date Button
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(Modifier.weight(1f)) {
                        SegmentedGradientBar(
                            options = filters,
                            selected = if (useCustomRange) "" else filter,
                            onSelect = {
                                filter = it
                                useCustomRange = false
                            }
                        )
                    }
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (useCustomRange) GreenSoft else Color.White)
                            .border(1.5.dp, if (useCustomRange) GreenDeep else LineSoft, RoundedCornerShape(14.dp))
                            .clickable { showCustomRangeDialog = true }
                            .padding(horizontal = 11.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(Icons.Filled.CalendarMonth, contentDescription = "Custom Tanggal", tint = GreenDeep, modifier = Modifier.size(16.dp))
                        Text("Custom", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = GreenDeep)
                    }
                }
                if (useCustomRange) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White)
                            .border(1.dp, Mint, RoundedCornerShape(12.dp))
                            .clickable { showCustomRangeDialog = true }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Filled.CalendarMonth, contentDescription = null, tint = GreenDeep, modifier = Modifier.size(15.dp))
                            Text("Rentang: $activePeriodLabel", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = GreenDeep)
                        }
                        Text("Ubah", fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold, color = GreenDeep)
                    }
                }
            }
        }

        // Hero & KPI Section
        item {
            if (isService) {
                ServiceReportOverview(
                    invoiceCount = filteredServiceInvoices.size,
                    invoiceValue = serviceInvoiceValue,
                    collected = serviceCollected,
                    outstanding = serviceOutstanding,
                    paidCount = filteredServiceInvoices.count { it.balance <= 0 },
                    partialCount = filteredServiceInvoices.count { it.balance > 0 && it.paidAmount > 0 },
                    unpaidCount = filteredServiceInvoices.count { it.balance > 0 && it.paidAmount <= 0 },
                    paidSum = filteredServiceInvoices.filter { it.balance <= 0 }.sumOf { it.total.toLong() },
                    partialSum = filteredServiceInvoices.filter { it.balance > 0 && it.paidAmount > 0 }.sumOf { it.paidAmount.toLong() },
                    unpaidSum = filteredServiceInvoices.filter { it.balance > 0 && it.paidAmount <= 0 }.sumOf { it.balance.toLong() }
                )
            } else if (isTablet) {
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    HeroFinancialCard(
                        modifier = Modifier.weight(1.35f),
                        contentPadding = PaddingValues(18.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Total Omzet", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFFD8F1D2))
                            marginPercent?.let {
                                GlassPill("Margin $it%", icon = Icons.AutoMirrored.Filled.TrendingUp)
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            formatRupiah(totalRevenue),
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "Profit Kotor $grossProfitLabel",
                            fontSize = 12.sp,
                            color = Color(0xFFD8F1D2),
                            fontWeight = FontWeight.Medium
                        )
                    }
                    LuxuryKpiCard(
                        label = "Transaksi Sukses",
                        value = txCount.toString(),
                        subtitle = "Rata-rata ${formatRupiah(avgOrder)}",
                        icon = Icons.AutoMirrored.Filled.ReceiptLong,
                        badge = if (summary.cancelledTransactions > 0) "${summary.cancelledTransactions} batal" else null,
                        badgeBg = DangerSoft,
                        badgeFg = Danger,
                        modifier = Modifier.weight(1f)
                    )
                    LuxuryKpiCard(
                        label = "$itemLabel Terjual",
                        value = itemsSold.toString(),
                        subtitle = avgItemsPerTx,
                        icon = Icons.Filled.ShoppingBag,
                        modifier = Modifier.weight(1f)
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    HeroFinancialCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Total Omzet", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFFD8F1D2))
                            if (marginPercent != null) {
                                GlassPill("Margin $marginPercent%", icon = Icons.AutoMirrored.Filled.TrendingUp)
                            } else {
                                GlassPill("$txCount transaksi")
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            formatRupiah(totalRevenue),
                            style = MaterialTheme.typography.displayMedium,
                            fontSize = 30.sp,
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(14.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color.White.copy(alpha = 0.13f))
                                .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(14.dp))
                                .padding(horizontal = 14.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text("Profit Kotor", fontSize = 10.5.sp, color = Color(0xFFD8F1D2))
                                Text(
                                    grossProfitLabel,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Box(
                                Modifier
                                    .width(1.dp)
                                    .height(26.dp)
                                    .background(Color.White.copy(alpha = 0.22f))
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text("Rata-rata Order", fontSize = 10.5.sp, color = Color(0xFFD8F1D2))
                                Text(
                                    formatRupiah(avgOrder),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        LuxuryKpiCard(
                            label = "Transaksi Sukses",
                            value = txCount.toString(),
                            subtitle = null,
                            icon = Icons.AutoMirrored.Filled.ReceiptLong,
                            badge = if (summary.cancelledTransactions > 0) "${summary.cancelledTransactions} batal" else null,
                            badgeBg = DangerSoft,
                            badgeFg = Danger,
                            modifier = Modifier.weight(1f)
                        )
                        LuxuryKpiCard(
                            label = "$itemLabel Terjual",
                            value = itemsSold.toString(),
                            subtitle = null,
                            icon = Icons.Filled.ShoppingBag,
                            badge = avgItemsPerTx,
                            badgeBg = GreenSoft,
                            badgeFg = GreenDeep,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        if (!isService && summary.transactionsWithoutCost > 0) {
            item {
                LuxuryCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 16.dp,
                    containerColor = AmberSoft,
                    borderColor = Color(0xFFE9D5A8),
                    elevation = 0.dp,
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
                        Icon(Icons.Filled.Info, contentDescription = null, tint = Amber, modifier = Modifier.size(18.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("Profit belum dapat dihitung penuh", style = MaterialTheme.typography.titleSmall, color = Ink, fontWeight = FontWeight.Bold)
                            Text(
                                "${summary.transactionsWithoutCost} transaksi lama belum memiliki snapshot HPP. Transaksi baru otomatis menyimpan HPP saat checkout.",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkSoft
                            )
                        }
                    }
                }
            }
        }

        // Metode Pembayaran Card (uses ReportAnalytics.paymentTotals)
        if (!isService && txCount > 0) {
            item {
                PaymentMethodBreakdownCard(summary.paymentTotals, txCount)
            }
        }

        if (!isService) {
            // Chart & Category Breakdown
            val categoryRows = ReportAnalytics.salesByCategory(filtered)
            item {
                if (isTablet && categoryRows.isNotEmpty()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        SalesTrendCard(filtered, peakHour, Modifier.weight(1.45f))
                        CategoryBreakdownCard(categoryRows, itemLabel, Modifier.weight(1f))
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        SalesTrendCard(filtered, peakHour, Modifier.fillMaxWidth())
                        if (categoryRows.isNotEmpty()) {
                            CategoryBreakdownCard(categoryRows, itemLabel, Modifier.fillMaxWidth())
                        }
                    }
                }
            }

            if (topProducts.isNotEmpty()) {
                item {
                    TopProductsCard(topProducts = topProducts, itemLabel = itemLabel)
                }
            }

            item {
                CustomerInsightsCard(
                    customers = allCustomers,
                    onExportCsv = {
                        exportFeedback = null
                        val timestamp = SimpleDateFormat("yyyyMMdd-HHmm", Locale.US).format(Date())
                        customersCsvSaveLauncher.launch("DaunPOS-Pelanggan-$timestamp.csv")
                    }
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Riwayat Transaksi", style = MaterialTheme.typography.titleMedium, color = Ink, fontWeight = FontWeight.Bold)
                    SoftPillBadge("${filtered.size} transaksi")
                }
            }

            items(filtered, key = { it.id }) { tx ->
                TransactionRow(tx = tx, onClick = { onOpenDetail(tx.id) })
            }

            if (filtered.isEmpty()) {
                item {
                    LuxuryCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(28.dp)) {
                        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            Text("Belum ada transaksi untuk periode ini.", style = MaterialTheme.typography.bodyMedium, color = InkSoft)
                        }
                    }
                }
            }
        } else {
            item {
                CustomerInsightsCard(
                    customers = allCustomers,
                    onExportCsv = {
                        exportFeedback = null
                        val timestamp = SimpleDateFormat("yyyyMMdd-HHmm", Locale.US).format(Date())
                        customersCsvSaveLauncher.launch("DaunPOS-Pelanggan-$timestamp.csv")
                    }
                )
            }
        }
    }
}

@Composable
private fun ServiceReportOverview(
    invoiceCount: Int,
    invoiceValue: Long,
    collected: Long,
    outstanding: Long,
    paidCount: Int,
    partialCount: Int,
    unpaidCount: Int,
    paidSum: Long,
    partialSum: Long,
    unpaidSum: Long
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        HeroFinancialCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Pembayaran Masuk", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFFD8F1D2))
                GlassPill("DP · Cicilan · Lunas")
            }
            Spacer(Modifier.height(8.dp))
            Text(
                formatRupiah(collected),
                style = MaterialTheme.typography.displayMedium,
                fontSize = 30.sp,
                color = Color.White,
                fontWeight = FontWeight.ExtraBold
            )
            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(13.dp))
                    .background(AmberSoft)
                    .padding(horizontal = 14.dp, vertical = 11.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    Icon(Icons.Filled.Schedule, contentDescription = null, tint = Color(0xFF9A5B00), modifier = Modifier.size(16.dp))
                    Text("Sisa Tagihan (Piutang)", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF9A5B00))
                }
                Text(formatRupiah(outstanding), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold, color = Amber)
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            LuxuryKpiCard(
                label = "Invoice Terbit",
                value = invoiceCount.toString(),
                subtitle = "Periode aktif",
                icon = Icons.Filled.Description,
                modifier = Modifier.weight(1f)
            )
            LuxuryKpiCard(
                label = "Total Nilai Invoice",
                value = formatRupiah(invoiceValue),
                subtitle = if (invoiceValue > 0L) "${((collected * 100L) / invoiceValue).coerceIn(0, 100)}% tertagih" else "Belum ada",
                icon = Icons.Filled.AccountBalanceWallet,
                modifier = Modifier.weight(1f)
            )
        }

        LuxuryCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(18.dp)) {
            Text("Ringkasan Status Tagihan", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = Ink)
            Spacer(Modifier.height(12.dp))
            val totalInv = (paidCount + partialCount + unpaidCount).coerceAtLeast(1)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (paidCount > 0) Box(Modifier.weight(paidCount.toFloat() / totalInv).fillMaxHeight().clip(RoundedCornerShape(50)).background(GreenDeep))
                if (partialCount > 0) Box(Modifier.weight(partialCount.toFloat() / totalInv).fillMaxHeight().clip(RoundedCornerShape(50)).background(Amber))
                if (unpaidCount > 0) Box(Modifier.weight(unpaidCount.toFloat() / totalInv).fillMaxHeight().clip(RoundedCornerShape(50)).background(Danger))
                if (paidCount + partialCount + unpaidCount == 0) {
                    Box(Modifier.fillMaxWidth().fillMaxHeight().clip(RoundedCornerShape(50)).background(Color(0xFFEEF1F4)))
                }
            }
            Spacer(Modifier.height(14.dp))
            ServiceStatusRow("Lunas", "$paidCount invoice", formatRupiah(paidSum), GreenDeep, GreenSoft)
            Spacer(Modifier.height(10.dp))
            ServiceStatusRow("DP / Cicilan", "$partialCount invoice", formatRupiah(partialSum), Amber, AmberSoft)
            Spacer(Modifier.height(10.dp))
            ServiceStatusRow("Belum Bayar", "$unpaidCount invoice", formatRupiah(unpaidSum), Danger, DangerSoft)
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(GreenSoft)
                .border(1.dp, Mint, RoundedCornerShape(14.dp))
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(9.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(Icons.Filled.Info, contentDescription = null, tint = GreenDeep, modifier = Modifier.size(16.dp))
            Text(
                "Invoice dihitung dari tanggal terbit; pembayaran mencakup DP, cicilan, dan pelunasan yang diterima pada periode ini.",
                style = MaterialTheme.typography.labelSmall,
                color = GreenDeep,
                lineHeight = 16.sp
            )
        }
    }
}

@Composable
private fun ServiceStatusRow(label: String, countBadge: String, amount: String, dotColor: Color, badgeBg: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.size(8.dp).clip(CircleShape).background(dotColor))
            Text(label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = Ink)
            SoftPillBadge(countBadge, backgroundColor = badgeBg, contentColor = dotColor)
        }
        Text(amount, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = Ink)
    }
}

@Composable
private fun LuxuryKpiCard(
    label: String,
    value: String,
    subtitle: String?,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier,
    badge: String? = null,
    badgeBg: Color = GreenSoft,
    badgeFg: Color = GreenDeep
) {
    LuxuryCard(modifier = modifier, cornerRadius = 18.dp, contentPadding = PaddingValues(16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconSquircle(icon = icon, size = 36.dp, iconSize = 18.dp, cornerRadius = 11.dp)
            if (badge != null) {
                SoftPillBadge(text = badge, backgroundColor = badgeBg, contentColor = badgeFg)
            }
        }
        Spacer(Modifier.height(12.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = InkSoft, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(2.dp))
        Text(value, style = MaterialTheme.typography.headlineSmall, color = Ink, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (!subtitle.isNullOrBlank()) {
            Spacer(Modifier.height(2.dp))
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = InkSoft, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun PaymentMethodBreakdownCard(
    paymentTotals: Map<PaymentMethod, com.daunpos.app.data.PaymentTotals>,
    txCount: Int
) {
    val qris = paymentTotals[PaymentMethod.QRIS]?.amount ?: 0L
    val cash = paymentTotals[PaymentMethod.CASH]?.amount ?: 0L
    val transfer = paymentTotals[PaymentMethod.TRANSFER]?.amount ?: 0L
    val total = (qris + cash + transfer).coerceAtLeast(1L)
    val qrisPct = if (qris == 0L) 0 else kotlin.math.round((qris * 100.0) / total).toInt()
    val cashPct = if (cash == 0L) 0 else kotlin.math.round((cash * 100.0) / total).toInt()
    val transferPct = if (transfer == 0L) 0 else (100 - qrisPct - cashPct).coerceAtLeast(0)

    LuxuryCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(18.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Metode Pembayaran", style = MaterialTheme.typography.titleSmall, color = Ink, fontWeight = FontWeight.Bold)
            Text("$txCount transaksi", style = MaterialTheme.typography.labelSmall, color = InkSoft)
        }
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth().height(8.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (qris > 0L) Box(Modifier.weight(qris.toFloat()).fillMaxHeight().clip(RoundedCornerShape(50)).background(GreenDeep))
            if (cash > 0L) Box(Modifier.weight(cash.toFloat()).fillMaxHeight().clip(RoundedCornerShape(50)).background(GreenAccent))
            if (transfer > 0L) Box(Modifier.weight(transfer.toFloat()).fillMaxHeight().clip(RoundedCornerShape(50)).background(Color(0xFF1F7A8C)))
        }
        Spacer(Modifier.height(12.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PaymentLegendCol("QRIS $qrisPct%", formatRupiah(qris), GreenDeep, Modifier.weight(1f))
            PaymentLegendCol("Tunai $cashPct%", formatRupiah(cash), GreenMid, Modifier.weight(1f))
            PaymentLegendCol("Transfer $transferPct%", formatRupiah(transfer), Color(0xFF1F7A8C), Modifier.weight(1f))
        }
    }
}

@Composable
private fun PaymentLegendCol(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            Box(Modifier.size(7.dp).clip(CircleShape).background(color))
            Text(label, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = color, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.height(2.dp))
        Text(value, style = MaterialTheme.typography.labelLarge, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun SalesTrendCard(
    transactions: List<Transaction>,
    peakHour: com.daunpos.app.data.PeakHourInsight?,
    modifier: Modifier = Modifier
) {
    val buckets = remember(transactions) { ReportAnalytics.dailySales(transactions) }
    val peakAmount = remember(buckets) { buckets.maxOfOrNull { it.amount } ?: 0L }

    LuxuryCard(modifier = modifier, contentPadding = PaddingValues(18.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text("Tren Penjualan", style = MaterialTheme.typography.titleSmall, color = Ink, fontWeight = FontWeight.Bold)
                Text(
                    if (peakHour != null) "Jam ramai · ${peakHour.label}" else "Pendapatan per hari",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (peakHour != null) GreenDeep else InkSoft,
                    fontWeight = if (peakHour != null) FontWeight.SemiBold else FontWeight.Normal
                )
            }
            if (peakAmount > 0L) {
                SoftPillBadge("Puncak · ${formatRupiah(peakAmount)}")
            }
        }
        Spacer(Modifier.height(14.dp))
        SalesBarChart(buckets)
    }
}

@Composable
private fun TopProductsCard(
    topProducts: List<com.daunpos.app.data.TopProductRow>,
    itemLabel: String
) {
    val maxQty = topProducts.maxOf { it.quantitySold }.coerceAtLeast(1L)
    LuxuryCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(18.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                IconSquircle(icon = Icons.Filled.Star, size = 34.dp, iconSize = 17.dp, cornerRadius = 10.dp)
                Column {
                    Text("$itemLabel Terlaris", style = MaterialTheme.typography.titleSmall, color = Ink, fontWeight = FontWeight.Bold)
                    Text("Top ${topProducts.size} pada periode ini", style = MaterialTheme.typography.labelSmall, color = InkSoft)
                }
            }
            SoftPillBadge("Best Seller")
        }
        Spacer(Modifier.height(14.dp))
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            topProducts.forEachIndexed { index, row ->
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (index == 0) GreenDeep else GreenSoft),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "#${index + 1}",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (index == 0) Color.White else GreenDeep
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                row.name,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = Ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                "${row.quantitySold} terjual · ${row.transactionCount} transaksi",
                                style = MaterialTheme.typography.labelSmall,
                                color = InkSoft
                            )
                        }
                        Text(
                            formatRupiah(row.revenue),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = GreenDeep
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(50))
                            .background(Color(0xFFEEF1F4))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth((row.quantitySold.toFloat() / maxQty).coerceIn(0.08f, 1f))
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(50))
                                .background(if (index == 0) GreenDeep else GreenMid)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CustomerInsightsCard(
    customers: List<com.daunpos.app.data.CustomerInsightRow>,
    onExportCsv: () -> Unit
) {
    val repeatCount = remember(customers) { customers.count { it.visitCount >= 2 } }
    LuxuryCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(18.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                IconSquircle(icon = Icons.Filled.People, size = 34.dp, iconSize = 17.dp, cornerRadius = 10.dp)
                Column {
                    Text("Database Pelanggan", style = MaterialTheme.typography.titleSmall, color = Ink, fontWeight = FontWeight.Bold)
                    Text(
                        "${customers.size} pelanggan · $repeatCount repeat order",
                        style = MaterialTheme.typography.labelSmall,
                        color = InkSoft
                    )
                }
            }
            if (customers.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(GreenSoft)
                        .border(1.dp, Mint, RoundedCornerShape(50))
                        .clickable(onClick = onExportCsv)
                        .padding(horizontal = 11.dp, vertical = 6.dp)
                ) {
                    Text("Ekspor CSV", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = GreenDeep)
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        if (customers.isEmpty()) {
            Text(
                "Belum ada data pelanggan tersimpan. Isi nama atau nomor WhatsApp pelanggan saat checkout agar otomatis terekam di sini.",
                style = MaterialTheme.typography.bodySmall,
                color = InkSoft
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                customers.take(5).forEach { customer ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Bg)
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                customer.name,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = Ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val contact = listOf(customer.phone, customer.email)
                                .filter { it.isNotBlank() }
                                .joinToString(" · ")
                            Text(
                                if (contact.isNotBlank()) contact else "${customer.visitCount}x transaksi",
                                style = MaterialTheme.typography.labelSmall,
                                color = InkSoft,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                formatRupiah(customer.totalSpent),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = GreenDeep
                            )
                            Text(
                                "${customer.visitCount}x belanja",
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
private fun CategoryBreakdownCard(
    categoryRows: List<com.daunpos.app.data.CategorySalesRow>,
    itemLabel: String,
    modifier: Modifier = Modifier
) {
    val maxAmount = categoryRows.maxOf { it.amount }.coerceAtLeast(1L)
    LuxuryCard(modifier = modifier, contentPadding = PaddingValues(18.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Penjualan per Kategori", style = MaterialTheme.typography.titleSmall, color = Ink, fontWeight = FontWeight.Bold)
            Text("${categoryRows.size} kategori", style = MaterialTheme.typography.labelSmall, color = InkSoft)
        }
        Spacer(Modifier.height(12.dp))
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            categoryRows.forEachIndexed { index, row ->
                val color = categoryColors[index % categoryColors.size]
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(Modifier.size(9.dp).clip(CircleShape).background(color))
                        Spacer(Modifier.width(9.dp))
                        Column(Modifier.weight(1f)) {
                            Text(row.category, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = Ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${row.itemSold} $itemLabel · ${row.transactionCount} transaksi", style = MaterialTheme.typography.labelSmall, color = InkSoft)
                        }
                        Text(formatRupiah(row.amount), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = Ink)
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(50))
                            .background(Color(0xFFEEF1F4))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth((row.amount.toFloat() / maxAmount).coerceIn(0.05f, 1f))
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(50))
                                .background(color)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SalesBarChart(buckets: List<com.daunpos.app.data.DailySalesBucket>) {
    if (buckets.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(132.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                "Belum ada data grafik untuk periode ini.",
                style = MaterialTheme.typography.bodySmall,
                color = InkSoft
            )
        }
        return
    }

    val maxValue = buckets.maxOf { it.amount }.coerceAtLeast(1L)
    val dateFormat = remember { SimpleDateFormat("dd MMM", Locale("id", "ID")) }
    val dateLabels = listOfNotNull(
        buckets.firstOrNull(),
        buckets.getOrNull(buckets.size / 2).takeIf { buckets.size > 2 },
        buckets.lastOrNull().takeIf { buckets.size > 1 }
    ).distinctBy { it.dayStartMillis }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Canvas(modifier = Modifier.fillMaxWidth().height(138.dp)) {
            val top = 8.dp.toPx()
            val bottom = size.height - 6.dp.toPx()
            val plotHeight = (bottom - top).coerceAtLeast(1f)
            val dashEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)

            listOf(0.25f, 0.5f, 0.75f, 1f).forEach { fraction ->
                val y = bottom - plotHeight * fraction
                drawLine(
                    color = LineSoft,
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1.dp.toPx(),
                    pathEffect = if (fraction < 1f) dashEffect else null
                )
            }

            val cellWidth = size.width / buckets.size
            val barWidth = minOf(34.dp.toPx(), cellWidth * 0.56f).coerceAtLeast(8.dp.toPx())
            buckets.forEachIndexed { index, bucket ->
                val ratio = (bucket.amount.toDouble() / maxValue.toDouble()).toFloat()
                val barHeight = (plotHeight * ratio).coerceAtLeast(6.dp.toPx())
                val x = index * cellWidth + (cellWidth - barWidth) / 2f
                val isPeak = bucket.amount == maxValue
                if (isPeak) {
                    drawRoundRect(
                        brush = Brush.verticalGradient(listOf(GreenGlow, GreenMid, GreenDeep)),
                        topLeft = Offset(x, bottom - barHeight),
                        size = Size(barWidth, barHeight),
                        cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                    )
                } else {
                    drawRoundRect(
                        color = Mint,
                        topLeft = Offset(x, bottom - barHeight),
                        size = Size(barWidth, barHeight),
                        cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            dateLabels.forEach { bucket ->
                Text(
                    dateFormat.format(Date(bucket.dayStartMillis)),
                    style = MaterialTheme.typography.labelSmall,
                    color = InkSoft
                )
            }
        }
    }
}

@Composable
private fun TransactionRow(tx: Transaction, onClick: () -> Unit) {
    val time = SimpleDateFormat("dd MMM, HH:mm", Locale("id", "ID")).format(Date(tx.dateTime))
    val isSuccess = tx.status == "SUKSES"
    val isCancelled = tx.status == "BATAL"
    val statusLabel = when {
        isSuccess -> "Sukses"
        isCancelled -> "Batal"
        else -> "Menunggu"
    }
    val statusBackground = when {
        isSuccess -> GreenSoft
        isCancelled -> DangerSoft
        else -> AmberSoft
    }
    val statusForeground = when {
        isSuccess -> GreenDeep
        isCancelled -> Danger
        else -> Color(0xFF9A5B00)
    }
    val statusIcon = when {
        isSuccess -> Icons.Filled.Check
        isCancelled -> Icons.Filled.Close
        else -> Icons.Filled.Schedule
    }

    LuxuryCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 17.dp,
        contentPadding = PaddingValues(14.dp),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconSquircle(
                icon = statusIcon,
                size = 40.dp,
                iconSize = 18.dp,
                cornerRadius = 12.dp,
                containerColor = statusBackground,
                tint = statusForeground
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        tx.id,
                        fontFamily = ReceiptFontFamily,
                        fontSize = 13.sp,
                        color = Ink,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.width(7.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0xFFF2F4F7))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(tx.tableNumber, fontSize = 10.sp, color = InkSoft, fontWeight = FontWeight.SemiBold)
                    }
                }
                Spacer(Modifier.height(3.dp))
                Text("$time · ${tx.paymentMethod.label}", style = MaterialTheme.typography.labelSmall, color = InkSoft)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(formatRupiah(tx.total), style = MaterialTheme.typography.titleSmall, color = Ink, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(4.dp))
                SoftPillBadge(
                    text = statusLabel,
                    backgroundColor = statusBackground,
                    contentColor = statusForeground
                )
            }
        }
    }
}
