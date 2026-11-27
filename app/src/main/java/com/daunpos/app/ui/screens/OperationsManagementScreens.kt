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
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Percent
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.TableRestaurant
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.daunpos.app.DaunPOSViewModel
import com.daunpos.app.data.BusinessCategory
import com.daunpos.app.data.PromoBundleItem
import com.daunpos.app.data.PromoRule
import com.daunpos.app.data.PromoType
import com.daunpos.app.data.formatRupiah
import com.daunpos.app.notification.PaymentAudioNotifier
import com.daunpos.app.notification.PaymentNotificationBridge
import com.daunpos.app.ui.components.DaunPOSButton
import com.daunpos.app.ui.components.IconSquircle
import com.daunpos.app.ui.components.LuxuryCard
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
import com.daunpos.app.ui.theme.Line
import com.daunpos.app.ui.theme.Mint
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * CRUD for F&B Tables/Channels (plus optional F&B stock tracking) OR Retail Customer Tiers.
 */
@Composable
fun TablesAndTiersScreen(
    vm: DaunPOSViewModel,
    onBack: () -> Unit
) {
    val storeProfile by vm.storeProfile.collectAsState()
    val isRetail = storeProfile.businessCategory == BusinessCategory.RETAIL
    val isFnb = storeProfile.businessCategory == BusinessCategory.FNB
    val fnbTables by vm.fnbTables.collectAsState()
    val retailTiers by vm.retailCustomerTiers.collectAsState()
    val fnbTrackStock by vm.fnbTrackStock.collectAsState()
    val fnbBarcodeEnabled by vm.fnbBarcodeEnabled.collectAsState()

    val currentList = if (isRetail) retailTiers else fnbTables
    var showAddDialog by remember { mutableStateOf(false) }
    var editingIndex by remember { mutableStateOf<Int?>(null) }
    var itemInput by remember { mutableStateOf("") }

    fun saveList(updated: List<String>) {
        if (isRetail) vm.saveRetailCustomerTiers(updated) else vm.saveFnbTables(updated)
    }

    if (showAddDialog) {
        AlertDialog(
            onDismissRequest = { showAddDialog = false; editingIndex = null; itemInput = "" },
            title = {
                Text(
                    if (editingIndex != null) "Ubah ${if (isRetail) "Tipe Pelanggan" else "Meja / Area"}"
                    else "Tambah ${if (isRetail) "Tipe Pelanggan" else "Meja / Area"}"
                )
            },
            text = {
                OutlinedTextField(
                    value = itemInput,
                    onValueChange = { itemInput = it.take(36) },
                    label = { Text(if (isRetail) "Contoh: Member VIP, Grosir" else "Contoh: Meja 07, VIP Teras, GoFood") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    enabled = itemInput.isNotBlank(),
                    onClick = {
                        val clean = itemInput.trim()
                        val idx = editingIndex
                        val updated = if (idx != null && idx in currentList.indices) {
                            currentList.toMutableList().apply { set(idx, clean) }
                        } else {
                            currentList + clean
                        }
                        saveList(updated)
                        showAddDialog = false
                        editingIndex = null
                        itemInput = ""
                    }
                ) { Text("Simpan", color = GreenDeep, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false; editingIndex = null; itemInput = "" }) {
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
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali", tint = Ink)
            }
            Column(Modifier.weight(1f)) {
                Text(
                    if (isRetail) "Tipe Pelanggan" else "Meja & Operasional F&B",
                    style = MaterialTheme.typography.titleMedium,
                    color = Ink,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    if (isRetail) "Kelola tier pelanggan untuk Kasir & Promo" else "Kelola daftar meja / channel & stok kuliner",
                    style = MaterialTheme.typography.labelSmall,
                    color = InkSoft
                )
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (isFnb) {
                item {
                    LuxuryCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconSquircle(icon = Icons.Filled.Inventory2, size = 38.dp, iconSize = 19.dp, cornerRadius = 11.dp)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text("Lacak Stok Menu Kuliner", style = MaterialTheme.typography.titleSmall, color = Ink, fontWeight = FontWeight.Bold)
                                Text(
                                    if (fnbTrackStock) "Aktif: menu habis stok tidak bisa dijual" else "Nonaktif: menu selalu bisa dijual tanpa batas stok",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = InkSoft
                                )
                            }
                            Switch(
                                checked = fnbTrackStock,
                                onCheckedChange = { vm.setFnbTrackStock(it) },
                                colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = Green)
                            )
                        }
                    }
                }
                item {
                    LuxuryCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconSquircle(icon = Icons.Filled.QrCodeScanner, size = 38.dp, iconSize = 19.dp, cornerRadius = 11.dp)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text("Mode Barcode / SKU Kuliner", style = MaterialTheme.typography.titleSmall, color = Ink, fontWeight = FontWeight.Bold)
                                Text(
                                    if (fnbBarcodeEnabled) "Aktif: scanner kasir & input SKU tersedia (bakery/kemasan)" else "Nonaktif: kasir kuliner tampil ringkas tanpa barcode",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = InkSoft
                                )
                            }
                            Switch(
                                checked = fnbBarcodeEnabled,
                                onCheckedChange = { vm.setFnbBarcodeEnabled(it) },
                                colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = Green)
                            )
                        }
                    }
                }
            }

            items(currentList.indices.toList()) { idx ->
                val label = currentList[idx]
                val isPrimary = idx == 0
                LuxuryCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconSquircle(
                            icon = if (isRetail) Icons.Filled.Person else Icons.Filled.TableRestaurant,
                            size = 36.dp,
                            iconSize = 18.dp,
                            cornerRadius = 10.dp
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(label, style = MaterialTheme.typography.bodyLarge, color = Ink, fontWeight = FontWeight.SemiBold)
                            Text(if (isPrimary) "Opsi default kasir" else "Aktif di dropdown kasir", style = MaterialTheme.typography.labelSmall, color = InkSoft)
                        }
                        if (!isPrimary) {
                            IconButton(onClick = {
                                editingIndex = idx
                                itemInput = label
                                showAddDialog = true
                            }) {
                                Icon(Icons.Filled.Edit, contentDescription = "Edit", tint = GreenDeep, modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = {
                                saveList(currentList.filterIndexed { i, _ -> i != idx })
                            }) {
                                Icon(Icons.Filled.Delete, contentDescription = "Hapus", tint = Danger, modifier = Modifier.size(18.dp))
                            }
                        } else {
                            SoftPillBadge("Utama")
                        }
                    }
                }
            }
        }

        Box(Modifier.fillMaxWidth().background(Color.White).padding(16.dp)) {
            DaunPOSButton(
                onClick = { editingIndex = null; itemInput = ""; showAddDialog = true },
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (isRetail) "Tambah Tipe Pelanggan" else "Tambah Meja / Channel", fontWeight = FontWeight.Bold)
            }
        }
    }
}

