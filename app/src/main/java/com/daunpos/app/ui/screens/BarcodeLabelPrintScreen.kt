package com.daunpos.app.ui.screens

import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.daunpos.app.DaunPOSViewModel
import com.daunpos.app.data.ExportFileWriter
import com.daunpos.app.data.Product
import com.daunpos.app.data.barcode.BarcodeGenerator
import com.daunpos.app.data.barcode.BarcodeLabelItem
import com.daunpos.app.data.barcode.BarcodeLabelOptions
import com.daunpos.app.data.barcode.BarcodeLabelPdf
import com.daunpos.app.data.barcode.StickerPaperPreset
import com.daunpos.app.data.formatRupiah
import com.daunpos.app.ui.components.CircleActionButton
import com.daunpos.app.ui.components.DaunPOSButton
import com.daunpos.app.ui.components.LuxuryCard
import com.daunpos.app.ui.components.SoftPillBadge
import com.daunpos.app.ui.theme.Amber
import com.daunpos.app.ui.theme.AmberSoft
import com.daunpos.app.ui.theme.Bg
import com.daunpos.app.ui.theme.Green
import com.daunpos.app.ui.theme.GreenDeep
import com.daunpos.app.ui.theme.GreenSoft
import com.daunpos.app.ui.theme.GreenTintSelected
import com.daunpos.app.ui.theme.Ink
import com.daunpos.app.ui.theme.InkSoft
import com.daunpos.app.ui.theme.Line
import com.daunpos.app.ui.theme.LineSoft
import com.daunpos.app.ui.theme.Mint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * 2-Step Batch Barcode Label Studio:
 * Step 1: Select products, assign 1-click barcodes for missing SKUs, set copy quantities.
 * Step 2: Configure A4 sticker preset, dashed cut lines, fields, live preview & export PDF.
 */
