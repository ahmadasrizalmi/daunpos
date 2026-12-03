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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MiscellaneousServices
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.material3.AlertDialog
import com.daunpos.app.ui.components.DaunPOSButton as Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.daunpos.app.DaunPOSViewModel
import com.daunpos.app.data.Product
import com.daunpos.app.data.formatRupiah
import com.daunpos.app.data.formatDurationMinutes
import com.daunpos.app.ui.components.ProductThumbnail
import com.daunpos.app.ui.theme.Bg
import com.daunpos.app.ui.theme.Danger
import com.daunpos.app.ui.theme.Green
import com.daunpos.app.ui.theme.GreenDeep
import com.daunpos.app.ui.theme.GreenSoft
import com.daunpos.app.ui.theme.Ink
import com.daunpos.app.ui.theme.InkSoft
import com.daunpos.app.ui.theme.Line
import coil.compose.AsyncImage
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun MenuManagementScreen(
    vm: DaunPOSViewModel,
    onOpenBarcodeLabels: () -> Unit = {}
) {
    val products by vm.products.collectAsState()
    val storeProfile by vm.storeProfile.collectAsState()
    val fnbTrackStock by vm.fnbTrackStock.collectAsState()
    val fnbBarcodeEnabled by vm.fnbBarcodeEnabled.collectAsState()
    val itemLabel = storeProfile.businessCategory.itemLabel
    val trackStock = com.daunpos.app.data.InventoryPolicy.tracksStock(storeProfile.businessCategory, fnbTrackStock)
    val barcodeEnabled = com.daunpos.app.data.BarcodePolicy.isEnabled(storeProfile.businessCategory, fnbBarcodeEnabled)
    val categoryOptions = remember(products) {
        listOf("Semua") + products.map { it.category }.filter { it.isNotBlank() }.distinct()
    }
    var query by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("") }
    var category by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("Semua") }
    var editing by remember { mutableStateOf<Product?>(null) }
    var showDialog by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }

    // Owner protection for delete
    var deleteCandidate by remember { mutableStateOf<String?>(null) }
    var ownerPin by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    val filtered = products.filter {
        (category == "Semua" || it.category == category) &&
            (it.name.contains(query, ignoreCase = true) ||
                (barcodeEnabled && it.barcodeSku.contains(query, ignoreCase = true)))
    }

    Box(Modifier.fillMaxSize().background(Bg)) {
        Column(Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, top = 20.dp, end = 20.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Manajemen $itemLabel", style = MaterialTheme.typography.headlineSmall, color = Ink, fontWeight = FontWeight.Bold)
                    Text(
                        if (trackStock) "${products.size} $itemLabel · ${products.count { it.available && it.stock > 0 }} tersedia"
                        else "${products.size} $itemLabel · ${products.count { it.available }} aktif",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSoft
                    )
                }
                if (barcodeEnabled) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(GreenSoft)
                            .border(1.dp, com.daunpos.app.ui.theme.Mint, RoundedCornerShape(50))
                            .clickable(onClick = onOpenBarcodeLabels)
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(Icons.Filled.Print, contentDescription = null, tint = GreenDeep, modifier = Modifier.size(15.dp))
                        Text("Cetak Label", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = GreenDeep)
                    }
                    Spacer(Modifier.width(8.dp))
                }
                if (androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp >= 840) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(com.daunpos.app.ui.theme.DaunBrandGradientBrush)
                            .clickable {
                                editing = null
                                showDialog = true
                            }
                            .padding(horizontal = 14.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = "Tambah $itemLabel", tint = Color.White, modifier = Modifier.size(18.dp))
                        Text("Tambah $itemLabel", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
            }

            // Search
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                placeholder = { Text("Cari nama $itemLabel...") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = InkSoft) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = Color.White,
                    unfocusedContainerColor = Color.White,
                    focusedBorderColor = Green,
                    unfocusedBorderColor = Line,
                    cursorColor = GreenDeep
                )
            )

            // Show filters only after the user has created at least one category.
            if (categoryOptions.size > 1) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    categoryOptions.forEach { cat ->
                        val active = cat == category
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .then(if (active) Modifier.background(com.daunpos.app.ui.theme.DaunBrandGradientBrush) else Modifier.background(Color.White).border(1.dp, com.daunpos.app.ui.theme.LineSoft, RoundedCornerShape(50)))
                                .clickable { category = cat }
                                .padding(horizontal = 16.dp, vertical = 8.dp)
                        ) {
                            Text(cat, color = if (active) Color.White else Ink, style = MaterialTheme.typography.labelMedium, fontWeight = if (active) FontWeight.Bold else FontWeight.Medium)
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            LazyColumn(
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 90.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(filtered, key = { it.id }) { product ->
                    ProductRow(
                        product = product,
                        trackStock = trackStock,
                        onToggle = { vm.toggleProductAvailable(product.id) },
                        onEdit = {
                            editing = product
                            showDialog = true
                        },
                        onDelete = {
                            deleteCandidate = product.id
                        }
                    )
                }
            }
        }

        if (androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp < 840) {
            val fabShape = RoundedCornerShape(18.dp)
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(24.dp)
                    .size(58.dp)
                    .shadow(
                        elevation = 8.dp,
                        shape = fabShape,
                        ambientColor = Color(0x452F7D32),
                        spotColor = Color(0x452F7D32)
                    )
                    .clip(fabShape)
                    .background(com.daunpos.app.ui.theme.DaunBrandGradientBrush)
                    .clickable {
                        editing = null
                        showDialog = true
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Filled.Add,
                    contentDescription = "Tambah $itemLabel",
                    tint = Color.White,
                    modifier = Modifier.size(28.dp)
                )
            }
        }
    }

    if (showDialog) {
        androidx.compose.runtime.key(editing?.id ?: "__new__") {
            ProductDialog(
                initial = editing,
                nextId = vm.nextProductId(),
                existingCategories = products.map { it.category }.distinct().filter { it.isNotBlank() },
                itemLabel = itemLabel,
                trackStock = trackStock,
                barcodeEnabled = barcodeEnabled,
                onGenerateBarcode = { vm.generateNextBarcodeCode() },
                onResolveBarcode = { code, cb -> vm.resolveProductBarcode(code, cb) },
                onDuplicateAddStock = { dup ->
                    vm.incrementProductStock(dup.id, 1)
                    showDialog = false
                },
                onDuplicateEdit = { dup ->
                    editing = dup
                },
                onDismiss = { showDialog = false },
                onUploadDigitalFile = { fileName, mime, bytes, cb ->
                    vm.uploadDigitalProductFile(fileName, mime, bytes, cb)
                },
                onSave = { product ->
                    vm.upsertProduct(product)
                    showDialog = false
                }
            )
        }
    }

    // Owner PIN confirmation for delete
    deleteCandidate?.let { id ->
        AlertDialog(
            onDismissRequest = { deleteCandidate = null; ownerPin = ""; pinError = null },
            title = { Text("Hapus $itemLabel (Otorisasi Pemilik)") },
            text = {
                Column {
                    Text("Menghapus $itemLabel memerlukan otorisasi PIN pemilik.", style = MaterialTheme.typography.bodyMedium, color = InkSoft)
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = ownerPin,
                        onValueChange = { if (it.length <= 6 && it.all { c -> c.isDigit() }) ownerPin = it },
                        label = { Text("PIN Pemilik (4–6 digit)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                        isError = pinError != null
                    )
                    if (pinError != null) {
                        Text(pinError ?: "", color = Danger, style = MaterialTheme.typography.labelSmall)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        scope.launch {
                            val valid = vm.verifyOwnerPin(ownerPin)
                            if (valid) {
                                vm.deleteProduct(id)
                                deleteCandidate = null
                                ownerPin = ""
                                pinError = null
                            } else {
                                pinError = "PIN pemilik salah."
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Danger)
                ) {
                    Text("Hapus")
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteCandidate = null; ownerPin = ""; pinError = null }) {
                    Text("Batal")
                }
            }
        )
    }
}

@Composable
private fun ProductRow(
    product: Product,
    trackStock: Boolean,
    onToggle: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    com.daunpos.app.ui.components.LuxuryCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 17.dp,
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
        Box(modifier = Modifier.size(52.dp)) {
            ProductThumbnail(
                product = product,
                height = 52,
                fallbackIcon = if (trackStock) null else Icons.Filled.MiscellaneousServices
            )
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(product.name, style = MaterialTheme.typography.titleSmall, color = Ink, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            val metadata = buildList {
                if (product.category.isNotBlank()) add(product.category)
                if (!trackStock && product.unitLabel.isNotBlank()) add(product.unitLabel)
                if (product.durationMinutes > 0) add(formatDurationMinutes(product.durationMinutes))
                if (trackStock) add("Stok: ${product.stock} ${product.unitLabel}")
                if (product.isDigital) add("File digital")
            }.joinToString(" · ")
            if (metadata.isNotBlank()) {
                Text(
                    metadata,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (trackStock && product.stock <= 5) Danger else InkSoft
                )
            }
            Spacer(Modifier.height(2.dp))
            Text("${formatRupiah(product.price)} / ${product.unitLabel}", style = MaterialTheme.typography.bodyMedium, color = GreenDeep, fontWeight = FontWeight.SemiBold)
            if (product.description.isNotBlank()) {
                Text(product.description, style = MaterialTheme.typography.labelSmall, color = InkSoft, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Switch(
                checked = product.available && (!trackStock || product.stock > 0),
                onCheckedChange = { onToggle() },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = Green,
                    uncheckedThumbColor = Color.White,
                    uncheckedTrackColor = Line
                )
            )
            IconButton(onClick = onEdit, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Filled.Edit, contentDescription = "Edit", tint = InkSoft, modifier = Modifier.size(20.dp))
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Filled.Delete, contentDescription = "Hapus", tint = Danger, modifier = Modifier.size(20.dp))
            }
        }
        }
    }
}

