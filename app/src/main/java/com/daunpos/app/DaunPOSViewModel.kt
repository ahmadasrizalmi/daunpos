package com.daunpos.app

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.daunpos.app.data.CartItem
import com.daunpos.app.data.BankAccountSettings
import com.daunpos.app.data.BusinessCategory
import com.daunpos.app.data.BusinessWorkspace
import com.daunpos.app.data.FinancialPolicy
import com.daunpos.app.data.InventoryPolicy
import com.daunpos.app.data.PaymentCompletionPolicy
import com.daunpos.app.data.StoreProfile
import com.daunpos.app.data.StoreStaff
import com.daunpos.app.data.OrderItem
import com.daunpos.app.data.PaymentMethod
import com.daunpos.app.data.PrinterSettings
import com.daunpos.app.data.Product
import com.daunpos.app.data.ReceiptSettings
import com.daunpos.app.data.ServiceInvoice
import com.daunpos.app.data.ServiceWorkStatus
import com.daunpos.app.data.ShiftRecord
import com.daunpos.app.data.Transaction
import com.daunpos.app.data.User
import com.daunpos.app.data.UserRole
import com.daunpos.app.data.qris.QrisConverter
import com.daunpos.app.printer.BluetoothPrinterManager
import com.daunpos.app.printer.BluetoothPrinterState
import com.daunpos.app.printer.ThermalPrinter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class DaunPOSViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as DaunPOSApplication
    val repository = app.repository
    val settingsStore = app.settingsStore

    val businesses: StateFlow<List<BusinessWorkspace>> = repository.businesses
    val activeBusinessId: StateFlow<String?> = repository.activeBusinessId
    val universalNotifMode: StateFlow<Boolean> = settingsStore.universalNotifMode
    val audioNotifEnabled: StateFlow<Boolean> = settingsStore.audioNotifEnabled
    val webhookEnabled: StateFlow<Boolean> = settingsStore.webhookEnabled
    val webhookUrl: StateFlow<String> = settingsStore.webhookUrl
    val webhookApiKey: StateFlow<String> = settingsStore.webhookApiKey
    val webhookWhatsAppEnabled: StateFlow<Boolean> = settingsStore.webhookWhatsAppEnabled
    val telegramSyncToken: StateFlow<String> = settingsStore.telegramSyncToken
    val telegramChatTitle: StateFlow<String> = settingsStore.telegramChatTitle

    private val _lastWebhookStatus = MutableStateFlow<String?>(null)
    val lastWebhookStatus: StateFlow<String?> = _lastWebhookStatus.asStateFlow()
    val fnbTrackStock: StateFlow<Boolean> = settingsStore.fnbTrackStock
    val fnbBarcodeEnabled: StateFlow<Boolean> = settingsStore.fnbBarcodeEnabled
    val barcodeFormat: StateFlow<com.daunpos.app.data.barcode.BarcodeFormatOption> = settingsStore.barcodeFormat
    val barcodePrefix: StateFlow<String> = settingsStore.barcodePrefix
    val onlineBarcodeLookupEnabled: StateFlow<Boolean> = settingsStore.onlineBarcodeLookupEnabled
    val ownerLockConfig: StateFlow<com.daunpos.app.data.security.OwnerLockConfig> = settingsStore.ownerLockConfig
    val hasOwnerRecoveryPhrase: StateFlow<Boolean> = settingsStore.hasOwnerRecoveryPhrase
    val isCashierMode: StateFlow<Boolean> = settingsStore.isCashierMode
    val activeCashierName: StateFlow<String> = settingsStore.activeCashierName

    private val auditLogger = com.daunpos.app.data.security.ActivityAuditLogger(
        java.io.File(application.filesDir, "audit")
    )
    private val _auditLogs = MutableStateFlow<List<com.daunpos.app.data.security.ActivityAuditEntry>>(emptyList())
    val auditLogs: StateFlow<List<com.daunpos.app.data.security.ActivityAuditEntry>> = _auditLogs.asStateFlow()

    @Volatile
    private var consecutivePinFailures: Int = 0

    init {
        viewModelScope.launch(Dispatchers.IO) {
            com.daunpos.app.data.security.ActivityAuditLogger.cleanupExpiredPhotos(
                photosRootDir = com.daunpos.app.data.security.AuditCameraManager.photosRootDir(application),
                retentionDays = settingsStore.ownerLockConfig.value.retentionDays
            )
        }
    }

    private val offlineBarcodeCatalog = com.daunpos.app.data.barcode.OfflineBarcodeCatalog(
        java.io.File(application.filesDir, "catalog")
    )
    private val barcodeLookupService = com.daunpos.app.data.barcode.BarcodeLookupService(offlineBarcodeCatalog)
    private val _offlineCatalogStatus = MutableStateFlow(offlineBarcodeCatalog.currentStatus())
    val offlineCatalogStatus: StateFlow<com.daunpos.app.data.barcode.OfflineCatalogStatus> = _offlineCatalogStatus.asStateFlow()
    val whatsappTemplate: StateFlow<String> = settingsStore.whatsappTemplate
    val fnbTables: StateFlow<List<String>> = settingsStore.fnbTables
    val retailCustomerTiers: StateFlow<List<String>> = settingsStore.retailCustomerTiers
    val promoRules: StateFlow<List<com.daunpos.app.data.PromoRule>> = settingsStore.promoRules

    val products: StateFlow<List<Product>> =
        repository.products.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val transactions: StateFlow<List<Transaction>> =
        repository.transactions.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val serviceInvoices: StateFlow<List<ServiceInvoice>> =
        repository.serviceInvoices.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val receiptSettings: StateFlow<ReceiptSettings> =
        repository.receiptSettings.stateIn(viewModelScope, SharingStarted.Eagerly, ReceiptSettings())
    val staticQris: StateFlow<String> =
        repository.staticQris.stateIn(viewModelScope, SharingStarted.Eagerly, "")
    val bankAccountSettings: StateFlow<BankAccountSettings> =
        repository.bankAccountSettings.stateIn(viewModelScope, SharingStarted.Eagerly, BankAccountSettings())
    val isOnboardingCompleted: StateFlow<Boolean> =
        repository.isOnboardingCompleted.stateIn(
            viewModelScope,
            SharingStarted.Eagerly,
            repository.businesses.value.isNotEmpty()
        )
    val storeProfile: StateFlow<StoreProfile> =
        repository.storeProfile.stateIn(viewModelScope, SharingStarted.Eagerly, StoreProfile())
    val staffList: StateFlow<List<StoreStaff>> =
        repository.staffList.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    fun completeOnboarding(
        name: String,
        category: BusinessCategory,
        address: String,
        phone: String,
        staticQris: String,
        isMultiUser: Boolean,
        ownerPin: String,
        cashierPin: String? = null,
        onDone: () -> Unit,
        onError: (String) -> Unit = {}
    ) {
        viewModelScope.launch {
            try {
                repository.completeOnboarding(
                    name = name,
                    category = category,
                    address = address,
                    phone = phone,
                    staticQris = staticQris,
                    isMultiUser = isMultiUser,
                    ownerPin = ownerPin,
                    cashierPin = cashierPin
                )
                _currentUser.value = User("owner", UserRole.OWNER)
                _cashier.value = "Pemilik"
                onDone()
            } catch (error: Exception) {
                onError(error.message ?: "Pengaturan toko gagal disimpan.")
            }
        }
    }

    val printerManager = BluetoothPrinterManager(application)
    val bluetoothState: StateFlow<BluetoothPrinterState> = printerManager.state

    private val _currentUser = MutableStateFlow<User?>(null)
    val currentUser: StateFlow<User?> = _currentUser.asStateFlow()

    private val _cashier = MutableStateFlow("Kasir")
    val cashier: StateFlow<String> = _cashier.asStateFlow()

    private val _cart = MutableStateFlow<List<CartItem>>(emptyList())
    val cart: StateFlow<List<CartItem>> = _cart.asStateFlow()

    private val _selectedTable = MutableStateFlow("Meja 04")
    val selectedTable: StateFlow<String> = _selectedTable.asStateFlow()

    private val _discount = MutableStateFlow(0)
    val discount: StateFlow<Int> = _discount.asStateFlow()

    private val _activeShift = MutableStateFlow<ShiftRecord?>(null)
    val activeShift: StateFlow<ShiftRecord?> = _activeShift.asStateFlow()

    private val _lastTransaction = MutableStateFlow<Transaction?>(null)
    val lastTransaction: StateFlow<Transaction?> = _lastTransaction.asStateFlow()

    val cartCount: Int get() = _cart.value.sumOf { it.quantity }
    val cartSubtotal: Int
        get() = _cart.value.sumOf { it.product.price.toLong() * it.quantity }
            .coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
    val promoEvaluation: com.daunpos.app.data.PromoEvaluationResult
        get() = com.daunpos.app.data.PromoEngine.evaluate(
            cart = _cart.value,
            selectedTier = _selectedTable.value,
            rules = promoRules.value
        )
    val cartDiscount: Int
        get() = FinancialPolicy.normalizeDiscount(
            _discount.value + promoEvaluation.totalDiscount,
            cartSubtotal
        )
    val cartTax: Int
        get() = FinancialPolicy.calculateTax(
            subtotal = cartSubtotal,
            discount = cartDiscount,
            taxPercentage = receiptSettings.value.taxPercentage
        )
    val cartTotal: Int
        get() = (cartSubtotal.toLong() - cartDiscount.toLong() + cartTax.toLong())
            .coerceAtMost(Int.MAX_VALUE.toLong()).toInt()

    fun switchBusiness(id: String, onDone: () -> Unit = {}, onError: (String) -> Unit = {}) {
        viewModelScope.launch {
            runCatching { repository.switchBusiness(id) }
                .onSuccess { onDone() }
                .onFailure { onError(it.message ?: "Bisnis gagal diganti.") }
        }
    }

    fun createAdditionalBusiness(
        name: String,
        category: BusinessCategory,
        address: String,
        phone: String,
        staticQris: String,
        onDone: () -> Unit,
        onError: (String) -> Unit = {}
    ) {
        viewModelScope.launch {
            if (_currentUser.value?.role != UserRole.OWNER) {
                onError("Hanya pemilik yang dapat menambahkan bisnis.")
                return@launch
            }
            runCatching {
                repository.createAdditionalBusiness(name, category, address, phone, staticQris)
            }.onSuccess {
                _cart.value = emptyList()
                _discount.value = 0
                _lastTransaction.value = null
                _activeShift.value = repository.getActiveShift()
                onDone()
            }.onFailure {
                onError(it.message ?: "Bisnis baru gagal dibuat.")
            }
        }
    }

    fun updateActiveBusinessProfile(
        name: String,
        category: BusinessCategory,
        address: String,
        phone: String,
        staticQris: String,
        onDone: () -> Unit,
        onError: (String) -> Unit = {}
    ) {
        viewModelScope.launch {
            runCatching {
                repository.updateActiveBusinessProfile(name, category, address, phone, staticQris)
            }.onSuccess { onDone() }
                .onFailure { onError(it.message ?: "Profil bisnis gagal diperbarui.") }
        }
    }

    init {
        // Sinkronkan status koneksi printer ke pengaturan tersimpan.
        viewModelScope.launch {
            printerManager.state.collect { s ->
                val current = repository.printerSettings.value
                if (current.deviceName != s.deviceName || current.connected != s.connected) {
                    repository.updatePrinterSettings(
                        PrinterSettings(
                            connected = s.connected,
                            deviceName = if (s.connected) s.deviceName else "",
                            deviceAddress = if (s.connected) current.deviceAddress else "",
                            scanType = current.scanType,
                            foundDevices = current.foundDevices
                        )
                    )
                }
            }
        }

        // Auto-reconnect ke printer terakhir jika tersimpan.
        viewModelScope.launch {
            val saved = repository.printerSettings.value
            if (saved.connected && saved.deviceAddress.isNotBlank()) {
                printerManager.connect(saved.deviceAddress)
            }
        }

        // Workspace switch must never carry a cart or an open-shift snapshot
        // from the previous business into the next business.
        viewModelScope.launch {
            var lastBusinessId: String? = null
            repository.activeBusinessId.collect { id ->
                if (id != lastBusinessId) {
                    lastBusinessId = id
                    _cart.value = emptyList()
                    _discount.value = 0
                    _lastTransaction.value = null
                    _activeShift.value = if (id == null) null else runCatching {
                        repository.getActiveShift()
                    }.getOrNull()
                }
            }
        }

        // Sinkronkan konteks transaksi default sesuai kategori workspace.
        viewModelScope.launch {
            var lastCategory: BusinessCategory? = null
            repository.storeProfile.collect { profile ->
                if (lastCategory != profile.businessCategory) {
                    lastCategory = profile.businessCategory
                    _selectedTable.value = when (profile.businessCategory) {
                        BusinessCategory.FNB -> "Take Away"
                        BusinessCategory.RETAIL -> "Pelanggan Umum"
                        BusinessCategory.SERVICE -> "Layanan"
                    }
                }
            }
        }
    }

    suspend fun login(pin: String, role: UserRole): User? = withContext(Dispatchers.Default) {
        val username = if (role == UserRole.OWNER) "owner" else "kasir"
        val user = repository.authenticate(username, pin)
        if (user != null) {
            _currentUser.value = user
            _cashier.value = user.displayName
        }
        user
    }

    suspend fun verifyOwnerPin(pin: String, attemptedAreaLabel: String = "Otorisasi Pemilik"): Boolean =
        withContext(Dispatchers.Default) {
            val lock = ownerLockConfig.value
            val ok = (lock.hasPinConfigured && lock.verifyPin(pin)) ||
                repository.authenticate("owner", pin) != null
            if (ok) {
                consecutivePinFailures = 0
            } else {
                consecutivePinFailures++
                recordAudit(
                    action = com.daunpos.app.data.security.AuditAction.PIN_ACCESS_DENIED,
                    summary = "Percobaan salah PIN pada $attemptedAreaLabel (ke-$consecutivePinFailures)",
                    detail = "Akses otorisasi ditolak otomatis",
                    forceSelfie = consecutivePinFailures >= 2
                )
            }
            ok
        }

    suspend fun changeCurrentUserPin(newPin: String): Boolean = withContext(Dispatchers.IO) {
        val user = _currentUser.value ?: return@withContext false
        runCatching {
            repository.changePin(user.username, newPin)
            _currentUser.value = user.copy(requiresPinChange = false)
        }.isSuccess
    }

    suspend fun getTransactionFromDatabase(id: String): Transaction? =
        withContext(Dispatchers.IO) { repository.getTransaction(id) }

    suspend fun getServiceInvoiceFromDatabase(id: String): ServiceInvoice? =
        withContext(Dispatchers.IO) { repository.getServiceInvoice(id) }

    fun logout() {
        _currentUser.value = null
        _cart.value = emptyList()
        _cashier.value = "Kasir"
    }

    fun setTable(table: String) {
        _selectedTable.value = table
    }

    fun setDiscount(amount: Int) {
        val normalized = FinancialPolicy.normalizeDiscount(amount, cartSubtotal)
        val prev = _discount.value
        _discount.value = normalized
        if (normalized > 0 && normalized != prev) {
            recordAudit(
                action = com.daunpos.app.data.security.AuditAction.MANUAL_DISCOUNT,
                summary = "Diskon manual diterapkan",
                detail = "Subtotal: ${com.daunpos.app.data.formatRupiah(cartSubtotal)} · Diskon baru: ${com.daunpos.app.data.formatRupiah(normalized)}",
                amount = normalized
            )
        }
    }

    // ---------- Cart ----------
    fun addToCart(product: Product) {
        val category = storeProfile.value.businessCategory
        val trackFnb = fnbTrackStock.value
        _cart.update { current ->
            val existing = current.find { it.product.id == product.id }
            val quantityInCart = existing?.quantity ?: 0
            if (!InventoryPolicy.canSell(product, category, quantityInCart, trackFnb)) {
                current
            } else if (existing != null) {
                current.map {
                    if (it.product.id == product.id) it.copy(quantity = it.quantity + 1) else it
                }
            } else {
                current + CartItem(product = product, quantity = 1)
            }
        }
    }

    fun increment(productId: String) {
        val product = products.value.find { it.id == productId } ?: return
        val category = storeProfile.value.businessCategory
        val trackFnb = fnbTrackStock.value
        _cart.update { current ->
            current.map { item ->
                if (item.product.id == productId &&
                    InventoryPolicy.canSell(product, category, item.quantity, trackFnb)
                ) {
                    item.copy(quantity = item.quantity + 1)
                } else {
                    item
                }
            }
        }
    }

    fun decrement(productId: String) {
        _cart.update { current ->
            current.mapNotNull {
                if (it.product.id == productId) {
                    if (it.quantity <= 1) null else it.copy(quantity = it.quantity - 1)
                } else it
            }
        }
    }

    fun removeFromCart(productId: String) {
        val removed = _cart.value.find { it.product.id == productId }
        _cart.update { current -> current.filterNot { it.product.id == productId } }
        if (removed != null) {
            recordAudit(
                action = com.daunpos.app.data.security.AuditAction.ITEM_VOID,
                summary = "Hapus item keranjang: ${removed.quantity}x ${removed.product.name}",
                detail = "Meja/Tujuan: ${selectedTable.value}",
                amount = removed.product.price * removed.quantity
            )
        }
    }

    fun clearCart(userInitiated: Boolean = true) {
        val snapshot = _cart.value
        _cart.value = emptyList()
        _discount.value = 0
        if (userInitiated && snapshot.isNotEmpty()) {
            val totalRemoved = snapshot.sumOf { it.product.price * it.quantity }
            val qtyRemoved = snapshot.sumOf { it.quantity }
            recordAudit(
                action = com.daunpos.app.data.security.AuditAction.ITEM_VOID,
                summary = "Kosongkan keranjang ($qtyRemoved item)",
                detail = snapshot.take(3).joinToString(", ") { "${it.quantity}x ${it.product.name}" },
                amount = totalRemoved
            )
        }
    }

    fun updateItemNote(productId: String, note: String) {
        _cart.update { current ->
            current.map {
                if (it.product.id == productId) it.copy(note = note) else it
            }
        }
    }

    fun updateItemStaff(productId: String, staff: String) {
        _cart.update { current ->
            current.map {
                if (it.product.id == productId) it.copy(staffName = staff) else it
            }
        }
    }

    // ---------- Staff Management ----------
    fun addStaff(name: String, role: String = "STAFF") {
        viewModelScope.launch {
            val newStaff = repository.addStaff(name, role)
            _selectedTable.value = "Staf: ${newStaff.name}"
        }
    }

    fun deleteStaff(id: String) {
        viewModelScope.launch { repository.deleteStaff(id) }
    }

    // ---------- Barcode & SKU ----------
    fun scanBarcode(code: String, onResult: (Product?) -> Unit) {
        if (code.isBlank()) {
            onResult(null)
            return
        }
        viewModelScope.launch {
            val found = repository.findProductByBarcodeOrId(code.trim())
            if (found != null) {
                addToCart(found)
            }
            onResult(found)
        }
    }

    fun resolveProductBarcode(
        code: String,
        onResult: (com.daunpos.app.data.barcode.BarcodeScanResolution) -> Unit
    ) {
        val currentProducts = products.value
        val onlineEnabled = onlineBarcodeLookupEnabled.value
        viewModelScope.launch {
            val resolution = withContext(Dispatchers.IO) {
                barcodeLookupService.resolveForProductForm(
                    rawBarcode = code,
                    existingProducts = currentProducts,
                    onlineLookupEnabled = onlineEnabled
                )
            }
            onResult(resolution)
        }
    }

    fun incrementProductStock(productId: String, delta: Int = 1) {
        val existing = products.value.find { it.id == productId } ?: return
        val updatedStock = (existing.stock + delta).coerceAtLeast(0)
        viewModelScope.launch {
            repository.upsertProduct(existing.copy(stock = updatedStock, available = true))
        }
    }

    fun setOnlineBarcodeLookupEnabled(enabled: Boolean) = settingsStore.setOnlineBarcodeLookupEnabled(enabled)
    fun setBarcodeFormat(format: com.daunpos.app.data.barcode.BarcodeFormatOption) = settingsStore.setBarcodeFormat(format)
    fun setBarcodePrefix(prefix: String) = settingsStore.setBarcodePrefix(prefix)

    fun generateNextBarcodeCode(): String =
        com.daunpos.app.data.barcode.BarcodeGenerator.nextCode(
            existingCodes = products.value.map { it.barcodeSku },
            format = barcodeFormat.value,
            prefix = barcodePrefix.value
        )

    fun assignGeneratedBarcode(product: Product): String {
        val code = generateNextBarcodeCode()
        viewModelScope.launch {
            repository.upsertProduct(product.copy(barcodeSku = code))
        }
        return code
    }

    fun downloadOfflineBarcodeCatalog(
        url: String = com.daunpos.app.data.barcode.OfflineBarcodeCatalog.DEFAULT_CATALOG_URL
    ) {
        if (_offlineCatalogStatus.value is com.daunpos.app.data.barcode.OfflineCatalogStatus.Downloading) return
        _offlineCatalogStatus.value = com.daunpos.app.data.barcode.OfflineCatalogStatus.Downloading(5)
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    offlineBarcodeCatalog.downloadFromUrl(url) { pct ->
                        _offlineCatalogStatus.value =
                            com.daunpos.app.data.barcode.OfflineCatalogStatus.Downloading(pct)
                    }
                }
            }
            _offlineCatalogStatus.value = result.getOrElse { err ->
                com.daunpos.app.data.barcode.OfflineCatalogStatus.Error(
                    err.message?.takeIf { it.isNotBlank() }
                        ?: "Gagal mengunduh katalog offline. Periksa koneksi internet Anda."
                )
            }
        }
    }

    fun deleteOfflineBarcodeCatalog() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                offlineBarcodeCatalog.deleteOfflineCatalog()
            }
            _offlineCatalogStatus.value = offlineBarcodeCatalog.currentStatus()
        }
    }

    // ---------- Products ----------
    fun toggleProductAvailable(productId: String) {
        val trackStock = InventoryPolicy.tracksStock(storeProfile.value.businessCategory, fnbTrackStock.value)
        viewModelScope.launch {
            repository.toggleProductAvailable(productId, trackStock)
        }
    }

    fun upsertProduct(product: Product) {
        val prev = products.value.find { it.id == product.id }
        viewModelScope.launch { repository.upsertProduct(product) }
        val detail = if (prev != null) {
            "Harga: ${com.daunpos.app.data.formatRupiah(prev.price)} → ${com.daunpos.app.data.formatRupiah(product.price)} · Stok: ${prev.stock} → ${product.stock}"
        } else {
            "Produk baru · Harga: ${com.daunpos.app.data.formatRupiah(product.price)} · Stok: ${product.stock}"
        }
        recordAudit(
            action = com.daunpos.app.data.security.AuditAction.PRODUCT_MODIFIED,
            summary = if (prev != null) "Ubah produk: ${product.name}" else "Tambah produk: ${product.name}",
            detail = detail,
            amount = product.price
        )
    }

    fun deleteProduct(productId: String) {
        val prev = products.value.find { it.id == productId }
        viewModelScope.launch { repository.deleteProduct(productId) }
        if (prev != null) {
            recordAudit(
                action = com.daunpos.app.data.security.AuditAction.PRODUCT_DELETED,
                summary = "Hapus produk: ${prev.name}",
                detail = "SKU: ${prev.barcodeSku.ifBlank { "-" }} · Stok terakhir: ${prev.stock}",
                amount = prev.price
            )
        }
    }

    fun nextProductId(): String {
        val max = products.value.mapNotNull { it.id.removePrefix("P").toIntOrNull() }.maxOrNull() ?: 0
        return "P" + (max + 1).toString().padStart(3, '0')
    }

    // ---------- Transactions ----------
    fun checkout(
        paymentMethod: PaymentMethod,
        cashReceived: Int?,
        tableNumber: String = _selectedTable.value,
        verifiedPaymentEvent: Boolean = false,
        note: String = "",
        customerName: String = "",
        customerPhone: String = "",
        customerEmail: String = "",
        onSuccess: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        val cartSnapshot = _cart.value
        if (cartSnapshot.isEmpty()) {
            onError("Keranjang kosong. Tambahkan produk sebelum checkout.")
            return
        }

        val subtotal = cartSnapshot.sumOf { it.product.price.toLong() * it.quantity }
            .coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
        val promoEval = com.daunpos.app.data.PromoEngine.evaluate(cartSnapshot, tableNumber, promoRules.value)
        val discount = FinancialPolicy.normalizeDiscount(_discount.value + promoEval.totalDiscount, subtotal)
        val tax = FinancialPolicy.calculateTax(subtotal, discount, receiptSettings.value.taxPercentage)
        val total = (subtotal.toLong() - discount.toLong() + tax.toLong())
            .coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
        val combinedNote = listOf(note.trim(), promoEval.bonusNotes.takeIf { it.isNotBlank() }?.let { "Bonus Promo: $it" })
            .filterNotNull()
            .filter { it.isNotBlank() }
            .joinToString(" | ")

        if (!PaymentCompletionPolicy.canComplete(paymentMethod, total, cashReceived, verifiedPaymentEvent)) {
            onError(
                when (paymentMethod) {
                    PaymentMethod.CASH -> "Uang diterima belum mencukupi total pembayaran."
                    PaymentMethod.QRIS, PaymentMethod.TRANSFER -> "Pembayaran belum terverifikasi. Transaksi belum disimpan."
                }
            )
            return
        }

        val items = cartSnapshot.map { item ->
            OrderItem(
                productId = item.product.id,
                name = item.product.name,
                price = item.product.price,
                quantity = item.quantity,
                emoji = item.product.emoji,
                note = item.note,
                costPrice = item.product.costPrice,
                unitLabel = item.product.unitLabel,
                description = item.product.description,
                durationMinutes = item.product.durationMinutes,
                category = item.product.category,
                staffName = item.staffName.ifBlank {
                    if (tableNumber.startsWith("Staf:")) tableNumber.substringAfter(":").trim() else ""
                }
            )
        }

        val tx = Transaction(
            id = repository.nextInvoiceNumber(),
            dateTime = System.currentTimeMillis(),
            items = items,
            subtotal = subtotal,
            discount = discount,
            tax = tax,
            total = total,
            paymentMethod = paymentMethod,
            cashReceived = if (paymentMethod == PaymentMethod.CASH) cashReceived else null,
            change = if (paymentMethod == PaymentMethod.CASH && cashReceived != null) cashReceived - total else null,
            status = PaymentCompletionPolicy.status(paymentMethod, total, cashReceived, verifiedPaymentEvent),
            note = combinedNote,
            tableNumber = tableNumber,
            customerName = customerName.trim(),
            customerPhone = customerPhone.trim(),
            customerEmail = customerEmail.trim()
        )

        viewModelScope.launch {
            try {
                repository.insertTransaction(
                    tx,
                    trackStock = InventoryPolicy.tracksStock(storeProfile.value.businessCategory, fnbTrackStock.value)
                )
                recordAudit(
                    action = com.daunpos.app.data.security.AuditAction.SALE_COMPLETED,
                    summary = "Transaksi ${tx.id} (${tx.paymentMethod.label})",
                    detail = "${tx.items.sumOf { it.quantity }} item · ${tx.tableNumber}",
                    amount = tx.total
                )
                _lastTransaction.value = tx
                if (receiptSettings.value.autoPrint && bluetoothState.value.connected) {
                    printReceipt(tx, isReprint = false)
                }
                if (webhookEnabled.value && webhookUrl.value.isNotBlank() &&
                    (tx.customerEmail.contains("@") ||
                        (webhookWhatsAppEnabled.value && tx.customerPhone.any { it.isDigit() }))
                ) {
                    triggerDigitalDeliveryWebhook(tx)
                }
                val tgToken = telegramSyncToken.value
                if (tgToken.isNotBlank()) {
                    val storeNameNow = storeProfile.value.storeName.ifBlank { "Toko DaunPOS" }
                    val cashierNow = if (isCashierMode.value) activeCashierName.value else "Pemilik"
                    viewModelScope.launch {
                        com.daunpos.app.data.TelegramMonitorClient.pushSale(
                            syncToken = tgToken,
                            storeName = storeNameNow,
                            tx = tx,
                            cashierName = cashierNow
                        )
                    }
                }
                clearCart(userInitiated = false)
                onSuccess(tx.id)
            } catch (error: Exception) {
                onError(error.message ?: "Transaksi gagal disimpan. Keranjang tetap dipertahankan.")
            }
        }
    }

    fun getTransaction(id: String): Transaction? =
        _lastTransaction.value?.takeIf { it.id == id } ?: transactions.value.find { it.id == id }

    fun cancelTransaction(id: String, reason: String = "") {
        val tx = transactions.value.find { it.id == id }
        val restoreStock = InventoryPolicy.tracksStock(storeProfile.value.businessCategory, fnbTrackStock.value)
        val cleanReason = reason.trim().ifBlank { "Tanpa keterangan" }
        viewModelScope.launch { repository.cancelTransaction(id, restoreStock) }
        recordAudit(
            action = com.daunpos.app.data.security.AuditAction.TRANSACTION_CANCELLED,
            summary = "Pembatalan nota $id",
            detail = if (tx != null) "Alasan: $cleanReason · Metode: ${tx.paymentMethod.label} · ${tx.items.sumOf { it.quantity }} item" else "Alasan: $cleanReason",
            amount = tx?.total
        )
        val tgToken = telegramSyncToken.value
        if (tgToken.isNotBlank()) {
            val storeNameNow = storeProfile.value.storeName.ifBlank { "Toko DaunPOS" }
            val cashierNow = if (isCashierMode.value) activeCashierName.value else "Pemilik"
            viewModelScope.launch {
                com.daunpos.app.data.TelegramMonitorClient.pushVoidOrAudit(
                    syncToken = tgToken,
                    storeName = storeNameNow,
                    type = "VOID",
                    orderId = id,
                    summary = "Pembatalan nota $id",
                    detail = "Alasan: $cleanReason",
                    amount = tx?.total,
                    cashierName = cashierNow
                )
            }
        }
    }

    fun createServiceInvoice(
        customerName: String,
        customerPhone: String,
        customerEmail: String = "",
        scheduledAt: Long? = null,
        labelColorHex: Long = 0xFF2F7D32L,
        labelName: String = "",
        locationMapUrl: String = "",
        initialPaymentAmount: Int,
        paymentMethod: PaymentMethod?,
        cashReceived: Int?,
        verifiedNonCash: Boolean,
        note: String,
        onSuccess: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        val cartSnapshot = _cart.value
        if (cartSnapshot.isEmpty()) {
            onError("Keranjang layanan masih kosong.")
            return
        }
        val subtotal = cartSnapshot.sumOf { it.product.price.toLong() * it.quantity }
            .coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
        val discountAmount = FinancialPolicy.normalizeDiscount(_discount.value, subtotal)
        val taxAmount = FinancialPolicy.calculateTax(subtotal, discountAmount, receiptSettings.value.taxPercentage)
        val totalAmount = (subtotal.toLong() - discountAmount.toLong() + taxAmount.toLong())
            .coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
        val items = cartSnapshot.map { item ->
            OrderItem(
                productId = item.product.id,
                name = item.product.name,
                price = item.product.price,
                quantity = item.quantity,
                emoji = item.product.emoji,
                note = item.note,
                costPrice = item.product.costPrice,
                unitLabel = item.product.unitLabel,
                description = item.product.description,
                durationMinutes = item.product.durationMinutes,
                category = item.product.category
            )
        }
        val invoice = ServiceInvoice(
            id = repository.nextInvoiceNumber(),
            createdAt = System.currentTimeMillis(),
            customerName = customerName.trim(),
            customerPhone = customerPhone.trim(),
            customerEmail = customerEmail.trim(),
            items = items,
            subtotal = subtotal,
            discount = discountAmount,
            tax = taxAmount,
            total = totalAmount,
            note = note.trim(),
            workStatus = ServiceWorkStatus.WAITING,
            scheduledAt = scheduledAt,
            labelColorHex = labelColorHex,
            labelName = labelName.trim(),
            locationMapUrl = locationMapUrl.trim()
        )

        viewModelScope.launch {
            try {
                repository.createServiceInvoice(
                    invoice = invoice,
                    initialPaymentAmount = initialPaymentAmount,
                    paymentMethod = paymentMethod,
                    cashReceived = cashReceived,
                    verifiedNonCash = verifiedNonCash
                )
                clearCart(userInitiated = false)
                onSuccess(invoice.id)
            } catch (error: Exception) {
                onError(error.message ?: "Invoice gagal dibuat. Keranjang tetap dipertahankan.")
            }
        }
    }

    fun addServicePayment(
        invoiceId: String,
        amount: Int,
        method: PaymentMethod,
        cashReceived: Int?,
        verifiedNonCash: Boolean,
        note: String = "",
        onDone: () -> Unit,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch {
            try {
                repository.addServicePayment(
                    invoiceId = invoiceId,
                    amount = amount,
                    method = method,
                    cashReceived = cashReceived,
                    verifiedNonCash = verifiedNonCash,
                    note = note
                )
                onDone()
            } catch (error: Exception) {
                onError(error.message ?: "Pembayaran gagal disimpan.")
            }
        }
    }

    fun updateServiceWorkStatus(
        invoiceId: String,
        status: ServiceWorkStatus,
        onDone: () -> Unit = {},
        onError: (String) -> Unit = {}
    ) {
        val inv = serviceInvoices.value.find { it.id == invoiceId }
        viewModelScope.launch {
            try {
                repository.updateServiceWorkStatus(invoiceId, status)
                if (status == ServiceWorkStatus.CANCELLED) {
                    recordAudit(
                        action = com.daunpos.app.data.security.AuditAction.INVOICE_CANCELLED,
                        summary = "Pembatalan invoice jasa $invoiceId",
                        detail = inv?.let { "Pelanggan: ${it.customerName}" } ?: "Invoice dibatalkan",
                        amount = inv?.total
                    )
                }
                onDone()
            } catch (error: Exception) {
                onError(error.message ?: "Status pekerjaan gagal diperbarui.")
            }
        }
    }

    // ---------- QRIS Generator ----------
    fun updateStaticQris(raw: String) {
        viewModelScope.launch {
            runCatching { repository.updateStaticQris(raw) }
        }
        recordAudit(
            action = com.daunpos.app.data.security.AuditAction.PAYMENT_CONFIG_CHANGED,
            summary = "Perubahan QRIS Merchant",
            detail = if (raw.isBlank()) "QRIS dikosongkan" else "QRIS merchant diperbarui (${raw.length} karakter)"
        )
    }

    fun printQrisBill(amount: Int) {
        val qrisPayload = QrisConverter.normalizeRawQris(staticQris.value)
        require(
            qrisPayload.isNotBlank() &&
                !QrisConverter.isDemoSample(qrisPayload) &&
                QrisConverter.validateQris(qrisPayload).isValid
        ) { "QRIS merchant asli belum valid. Periksa Pengaturan QRIS sebelum mencetak." }

        val invoiceId = repository.nextInvoiceNumber()
        recordAudit(
            action = com.daunpos.app.data.security.AuditAction.RECEIPT_PRINTED,
            summary = "Cetak tagihan QRIS ($invoiceId) sebelum simpan transaksi",
            detail = "Meja/Tujuan: ${selectedTable.value}",
            amount = amount
        )
        val data = ThermalPrinter.buildQrisBillBytes(
            invoiceId = invoiceId,
            tableNumber = selectedTable.value,
            amount = amount,
            qrisPayload = qrisPayload,
            settings = receiptSettings.value
        )
        printerManager.print(data)
    }

    // ---------- Shift Management ----------
    fun startShift(cashierName: String, startCash: Int) {
        viewModelScope.launch {
            _activeShift.value = repository.openShift(cashierName, startCash)
        }
    }

    fun endShift(endCash: Int) {
        val shift = _activeShift.value ?: return
        viewModelScope.launch {
            val closed = repository.closeShift(shift.id, endCash, transactions.value)
            _activeShift.value = null
        }
    }

    // ---------- Settings ----------
    fun updateReceiptSettings(settings: ReceiptSettings) {
        viewModelScope.launch {
            runCatching { repository.updateReceiptSettings(settings) }
        }
    }

    fun updateBankAccountSettings(settings: BankAccountSettings) {
        viewModelScope.launch {
            runCatching { repository.updateBankAccountSettings(settings) }
        }
        recordAudit(
            action = com.daunpos.app.data.security.AuditAction.PAYMENT_CONFIG_CHANGED,
            summary = "Perubahan Rekening Bank",
            detail = "${settings.bankName} · ${settings.accountNumber} (${settings.accountHolder})"
        )
    }

    // ---------- Printer ----------
    fun startBluetoothDiscovery() = printerManager.startDiscovery()
    fun stopBluetoothDiscovery() = printerManager.stopDiscovery()
    fun connectPrinter(address: String) {
        val current = repository.printerSettings.value
        repository.updatePrinterSettings(current.copy(deviceAddress = address))
        printerManager.connect(address)
    }
    fun disconnectPrinter() = printerManager.disconnect()
    fun clearPrinterError() = printerManager.clearError()
    fun setUniversalNotifMode(enabled: Boolean) = settingsStore.setUniversalNotifMode(enabled)
    fun setAudioNotifEnabled(enabled: Boolean) = settingsStore.setAudioNotifEnabled(enabled)

    fun saveWebhookConfig(enabled: Boolean, url: String, apiKey: String) {
        settingsStore.saveWebhookConfig(enabled, url, apiKey)
    }

    fun pairTelegramMonitor(pairingCode: String, onResult: (com.daunpos.app.data.TelegramPairResult) -> Unit) {
        val bid = settingsStore.activeBusinessId.value ?: "default"
        val storeNameNow = storeProfile.value.storeName.ifBlank { "Toko DaunPOS" }
        viewModelScope.launch {
            val res = com.daunpos.app.data.TelegramMonitorClient.pairWorkspace(
                pairingCode = pairingCode,
                businessId = bid,
                storeName = storeNameNow
            )
            if (res.ok && res.syncToken.isNotBlank()) {
                settingsStore.saveTelegramPairing(res.syncToken, res.chatTitle)
            }
            onResult(res)
        }
    }

    fun disconnectTelegramMonitor() {
        settingsStore.clearTelegramPairing()
    }

    fun testWebhookConnection(url: String, apiKey: String, onResult: (com.daunpos.app.data.WebhookDeliveryResult) -> Unit) {
        viewModelScope.launch {
            val result = com.daunpos.app.data.WebhookDeliveryClient.testConnection(url, apiKey)
            _lastWebhookStatus.value = result.message
            onResult(result)
        }
    }

    fun triggerDigitalDeliveryWebhook(tx: Transaction) {
        val url = webhookUrl.value
        val apiKey = webhookApiKey.value
        val sendWhatsApp = webhookWhatsAppEnabled.value
        val hasEmail = tx.customerEmail.contains("@")
        val hasPhone = sendWhatsApp && tx.customerPhone.any { it.isDigit() }
        if (url.isBlank() || (!hasEmail && !hasPhone)) return
        val catalog = products.value.associateBy { it.id }
        val storeNameNow = storeProfile.value.storeName.ifBlank { "Toko DaunPOS" }
        viewModelScope.launch {
            val webhookItems = tx.items.map { item ->
                val product = catalog[item.productId]
                val digital = product?.takeIf { it.isDigital && it.digitalFileUrl.isNotBlank() }
                com.daunpos.app.data.WebhookOrderItem(
                    name = item.name,
                    sku = item.productId.ifBlank { item.name.lowercase().replace(" ", "-") },
                    qty = item.quantity,
                    price = item.price,
                    digitalUrl = digital?.digitalFileUrl.orEmpty(),
                    digitalFileName = digital?.digitalFileName.orEmpty()
                )
            }
            _lastWebhookStatus.value = "${tx.id}: mengirim produk digital..."
            val result = com.daunpos.app.data.WebhookDeliveryClient.sendFulfillmentWebhook(
                webhookUrl = url,
                apiKey = apiKey,
                orderId = tx.id,
                customerEmail = tx.customerEmail,
                customerName = tx.customerName,
                customerPhone = tx.customerPhone,
                storeName = storeNameNow,
                sendWhatsApp = sendWhatsApp,
                amount = tx.total,
                paymentMethod = tx.paymentMethod.label,
                items = webhookItems
            )
            _lastWebhookStatus.value = "${tx.id}: ${result.message}"
        }
    }

    fun setWebhookWhatsAppEnabled(enabled: Boolean) = settingsStore.setWebhookWhatsAppEnabled(enabled)

    /** Jasa: kirim link hasil pekerjaan (Google Drive) ke pelanggan, lalu catat di invoice. */
    fun sendServiceResult(
        invoice: ServiceInvoice,
        resultUrl: String,
        note: String,
        includeBalance: Boolean,
        sendWhatsApp: Boolean,
        sendEmail: Boolean,
        onResult: (com.daunpos.app.data.WebhookDeliveryResult) -> Unit
    ) {
        val storeNameNow = storeProfile.value.storeName.ifBlank { "Toko DaunPOS" }
        val serviceName = invoice.items.joinToString(", ") { it.name }.take(80).ifBlank { "Layanan" }
        viewModelScope.launch {
            val res = com.daunpos.app.data.WebhookDeliveryClient.sendServiceResult(
                webhookUrl = webhookUrl.value,
                apiKey = webhookApiKey.value,
                orderId = invoice.id,
                customerName = invoice.customerName,
                customerPhone = invoice.customerPhone,
                customerEmail = invoice.customerEmail,
                sendWhatsApp = sendWhatsApp,
                sendEmail = sendEmail,
                storeName = storeNameNow,
                serviceName = serviceName,
                resultUrl = resultUrl,
                note = note,
                balance = if (includeBalance) invoice.balance else 0
            )
            if (res.ok) {
                runCatching { repository.markServiceResultSent(invoice.id, resultUrl.trim(), System.currentTimeMillis()) }
            }
            onResult(res)
        }
    }

    /** Upload file produk digital (PDF/brosur) dari HP ke server BYOK; hasilnya link publik untuk produk. */
    fun uploadDigitalProductFile(
        fileName: String,
        mimeType: String,
        bytes: ByteArray,
        onResult: (com.daunpos.app.data.DigitalFileUploadResult) -> Unit
    ) {
        viewModelScope.launch {
            val res = com.daunpos.app.data.WebhookDeliveryClient.uploadDigitalFile(
                webhookUrl = webhookUrl.value,
                apiKey = webhookApiKey.value,
                fileName = fileName,
                mimeType = mimeType,
                bytes = bytes
            )
            onResult(res)
        }
    }
    fun setFnbTrackStock(enabled: Boolean) = settingsStore.setFnbTrackStock(enabled)
    fun setFnbBarcodeEnabled(enabled: Boolean) = settingsStore.setFnbBarcodeEnabled(enabled)
    fun setWhatsappTemplate(template: String) = settingsStore.setWhatsappTemplate(template)
    fun saveFnbTables(tables: List<String>) = settingsStore.saveFnbTables(tables)
    fun saveRetailCustomerTiers(tiers: List<String>) = settingsStore.saveRetailCustomerTiers(tiers)
    fun upsertPromoRule(rule: com.daunpos.app.data.PromoRule) {
        val updated = promoRules.value.filterNot { it.id == rule.id } + rule
        settingsStore.savePromoRules(updated)
    }
    fun deletePromoRule(ruleId: String) {
        settingsStore.savePromoRules(promoRules.value.filterNot { it.id == ruleId })
    }
    fun togglePromoRule(ruleId: String, active: Boolean) {
        settingsStore.savePromoRules(promoRules.value.map { if (it.id == ruleId) it.copy(isActive = active) else it })
    }
    fun updateStoreLogo(logoPath: String?) {
        viewModelScope.launch { runCatching { repository.updateStoreLogo(logoPath) } }
    }

    fun printReceipt(tx: Transaction, isReprint: Boolean = false) {
        recordAudit(
            action = if (isReprint) com.daunpos.app.data.security.AuditAction.RECEIPT_REPRINTED
            else com.daunpos.app.data.security.AuditAction.RECEIPT_PRINTED,
            summary = if (isReprint) "Cetak ulang struk thermal ${tx.id}" else "Cetak struk thermal ${tx.id}",
            detail = "Metode: ${tx.paymentMethod.label} · Status: ${tx.status}",
            amount = tx.total
        )
        printerManager.print(
            ThermalPrinter.buildReceiptBytes(
                tx = tx,
                settings = receiptSettings.value,
                logoPath = storeProfile.value.logoUri
            )
        )
    }

    // ---------- Owner Security Lock, Cashier Delegation Mode & Anti-Fraud Audit Log ----------
    fun isAreaProtected(area: com.daunpos.app.data.security.ProtectedArea): Boolean =
        ownerLockConfig.value.isAreaProtected(area, isCashierMode.value)

    fun enterCashierMode(cashierName: String) {
        val clean = cashierName.trim().ifBlank { "Kasir" }
        settingsStore.setCashierMode(true, clean)
        _cashier.value = clean
        recordAudit(
            action = com.daunpos.app.data.security.AuditAction.CASHIER_MODE_CHANGED,
            summary = "Masuk Mode Kasir ($clean)",
            detail = "Area terkunci (${ownerLockConfig.value.lockedAreas.size}) dilindungi PIN Pemilik"
        )
    }

    fun settingsStoreExitCashierAfterVerified(prevName: String = activeCashierName.value) {
        settingsStore.setCashierMode(false)
        _cashier.value = currentUser.value?.displayName ?: "Pemilik"
        recordAudit(
            action = com.daunpos.app.data.security.AuditAction.CASHIER_MODE_CHANGED,
            summary = "Kembali ke Mode Pemilik",
            detail = "Shift kasir selesai ($prevName)"
        )
    }

    suspend fun exitCashierModeWithPin(pin: String): Boolean {
        val ok = verifyOwnerLockPin(pin, "Keluar Mode Kasir")
        if (ok) {
            settingsStoreExitCashierAfterVerified(activeCashierName.value)
        }
        return ok
    }

    fun refreshAuditLogs() {
        val bid = activeBusinessId.value ?: "default"
        viewModelScope.launch {
            val loaded = withContext(Dispatchers.IO) { auditLogger.loadRecent(bid) }
            _auditLogs.value = loaded
        }
    }

    fun recordAudit(
        action: com.daunpos.app.data.security.AuditAction,
        summary: String,
        detail: String = "",
        amount: Int? = null,
        forceSelfie: Boolean = false
    ) {
        val bid = activeBusinessId.value ?: "default"
        val actor = if (isCashierMode.value) {
            "Kasir: ${activeCashierName.value}"
        } else {
            currentUser.value?.displayName ?: "Pemilik"
        }
        val entry = com.daunpos.app.data.security.ActivityAuditEntry(
            action = action,
            summary = summary,
            detail = detail,
            amount = amount,
            actorName = actor
        )
        viewModelScope.launch {
            withContext(Dispatchers.IO) { auditLogger.append(bid, entry) }
            _auditLogs.value = listOf(entry) + _auditLogs.value.take(249)
        }

        val lock = ownerLockConfig.value
        val shouldCapture = lock.selfieAuditEnabled &&
            (forceSelfie || action.shouldTriggerSelfie(lock.selfieOnCheckout))
        if (shouldCapture) {
            com.daunpos.app.data.security.AuditCameraManager.captureAsync(
                context = getApplication(),
                entryId = entry.id,
                eventLabel = action.label,
                actorName = actor,
                amount = amount,
                timestampMs = entry.timestamp,
                bypassCooldown = forceSelfie
            ) { savedPhotoPath ->
                viewModelScope.launch {
                    withContext(Dispatchers.IO) {
                        auditLogger.attachPhoto(bid, entry.id, savedPhotoPath)
                    }
                    _auditLogs.update { list ->
                        list.map { item ->
                            if (item.id == entry.id) item.copy(photoPath = savedPhotoPath) else item
                        }
                    }
                }
            }
        }
    }

    fun saveOwnerLockConfig(config: com.daunpos.app.data.security.OwnerLockConfig, reason: String = "Pengaturan Kunci Pemilik diperbarui") {
        val enforced = config.copy(
            lockedAreas = config.lockedAreas + com.daunpos.app.data.security.ProtectedArea.SECURITY_AND_PROFILE
        )
        settingsStore.saveOwnerLockConfig(enforced)
        recordAudit(
            action = com.daunpos.app.data.security.AuditAction.SECURITY_CONFIG_CHANGED,
            summary = reason,
            detail = "Status: ${if (enforced.enabled) "Aktif" else "Nonaktif"} · ${enforced.lockedAreas.size} area terkunci · Kamera Audit: ${if (enforced.selfieAuditEnabled) "Aktif" else "Nonaktif"}"
        )
    }

    suspend fun verifyOwnerLockPin(pin: String, attemptedAreaLabel: String): Boolean {
        val lock = ownerLockConfig.value
        val ok = withContext(Dispatchers.Default) {
            if (lock.hasPinConfigured) lock.verifyPin(pin)
            else repository.authenticate("owner", pin) != null
        }
        if (ok) {
            consecutivePinFailures = 0
        } else {
            consecutivePinFailures++
            recordAudit(
                action = com.daunpos.app.data.security.AuditAction.PIN_ACCESS_DENIED,
                summary = "Percobaan salah PIN Pemilik pada $attemptedAreaLabel (ke-$consecutivePinFailures)",
                detail = "Akses ditolak otomatis",
                forceSelfie = consecutivePinFailures >= 2
            )
        }
        return ok
    }

    /**
     * Jalur pemulihan jika pemilik lupa PIN Kunci Pemilik: verifikasi menggunakan PIN Login Pemilik utama.
     */
    suspend fun resetOwnerLockWithLoginPin(loginPin: String, newLockPin: String): Boolean {
        val loginOk = withContext(Dispatchers.Default) {
            repository.authenticate("owner", loginPin) != null
        }
        if (!loginOk) {
            consecutivePinFailures++
            recordAudit(
                action = com.daunpos.app.data.security.AuditAction.PIN_ACCESS_DENIED,
                summary = "Gagal pemulihan PIN Kunci Pemilik",
                detail = "PIN Login Pemilik tidak cocok",
                forceSelfie = consecutivePinFailures >= 2
            )
            return false
        }
        consecutivePinFailures = 0
        val current = ownerLockConfig.value
        val updated = com.daunpos.app.data.security.OwnerLockConfig.createWithPin(
            pin = newLockPin,
            enabled = true,
            lockedAreas = current.lockedAreas,
            selfieAuditEnabled = current.selfieAuditEnabled,
            selfieOnCheckout = current.selfieOnCheckout,
            retentionDays = current.retentionDays
        )
        saveOwnerLockConfig(updated, "PIN Kunci Pemilik direset melalui PIN Login")
        return true
    }

    fun saveOwnerRecoveryPhrase(phrase: String) {
        if (phrase.trim().length < 4) return
        settingsStore.saveOwnerRecoveryPhrase(phrase)
        recordAudit(
            action = com.daunpos.app.data.security.AuditAction.SECURITY_CONFIG_CHANGED,
            summary = "Kata Rahasia Pemulihan PIN diperbarui",
            detail = "Disimpan terenkripsi secara lokal (offline)"
        )
    }

    fun resetOwnerLockWithRecoveryPhrase(phrase: String, newLockPin: String): Boolean {
        if (!settingsStore.verifyOwnerRecoveryPhrase(phrase)) {
            consecutivePinFailures++
            recordAudit(
                action = com.daunpos.app.data.security.AuditAction.PIN_ACCESS_DENIED,
                summary = "Gagal pemulihan PIN via Kata Rahasia",
                detail = "Kata rahasia tidak cocok",
                forceSelfie = consecutivePinFailures >= 2
            )
            return false
        }
        consecutivePinFailures = 0
        val current = ownerLockConfig.value
        val updated = com.daunpos.app.data.security.OwnerLockConfig.createWithPin(
            pin = newLockPin,
            enabled = true,
            lockedAreas = current.lockedAreas,
            selfieAuditEnabled = current.selfieAuditEnabled,
            selfieOnCheckout = current.selfieOnCheckout,
            retentionDays = current.retentionDays
        )
        saveOwnerLockConfig(updated, "PIN Kunci Pemilik direset melalui Kata Rahasia")
        return true
    }

    fun resetOwnerLockWithBiometric(newLockPin: String): Boolean {
        if (newLockPin.length !in 4..6 || !newLockPin.all(Char::isDigit)) return false
        consecutivePinFailures = 0
        val current = ownerLockConfig.value
        val updated = com.daunpos.app.data.security.OwnerLockConfig.createWithPin(
            pin = newLockPin,
            enabled = true,
            lockedAreas = current.lockedAreas,
            selfieAuditEnabled = current.selfieAuditEnabled,
            selfieOnCheckout = current.selfieOnCheckout,
            retentionDays = current.retentionDays
        )
        saveOwnerLockConfig(updated, "PIN Kunci Pemilik direset melalui Sidik Jari / Kunci Layar HP")
        return true
    }

    fun printBarcodeLabelsThermal(
        items: List<com.daunpos.app.data.barcode.BarcodeLabelItem>,
        options: com.daunpos.app.data.barcode.BarcodeLabelOptions
    ) {
        val bytes = ThermalPrinter.buildBarcodeLabelBytes(
            items = items,
            storeName = storeProfile.value.storeName,
            options = options,
            paperWidthMm = receiptSettings.value.paperWidth
        )
        if (bytes.isNotEmpty()) {
            printerManager.print(bytes)
        }
    }
    fun testPrint() {
        printerManager.print(ThermalPrinter.buildTestPrintBytes(receiptSettings.value))
    }

    override fun onCleared() {
        printerManager.close()
        super.onCleared()
    }
}