@Composable
fun BarcodeLabelPrintScreen(
    vm: DaunPOSViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val products by vm.products.collectAsState()
    val storeProfile by vm.storeProfile.collectAsState()
    val bluetooth by vm.bluetoothState.collectAsState()
    val receiptSettings by vm.receiptSettings.collectAsState()
    val showBranding = true

    var step by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(1) }
    var outputMode by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("Kertas A4 (PDF)") }
    val copyMap = remember { mutableStateMapOf<String, Int>() }
    var options by remember { mutableStateOf(BarcodeLabelOptions()) }
    var isExporting by remember { mutableStateOf(false) }
    var pendingSaveFile by remember { mutableStateOf<File?>(null) }

    val savePdfLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        val src = pendingSaveFile
        pendingSaveFile = null
        if (uri != null && src != null && src.exists()) {
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            src.inputStream().use { inp -> ExportFileWriter.copy(inp, out) }
                        } ?: error("Gagal membuka lokasi penyimpanan.")
                    }.isSuccess
                }
                Toast.makeText(
                    context,
                    if (ok) "PDF stiker barcode berhasil disimpan." else "Gagal menyimpan PDF.",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    val selectedItems = remember(products, copyMap.toMap()) {
        products.mapNotNull { product ->
            val qty = copyMap[product.id] ?: 0
            if (qty > 0 && product.barcodeSku.isNotBlank()) BarcodeLabelItem(product, qty) else null
        }
    }
    val totalStickers = selectedItems.sumOf { it.copies }
    val estimatedPages = BarcodeLabelPdf.calculatePageCount(totalStickers, options.preset)

    fun generateAndAction(share: Boolean) {
        if (selectedItems.isEmpty() || isExporting) return
        isExporting = true
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    BarcodeLabelPdf.createA4Pdf(
                        context = context,
                        items = selectedItems,
                        store = storeProfile,
                        options = options,
                        showBranding = showBranding
                    )
                }
            }
            isExporting = false
            result.onSuccess { pdfFile ->
                if (share) {
                    val uri = FileProvider.getUriForFile(
                        context,
                        "${context.packageName}.fileprovider",
                        pdfFile
                    )
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "application/pdf"
                        putExtra(Intent.EXTRA_STREAM, uri)
                        putExtra(Intent.EXTRA_SUBJECT, "Stiker Barcode ${storeProfile.storeName}")
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    context.startActivity(Intent.createChooser(intent, "Bagikan PDF Stiker Barcode"))
                } else {
                    pendingSaveFile = pdfFile
                    savePdfLauncher.launch("Stiker-Barcode-${options.preset.id}.pdf")
                }
            }.onFailure { err ->
                Toast.makeText(context, err.message ?: "Gagal membuat PDF stiker.", Toast.LENGTH_LONG).show()
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Bg)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // White Top App Bar (DaunPOS standard)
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
                    onClick = { if (step == 2) step = 1 else onBack() },
                    size = 36.dp
                )
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(
                        if (step == 1) "Cetak Label Barcode" else "Atur Kertas & Label",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = Ink
                    )
                    Text(
                        if (step == 1) "Langkah 1 dari 2 · Pilih produk & jumlah" else "Langkah 2 dari 2 · $totalStickers stiker",
                        style = MaterialTheme.typography.labelSmall,
                        color = InkSoft
                    )
                }
            }
            SoftPillBadge(text = "$totalStickers stiker")
        }

        if (step == 1) {
            // Quick Action Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QuickActionChip("Pilih Semua") {
                    products.filter { it.barcodeSku.isNotBlank() }.forEach { p ->
                        if ((copyMap[p.id] ?: 0) <= 0) copyMap[p.id] = 1
                    }
                }
                QuickActionChip("Samakan dgn Stok", highlight = true) {
                    products.filter { it.barcodeSku.isNotBlank() }.forEach { p ->
                        if (p.stock > 0) copyMap[p.id] = p.stock
                    }
                }
                QuickActionChip("Reset") { copyMap.clear() }
            }

            if (products.isEmpty()) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text("Belum ada produk di katalog.", color = InkSoft)
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(products, key = { it.id }) { product ->
                        val hasBarcode = product.barcodeSku.isNotBlank()
                        val qty = copyMap[product.id] ?: 0
                        val checked = hasBarcode && qty > 0

                        LuxuryCard(
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = 16.dp,
                            containerColor = if (checked) GreenTintSelected else Color.White,
                            borderColor = if (checked) GreenDeep else LineSoft,
                            borderWidth = if (checked) 1.5.dp else 1.dp,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(
                                        checked = checked,
                                        enabled = hasBarcode,
                                        onCheckedChange = { isChecked ->
                                            copyMap[product.id] = if (isChecked) (product.stock.takeIf { it > 0 } ?: 1) else 0
                                        },
                                        colors = CheckboxDefaults.colors(checkedColor = GreenDeep)
                                    )
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            product.name,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = Ink,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            if (hasBarcode) "${formatRupiah(product.price)} · ${product.barcodeSku}"
                                            else "${formatRupiah(product.price)} · Belum ada barcode",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = InkSoft,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                if (!hasBarcode) {
                                    Row(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .background(AmberSoft)
                                            .border(1.dp, Amber.copy(alpha = 0.4f), RoundedCornerShape(50))
                                            .clickable {
                                                vm.assignGeneratedBarcode(product)
                                                copyMap[product.id] = product.stock.takeIf { it > 0 } ?: 1
                                            }
                                            .padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = Amber, modifier = Modifier.size(13.dp))
                                        Text("+ Buat Kode", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Amber)
                                    }
                                } else {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        StepperMiniButton(
                                            icon = Icons.Filled.Remove,
                                            contentDescription = "Kurangi jumlah stiker ${product.name}",
                                            active = false
                                        ) {
                                            copyMap[product.id] = (qty - 1).coerceAtLeast(0)
                                        }
                                        Text(
                                            qty.toString(),
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Ink,
                                            fontSize = 13.sp
                                        )
                                        StepperMiniButton(
                                            icon = Icons.Filled.Add,
                                            contentDescription = "Tambah jumlah stiker ${product.name}",
                                            active = true
                                        ) {
                                            copyMap[product.id] = (qty + 1).coerceAtMost(500)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Sticky White Bottom CTA Dock
            StickyWhiteDock {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "${selectedItems.size} produk terpilih · $totalStickers stiker",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = Ink
                    )
                    Text(
                        "Est. $estimatedPages hal. A4",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = GreenDeep
                    )
                }
                Spacer(Modifier.height(10.dp))
                DaunPOSButton(
                    onClick = { step = 2 },
                    enabled = totalStickers > 0,
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) {
                    Text("Atur Kertas & Layout Stiker →", fontWeight = FontWeight.ExtraBold)
                }
            }
        } else {
            // STEP 2: Paper Preset, Live Sticker Preview, Cut Lines & Export
            val sampleProduct = selectedItems.firstOrNull()?.product
            val sampleBitmap = remember(sampleProduct?.barcodeSku) {
                sampleProduct?.barcodeSku?.let { BarcodeGenerator.renderBarcodeBitmap(it, 420, 110) }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Live 1-Sticker Preview Card
                LuxuryCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "PREVIEW 1 STIKER (${options.preset.dimensionLabel})",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = GreenDeep
                        )
                        SoftPillBadge(text = if (options.showCutLines) "Cut Lines ON" else "Tanpa Garis")
                    }
                    Spacer(Modifier.height(10.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color.White)
                            .border(
                                width = 1.dp,
                                color = if (options.showCutLines) InkSoft else LineSoft,
                                shape = RoundedCornerShape(10.dp)
                            )
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        if (options.showStoreName && storeProfile.storeName.isNotBlank()) {
                            Text(
                                storeProfile.storeName.uppercase(),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = InkSoft,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (options.showProductName && sampleProduct != null) {
                            Text(
                                sampleProduct.name,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (sampleBitmap != null) {
                            Image(
                                bitmap = sampleBitmap.asImageBitmap(),
                                contentDescription = "Preview Barcode",
                                contentScale = ContentScale.FillWidth,
                                modifier = Modifier
                                    .fillMaxWidth(0.75f)
                                    .height(48.dp)
                            )
                        }
                        if (options.showCodeDigits && sampleProduct != null) {
                            Text(
                                sampleProduct.barcodeSku,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Ink
                            )
                        }
                        if (options.showPrice && sampleProduct != null) {
                            Text(
                                formatRupiah(sampleProduct.price),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = GreenDeep
                            )
                        }
                    }
                }

                // Target Cetak: Kertas A4 (PDF) vs Thermal Roll
                val thermalTabLabel = "Thermal Roll ${receiptSettings.paperWidth}mm"
                val isThermalMode = outputMode != "Kertas A4 (PDF)"
                com.daunpos.app.ui.components.SegmentedGradientBar(
                    options = listOf("Kertas A4 (PDF)", thermalTabLabel),
                    selected = if (isThermalMode) thermalTabLabel else "Kertas A4 (PDF)",
                    onSelect = { outputMode = it }
                )

                if (!isThermalMode) {
                    // 2x2 A4 Sticker Size Presets
                    Text("Ukuran Stiker di Kertas A4", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = Ink)
                    val presets = StickerPaperPreset.entries
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        presets.chunked(2).forEach { rowPresets ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                rowPresets.forEach { preset ->
                                    val active = options.preset == preset
                                    LuxuryCard(
                                        modifier = Modifier.weight(1f),
                                        cornerRadius = 16.dp,
                                        containerColor = if (active) GreenTintSelected else Color.White,
                                        borderColor = if (active) GreenDeep else LineSoft,
                                        borderWidth = if (active) 2.dp else 1.dp,
                                        contentPadding = PaddingValues(12.dp),
                                        onClick = { options = options.copy(preset = preset) }
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(preset.title, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp, color = Ink)
                                            SoftPillBadge(text = preset.dimensionLabel)
                                        }
                                        Spacer(Modifier.height(4.dp))
                                        Text(preset.subtitle, fontSize = 11.sp, color = InkSoft)
                                    }
                                }
                            }
                        }
                    }
                } else {
                    LuxuryCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(14.dp)) {
                        Text(
                            if (bluetooth.connected) "Printer Thermal Tersambung (${bluetooth.deviceName.ifBlank { "Bluetooth" }})"
                            else "Printer Thermal Belum Tersambung",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = if (bluetooth.connected) GreenDeep else Ink
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            if (bluetooth.connected) "Siap mencetak $totalStickers stiker pada kertas thermal roll ${receiptSettings.paperWidth}mm."
                            else "Hubungkan printer Bluetooth di tab Pengaturan → Printer jika ingin mencetak langsung ke kertas stiker thermal ${receiptSettings.paperWidth}mm.",
                            fontSize = 11.5.sp,
                            color = InkSoft
                        )
                    }
                }

                // Cut Lines & Label Fields
                LuxuryCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("Garis Potong (Cut Lines)", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Ink)
                            Text("Garis putus-putus tipis untuk potong manual di kertas stiker A4 polos.", fontSize = 11.sp, color = InkSoft)
                        }
                        Switch(
                            checked = options.showCutLines,
                            onCheckedChange = { options = options.copy(showCutLines = it) },
                            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = Green)
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FieldToggleChip("Toko", options.showStoreName) {
                            options = options.copy(showStoreName = !options.showStoreName)
                        }
                        FieldToggleChip("Nama", options.showProductName) {
                            options = options.copy(showProductName = !options.showProductName)
                        }
                        FieldToggleChip("Harga", options.showPrice) {
                            options = options.copy(showPrice = !options.showPrice)
                        }
                        FieldToggleChip("Kode", options.showCodeDigits) {
                            options = options.copy(showCodeDigits = !options.showCodeDigits)
                        }
                    }
                }
            }

            // Sticky White Bottom Export Dock
            val isThermalDock = outputMode != "Kertas A4 (PDF)"
            StickyWhiteDock {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        if (isThermalDock) "Total: $totalStickers stiker · Thermal ${receiptSettings.paperWidth}mm"
                        else "Total: $totalStickers stiker ($estimatedPages hal. A4)",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = Ink
                    )
                    SoftPillBadge(text = if (isThermalDock) "ESC/POS Thermal" else "PDF Siap Cetak")
                }
                Spacer(Modifier.height(10.dp))
                if (isThermalDock) {
                    DaunPOSButton(
                        onClick = {
                            vm.printBarcodeLabelsThermal(selectedItems, options)
                            Toast.makeText(context, "Mengirim $totalStickers stiker ke printer thermal...", Toast.LENGTH_SHORT).show()
                        },
                        enabled = bluetooth.connected && !bluetooth.printing && totalStickers > 0,
                        modifier = Modifier.fillMaxWidth().height(50.dp)
                    ) {
                        Icon(Icons.Filled.Print, contentDescription = "Cetak Thermal", modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (bluetooth.printing) "Mencetak Stiker..." else "Cetak $totalStickers Stiker Thermal",
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                } else {
                    DaunPOSButton(
                        onClick = { generateAndAction(share = true) },
                        enabled = !isExporting && totalStickers > 0,
                        modifier = Modifier.fillMaxWidth().height(50.dp)
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = "Bagikan PDF", modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (isExporting) "Menyiapkan PDF..." else "Share PDF (WhatsApp / Tukang Print)",
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = { generateAndAction(share = false) },
                        enabled = !isExporting && totalStickers > 0,
                        modifier = Modifier.fillMaxWidth().height(44.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Filled.Download, contentDescription = "Simpan PDF", tint = GreenDeep, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Simpan PDF ke Perangkat", color = GreenDeep, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickActionChip(
    label: String,
    highlight: Boolean = false,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (highlight) GreenSoft else Color.White)
            .border(1.dp, if (highlight) Mint else Line, RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text(
            label,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            color = if (highlight) GreenDeep else Ink
        )
    }
}

@Composable
private fun StepperMiniButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    active: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (active) GreenSoft else Bg)
            .border(1.dp, if (active) Mint else Line, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = contentDescription, tint = if (active) GreenDeep else Ink, modifier = Modifier.size(16.dp))
    }
}

@Composable
private fun FieldToggleChip(
    label: String,
    active: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (active) GreenSoft else Bg)
            .border(1.dp, if (active) Mint else LineSoft, RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        if (active) {
            Icon(Icons.Filled.Check, contentDescription = null, tint = GreenDeep, modifier = Modifier.size(12.dp))
        }
        Text(
            label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = if (active) GreenDeep else InkSoft
        )
    }
}

@Composable
private fun StickyWhiteDock(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(10.dp, RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp), ambientColor = Color(0x18101828))
            .background(Color.White)
            .border(1.dp, LineSoft)
            .padding(horizontal = 20.dp, vertical = 14.dp)
    ) {
        content()
    }
}
