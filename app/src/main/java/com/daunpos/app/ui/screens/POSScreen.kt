package com.daunpos.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.MiscellaneousServices
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.TableRestaurant
import androidx.compose.material3.AlertDialog
import com.daunpos.app.ui.components.DaunPOSButton as Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.daunpos.app.DaunPOSViewModel
import com.daunpos.app.data.BusinessCategory
import com.daunpos.app.data.CartItem
import com.daunpos.app.data.Product
import com.daunpos.app.data.formatRupiah
import com.daunpos.app.data.formatDurationMinutes
import com.daunpos.app.ui.components.EmptyState
import com.daunpos.app.ui.components.ProductMenuCard
import com.daunpos.app.ui.theme.Bg
import com.daunpos.app.ui.theme.DaunBrandGradientBrush
import com.daunpos.app.ui.theme.Danger
import com.daunpos.app.ui.theme.Green
import com.daunpos.app.ui.theme.GreenDeep
import com.daunpos.app.ui.theme.GreenSoft
import com.daunpos.app.ui.theme.Ink
import com.daunpos.app.ui.theme.InkSoft
import com.daunpos.app.ui.theme.Line
import com.daunpos.app.ui.theme.LineSoft
import com.daunpos.app.ui.theme.Mint
import com.daunpos.app.ui.theme.isExpandedTablet
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val fnbTableOptions = listOf("Take Away", "Meja 01", "Meja 02", "Meja 03", "Meja 04", "Meja 05", "Meja 06")
private val retailCustomerOptions = listOf("Pelanggan Umum", "Member", "Grosir", "Reseller", "Online / Kurir")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun POSScreen(
    vm: DaunPOSViewModel,
    onCheckout: () -> Unit,
    onPrinterSettings: () -> Unit
) {
    val config = LocalConfiguration.current
    val context = LocalContext.current
    val isExpanded = config.isExpandedTablet
    val compactPhone = config.screenWidthDp <= 360
    val uiPrefs = remember(context) { context.getSharedPreferences("daunpos_ui_prefs", android.content.Context.MODE_PRIVATE) }
    var isListMode by remember { mutableStateOf(uiPrefs.getBoolean("pos_list_mode", false)) }
    fun toggleViewMode() {
        isListMode = !isListMode
        uiPrefs.edit().putBoolean("pos_list_mode", isListMode).apply()
    }

    val products by vm.products.collectAsState()
    val cart by vm.cart.collectAsState()
    val bluetooth by vm.bluetoothState.collectAsState()
    val selectedTable by vm.selectedTable.collectAsState()
    val storeProfile by vm.storeProfile.collectAsState()
    val receiptSettings by vm.receiptSettings.collectAsState()
    val fnbTrackStock by vm.fnbTrackStock.collectAsState()
    val fnbBarcodeEnabled by vm.fnbBarcodeEnabled.collectAsState()
    val customFnbTables by vm.fnbTables.collectAsState()
    val customRetailTiers by vm.retailCustomerTiers.collectAsState()
    val promoRules by vm.promoRules.collectAsState()

    val scope = rememberCoroutineScope()
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("Semua") }
    var tableMenuOpen by remember { mutableStateOf(false) }
    var activeNoteItem by remember { mutableStateOf<CartItem?>(null) }
    var barcodeFeedback by remember { mutableStateOf<String?>(null) }
    var showCameraScanner by remember { mutableStateOf(false) }
    var showCartSheet by remember { mutableStateOf(false) }
    val cartSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val category = storeProfile.businessCategory
    val isRetail = category == BusinessCategory.RETAIL
    val isService = category == BusinessCategory.SERVICE
    val trackStock = com.daunpos.app.data.InventoryPolicy.tracksStock(category, fnbTrackStock)
    val barcodeEnabled = com.daunpos.app.data.BarcodePolicy.isEnabled(category, fnbBarcodeEnabled)
    val activePromoEval = remember(cart, selectedTable, promoRules) {
        com.daunpos.app.data.PromoEngine.evaluate(cart, selectedTable, promoRules)
    }

    LaunchedEffect(category, selectedTable) {
        if (isService && selectedTable != "Layanan") {
            vm.setTable("Layanan")
        }
    }

    // Dynamic category chips extracted from available products
    val dynamicCategories = remember(products) {
        listOf("Semua") + products.map { it.category }.distinct().filter { it.isNotBlank() }
    }

    val filtered = products.filter {
        (selectedCategory == "Semua" || it.category == selectedCategory) &&
            (it.name.contains(searchQuery, ignoreCase = true) || it.barcodeSku.contains(searchQuery, ignoreCase = true))
    }

    val totalDurationMinutes = remember(cart) {
        cart.sumOf { (it.product.durationMinutes) * it.quantity }
    }

    // Function to handle barcode scan result
    fun handleBarcodeScan(code: String) {
        vm.scanBarcode(code) { found ->
            if (found != null) {
                barcodeFeedback = "✓ ${found.name} ditambahkan"
            } else {
                barcodeFeedback = "SKU/Barcode '$code' tidak ditemukan"
            }
            scope.launch {
                delay(3000)
                barcodeFeedback = null
            }
        }
    }

    val cartQtyByProduct = remember(cart) { cart.associate { it.product.id to it.quantity } }

    if (isExpanded) {
        // Tablet Landscape Dual-Pane Split Layout (>= 840dp)
        Row(
            modifier = Modifier
                .fillMaxSize()
                .background(Bg)
        ) {
            // Left Pane: Search + Toggle Grid/List + Barcode Scanner + Categories + Product Grid/List
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .padding(16.dp)
            ) {
                // Search bar + View Mode Toggle + Optional Camera Barcode Scanner
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = {
                            Text(if (barcodeEnabled) "Cari ${category.itemLabel.lowercase()} atau ketik SKU…" else "Cari ${category.itemLabel.lowercase()}…")
                        },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = InkSoft) },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = Color.White,
                            unfocusedContainerColor = Color.White,
                            focusedBorderColor = Green,
                            unfocusedBorderColor = Line
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    if (barcodeEnabled) {
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(GreenSoft)
                                .border(1.dp, Mint, RoundedCornerShape(14.dp))
                                .clickable { showCameraScanner = true },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Filled.QrCodeScanner, contentDescription = "Scan Barcode Kamera", tint = GreenDeep, modifier = Modifier.size(22.dp))
                        }
                    }
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White)
                            .border(1.dp, Line, RoundedCornerShape(14.dp))
                            .clickable { toggleViewMode() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isListMode) Icons.Filled.GridView else Icons.AutoMirrored.Filled.ViewList,
                            contentDescription = if (isListMode) "Tampilan Grid" else "Tampilan List",
                            tint = GreenDeep,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                // Barcode Mode (Retail or F&B with barcode enabled): Barcode Quick Input Bar
                if (barcodeEnabled) {
                    Spacer(Modifier.height(10.dp))
                    BarcodeInputBar(
                        onScan = { handleBarcodeScan(it) },
                        feedback = barcodeFeedback
                    )
                }

                Spacer(Modifier.height(12.dp))

                // Category filters appear only when the catalog contains user-defined categories.
                if (dynamicCategories.size > 1) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        dynamicCategories.forEach { cat ->
                            val active = cat == selectedCategory
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .then(if (active) Modifier.background(DaunBrandGradientBrush) else Modifier.background(Color.White).border(1.dp, LineSoft, RoundedCornerShape(50)))
                                    .clickable { selectedCategory = cat }
                                    .padding(horizontal = 16.dp, vertical = 9.dp)
                            ) {
                                Text(
                                    cat,
                                    color = if (active) Color.White else Ink,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                // Product grid / list with full parity with Phone mode (uses trackStock & shows qty badge)
                if (filtered.isEmpty()) {
                    EmptyState("Katalog kosong", "Tidak ada item yang sesuai kriteria pencarian.")
                } else if (isListMode) {
                    LazyColumn(
                        contentPadding = PaddingValues(bottom = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(filtered, key = { it.id }) { product ->
                            val qty = cartQtyByProduct[product.id] ?: 0
                            POSCompactListRow(
                                product = product,
                                cartQty = qty,
                                trackStock = trackStock,
                                onAdd = { vm.addToCart(product) },
                                onDecrease = { vm.decrement(product.id) }
                            )
                        }
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 172.dp),
                        contentPadding = PaddingValues(bottom = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(filtered, key = { it.id }) { product ->
                            val qty = cartQtyByProduct[product.id] ?: 0
                            Box {
                                ProductMenuCard(
                                    product = product,
                                    onClick = { vm.addToCart(product) },
                                    trackStock = trackStock
                                )
                                if (qty > 0) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(8.dp)
                                            .size(24.dp)
                                            .shadow(3.dp, CircleShape)
                                            .clip(CircleShape)
                                            .background(GreenDeep),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = qty.toString(),
                                            color = Color.White,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Right Pane: Sticky Order Summary / Cart Panel (350dp)
            Box(
                modifier = Modifier
                    .width(350.dp)
                    .fillMaxHeight()
                    .background(Color.White)
                    .border(1.dp, Line)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Pesanan", style = MaterialTheme.typography.titleLarge, color = Ink, fontWeight = FontWeight.Bold)

                        if (!isService) {
                            AdaptiveDestinationBadge(
                                category = category,
                                selectedTable = selectedTable,
                                onOpenDropdown = { tableMenuOpen = true }
                            )
                            DropdownMenu(expanded = tableMenuOpen, onDismissRequest = { tableMenuOpen = false }) {
                                val options = if (isRetail) retailCustomerOptions else fnbTableOptions
                                options.forEach { option ->
                                    DropdownMenuItem(
                                        text = { Text(option) },
                                        onClick = {
                                            vm.setTable(option)
                                            tableMenuOpen = false
                                        }
                                    )
                                }
                            }
                        }
                    }

                    // Service Duration Summary Header
                    if (isService && totalDurationMinutes > 0) {
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(GreenSoft)
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.Schedule, contentDescription = null, tint = GreenDeep, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                "Estimasi Pengerjaan: ${formatDurationMinutes(totalDurationMinutes)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = GreenDeep,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    if (cart.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Belum ada item di keranjang", style = MaterialTheme.typography.bodyMedium, color = InkSoft)
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(cart, key = { it.product.id }) { item ->
                                CartItemRow(
                                    item = item,
                                    onIncrement = { vm.increment(item.product.id) },
                                    onDecrement = { vm.decrement(item.product.id) },
                                    onRemove = { vm.removeFromCart(item.product.id) },
                                    onEditNote = { activeNoteItem = item },
                                    isService = isService
                                )
                            }
                        }
                    }

                    // Bill breakdown & Checkout button
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp)
                    ) {
                        Box(Modifier.fillMaxWidth().height(1.dp).background(Line))
                        Spacer(Modifier.height(8.dp))

                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Subtotal", style = MaterialTheme.typography.bodyMedium, color = InkSoft)
                            Text(formatRupiah(vm.cartSubtotal), style = MaterialTheme.typography.bodyMedium, color = Ink)
                        }

                        if (vm.cartDiscount > 0) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Diskon", style = MaterialTheme.typography.bodyMedium, color = Danger)
                                Text("-" + formatRupiah(vm.cartDiscount), style = MaterialTheme.typography.bodyMedium, color = Danger)
                            }
                        }

                        if (vm.cartTax > 0) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Pajak (${receiptSettings.taxPercentage}%)", style = MaterialTheme.typography.bodyMedium, color = InkSoft)
                                Text(formatRupiah(vm.cartTax), style = MaterialTheme.typography.bodyMedium, color = Ink)
                            }
                        }

                        Spacer(Modifier.height(4.dp))

                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Total", style = MaterialTheme.typography.titleMedium, color = Ink, fontWeight = FontWeight.Bold)
                            Text(formatRupiah(vm.cartTotal), style = MaterialTheme.typography.headlineSmall, color = GreenDeep, fontWeight = FontWeight.Bold)
                        }

                        Spacer(Modifier.height(10.dp))

                        Button(
                            onClick = onCheckout,
                            enabled = cart.isNotEmpty(),
                            colors = ButtonDefaults.buttonColors(containerColor = Green, contentColor = Color.White),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Text(
                                if (isService) "Buat Invoice" else "Bayar " + formatRupiah(vm.cartTotal),
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                        }
                    }
                }
            }
        }
    } else {
        // Phone Layout (390px design)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Bg)
        ) {
            // Seamless POS Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Bg)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        when {
                            isService -> "Kasir Jasa"
                            isRetail -> "Kasir Retail"
                            else -> "Kasir"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = Ink,
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                if (!isService) {
                    AdaptiveDestinationBadge(
                        category = category,
                        selectedTable = selectedTable,
                        onOpenDropdown = { tableMenuOpen = true },
                        compact = compactPhone
                    )
                    DropdownMenu(expanded = tableMenuOpen, onDismissRequest = { tableMenuOpen = false }) {
                        val options = if (isRetail) customRetailTiers else customFnbTables
                        options.forEach { option ->
                            DropdownMenuItem(
                                text = { Text(option) },
                                onClick = {
                                    vm.setTable(option)
                                    tableMenuOpen = false
                                }
                            )
                        }
                    }
                }
            }

            // Smart Search Bar (+ integrated Retail Barcode scan) & Grid/List Toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = {
                        Text(
                            when {
                                barcodeEnabled -> "Cari ${category.itemLabel.lowercase()} atau scan barcode…"
                                isService -> "Cari layanan, paket…"
                                else -> "Cari menu…"
                            },
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = {
                        Icon(Icons.Filled.Search, contentDescription = null, tint = InkSoft, modifier = Modifier.size(19.dp))
                    },
                    trailingIcon = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (searchQuery.isNotBlank()) {
                                IconButton(onClick = { searchQuery = "" }, modifier = Modifier.size(32.dp)) {
                                    Icon(Icons.Filled.Close, contentDescription = "Bersihkan", tint = InkSoft, modifier = Modifier.size(16.dp))
                                }
                            }
                            if (barcodeEnabled) {
                                IconButton(
                                    onClick = {
                                        if (searchQuery.isNotBlank()) {
                                            handleBarcodeScan(searchQuery)
                                            searchQuery = ""
                                        } else {
                                            showCameraScanner = true
                                        }
                                    },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(Icons.Filled.QrCodeScanner, contentDescription = "Scan Kamera Barcode", tint = GreenDeep, modifier = Modifier.size(19.dp))
                                }
                            }
                        }
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(
                        onSearch = {
                            if (barcodeEnabled && searchQuery.isNotBlank()) {
                                handleBarcodeScan(searchQuery)
                                searchQuery = ""
                            }
                        }
                    ),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color.White,
                        unfocusedContainerColor = Color.White,
                        focusedBorderColor = GreenDeep,
                        unfocusedBorderColor = if (barcodeEnabled) GreenDeep.copy(alpha = 0.45f) else LineSoft,
                        cursorColor = GreenDeep
                    ),
                    modifier = Modifier.weight(1f)
                )

                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .shadow(2.dp, RoundedCornerShape(14.dp), ambientColor = Color(0x14101828))
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White)
                        .border(1.dp, Mint, RoundedCornerShape(14.dp))
                        .clickable { toggleViewMode() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isListMode) Icons.Filled.GridView else Icons.AutoMirrored.Filled.ViewList,
                        contentDescription = if (isListMode) "Tampilan Grid" else "Tampilan List",
                        tint = GreenDeep,
                        modifier = Modifier.size(21.dp)
                    )
                }
            }

            if (barcodeEnabled && barcodeFeedback != null) {
                Text(
                    text = barcodeFeedback.orEmpty(),
                    style = MaterialTheme.typography.labelSmall,
                    color = GreenDeep,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 2.dp)
                )
            }

            // Category filters stay hidden until the user creates categories.
            if (dynamicCategories.size > 1) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    dynamicCategories.forEach { cat ->
                        val active = cat == selectedCategory
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .then(if (active) Modifier.background(DaunBrandGradientBrush) else Modifier.background(Color.White).border(1.dp, LineSoft, RoundedCornerShape(50)))
                                .clickable { selectedCategory = cat }
                                .padding(horizontal = 16.dp, vertical = 8.dp)
                        ) {
                            Text(
                                cat,
                                color = if (active) Color.White else Ink,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    }
                }
            }

            // Product Grid OR Compact List
            val cartQtyByProduct = remember(cart) { cart.associate { it.product.id to it.quantity } }
            Box(Modifier.weight(1f)) {
                if (filtered.isEmpty()) {
                    EmptyState(
                        title = if (searchQuery.isNotBlank()) "Tidak ditemukan" else "Katalog kosong",
                        subtitle = if (searchQuery.isNotBlank()) "Coba kata kunci atau SKU lain." else "Belum ada item. Tambahkan dari tab katalog untuk mulai transaksi.",
                        icon = if (searchQuery.isNotBlank()) Icons.Filled.Search else Icons.Filled.Storefront
                    )
                } else if (isListMode) {
                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(filtered, key = { it.id }) { product ->
                            val qty = cartQtyByProduct[product.id] ?: 0
                            POSCompactListRow(
                                product = product,
                                cartQty = qty,
                                trackStock = trackStock,
                                onAdd = { vm.addToCart(product) },
                                onDecrease = { vm.decrement(product.id) }
                            )
                        }
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 155.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(filtered, key = { it.id }) { product ->
                            val qty = cartQtyByProduct[product.id] ?: 0
                            Box {
                                ProductMenuCard(
                                    product = product,
                                    onClick = { vm.addToCart(product) },
                                    trackStock = trackStock
                                )
                                if (qty > 0) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(8.dp)
                                            .size(24.dp)
                                            .shadow(3.dp, CircleShape)
                                            .clip(CircleShape)
                                            .background(GreenDeep),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = qty.toString(),
                                            color = Color.White,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Auto-Hide Emerald Checkout Bar (hidden completely when cart is empty!)
            AnimatedVisibility(
                visible = cart.isNotEmpty(),
                enter = slideInVertically(initialOffsetY = { it / 2 }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it / 2 }) + fadeOut()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 14.dp, top = 6.dp, bottom = 12.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .shadow(8.dp, RoundedCornerShape(18.dp), ambientColor = Color(0x4518471B), spotColor = Color(0x4518471B))
                            .clip(RoundedCornerShape(18.dp))
                            .background(com.daunpos.app.ui.theme.DaunHeroGradientBrush)
                            .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(18.dp))
                            .clickable { showCartSheet = true }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.White.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = cart.sumOf { it.quantity }.toString(),
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        Spacer(Modifier.width(11.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = if (isService) "Total Layanan" else "Total Pesanan · $selectedTable",
                                fontSize = 10.5.sp,
                                color = Color(0xFFD8F1D2),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = formatRupiah(vm.cartTotal),
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(Color.White.copy(alpha = 0.18f))
                                .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(50))
                                .padding(horizontal = 14.dp, vertical = 7.dp)
                        ) {
                            Text(
                                text = if (isService) "Buat Invoice →" else "Bayar →",
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }

    if (showCameraScanner) {
        com.daunpos.app.ui.components.BarcodeScannerDialog(
            title = "Scan Barcode Produk",
            onDetected = { code ->
                showCameraScanner = false
                handleBarcodeScan(code)
            },
            onDismiss = { showCameraScanner = false }
        )
    }

    if (showCartSheet) {
        ModalBottomSheet(
            onDismissRequest = { showCartSheet = false },
            sheetState = cartSheetState,
            containerColor = Color.White
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Tinjau Pesanan", style = MaterialTheme.typography.titleLarge, color = Ink, fontWeight = FontWeight.Bold)
                        Text("${cart.sumOf { it.quantity }} item · $selectedTable", style = MaterialTheme.typography.bodySmall, color = InkSoft)
                    }
                    if (isService && totalDurationMinutes > 0) {
                        Text(formatDurationMinutes(totalDurationMinutes), style = MaterialTheme.typography.labelMedium, color = GreenDeep, fontWeight = FontWeight.Bold)
                    }
                }

                cart.forEach { item ->
                    CartItemRow(
                        item = item,
                        onIncrement = { vm.increment(item.product.id) },
                        onDecrement = { vm.decrement(item.product.id) },
                        onRemove = { vm.removeFromCart(item.product.id) },
                        onEditNote = { activeNoteItem = item },
                        isService = isService
                    )
                }

                Box(Modifier.fillMaxWidth().height(1.dp).background(Line))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Subtotal", color = InkSoft, style = MaterialTheme.typography.bodyMedium)
                    Text(formatRupiah(vm.cartSubtotal), color = Ink, style = MaterialTheme.typography.bodyMedium)
                }
                if (vm.cartDiscount > 0) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Diskon", color = Danger, style = MaterialTheme.typography.bodyMedium)
                        Text("-${formatRupiah(vm.cartDiscount)}", color = Danger, style = MaterialTheme.typography.bodyMedium)
                    }
                }
                if (vm.cartTax > 0) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Pajak (${receiptSettings.taxPercentage}%)", color = InkSoft, style = MaterialTheme.typography.bodyMedium)
                        Text(formatRupiah(vm.cartTax), color = Ink, style = MaterialTheme.typography.bodyMedium)
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Total", color = Ink, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(formatRupiah(vm.cartTotal), color = GreenDeep, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                }
                Button(
                    onClick = {
                        showCartSheet = false
                        onCheckout()
                    },
                    enabled = cart.isNotEmpty() && vm.cartTotal > 0,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = GreenDeep,
                        contentColor = Color.White,
                        disabledContainerColor = GreenSoft,
                        disabledContentColor = InkSoft
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(52.dp)
                ) {
                    Text(if (isService) "Lanjut ke Invoice" else "Lanjut ke Pembayaran", fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(8.dp))
            }
        }
    }

    // Personal-use checkout keeps order notes without employee assignment.
    activeNoteItem?.let { item ->
        ItemNoteDialog(
            item = item,
            isService = isService,
            onDismiss = { activeNoteItem = null },
            onSave = { note -> vm.updateItemNote(item.product.id, note) }
        )
    }
}