@Composable
private fun ProductDialog(
    initial: Product?,
    nextId: String,
    existingCategories: List<String> = emptyList(),
    itemLabel: String,
    trackStock: Boolean,
    barcodeEnabled: Boolean,
    onGenerateBarcode: () -> String = { "" },
    onResolveBarcode: (String, (com.daunpos.app.data.barcode.BarcodeScanResolution) -> Unit) -> Unit = { code, cb ->
        cb(com.daunpos.app.data.barcode.BarcodeScanResolution.NotFound(code, ""))
    },
    onDuplicateAddStock: (Product) -> Unit = {},
    onDuplicateEdit: (Product) -> Unit = {},
    onDismiss: () -> Unit,
    onUploadDigitalFile: (
        String,
        String,
        ByteArray,
        (com.daunpos.app.data.DigitalFileUploadResult) -> Unit
    ) -> Unit = { _, _, _, cb ->
        cb(com.daunpos.app.data.DigitalFileUploadResult(false, message = "Upload tidak tersedia."))
    },
    onSave: (Product) -> Unit
) {
    val isEdit = initial != null
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var priceText by remember { mutableStateOf(initial?.price?.toString() ?: "") }
    var stockText by remember { mutableStateOf(initial?.stock?.toString() ?: "0") }
    var costPriceText by remember { mutableStateOf(initial?.costPrice?.toString() ?: "0") }
    var formError by remember { mutableStateOf<String?>(null) }
    var category by remember { mutableStateOf(initial?.category.orEmpty()) }
    var barcodeSku by remember { mutableStateOf(initial?.barcodeSku ?: "") }
    val initialDurationMinutes = initial?.durationMinutes ?: 0
    var durationUnit by remember {
        mutableStateOf(
            when {
                initialDurationMinutes > 0 && initialDurationMinutes % 1440 == 0 -> "Hari"
                initialDurationMinutes > 0 && initialDurationMinutes % 60 == 0 -> "Jam"
                else -> "Menit"
            }
        )
    }
    var durationMinutesText by remember {
        mutableStateOf(
            when (durationUnit) {
                "Hari" -> if (initialDurationMinutes > 0) (initialDurationMinutes / 1440).toString() else ""
                "Jam" -> if (initialDurationMinutes > 0) (initialDurationMinutes / 60).toString() else ""
                else -> initialDurationMinutes.takeIf { it > 0 }?.toString() ?: ""
            }
        )
    }
    var description by remember { mutableStateOf(initial?.description ?: "") }
    var unitLabel by remember {
        mutableStateOf(
            initial?.unitLabel?.takeIf { it != "unit" }
                ?: if (itemLabel == "Layanan") "layanan" else ""
        )
    }
    var imageUrl by remember { mutableStateOf(initial?.imageUrl ?: "") }
    var isDigital by remember { mutableStateOf(initial?.isDigital ?: false) }
    var digitalFileUrl by remember { mutableStateOf(initial?.digitalFileUrl ?: "") }
    var digitalFileName by remember { mutableStateOf(initial?.digitalFileName ?: "") }
    var digitalUploadStatus by remember { mutableStateOf<String?>(null) }
    var digitalUploading by remember { mutableStateOf(false) }
    var showUrlInput by remember { mutableStateOf(initial?.imageUrl?.startsWith("http", true) == true) }
    var imageError by remember { mutableStateOf<String?>(null) }
    var catExpanded by remember { mutableStateOf(false) }
    var durationUnitExpanded by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val imageScope = rememberCoroutineScope()

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            imageScope.launch {
                val copied = runCatching {
                    withContext(Dispatchers.IO) {
                        val mime = context.contentResolver.getType(uri).orEmpty()
                        val extension = when (mime.lowercase()) {
                            "image/png" -> "png"
                            "image/webp" -> "webp"
                            "image/gif" -> "gif"
                            else -> "jpg"
                        }
                        val directory = File(context.filesDir, "product-images").apply { mkdirs() }
                        val destination = File(directory, nextId + "_" + System.currentTimeMillis() + "." + extension)
                        val input = context.contentResolver.openInputStream(uri)
                            ?: error("Foto tidak dapat dibaca.")
                        input.use { source ->
                            destination.outputStream().use { output -> source.copyTo(output) }
                        }
                        Uri.fromFile(destination).toString()
                    }
                }
                copied.onSuccess {
                    imageUrl = it
                    imageError = null
                    showUrlInput = false
                }.onFailure {
                    imageError = "Foto gagal disimpan. Coba pilih gambar lain."
                }
            }
        }
    }

    // Pilih file produk digital (PDF/brosur/e-book) dari HP lalu unggah ke server BYOK.
    val digitalFilePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        digitalUploading = true
        digitalUploadStatus = "Mengunggah file ke server..."
        imageScope.launch {
            val picked = runCatching {
                withContext(Dispatchers.IO) {
                    val resolver = context.contentResolver
                    val mime = resolver.getType(uri).orEmpty().ifBlank { "application/octet-stream" }
                    val displayName = resolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)
                        ?.use { c -> if (c.moveToFirst()) c.getString(0) else null }
                        .orEmpty()
                        .ifBlank { "file-${System.currentTimeMillis()}" }
                    val size = resolver.query(uri, arrayOf(android.provider.OpenableColumns.SIZE), null, null, null)
                        ?.use { c -> if (c.moveToFirst() && !c.isNull(0)) c.getLong(0) else -1L } ?: -1L
                    if (size > com.daunpos.app.data.WebhookDeliveryClient.MAX_UPLOAD_BYTES) {
                        error("File terlalu besar (maks. 20 MB). Tempel link Google Drive saja.")
                    }
                    if (mime.startsWith("image/") && size > 5L * 1024 * 1024) {
                        error("Gambar lebih dari 5 MB (batas WhatsApp). Kecilkan ukuran gambar dulu.")
                    }
                    val bytes = resolver.openInputStream(uri)?.use { it.readBytes() }
                        ?: error("File tidak dapat dibaca.")
                    Triple(displayName, mime, bytes)
                }
            }
            picked.onSuccess { (fileName, mime, bytes) ->
                onUploadDigitalFile(fileName, mime, bytes) { res ->
                    digitalUploading = false
                    digitalUploadStatus = res.message
                    if (res.ok) {
                        digitalFileUrl = res.url
                        digitalFileName = res.fileName
                    }
                }
            }.onFailure {
                digitalUploading = false
                digitalUploadStatus = it.message ?: "File gagal dibaca."
            }
        }
    }

    val durationMultiplier = when (durationUnit) {
        "Jam" -> 60
        "Hari" -> 1440
        else -> 1
    }

    val categories = remember(existingCategories) {
        existingCategories.filter { it.isNotBlank() }.distinct()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isEdit) "Ubah $itemLabel" else "Tambah $itemLabel Baru", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                formError?.let {
                    Text(
                        it,
                        color = Danger,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                // Image selection is deliberately placed at the top of the form so offline users can find it.
                androidx.compose.material3.Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = Color(0xFFF8FAF8),
                    shape = RoundedCornerShape(14.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Line)
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (imageUrl.isNotBlank()) {
                            AsyncImage(
                                model = imageUrl,
                                contentDescription = "Foto $itemLabel",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(64.dp).clip(RoundedCornerShape(12.dp))
                            )
                        } else {
                            Box(
                                modifier = Modifier.size(64.dp).clip(RoundedCornerShape(12.dp)).background(GreenSoft),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, tint = GreenDeep, modifier = Modifier.size(30.dp))
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            TextButton(
                                onClick = { imagePicker.launch(arrayOf("image/*")) },
                                modifier = Modifier.height(48.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                            ) {
                                Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    if (imageUrl.isBlank()) "Pilih foto" else "Ganti foto",
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                            Text(
                                "Tersimpan di perangkat dan bisa digunakan offline.",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkSoft
                            )
                            if (imageUrl.isNotBlank()) {
                                TextButton(onClick = { imageUrl = "" }) { Text("Hapus foto") }
                            }
                        }
                    }
                }
                TextButton(
                    onClick = { showUrlInput = !showUrlInput },
                    modifier = Modifier.align(Alignment.Start)
                ) {
                    Text(if (showUrlInput) "Sembunyikan URL gambar" else "Opsi lanjutan: URL gambar")
                }
                if (showUrlInput) {
                    OutlinedTextField(
                        value = imageUrl,
                        onValueChange = { imageUrl = it },
                        label = { Text("URL gambar (opsional)") },
                        placeholder = { Text("https://...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                imageError?.let { Text(it, color = Danger, style = MaterialTheme.typography.bodySmall) }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nama $itemLabel") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color.White,
                        unfocusedContainerColor = Color.White,
                        focusedBorderColor = GreenDeep,
                        unfocusedBorderColor = Line,
                        focusedLabelColor = GreenDeep,
                        unfocusedLabelColor = InkSoft,
                        cursorColor = GreenDeep
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                // Category selector
                Box(Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = category,
                        onValueChange = { category = it },
                        label = { Text("Kategori (opsional)") },
                        placeholder = { Text("Tulis kategori bila diperlukan") },
                        trailingIcon = {
                            if (categories.isNotEmpty()) {
                                IconButton(onClick = { catExpanded = true }) {
                                    Icon(Icons.Filled.ArrowDropDown, contentDescription = "Pilih kategori sebelumnya")
                                }
                            }
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (categories.isNotEmpty()) {
                        DropdownMenu(
                            expanded = catExpanded,
                            onDismissRequest = { catExpanded = false },
                            modifier = Modifier.heightIn(max = 240.dp).verticalScroll(rememberScrollState())
                        ) {
                            categories.forEach { option ->
                                DropdownMenuItem(
                                    text = { Text(option) },
                                    onClick = {
                                        category = option
                                        catExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = priceText,
                    onValueChange = { v -> priceText = v.filter { it.isDigit() } },
                    label = { Text("Harga Jual (Rp)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color.White,
                        unfocusedContainerColor = Color.White,
                        focusedBorderColor = GreenDeep,
                        unfocusedBorderColor = Line,
                        focusedLabelColor = GreenDeep,
                        unfocusedLabelColor = InkSoft,
                        cursorColor = GreenDeep
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = costPriceText,
                    onValueChange = { v -> costPriceText = v.filter { it.isDigit() } },
                    label = { Text("Modal (Rp, opsional)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color.White,
                        unfocusedContainerColor = Color.White,
                        focusedBorderColor = GreenDeep,
                        unfocusedBorderColor = Line,
                        focusedLabelColor = GreenDeep,
                        unfocusedLabelColor = InkSoft,
                        cursorColor = GreenDeep
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    "Untuk menghitung profit. Isi 0 bila tidak ada biaya langsung.",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkSoft
                )

                if (trackStock) {
                    OutlinedTextField(
                        value = stockText,
                        onValueChange = { v -> stockText = v.filter { it.isDigit() } },
                        label = { Text("Jumlah stok") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = Color.White,
                            unfocusedContainerColor = Color.White,
                            focusedBorderColor = GreenDeep,
                            unfocusedBorderColor = Line,
                            focusedLabelColor = GreenDeep,
                            unfocusedLabelColor = InkSoft,
                            cursorColor = GreenDeep
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (barcodeEnabled) {
                    var showSkuCamera by remember { mutableStateOf(false) }
                    var isLookingUpBarcode by remember { mutableStateOf(false) }
                    var barcodeLookupNotice by remember { mutableStateOf<String?>(null) }
                    var pendingSuggestion by remember { mutableStateOf<com.daunpos.app.data.barcode.BarcodeProductSuggestion?>(null) }
                    var pendingDuplicate by remember { mutableStateOf<Product?>(null) }

                    if (showSkuCamera) {
                        com.daunpos.app.ui.components.BarcodeScannerDialog(
                            title = "Scan Barcode / SKU $itemLabel",
                            onDetected = { scanned ->
                                barcodeSku = scanned
                                showSkuCamera = false
                                isLookingUpBarcode = true
                                barcodeLookupNotice = null
                                onResolveBarcode(scanned) { resolution ->
                                    isLookingUpBarcode = false
                                    when (resolution) {
                                        is com.daunpos.app.data.barcode.BarcodeScanResolution.DuplicateInStore -> {
                                            if (initial?.id != resolution.product.id) {
                                                pendingDuplicate = resolution.product
                                            }
                                        }
                                        is com.daunpos.app.data.barcode.BarcodeScanResolution.FoundSuggestion -> {
                                            pendingSuggestion = resolution.suggestion
                                        }
                                        is com.daunpos.app.data.barcode.BarcodeScanResolution.NotFound -> {
                                            barcodeLookupNotice = resolution.reason.ifBlank { null }
                                        }
                                    }
                                }
                            },
                            onDismiss = { showSkuCamera = false }
                        )
                    }

                    pendingDuplicate?.let { dup ->
                        AlertDialog(
                            onDismissRequest = { pendingDuplicate = null },
                            containerColor = Color.White,
                            title = {
                                Text(
                                    "$itemLabel Sudah Terdaftar",
                                    fontWeight = FontWeight.Bold,
                                    color = Ink
                                )
                            },
                            text = {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        "${dup.name} (${dup.barcodeSku}) sudah ada di katalog toko.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Ink
                                    )
                                    Text(
                                        "Harga: ${formatRupiah(dup.price)} · Stok saat ini: ${dup.stock} ${dup.unitLabel}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = InkSoft
                                    )
                                }
                            },
                            confirmButton = {
                                Button(
                                    onClick = {
                                        pendingDuplicate = null
                                        onDuplicateAddStock(dup)
                                    }
                                ) {
                                    Text("Tambah Stok (+1)", fontWeight = FontWeight.Bold)
                                }
                            },
                            dismissButton = {
                                TextButton(
                                    onClick = {
                                        pendingDuplicate = null
                                        onDuplicateEdit(dup)
                                    }
                                ) {
                                    Text("Edit $itemLabel", color = GreenDeep, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        )
                    }

                    pendingSuggestion?.let { sug ->
                        AlertDialog(
                            onDismissRequest = { pendingSuggestion = null },
                            containerColor = Color.White,
                            title = {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    com.daunpos.app.ui.components.SoftPillBadge(
                                        text = "Ditemukan · ${sug.source.label}"
                                    )
                                    Text(
                                        sug.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = Ink
                                    )
                                }
                            },
                            text = {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("SKU: ${sug.barcode}", style = MaterialTheme.typography.bodySmall, color = InkSoft)
                                    if (sug.category.isNotBlank()) {
                                        Text("Kategori: ${sug.category}", style = MaterialTheme.typography.bodySmall, color = InkSoft)
                                    }
                                    if (sug.brand.isNotBlank()) {
                                        Text("Merk: ${sug.brand}", style = MaterialTheme.typography.bodySmall, color = InkSoft)
                                    }
                                    if (sug.unitLabel.isNotBlank()) {
                                        Text("Satuan: ${sug.unitLabel}", style = MaterialTheme.typography.bodySmall, color = InkSoft)
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        "Nama, kategori, dan satuan akan diisi otomatis. Lengkapi Harga Jual & Stok setelah ini.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = GreenDeep,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            },
                            confirmButton = {
                                Button(
                                    onClick = {
                                        name = sug.name
                                        if (category.isBlank() && sug.category.isNotBlank()) category = sug.category
                                        if (unitLabel.isBlank() && sug.unitLabel.isNotBlank()) unitLabel = sug.unitLabel
                                        if (description.isBlank() && sug.description.isNotBlank()) description = sug.description
                                        barcodeLookupNotice = "✓ Detail diisi otomatis dari ${sug.source.label}. Lengkapi harga & stok."
                                        pendingSuggestion = null
                                    }
                                ) {
                                    Text("Gunakan Data Ini", fontWeight = FontWeight.Bold)
                                }
                            },
                            dismissButton = {
                                TextButton(onClick = { pendingSuggestion = null }) {
                                    Text("Isi Manual", color = InkSoft)
                                }
                            }
                        )
                    }

                    OutlinedTextField(
                        value = barcodeSku,
                        onValueChange = { barcodeSku = it },
                        label = { Text("Barcode / SKU (opsional)") },
                        placeholder = { Text("Contoh: 899123456001") },
                        trailingIcon = {
                            IconButton(onClick = { showSkuCamera = true }) {
                                Icon(
                                    imageVector = Icons.Filled.QrCodeScanner,
                                    contentDescription = "Scan Kamera Barcode",
                                    tint = GreenDeep
                                )
                            }
                        },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = Color.White,
                            unfocusedContainerColor = Color.White,
                            focusedBorderColor = GreenDeep,
                            unfocusedBorderColor = Line,
                            focusedLabelColor = GreenDeep,
                            unfocusedLabelColor = InkSoft,
                            cursorColor = GreenDeep
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.White)
                                .border(1.dp, com.daunpos.app.ui.theme.Mint, RoundedCornerShape(10.dp))
                                .clickable { showSkuCamera = true }
                                .padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.QrCodeScanner, contentDescription = null, tint = GreenDeep, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("Scan Kamera", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = GreenDeep)
                        }
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(GreenSoft)
                                .border(1.dp, GreenDeep.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                                .clickable {
                                    val generated = onGenerateBarcode()
                                    if (generated.isNotBlank()) {
                                        barcodeSku = generated
                                        barcodeLookupNotice = "✓ Kode barcode internal ($generated) dibuat otomatis."
                                    }
                                }
                                .padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = GreenDeep, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("Buat Kode", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = GreenDeep)
                        }
                    }
                    val previewBitmap = remember(barcodeSku) {
                        if (barcodeSku.trim().length >= 3) {
                            com.daunpos.app.data.barcode.BarcodeGenerator.renderBarcodeBitmap(barcodeSku.trim(), 400, 96)
                        } else null
                    }
                    if (previewBitmap != null) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.White)
                                .border(1.dp, Line, RoundedCornerShape(12.dp))
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Image(
                                bitmap = previewBitmap.asImageBitmap(),
                                contentDescription = "Preview Barcode",
                                contentScale = ContentScale.FillWidth,
                                modifier = Modifier
                                    .fillMaxWidth(0.72f)
                                    .height(42.dp)
                            )
                            Text(
                                barcodeSku.trim(),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Ink
                            )
                        }
                    }
                    if (isLookingUpBarcode) {
                        Text(
                            "Mencari detail produk dari katalog offline / online...",
                            style = MaterialTheme.typography.labelSmall,
                            color = GreenDeep,
                            fontWeight = FontWeight.SemiBold
                        )
                    } else if (!barcodeLookupNotice.isNullOrBlank()) {
                        Text(
                            barcodeLookupNotice.orEmpty(),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (barcodeLookupNotice!!.startsWith("✓")) GreenDeep else InkSoft,
                            fontWeight = if (barcodeLookupNotice!!.startsWith("✓")) FontWeight.SemiBold else FontWeight.Normal
                        )
                    }
                }

                OutlinedTextField(
                    value = unitLabel,
                    onValueChange = { unitLabel = it.take(24) },
                    label = { Text(if (itemLabel == "Layanan") "Satuan layanan" else "Satuan jual (per item)") },
                    placeholder = {
                        Text(if (itemLabel == "Layanan") "Contoh: sesi, paket, orang, kunjungan" else "Contoh: pcs, kg, botol, box")
                    },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color.White,
                        unfocusedContainerColor = Color.White,
                        focusedBorderColor = GreenDeep,
                        unfocusedBorderColor = Line,
                        focusedLabelColor = GreenDeep,
                        unfocusedLabelColor = InkSoft,
                        cursorColor = GreenDeep
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                if (itemLabel == "Layanan") {
                    Text(
                        "Jumlah mengikuti satuan layanan, bukan durasi.",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSoft
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = durationMinutesText,
                            onValueChange = { v -> durationMinutesText = v.filter { it.isDigit() } },
                            label = { Text("Durasi (opsional)") },
                            placeholder = { Text("Contoh: 30") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = Color.White,
                                unfocusedContainerColor = Color.White,
                                focusedBorderColor = GreenDeep,
                                unfocusedBorderColor = Line
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        Box {
                            androidx.compose.material3.OutlinedButton(
                                onClick = { durationUnitExpanded = true },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.height(56.dp).width(108.dp)
                            ) {
                                Text(durationUnit, maxLines = 1)
                                Icon(Icons.Filled.ArrowDropDown, contentDescription = "Pilih satuan durasi")
                            }
                            DropdownMenu(
                                expanded = durationUnitExpanded,
                                onDismissRequest = { durationUnitExpanded = false }
                            ) {
                                listOf("Menit", "Jam", "Hari").forEach { option ->
                                    DropdownMenuItem(
                                        text = { Text(option) },
                                        onClick = {
                                            val oldMultiplier = when (durationUnit) {
                                                "Jam" -> 60
                                                "Hari" -> 1440
                                                else -> 1
                                            }
                                            val newMultiplier = when (option) {
                                                "Jam" -> 60
                                                "Hari" -> 1440
                                                else -> 1
                                            }
                                            val currentMinutes = (durationMinutesText.toIntOrNull() ?: 0) * oldMultiplier
                                            if (currentMinutes == 0 || currentMinutes % newMultiplier == 0) {
                                                durationUnit = option
                                                durationMinutesText = if (currentMinutes == 0) "" else (currentMinutes / newMultiplier).toString()
                                            } else {
                                                // Keep the exact duration instead of silently changing (e.g. 90 minutes to 90 hours).
                                                durationUnit = "Menit"
                                                durationMinutesText = currentMinutes.toString()
                                            }
                                            durationUnitExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                    Text(
                        "Durasi ini disimpan per layanan dan dihitung otomatis di keranjang.",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSoft
                    )
                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text("Catatan layanan (opsional)") },
                        placeholder = { Text("Informasi tambahan yang perlu diketahui pelanggan.") },
                        minLines = 2,
                        maxLines = 4,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = Color.White,
                            unfocusedContainerColor = Color.White,
                            focusedBorderColor = GreenDeep,
                            unfocusedBorderColor = Line
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text("Deskripsi / detail produk (opsional)") },
                        placeholder = { Text("Informasi yang ingin ditampilkan pada katalog") },
                        minLines = 2,
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // Produk digital: file dikirim otomatis ke email / WhatsApp pelanggan saat transaksi lunas.
                // Jasa tidak memakai ini; hasil jasa dikirim lewat link Drive dari detail invoice.
                if (itemLabel != "Layanan") androidx.compose.material3.Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = Color(0xFFF8FAF8),
                    shape = RoundedCornerShape(12.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Line)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("Produk Digital / Bonus File", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = Ink)
                                Text(
                                    "Brosur, katalog, menu, atau voucher (PDF / JPG / PNG) dikirim otomatis via Email & WhatsApp setelah lunas.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkSoft
                                )
                            }
                            Switch(
                                checked = isDigital,
                                onCheckedChange = { isDigital = it },
                                colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = GreenDeep)
                            )
                        }
                        if (isDigital) {
                            androidx.compose.material3.OutlinedButton(
                                onClick = { digitalFilePicker.launch(arrayOf("application/pdf", "image/jpeg", "image/png")) },
                                enabled = !digitalUploading,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Filled.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp), tint = GreenDeep)
                                Spacer(Modifier.width(6.dp))
                                Text(if (digitalUploading) "Mengunggah..." else "Pilih PDF / Gambar dari HP", color = GreenDeep)
                            }
                            OutlinedTextField(
                                value = digitalFileUrl,
                                onValueChange = { digitalFileUrl = it.trim() },
                                label = { Text("Link file (otomatis terisi / tempel link Drive)") },
                                placeholder = { Text("https://drive.google.com/file/d/...") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = digitalFileName,
                                onValueChange = { digitalFileName = it.take(80) },
                                label = { Text("Nama file untuk pelanggan (opsional)") },
                                placeholder = { Text("Brosur-DaunPOS.pdf") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text(
                                digitalUploadStatus
                                    ?: "PDF maks. 20 MB, gambar maks. 5 MB (batas WhatsApp). Link Google Drive harus diset \"Siapa saja yang memiliki link\". Upload dari HP butuh URL & API Key di Pengaturan > Auto-Kirim Produk Digital.",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (digitalUploadStatus != null && !digitalUploading && digitalFileUrl.isBlank()) Danger else InkSoft
                            )
                        }
                    }
                }


            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val price = priceText.toIntOrNull()
                    val stock = if (trackStock) stockText.toIntOrNull() else 0
                    val costPrice = costPriceText.toIntOrNull()
                    formError = when {
                        name.isBlank() -> "Nama wajib diisi."
                        price == null || price <= 0 -> "Harga jual harus lebih besar dari nol."
                        trackStock && (stock == null || stock < 0) -> "Stok harus berupa angka nol atau lebih."
                        costPrice == null || costPrice < 0 -> "Isi harga modal; masukkan 0 jika tidak ada biaya modal langsung."
                        isDigital && !(digitalFileUrl.startsWith("https://") || digitalFileUrl.startsWith("http://")) ->
                            "Produk digital wajib punya file: pilih file dari HP atau tempel link https://."
                        else -> null
                    }
                    if (formError == null) {
                        onSave(
                            Product(
                                id = initial?.id ?: nextId,
                                name = name.trim(),
                                category = category.trim(),
                                price = price!!,
                                costPrice = costPrice!!,
                                stock = stock ?: 0,
                                available = if (trackStock) (stock ?: 0) > 0 && (initial?.available ?: true) else (initial?.available ?: true),
                                barcodeSku = barcodeSku.trim(),
                                durationMinutes = (durationMinutesText.toIntOrNull() ?: 0) * durationMultiplier,
                                emoji = initial?.emoji ?: "📦",
                                colorHex = initial?.colorHex ?: 0xFFE7F4EA,
                                imageUrl = imageUrl.trim().ifBlank { null },
                                description = description.trim(),
                                unitLabel = unitLabel.trim().ifBlank {
                                    if (itemLabel == "Layanan") "layanan" else if (itemLabel == "Barang") "pcs" else "porsi"
                                },
                                isDigital = isDigital,
                                digitalFileUrl = if (isDigital) digitalFileUrl.trim() else "",
                                digitalFileName = if (isDigital) digitalFileName.trim() else ""
                            )
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = GreenDeep)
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