/**
 * Multi-Scheme Promo Engine CRUD Screen (Percent, Fixed Rp, Bundle, Buy X Get Y, Qty Tier).
 */
@Composable
fun PromoManagementScreen(
    vm: DaunPOSViewModel,
    onBack: () -> Unit
) {
    val rules by vm.promoRules.collectAsState()
    val products by vm.products.collectAsState()
    val retailTiers by vm.retailCustomerTiers.collectAsState()
    var showCreateDialog by remember { mutableStateOf(false) }

    if (showCreateDialog) {
        CreatePromoDialog(
            products = products,
            tierOptions = listOf("Semua") + retailTiers,
            onDismiss = { showCreateDialog = false },
            onSave = { rule ->
                vm.upsertPromoRule(rule)
                showCreateDialog = false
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
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali", tint = Ink)
            }
            Column(Modifier.weight(1f)) {
                Text("Promo & Diskon", style = MaterialTheme.typography.titleMedium, color = Ink, fontWeight = FontWeight.Bold)
                Text("${rules.count { it.isActive }} promo aktif otomatis di Kasir", style = MaterialTheme.typography.labelSmall, color = InkSoft)
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (rules.isEmpty()) {
                item {
                    LuxuryCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(22.dp)) {
                        Text("Belum ada aturan promo", style = MaterialTheme.typography.titleSmall, color = Ink, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Buat promo Diskon %, Potongan Rp, Paket Bundle (Beli A + B jadi harga X), Beli X Gratis Y, atau Harga Grosir khusus Member/Semua pelanggan.",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkSoft
                        )
                    }
                }
            }

            items(rules, key = { it.id }) { rule ->
                LuxuryCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(14.dp)) {
                    Row(verticalAlignment = Alignment.Top) {
                        IconSquircle(
                            icon = when (rule.type) {
                                PromoType.PERCENT_DISCOUNT, PromoType.FIXED_DISCOUNT -> Icons.Filled.Percent
                                PromoType.BUNDLE_PRICE -> Icons.Filled.Storefront
                                PromoType.BUY_X_GET_Y -> Icons.Filled.CardGiftcard
                                PromoType.QTY_TIER -> Icons.Filled.LocalOffer
                            },
                            size = 38.dp,
                            iconSize = 19.dp,
                            cornerRadius = 11.dp
                        )
                        Spacer(Modifier.width(11.dp))
                        Column(Modifier.weight(1f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SoftPillBadge(
                                    text = rule.type.label,
                                    backgroundColor = if (rule.type == PromoType.BUY_X_GET_Y) AmberSoft else GreenSoft,
                                    contentColor = if (rule.type == PromoType.BUY_X_GET_Y) Amber else GreenDeep
                                )
                                Switch(
                                    checked = rule.isActive,
                                    onCheckedChange = { vm.togglePromoRule(rule.id, it) },
                                    colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = Green)
                                )
                            }
                            Text(rule.name, style = MaterialTheme.typography.titleSmall, color = Ink, fontWeight = FontWeight.Bold)
                            val desc = when (rule.type) {
                                PromoType.PERCENT_DISCOUNT -> "Diskon ${rule.discountPercent}%" +
                                    (if (rule.targetProductName.isNotBlank()) " · ${rule.targetProductName}" else "") +
                                    (if (rule.minSpend > 0) " · Min. ${formatRupiah(rule.minSpend)}" else "")
                                PromoType.FIXED_DISCOUNT -> "Potongan ${formatRupiah(rule.discountAmount)}" +
                                    (if (rule.targetProductName.isNotBlank()) "/pcs · ${rule.targetProductName}" else "") +
                                    (if (rule.minSpend > 0) " · Min. ${formatRupiah(rule.minSpend)}" else "")
                                PromoType.BUNDLE_PRICE -> rule.bundleItems.joinToString(" + ") { "${it.quantity}× ${it.productName}" } +
                                    " → ${formatRupiah(rule.bundlePrice)}"
                                PromoType.BUY_X_GET_Y -> "Beli ${rule.requiredQty}× ${rule.targetProductName} → Gratis ${rule.rewardQty}× ${rule.rewardName}"
                                PromoType.QTY_TIER -> "Beli ≥ ${rule.requiredQty}× ${rule.targetProductName} → Hemat ${formatRupiah(rule.discountAmount)}/pcs"
                            }
                            Text(desc, style = MaterialTheme.typography.bodySmall, color = InkSoft)
                            Spacer(Modifier.height(4.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Target: ${rule.targetCustomerTier}", style = MaterialTheme.typography.labelSmall, color = GreenDeep, fontWeight = FontWeight.SemiBold)
                                Text(
                                    "Hapus",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Danger,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.clickable { vm.deletePromoRule(rule.id) }
                                )
                            }
                        }
                    }
                }
            }
        }

        Box(Modifier.fillMaxWidth().background(Color.White).padding(16.dp)) {
            DaunPOSButton(
                onClick = { showCreateDialog = true },
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Buat Promo Baru", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun CreatePromoDialog(
    products: List<com.daunpos.app.data.Product>,
    tierOptions: List<String>,
    onDismiss: () -> Unit,
    onSave: (PromoRule) -> Unit
) {
    var selectedType by remember { mutableStateOf(PromoType.PERCENT_DISCOUNT) }
    var name by remember { mutableStateOf("") }
    var selectedTier by remember { mutableStateOf("Semua") }
    var percentText by remember { mutableStateOf("10") }
    var amountText by remember { mutableStateOf("5000") }
    var minSpendText by remember { mutableStateOf("0") }
    var reqQtyText by remember { mutableStateOf("3") }
    var rewardName by remember { mutableStateOf("") }
    var rewardQtyText by remember { mutableStateOf("1") }
    var bundlePriceText by remember { mutableStateOf("") }
    var primaryProduct by remember { mutableStateOf(products.firstOrNull()) }
    var secondProduct by remember { mutableStateOf(products.getOrNull(1) ?: products.firstOrNull()) }
    var primaryQtyText by remember { mutableStateOf("2") }
    var secondQtyText by remember { mutableStateOf("1") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Buat Promo Baru", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("1. Jenis Promo", style = MaterialTheme.typography.labelMedium, color = InkSoft, fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PromoType.entries.forEach { t ->
                        val active = selectedType == t
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) GreenDeep else GreenSoft)
                                .clickable { selectedType = t }
                                .padding(horizontal = 10.dp, vertical = 7.dp)
                        ) {
                            Text(t.label, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = if (active) Color.White else GreenDeep)
                        }
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(50) },
                    label = { Text("Nama Promo *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("2. Berlaku Untuk Tipe Pelanggan", style = MaterialTheme.typography.labelMedium, color = InkSoft, fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    tierOptions.distinct().forEach { tier ->
                        val active = selectedTier == tier
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(if (active) GreenDeep else Bg)
                                .border(1.dp, if (active) GreenDeep else Line, RoundedCornerShape(50))
                                .clickable { selectedTier = tier }
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text(tier, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = if (active) Color.White else Ink)
                        }
                    }
                }

                if (products.isNotEmpty() && selectedType != PromoType.PERCENT_DISCOUNT) {
                    Text("3. Pilih Produk Syarat", style = MaterialTheme.typography.labelMedium, color = InkSoft, fontWeight = FontWeight.Bold)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        products.take(12).forEach { prod ->
                            val active = primaryProduct?.id == prod.id
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (active) GreenSoft else Bg)
                                    .border(1.dp, if (active) GreenDeep else Line, RoundedCornerShape(10.dp))
                                    .clickable { primaryProduct = prod }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(prod.name, fontSize = 11.sp, fontWeight = if (active) FontWeight.Bold else FontWeight.Medium, color = if (active) GreenDeep else Ink)
                            }
                        }
                    }
                }

                when (selectedType) {
                    PromoType.PERCENT_DISCOUNT -> {
                        OutlinedTextField(
                            value = percentText,
                            onValueChange = { percentText = it.filter(Char::isDigit).take(3) },
                            label = { Text("Persentase Diskon (%)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = minSpendText,
                            onValueChange = { minSpendText = it.filter(Char::isDigit).take(9) },
                            label = { Text("Minimal Belanja (Rp, 0 = bebas)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    PromoType.FIXED_DISCOUNT -> {
                        OutlinedTextField(
                            value = amountText,
                            onValueChange = { amountText = it.filter(Char::isDigit).take(9) },
                            label = { Text("Potongan Harga (Rp)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = minSpendText,
                            onValueChange = { minSpendText = it.filter(Char::isDigit).take(9) },
                            label = { Text("Minimal Belanja (Rp, 0 = bebas)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    PromoType.BUNDLE_PRICE -> {
                        OutlinedTextField(
                            value = primaryQtyText,
                            onValueChange = { primaryQtyText = it.filter(Char::isDigit).take(3) },
                            label = { Text("Jumlah ${primaryProduct?.name ?: "Produk 1"}") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (products.size > 1) {
                            Text("Produk Pasangan Bundle", style = MaterialTheme.typography.labelSmall, color = InkSoft)
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                products.filter { it.id != primaryProduct?.id }.take(10).forEach { prod ->
                                    val active = secondProduct?.id == prod.id
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (active) GreenSoft else Bg)
                                            .border(1.dp, if (active) GreenDeep else Line, RoundedCornerShape(10.dp))
                                            .clickable { secondProduct = prod }
                                            .padding(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        Text(prod.name, fontSize = 11.sp, color = if (active) GreenDeep else Ink)
                                    }
                                }
                            }
                            OutlinedTextField(
                                value = secondQtyText,
                                onValueChange = { secondQtyText = it.filter(Char::isDigit).take(3) },
                                label = { Text("Jumlah ${secondProduct?.name ?: "Produk 2"}") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        OutlinedTextField(
                            value = bundlePriceText,
                            onValueChange = { bundlePriceText = it.filter(Char::isDigit).take(9) },
                            label = { Text("Harga Paket Jadi (Rp) *") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    PromoType.BUY_X_GET_Y -> {
                        OutlinedTextField(
                            value = reqQtyText,
                            onValueChange = { reqQtyText = it.filter(Char::isDigit).take(3) },
                            label = { Text("Jumlah Beli (X)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = rewardName,
                            onValueChange = { rewardName = it.take(40) },
                            label = { Text("Nama Barang / Hadiah Gratis (Y) *") },
                            placeholder = { Text("Contoh: Piring Cantik") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = rewardQtyText,
                            onValueChange = { rewardQtyText = it.filter(Char::isDigit).take(2) },
                            label = { Text("Jumlah Gratis") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    PromoType.QTY_TIER -> {
                        OutlinedTextField(
                            value = reqQtyText,
                            onValueChange = { reqQtyText = it.filter(Char::isDigit).take(3) },
                            label = { Text("Minimal Beli (pcs)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = amountText,
                            onValueChange = { amountText = it.filter(Char::isDigit).take(9) },
                            label = { Text("Potongan Harga per pcs (Rp)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        },
        confirmButton = {
            val canSave = name.isNotBlank() && when (selectedType) {
                PromoType.PERCENT_DISCOUNT -> (percentText.toIntOrNull() ?: 0) in 1..100
                PromoType.FIXED_DISCOUNT -> (amountText.toIntOrNull() ?: 0) > 0
                PromoType.BUNDLE_PRICE -> primaryProduct != null && (bundlePriceText.toIntOrNull() ?: 0) > 0
                PromoType.BUY_X_GET_Y -> primaryProduct != null && rewardName.isNotBlank() && (reqQtyText.toIntOrNull() ?: 0) > 0
                PromoType.QTY_TIER -> primaryProduct != null && (reqQtyText.toIntOrNull() ?: 0) > 0 && (amountText.toIntOrNull() ?: 0) > 0
            }
            TextButton(
                enabled = canSave,
                onClick = {
                    val bItems = if (selectedType == PromoType.BUNDLE_PRICE && primaryProduct != null) {
                        buildList {
                            add(PromoBundleItem(primaryProduct!!.id, primaryProduct!!.name, (primaryQtyText.toIntOrNull() ?: 1).coerceAtLeast(1)))
                            if (secondProduct != null && secondProduct!!.id != primaryProduct!!.id) {
                                add(PromoBundleItem(secondProduct!!.id, secondProduct!!.name, (secondQtyText.toIntOrNull() ?: 1).coerceAtLeast(1)))
                            }
                        }
                    } else emptyList()

                    onSave(
                        PromoRule(
                            name = name.trim(),
                            type = selectedType,
                            isActive = true,
                            targetCustomerTier = selectedTier,
                            targetProductId = if (selectedType in listOf(PromoType.BUY_X_GET_Y, PromoType.QTY_TIER)) primaryProduct?.id.orEmpty() else "",
                            targetProductName = if (selectedType in listOf(PromoType.BUY_X_GET_Y, PromoType.QTY_TIER)) primaryProduct?.name.orEmpty() else "",
                            discountPercent = percentText.toIntOrNull()?.coerceIn(0, 100) ?: 0,
                            discountAmount = amountText.toIntOrNull() ?: 0,
                            minSpend = minSpendText.toIntOrNull() ?: 0,
                            requiredQty = reqQtyText.toIntOrNull()?.coerceAtLeast(1) ?: 1,
                            rewardName = rewardName.trim(),
                            rewardQty = rewardQtyText.toIntOrNull()?.coerceAtLeast(1) ?: 1,
                            bundleItems = bItems,
                            bundlePrice = bundlePriceText.toIntOrNull() ?: 0
                        )
                    )
                }
            ) { Text("Simpan Promo", color = GreenDeep, fontWeight = FontWeight.Bold) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal", color = InkSoft) } }
    )
}

/**
 * Universal Payment Notification (BSI/BYOND/All Merchant) + Audio TTS + Diagnostic Log Screen.
 */
@Composable
fun NotifAudioSettingsScreen(
    vm: DaunPOSViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    val universalMode by vm.universalNotifMode.collectAsState()
    val audioEnabled by vm.audioNotifEnabled.collectAsState()
    val recentEvents by PaymentNotificationBridge.recentNotifications.collectAsState()
    val diagnosticLogs by PaymentNotificationBridge.diagnosticLogs.collectAsState()
    val isConnected by PaymentNotificationBridge.isServiceConnected.collectAsState()
    var isGranted by remember { mutableStateOf(PaymentNotificationBridge.isNotificationAccessGranted(context)) }
    val timeFormat = remember { SimpleDateFormat("HH:mm:ss", Locale("id", "ID")) }

    androidx.compose.runtime.DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                isGranted = PaymentNotificationBridge.isNotificationAccessGranted(context)
                if (isGranted) {
                    PaymentNotificationBridge.requestRebind(context)
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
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
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali", tint = Ink)
            }
            Column {
                Text("Notifikasi & Audio Suara", style = MaterialTheme.typography.titleMedium, color = Ink, fontWeight = FontWeight.Bold)
                Text("Deteksi pembayaran masuk & pengumuman suara", style = MaterialTheme.typography.labelSmall, color = InkSoft)
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            LuxuryCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = if (isGranted && isConnected) GreenSoft else AmberSoft,
                borderColor = if (isGranted && isConnected) Mint else Color(0xFFF7DFB3),
                contentPadding = PaddingValues(16.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(
                        imageVector = if (isGranted && isConnected) Icons.Filled.CheckCircle else Icons.Filled.NotificationsActive,
                        contentDescription = null,
                        tint = if (isGranted && isConnected) GreenDeep else Amber
                    )
                    Column(Modifier.weight(1f)) {
                        Text(
                            when {
                                !isGranted -> "Izin Akses Notifikasi Belum Aktif"
                                isConnected -> "Layanan Aktif & Terhubung"
                                else -> "Izin Aktif · Layanan Belum Terhubung"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            color = if (isGranted && isConnected) GreenDeep else Ink,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            when {
                                !isGranted -> "Di Android 13–15 (APK luar Play Store), buka Info Aplikasi → titik tiga (⋮) → Izinkan pengaturan terbatas terlebih dahulu."
                                isConnected -> "Mendukung BSI Merchant, BYOND, BCA/BRI/Livin' Merchant, GoBiz, DANA Bisnis, Shopee Partner & lainnya."
                                else -> "OS Android belum menghubungkan service di latar belakang. Ketuk 'Hubungkan Ulang Layanan' di bawah."
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = InkSoft
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                DaunPOSButton(
                    onClick = {
                        if (isGranted && !isConnected) {
                            PaymentNotificationBridge.forceRebindService(context)
                        } else {
                            PaymentNotificationBridge.openNotificationSettings(context)
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(44.dp)
                ) {
                    Text(
                        when {
                            !isGranted -> "Aktifkan Akses Notifikasi"
                            !isConnected -> "Hubungkan Ulang Layanan"
                            else -> "Buka Pengaturan Izin Notifikasi"
                        },
                        fontWeight = FontWeight.Bold
                    )
                }
                if (!isGranted) {
                    Spacer(Modifier.height(8.dp))
                    TextButton(
                        onClick = { PaymentNotificationBridge.openAppDetailsSettings(context) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Buka Info Aplikasi (Pengaturan Terbatas & Baterai)", fontSize = 12.sp, color = GreenDeep, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            LuxuryCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconSquircle(icon = Icons.Filled.Language, size = 36.dp, iconSize = 18.dp, cornerRadius = 10.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Semua Aplikasi Pembayaran", style = MaterialTheme.typography.titleSmall, color = Ink, fontWeight = FontWeight.Bold)
                        Text("Baca notifikasi bank & e-wallet lalu cocokkan nominal (chat, SMS & OTP diabaikan).", style = MaterialTheme.typography.labelSmall, color = InkSoft)
                    }
                    Switch(
                        checked = universalMode,
                        onCheckedChange = { vm.setUniversalNotifMode(it) },
                        colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = Green)
                    )
                }
                Spacer(Modifier.height(14.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconSquircle(icon = Icons.AutoMirrored.Filled.VolumeUp, size = 36.dp, iconSize = 18.dp, cornerRadius = 10.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Pengumuman Suara Pembayaran", style = MaterialTheme.typography.titleSmall, color = Ink, fontWeight = FontWeight.Bold)
                        Text("Otomatis membacakan nominal pembayaran yang masuk secara offline.", style = MaterialTheme.typography.labelSmall, color = InkSoft)
                    }
                    Switch(
                        checked = audioEnabled,
                        onCheckedChange = { vm.setAudioNotifEnabled(it) },
                        colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = Green)
                    )
                }
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(GreenSoft)
                        .border(1.dp, Mint, RoundedCornerShape(12.dp))
                        .clickable { PaymentAudioNotifier.testSpeak(context) }
                        .padding(vertical = 11.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Coba Suara", tint = GreenDeep, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Coba Suara Notifikasi", color = GreenDeep, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }

            LuxuryCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
                Text("LOG DETEKSI TERAKHIR (PEMBAYARAN COCOK)", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = InkSoft)
                Spacer(Modifier.height(8.dp))
                if (recentEvents.isEmpty()) {
                    Text(
                        "Belum ada notifikasi pembayaran yang terdeteksi sejak aplikasi dibuka. Lakukan transaksi QRIS/transfer uji coba untuk melihat log di sini.",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSoft
                    )
                } else {
                    recentEvents.take(5).forEach { ev ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Bg)
                                .padding(10.dp)
                        ) {
                            Text("${ev.bankName} · ${timeFormat.format(Date(ev.timestamp))}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = GreenDeep)
                            Text("Terdeteksi ${formatRupiah(ev.amount)} (${ev.sourcePackage})", fontSize = 11.sp, color = Ink)
                        }
                    }
                }
            }

            LuxuryCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("DIAGNOSTIK NOTIFIKASI MASUK", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = InkSoft)
                    if (diagnosticLogs.isNotEmpty()) {
                        Text(
                            "Bersihkan",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = GreenDeep,
                            modifier = Modifier.clickable { PaymentNotificationBridge.clearDiagnosticLogs() }
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                if (diagnosticLogs.isEmpty()) {
                    Text(
                        "Belum ada notifikasi finansial yang diterima service. Jika notifikasi bank sudah muncul di status bar tetapi log ini tetap kosong, ketuk 'Hubungkan Ulang Layanan' di atas.",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSoft
                    )
                } else {
                    diagnosticLogs.take(8).forEach { log ->
                        val isMatch = log.status == "MATCHED"
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isMatch) GreenSoft else Bg)
                                .padding(10.dp)
                        ) {
                            Text(
                                "${log.status} · ${timeFormat.format(Date(log.timestamp))} · ${log.packageName}",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isMatch) GreenDeep else Amber
                            )
                            if (log.title.isNotBlank()) {
                                Text(log.title, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = Ink, maxLines = 1)
                            }
                            if (log.text.isNotBlank()) {
                                Text(log.text, fontSize = 10.sp, color = InkSoft, maxLines = 2)
                            }
                        }
                    }
                }
            }
        }
    }
}