@Composable
private fun AdaptiveDestinationBadge(
    category: BusinessCategory,
    selectedTable: String,
    onOpenDropdown: () -> Unit,
    compact: Boolean = false
) {
    val icon = when (category) {
        BusinessCategory.SERVICE -> Icons.Filled.MiscellaneousServices
        BusinessCategory.RETAIL -> Icons.Filled.Storefront
        BusinessCategory.FNB -> Icons.Filled.TableRestaurant
    }
    val label = if (category == BusinessCategory.SERVICE && selectedTable == "Take Away") {
        "Layanan"
    } else {
        selectedTable
    }
    val displayLabel = if (compact) {
        when (label) {
            "Pelanggan Umum" -> "Umum"
            "Online / Kurir" -> "Online"
            else -> label
        }
    } else label

    Box {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(GreenSoft)
                .clickable(onClick = onOpenDropdown)
                .padding(horizontal = if (compact) 8.dp else 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = GreenDeep, modifier = Modifier.size(if (compact) 14.dp else 16.dp))
            Spacer(Modifier.width(if (compact) 4.dp else 6.dp))
            Text(displayLabel, style = MaterialTheme.typography.labelMedium, color = GreenDeep, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun BarcodeInputBar(
    onScan: (String) -> Unit,
    feedback: String?,
    modifier: Modifier = Modifier
) {
    var code by remember { mutableStateOf("") }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = code,
                onValueChange = { code = it },
                placeholder = { Text("Scan Barcode atau ketik SKU (Enter)...") },
                leadingIcon = {
                    Icon(Icons.Filled.QrCodeScanner, contentDescription = "Barcode", tint = GreenDeep)
                },
                trailingIcon = {
                    if (code.isNotBlank()) {
                        IconButton(onClick = {
                            onScan(code)
                            code = ""
                        }) {
                            Icon(Icons.Filled.Add, contentDescription = "Tambah", tint = GreenDeep)
                        }
                    }
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = {
                    if (code.isNotBlank()) {
                        onScan(code)
                        code = ""
                    }
                }),
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = Color.White,
                    unfocusedContainerColor = Color.White,
                    focusedBorderColor = Green,
                    unfocusedBorderColor = Line
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (!feedback.isNullOrBlank()) {
            Spacer(Modifier.height(4.dp))
            Text(
                feedback,
                style = MaterialTheme.typography.labelSmall,
                color = if (feedback.startsWith("✓")) GreenDeep else Danger,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(start = 12.dp)
            )
        }
    }
}

@Composable
private fun CartItemRow(
    item: CartItem,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
    onRemove: () -> Unit,
    onEditNote: () -> Unit,
    isService: Boolean = false
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isService) {
                Icon(
                    Icons.Filled.MiscellaneousServices,
                    contentDescription = null,
                    tint = GreenDeep,
                    modifier = Modifier.size(20.dp)
                )
            } else {
                Icon(
                    Icons.Filled.Image,
                    contentDescription = null,
                    tint = GreenDeep,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(item.product.name, style = MaterialTheme.typography.bodyMedium, color = Ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(formatRupiah(item.product.price), style = MaterialTheme.typography.labelSmall, color = InkSoft)
                    Text("/ ${item.product.unitLabel}", style = MaterialTheme.typography.labelSmall, color = InkSoft)
                    if (item.product.durationMinutes > 0) {
                        Spacer(Modifier.width(6.dp))
                        Text("· ${formatDurationMinutes(item.product.durationMinutes)}", style = MaterialTheme.typography.labelSmall, color = GreenDeep, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(GreenSoft)
                        .clickable { onDecrement() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.Remove, contentDescription = null, tint = GreenDeep, modifier = Modifier.size(16.dp))
                }
                Text(
                    "${item.quantity} ${item.product.unitLabel}",
                    modifier = Modifier.padding(horizontal = 8.dp),
                    style = MaterialTheme.typography.titleSmall,
                    color = Ink,
                    maxLines = 1
                )
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(GreenDeep)
                        .clickable { onIncrement() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                }
            }
            Spacer(Modifier.width(4.dp))
            IconButton(onClick = onRemove, modifier = Modifier.size(28.dp)) {
                Icon(Icons.Filled.Close, contentDescription = "Hapus", tint = InkSoft, modifier = Modifier.size(16.dp))
            }
        }

        TextButton(
            onClick = onEditNote,
            contentPadding = PaddingValues(horizontal = 0.dp, vertical = 2.dp)
        ) {
            Icon(
                Icons.Filled.EditNote,
                contentDescription = null,
                tint = if (item.note.isNotBlank()) GreenDeep else InkSoft,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(4.dp))
            Text(
                when {
                    item.note.isNotBlank() -> "Ubah catatan"
                    isService -> "Tambah catatan / permintaan pelanggan"
                    else -> "Tambah catatan"
                },
                color = if (item.note.isNotBlank()) GreenDeep else InkSoft,
                style = MaterialTheme.typography.labelSmall
            )
        }

        if (item.note.isNotBlank()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 30.dp, top = 2.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(0xFFF1F3F5))
                    .padding(horizontal = 6.dp, vertical = 3.dp)
            ) {
                Text(
                    "Catatan: ${item.note}",
                    fontSize = 10.sp,
                    color = Ink,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun ItemNoteDialog(
    item: CartItem,
    isService: Boolean = false,
    onDismiss: () -> Unit,
    onSave: (note: String) -> Unit
) {
    var note by remember(item.product.id) { mutableStateOf(item.note) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                (if (isService) "Catatan Layanan: " else "Catatan Item: ") + item.product.name,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp
            )
        },
        text = {
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text(if (isService) "Permintaan pelanggan (opsional)" else "Catatan pesanan (opsional)") },
                placeholder = {
                    Text(
                        if (isService) "Contoh: model potongan, warna, ukuran, kondisi barang, atau instruksi khusus..."
                        else "Contoh: tanpa gula, warna hitam, layanan ekspres..."
                    )
                },
                maxLines = 3,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(note.trim())
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = Green)
            ) {
                Text("Simpan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal")
            }
        }
    )
}


