package com.daunpos.app

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.daunpos.app.data.CartItem
import com.daunpos.app.data.BankAccountSettings
import com.daunpos.app.data.BusinessCategory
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

    val products: StateFlow<List<Product>> =
        repository.products.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val transactions: StateFlow<List<Transaction>> =
        repository.transactions.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val serviceInvoices: StateFlow<List<ServiceInvoice>> =
        repository.serviceInvoices.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val receiptSettings: StateFlow<ReceiptSettings> = repository.receiptSettings
    val staticQris: StateFlow<String> = repository.staticQris
    val bankAccountSettings: StateFlow<BankAccountSettings> = repository.bankAccountSettings
    val isOnboardingCompleted: StateFlow<Boolean> = repository.isOnboardingCompleted
    val storeProfile: StateFlow<StoreProfile> = repository.storeProfile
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
    val cartDiscount: Int
        get() = FinancialPolicy.normalizeDiscount(_discount.value, cartSubtotal)
    val cartTax: Int
        get() = FinancialPolicy.calculateTax(
            subtotal = cartSubtotal,
            discount = cartDiscount,
            taxPercentage = receiptSettings.value.taxPercentage
        )
    val cartTotal: Int
        get() = (cartSubtotal.toLong() - cartDiscount.toLong() + cartTax.toLong())
            .coerceAtMost(Int.MAX_VALUE.toLong()).toInt()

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

        // Muat active shift
        viewModelScope.launch {
            _activeShift.value = repository.getActiveShift()
        }

        // Sinkronkan default meja / tipe pelanggan / staf saat kategori berubah
        viewModelScope.launch {
            var lastCategory: BusinessCategory? = null
            repository.storeProfile.collect { profile ->
                if (lastCategory != profile.businessCategory) {
                    lastCategory = profile.businessCategory
                    _selectedTable.value = when (profile.businessCategory) {
                        BusinessCategory.FNB -> "Take Away"
                        BusinessCategory.RETAIL -> "Pelanggan Umum"
                        BusinessCategory.SERVICE -> "Staf: Umum"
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

    suspend fun verifyOwnerPin(pin: String): Boolean = withContext(Dispatchers.Default) {
        repository.authenticate("owner", pin) != null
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
        _discount.value = FinancialPolicy.normalizeDiscount(amount, cartSubtotal)
    }

    // ---------- Cart ----------
    fun addToCart(product: Product) {
        val category = storeProfile.value.businessCategory
        _cart.update { current ->
            val existing = current.find { it.product.id == product.id }
            val quantityInCart = existing?.quantity ?: 0
            if (!InventoryPolicy.canSell(product, category, quantityInCart)) {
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
        _cart.update { current ->
            current.map { item ->
                if (item.product.id == productId &&
                    InventoryPolicy.canSell(product, category, item.quantity)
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
        _cart.update { current -> current.filterNot { it.product.id == productId } }
    }

    fun clearCart() {
        _cart.value = emptyList()
        _discount.value = 0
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

    // ---------- Products ----------
    fun toggleProductAvailable(productId: String) {
        val trackStock = InventoryPolicy.tracksStock(storeProfile.value.businessCategory)
        viewModelScope.launch {
            repository.toggleProductAvailable(productId, trackStock)
        }
    }

    fun upsertProduct(product: Product) {
        viewModelScope.launch { repository.upsertProduct(product) }
    }

    fun deleteProduct(productId: String) {
        viewModelScope.launch { repository.deleteProduct(productId) }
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
        val discount = FinancialPolicy.normalizeDiscount(_discount.value, subtotal)
        val tax = FinancialPolicy.calculateTax(subtotal, discount, receiptSettings.value.taxPercentage)
        val total = (subtotal.toLong() - discount.toLong() + tax.toLong())
            .coerceAtMost(Int.MAX_VALUE.toLong()).toInt()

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
            note = note,
            tableNumber = tableNumber
        )

        viewModelScope.launch {
            try {
                repository.insertTransaction(
                    tx,
                    trackStock = InventoryPolicy.tracksStock(storeProfile.value.businessCategory)
                )
                _lastTransaction.value = tx
                if (receiptSettings.value.autoPrint && bluetoothState.value.connected) {
                    printReceipt(tx)
                }
                clearCart()
                onSuccess(tx.id)
            } catch (error: Exception) {
                onError(error.message ?: "Transaksi gagal disimpan. Keranjang tetap dipertahankan.")
            }
        }
    }

    fun getTransaction(id: String): Transaction? =
        _lastTransaction.value?.takeIf { it.id == id } ?: transactions.value.find { it.id == id }

    fun cancelTransaction(id: String) {
        val restoreStock = InventoryPolicy.tracksStock(storeProfile.value.businessCategory)
        viewModelScope.launch { repository.cancelTransaction(id, restoreStock) }
    }

    fun createServiceInvoice(
        customerName: String,
        customerPhone: String,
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
            items = items,
            subtotal = subtotal,
            discount = discountAmount,
            tax = taxAmount,
            total = totalAmount,
            note = note.trim(),
            workStatus = ServiceWorkStatus.WAITING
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
                clearCart()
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
        viewModelScope.launch {
            try {
                repository.updateServiceWorkStatus(invoiceId, status)
                onDone()
            } catch (error: Exception) {
                onError(error.message ?: "Status pekerjaan gagal diperbarui.")
            }
        }
    }

    // ---------- QRIS Generator ----------
    fun updateStaticQris(raw: String) {
        repository.updateStaticQris(raw)
    }

    fun printQrisBill(amount: Int) {
        val qrisPayload = QrisConverter.normalizeRawQris(staticQris.value)
        require(
            qrisPayload.isNotBlank() &&
                !QrisConverter.isDemoSample(qrisPayload) &&
                QrisConverter.validateQris(qrisPayload).isValid
        ) { "QRIS merchant asli belum valid. Periksa Pengaturan QRIS sebelum mencetak." }

        val invoiceId = repository.nextInvoiceNumber()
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
    fun updateReceiptSettings(settings: ReceiptSettings) = repository.updateReceiptSettings(settings)

    fun updateBankAccountSettings(settings: BankAccountSettings) =
        repository.updateBankAccountSettings(settings)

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
    fun printReceipt(tx: Transaction) {
        printerManager.print(ThermalPrinter.buildReceiptBytes(tx, receiptSettings.value))
    }
    fun testPrint() {
        printerManager.print(ThermalPrinter.buildTestPrintBytes(receiptSettings.value))
    }

    override fun onCleared() {
        printerManager.close()
        super.onCleared()
    }
}