@Composable
private fun POSCompactListRow(
    product: Product,
    cartQty: Int,
    trackStock: Boolean,
    onAdd: () -> Unit,
    onDecrease: () -> Unit
) {
    val outOfStock = !product.available || (trackStock && product.stock <= 0)
    val inCart = cartQty > 0
    val shape = RoundedCornerShape(15.dp)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = if (inCart) 4.dp else 2.dp,
                shape = shape,
                ambientColor = Color(0x14101828),
                spotColor = Color(0x12101828)
            )
            .clip(shape)
            .background(if (inCart) com.daunpos.app.ui.theme.GreenTintSelected else Color.White)
            .border(
                width = if (inCart) 1.5.dp else 1.dp,
                color = if (inCart) GreenDeep else LineSoft,
                shape = shape
            )
            .clickable(enabled = !outOfStock, onClick = onAdd)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.size(44.dp)) {
            com.daunpos.app.ui.components.ProductThumbnail(
                product = product,
                height = 44,
                fallbackIcon = if (trackStock) null else Icons.Filled.MiscellaneousServices
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = product.name,
                style = MaterialTheme.typography.titleSmall,
                color = if (outOfStock) InkSoft else Ink,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            val meta = buildList {
                if (product.barcodeSku.isNotBlank()) add(product.barcodeSku)
                if (product.durationMinutes > 0) add("⏱ ${formatDurationMinutes(product.durationMinutes)}")
                if (trackStock) add(if (outOfStock) "Habis" else "Stok ${product.stock}")
            }.joinToString(" · ")
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (meta.isNotBlank()) {
                    Text(
                        text = "$meta · ",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (outOfStock) Danger else InkSoft,
                        maxLines = 1
                    )
                }
                Text(
                    text = formatRupiah(product.price),
                    style = MaterialTheme.typography.labelLarge,
                    color = GreenDeep,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1
                )
            }
        }

        Spacer(Modifier.width(10.dp))

        if (inCart) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(Color.White)
                        .border(1.dp, LineSoft, RoundedCornerShape(9.dp))
                        .clickable(onClick = onDecrease),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.Remove, contentDescription = "Kurangi", tint = Ink, modifier = Modifier.size(15.dp))
                }
                Text(
                    text = cartQty.toString(),
                    style = MaterialTheme.typography.titleSmall,
                    color = GreenDeep,
                    fontWeight = FontWeight.ExtraBold
                )
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(DaunBrandGradientBrush)
                        .clickable(enabled = !outOfStock, onClick = onAdd),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Tambah", tint = Color.White, modifier = Modifier.size(15.dp))
                }
            }
        } else {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (outOfStock) Line else GreenSoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = "Tambah",
                    tint = if (outOfStock) InkSoft else GreenDeep,
                    modifier = Modifier.size(17.dp)
                )
            }
        }
    }
}
