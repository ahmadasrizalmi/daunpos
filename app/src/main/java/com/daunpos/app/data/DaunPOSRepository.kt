package com.daunpos.app.data

import androidx.room.withTransaction
import com.daunpos.app.data.local.BusinessDatabaseManager
import com.daunpos.app.data.local.DaunPOSDatabase
import com.daunpos.app.data.local.StoreStaffEntity
import com.daunpos.app.data.local.UserEntity
import com.daunpos.app.data.qris.QrisConverter
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import java.util.UUID

@OptIn(ExperimentalCoroutinesApi::class)
class DaunPOSRepository(
    private val databaseManager: BusinessDatabaseManager,
    private val settingsStore: SettingsStore
) {
    val businesses: StateFlow<List<BusinessWorkspace>> = settingsStore.businesses
    val activeBusinessId: StateFlow<String?> = settingsStore.activeBusinessId

    init {
        databaseManager.migrateLegacyDatabaseIfPresent(settingsStore)
    }

    private fun activeDatabase(): DaunPOSDatabase {
        val id = settingsStore.activeBusinessId.value
            ?: error("Belum ada bisnis aktif. Buat workspace terlebih dahulu.")
        return databaseManager.databaseFor(id)
    }

    private fun activeId(): String =
        settingsStore.activeBusinessId.value
            ?: error("Belum ada bisnis aktif. Buat workspace terlebih dahulu.")

    private suspend fun currentProfile(): StoreProfile =
        activeDatabase().storeProfileDao().getProfile()?.toDomain()
            ?: error("Profil bisnis belum tersedia.")

    val products: Flow<List<Product>> =
        settingsStore.activeBusinessId.flatMapLatest { id ->
            if (id == null) flowOf(emptyList())
            else databaseManager.databaseFor(id).productDao().observeAll()
                .map { list -> list.map { it.toDomain() } }
        }

    val transactions: Flow<List<Transaction>> =
        settingsStore.activeBusinessId.flatMapLatest { id ->
            if (id == null) flowOf(emptyList())
            else databaseManager.databaseFor(id).transactionDao().observeAll()
                .map { list -> list.map { it.toDomain() } }
        }

    val serviceInvoices: Flow<List<ServiceInvoice>> =
        settingsStore.activeBusinessId.flatMapLatest { id ->
            if (id == null) flowOf(emptyList())
            else databaseManager.databaseFor(id).serviceOrderDao().observeAllWithPayments()
                .map { list -> list.map { it.toDomain() } }
        }

    val shifts: Flow<List<ShiftRecord>> =
        settingsStore.activeBusinessId.flatMapLatest { id ->
            if (id == null) flowOf(emptyList())
            else databaseManager.databaseFor(id).shiftDao().observeAll()
                .map { list -> list.map { it.toDomain() } }
        }

    val staffList: Flow<List<StoreStaff>> =
        settingsStore.activeBusinessId.flatMapLatest { id ->
            if (id == null) flowOf(emptyList())
            else databaseManager.databaseFor(id).storeStaffDao().observeAll()
                .map { list -> list.map { it.toDomain() } }
        }

    val storeProfile: Flow<StoreProfile> =
        settingsStore.activeBusinessId.flatMapLatest { id ->
            if (id == null) flowOf(StoreProfile())
            else databaseManager.databaseFor(id).storeProfileDao().observeProfile()
                .map { entity -> (entity?.toDomain() ?: StoreProfile()).copy(businessId = id) }
        }

    val staticQris: Flow<String> = storeProfile.map { it.staticQris }
    val receiptSettings: Flow<ReceiptSettings> = storeProfile.map { it.receiptSettings }
    val bankAccountSettings: Flow<BankAccountSettings> = storeProfile.map { it.bankAccountSettings }
    val isOnboardingCompleted: Flow<Boolean> = settingsStore.businesses.map { it.isNotEmpty() }
    val printerSettings: StateFlow<PrinterSettings> = settingsStore.printer

    suspend fun switchBusiness(id: String) {
        require(settingsStore.businesses.value.any { it.id == id }) {
            "Workspace bisnis tidak ditemukan."
        }
        settingsStore.setActiveBusinessId(id)
    }

    suspend fun completeOnboarding(
        name: String,
        category: BusinessCategory,
        address: String,
        phone: String,
        staticQris: String,
        isMultiUser: Boolean,
        ownerPin: String,
        cashierPin: String? = null
    ) {
        require(settingsStore.businesses.value.isEmpty()) {
            "Workspace utama sudah dibuat. Gunakan fitur Tambah Bisnis untuk membuat usaha lain."
        }
        require(name.isNotBlank()) { "Nama toko wajib diisi." }
        require(PinPolicy.isAcceptableNewPin(ownerPin)) {
            "PIN pemilik harus 4–6 digit dan bukan PIN bawaan."
        }
        if (isMultiUser) {
            require(cashierPin != null && PinPolicy.isAcceptableNewPin(cashierPin)) {
                "PIN kasir harus 4–6 digit dan bukan PIN bawaan."
            }
        }

        val cleanQris = normalizeQris(staticQris)
        val businessId = UUID.randomUUID().toString()
        val profile = newProfile(
            businessId = businessId,
            name = name,
            category = category,
            address = address,
            phone = phone,
            qris = cleanQris,
            isMultiUser = isMultiUser
        )

        val ownerSalt = PinHasher.generateSalt()
        val ownerUser = UserEntity(
            username = "owner",
            pinHash = PinHasher.hash(ownerPin, ownerSalt),
            pinSalt = ownerSalt,
            role = UserRole.OWNER.name
        )
        val cashierUser = if (isMultiUser) {
            val cashierSalt = PinHasher.generateSalt()
            UserEntity(
                username = "kasir",
                pinHash = PinHasher.hash(requireNotNull(cashierPin), cashierSalt),
                pinSalt = cashierSalt,
                role = UserRole.KASIR.name
            )
        } else null

        val db = databaseManager.databaseFor(businessId)
        db.withTransaction {
            db.storeProfileDao().upsert(profile.toEntity())
            db.userDao().upsert(ownerUser)
            if (cashierUser != null) db.userDao().upsert(cashierUser)
        }

        settingsStore.registerBusiness(
            BusinessWorkspace(
                id = businessId,
                storeName = profile.storeName,
                businessCategory = category,
                createdAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun createAdditionalBusiness(
        name: String,
        category: BusinessCategory,
        address: String,
        phone: String,
        staticQris: String
    ): String {
        require(name.isNotBlank()) { "Nama bisnis wajib diisi." }
        require(settingsStore.businesses.value.isNotEmpty()) { "Buat bisnis utama terlebih dahulu." }

        val ownerUser = activeDatabase().userDao().getByUsername("owner")
            ?: error("Akun pemilik tidak ditemukan pada workspace aktif.")

        val cleanQris = normalizeQris(staticQris)
        val businessId = UUID.randomUUID().toString()
        val profile = newProfile(
            businessId = businessId,
            name = name,
            category = category,
            address = address,
            phone = phone,
            qris = cleanQris,
            isMultiUser = false
        )

        val db = databaseManager.databaseFor(businessId)
        db.withTransaction {
            db.storeProfileDao().upsert(profile.toEntity())
            // Owner access is shared across workspaces. Cashier accounts remain
            // business-scoped and must be configured independently per business.
            db.userDao().upsert(ownerUser)
        }

        settingsStore.registerBusiness(
            BusinessWorkspace(
                id = businessId,
                storeName = profile.storeName,
                businessCategory = category,
                createdAt = System.currentTimeMillis()
            )
        )
        return businessId
    }

    suspend fun updateActiveBusinessProfile(
        name: String,
        category: BusinessCategory,
        address: String,
        phone: String,
        staticQris: String
    ) {
        require(name.isNotBlank()) { "Nama bisnis wajib diisi." }
        val cleanQris = normalizeQris(staticQris)
        val id = activeId()
        val current = currentProfile()
        val updated = current.copy(
            businessId = id,
            storeName = name.trim(),
            businessCategory = category,
            address = address.trim(),
            phoneNumber = phone.trim(),
            staticQris = cleanQris,
            isOnboardingCompleted = true,
            receiptSettings = current.receiptSettings.copy(
                headerLines = listOf(name.trim(), address.trim(), phone.trim()).filter { it.isNotBlank() }
            )
        )
        activeDatabase().storeProfileDao().upsert(updated.toEntity())
        settingsStore.updateBusinessSummary(id, updated.storeName, category)
    }

    suspend fun updateStoreLogo(logoPath: String?) {
        val current = currentProfile()
        activeDatabase().storeProfileDao().upsert(current.copy(logoUri = logoPath).toEntity())
    }

    suspend fun saveStoreProfile(profile: StoreProfile) {
        val id = activeId()
        val updated = profile.copy(businessId = id, isOnboardingCompleted = true)
        activeDatabase().storeProfileDao().upsert(updated.toEntity())
        settingsStore.updateBusinessSummary(id, updated.storeName, updated.businessCategory)
    }

    private fun newProfile(
        businessId: String,
        name: String,
        category: BusinessCategory,
        address: String,
        phone: String,
        qris: String,
        isMultiUser: Boolean
    ) = StoreProfile(
        businessId = businessId,
        storeName = name.trim(),
        businessCategory = category,
        address = address.trim(),
        phoneNumber = phone.trim(),
        taxPercentage = 0,
        staticQris = qris,
        isMultiUserEnabled = isMultiUser,
        isOnboardingCompleted = true,
        bankAccountSettings = BankAccountSettings(),
        receiptSettings = ReceiptSettings(
            taxPercentage = 0,
            headerLines = listOf(name.trim(), address.trim(), phone.trim()).filter { it.isNotBlank() }
        )
    )

    private fun normalizeQris(raw: String): String {
        val clean = QrisConverter.restoreMerchantNameWhitespaceIfCrcMatches(raw)
            ?: QrisConverter.normalizeRawQris(raw)
        require(clean.isBlank() || QrisConverter.validateQris(clean).isValid) {
            "QRIS tidak valid. Periksa kembali struktur EMVCo dan checksum CRC16."
        }
        return clean
    }

    suspend fun updateStaticQris(raw: String) {
        val clean = normalizeQris(raw)
        val db = activeDatabase()
        val current = db.storeProfileDao().getProfile()?.toDomain()
            ?: error("Profil bisnis belum tersedia.")
        db.storeProfileDao().upsert(current.copy(staticQris = clean).toEntity())
    }

    suspend fun updateBankAccountSettings(settings: BankAccountSettings) {
        val normalized = settings.copy(
            bankName = settings.bankName.trim().take(40),
            accountNumber = settings.accountNumber.filter(Char::isDigit).take(30),
            accountHolder = settings.accountHolder.trim().take(60)
        )
        require(normalized.validationError() == null) {
            normalized.validationError() ?: "Data rekening tidak valid."
        }
        val db = activeDatabase()
        val current = db.storeProfileDao().getProfile()?.toDomain()
            ?: error("Profil bisnis belum tersedia.")
        db.storeProfileDao().upsert(current.copy(bankAccountSettings = normalized).toEntity())
    }

    suspend fun updateReceiptSettings(settings: ReceiptSettings) {
        val normalized = settings.copy(
            paperWidth = if (settings.paperWidth == 80) 80 else 58,
            taxPercentage = settings.taxPercentage.coerceIn(0, 100),
            headerLines = settings.headerLines.map { it.trim() }.filter { it.isNotBlank() }.take(4),
            footerText = settings.footerText.trim().take(240),
            showQR = false
        )
        val db = activeDatabase()
        val current = db.storeProfileDao().getProfile()?.toDomain()
            ?: error("Profil bisnis belum tersedia.")
        db.storeProfileDao().upsert(
            current.copy(
                taxPercentage = normalized.taxPercentage,
                receiptSettings = normalized
            ).toEntity()
        )
    }

    suspend fun upsertProduct(product: Product) {
        // Item categories are user-defined and optional; blank means uncategorized.
        require(product.id.isNotBlank()) { "ID produk wajib diisi." }
        require(product.name.isNotBlank()) { "Nama produk wajib diisi." }
        require(product.price > 0) { "Harga jual harus lebih besar dari nol." }
        require(product.costPrice >= 0) { "Harga modal tidak boleh negatif." }
        require(product.stock >= 0) { "Stok tidak boleh negatif." }
        require(product.durationMinutes >= 0) { "Durasi tidak boleh negatif." }
        activeDatabase().productDao().upsert(product.toEntity())
    }

    suspend fun deleteProduct(id: String) = activeDatabase().productDao().deleteById(id)

    suspend fun toggleProductAvailable(id: String, trackStock: Boolean = true) {
        val dao = activeDatabase().productDao()
        val target = dao.getById(id) ?: return
        dao.upsert(target.copy(available = !target.available && (!trackStock || target.stock > 0)))
    }

    suspend fun nextProductId(): String {
        val all = activeDatabase().productDao().getAll()
        val max = all.mapNotNull { it.id.removePrefix("P").toIntOrNull() }.maxOrNull() ?: 0
        return "P" + (max + 1).toString().padStart(3, '0')
    }

    suspend fun findProductByBarcodeOrId(code: String): Product? =
        activeDatabase().productDao().getByBarcodeOrId(code.trim())?.toDomain()

    suspend fun addStaff(name: String, role: String = "STAFF"): StoreStaff {
        require(name.isNotBlank()) { "Nama staf wajib diisi." }
        val entity = StoreStaffEntity(
            id = "STF-${UUID.randomUUID()}",
            name = name.trim(),
            role = role,
            pinSalt = "-",
            pinHash = "NO_LOGIN",
            isActive = true
        )
        activeDatabase().storeStaffDao().upsert(entity)
        return entity.toDomain()
    }

    suspend fun deleteStaff(id: String) {
        activeDatabase().storeStaffDao().deleteById(id)
    }

    suspend fun insertTransaction(tx: Transaction, trackStock: Boolean = true) {
        require(tx.items.isNotEmpty()) { "Keranjang transaksi kosong." }
        require(tx.total > 0) { "Total transaksi harus lebih besar dari nol." }
        require(tx.items.all { it.productId.isNotBlank() && it.quantity > 0 && it.price > 0 }) {
            "Rincian item transaksi tidak valid."
        }

        val calculatedSubtotal = tx.items.sumOf { it.price.toLong() * it.quantity.toLong() }
        require(calculatedSubtotal <= Int.MAX_VALUE && calculatedSubtotal.toInt() == tx.subtotal) {
            "Subtotal berubah. Periksa kembali keranjang."
        }
        require(tx.discount == FinancialPolicy.normalizeDiscount(tx.discount, tx.subtotal)) {
            "Diskon berada di luar rentang subtotal."
        }
        require(tx.total.toLong() == tx.subtotal.toLong() - tx.discount.toLong() + tx.tax.toLong()) {
            "Total transaksi tidak konsisten."
        }

        val db = activeDatabase()
        val profile = currentProfile()
        if (tx.paymentMethod == PaymentMethod.QRIS) {
            require(
                profile.staticQris.isNotBlank() &&
                    !QrisConverter.isDemoSample(profile.staticQris) &&
                    QrisConverter.validateQris(profile.staticQris).isValid
            ) { "Atur QRIS merchant asli yang valid sebelum menerima pembayaran QRIS." }
        }

        db.withTransaction {
            check(db.transactionDao().getById(tx.id) == null) { "Nomor transaksi sudah digunakan." }
            val quantities = tx.items.groupBy { it.productId }
                .mapValues { (_, items) -> items.sumOf { it.quantity } }

            quantities.forEach { (productId, quantity) ->
                val product = db.productDao().getById(productId)
                    ?: error("Produk $productId tidak ditemukan pada bisnis aktif. Muat ulang keranjang.")
                check(product.available) { "${product.name} sedang dinonaktifkan." }
                if (trackStock) {
                    check(product.stock >= quantity) {
                        "Stok ${product.name} tidak mencukupi. Stok tersedia: ${product.stock}."
                    }
                }
                val transactionPrice = tx.items.first { it.productId == productId }.price
                check(product.price == transactionPrice) {
                    "Harga ${product.name} berubah. Muat ulang keranjang sebelum membayar."
                }
            }

            db.transactionDao().insert(tx.toEntity())
            if (trackStock) {
                quantities.forEach { (productId, quantity) ->
                    check(db.productDao().deductStock(productId, quantity) == 1) {
                        "Stok berubah saat checkout. Transaksi dibatalkan."
                    }
                    val updated = db.productDao().getById(productId)
                    if (updated != null && updated.stock == 0) {
                        db.productDao().setAvailable(productId, false)
                    }
                }
            }
        }
    }

    suspend fun getTransaction(id: String): Transaction? =
        activeDatabase().transactionDao().getById(id)?.toDomain()

    suspend fun getServiceInvoice(id: String): ServiceInvoice? =
        activeDatabase().serviceOrderDao().getWithPayments(id)?.toDomain()

    suspend fun createServiceInvoice(
        invoice: ServiceInvoice,
        initialPaymentAmount: Int,
        paymentMethod: PaymentMethod?,
        cashReceived: Int?,
        verifiedNonCash: Boolean
    ) {
        require(invoice.customerName.isNotBlank()) { "Nama pelanggan wajib diisi." }
        require(invoice.items.isNotEmpty()) { "Invoice harus memiliki minimal satu layanan." }
        require(invoice.total > 0) { "Total invoice harus lebih besar dari nol." }
        require(invoice.subtotal.toLong() == invoice.items.sumOf { it.price.toLong() * it.quantity.toLong() }) {
            "Subtotal invoice tidak sesuai dengan rincian layanan."
        }
        require(invoice.discount in 0..invoice.subtotal) { "Diskon invoice tidak valid." }
        require(invoice.total.toLong() == invoice.subtotal.toLong() - invoice.discount.toLong() + invoice.tax.toLong()) {
            "Total invoice tidak konsisten."
        }

        val db = activeDatabase()
        val profile = currentProfile()
        require(profile.businessCategory == BusinessCategory.SERVICE) {
            "Invoice khusus untuk kategori Jasa & Layanan."
        }
        ServiceInvoicePolicy.normalizeInitialPayment(initialPaymentAmount, invoice.total)
        if (initialPaymentAmount > 0) {
            require(paymentMethod != null) { "Pilih metode pembayaran DP." }
            if (paymentMethod == PaymentMethod.TRANSFER) {
                require(profile.bankAccountSettings.isConfigured) {
                    "Atur rekening bank di Pengaturan sebelum menerima transfer."
                }
            }
            if (paymentMethod == PaymentMethod.QRIS) {
                require(
                    profile.staticQris.isNotBlank() &&
                        !QrisConverter.isDemoSample(profile.staticQris) &&
                        QrisConverter.validateQris(profile.staticQris).isValid
                ) { "Atur QRIS merchant asli yang valid sebelum menerima pembayaran QRIS." }
            }
            if (paymentMethod == PaymentMethod.CASH) {
                require(cashReceived != null && cashReceived >= initialPaymentAmount) {
                    "Uang diterima belum mencukupi nominal DP."
                }
            } else {
                require(verifiedNonCash) { "Pembayaran non-tunai harus diverifikasi terlebih dahulu." }
            }
        }

        db.withTransaction {
            check(db.serviceOrderDao().getById(invoice.id) == null) { "Nomor invoice sudah digunakan." }
            invoice.items.groupBy { it.productId }.forEach { (productId, items) ->
                val product = db.productDao().getById(productId)
                    ?: error("Layanan $productId tidak ditemukan pada bisnis aktif. Muat ulang keranjang.")
                check(product.available) { "Layanan ${product.name} sedang dinonaktifkan." }
                check(product.price == items.first().price) {
                    "Harga ${product.name} berubah. Muat ulang keranjang sebelum menerbitkan invoice."
                }
            }
            db.serviceOrderDao().insert(invoice.toEntity())
            if (initialPaymentAmount > 0) {
                val method = requireNotNull(paymentMethod)
                db.servicePaymentDao().insert(
                    ServicePayment(
                        id = "SP-${UUID.randomUUID()}",
                        invoiceId = invoice.id,
                        paidAt = System.currentTimeMillis(),
                        amount = initialPaymentAmount,
                        method = method,
                        kind = ServiceInvoicePolicy.paymentKind(0, initialPaymentAmount, invoice.total),
                        cashReceived = if (method == PaymentMethod.CASH) cashReceived else null,
                        change = if (method == PaymentMethod.CASH && cashReceived != null) cashReceived - initialPaymentAmount else null,
                        note = "Pembayaran awal"
                    ).toEntity()
                )
            }
        }
    }

    suspend fun addServicePayment(
        invoiceId: String,
        amount: Int,
        method: PaymentMethod,
        cashReceived: Int?,
        verifiedNonCash: Boolean,
        note: String = ""
    ) {
        require(amount > 0) { "Nominal pembayaran harus lebih besar dari nol." }
        val profile = currentProfile()
        if (method == PaymentMethod.CASH) {
            require(cashReceived != null && cashReceived >= amount) { "Uang diterima belum mencukupi." }
        } else {
            require(verifiedNonCash) { "Pembayaran non-tunai harus diverifikasi terlebih dahulu." }
        }
        if (method == PaymentMethod.TRANSFER) {
            require(profile.bankAccountSettings.isConfigured) {
                "Atur rekening bank di Pengaturan sebelum menerima transfer."
            }
        }
        if (method == PaymentMethod.QRIS) {
            require(
                profile.staticQris.isNotBlank() &&
                    !QrisConverter.isDemoSample(profile.staticQris) &&
                    QrisConverter.validateQris(profile.staticQris).isValid
            ) { "Atur QRIS merchant asli yang valid sebelum menerima pembayaran QRIS." }
        }

        val db = activeDatabase()
        db.withTransaction {
            val order = db.serviceOrderDao().getById(invoiceId)
                ?: error("Invoice tidak ditemukan pada bisnis aktif.")
            check(order.workStatus != ServiceWorkStatus.CANCELLED.name) {
                "Invoice yang dibatalkan tidak dapat menerima pembayaran."
            }
            val paidBefore = db.servicePaymentDao().sumByInvoice(invoiceId)
                .coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
            val kind = ServiceInvoicePolicy.paymentKind(paidBefore, amount, order.total)
            db.servicePaymentDao().insert(
                ServicePayment(
                    id = "SP-${UUID.randomUUID()}",
                    invoiceId = invoiceId,
                    paidAt = System.currentTimeMillis(),
                    amount = amount,
                    method = method,
                    kind = kind,
                    cashReceived = if (method == PaymentMethod.CASH) cashReceived else null,
                    change = if (method == PaymentMethod.CASH && cashReceived != null) cashReceived - amount else null,
                    note = note.trim()
                ).toEntity()
            )
        }
    }

    suspend fun updateServiceWorkStatus(invoiceId: String, newStatus: ServiceWorkStatus) {
        val db = activeDatabase()
        db.withTransaction {
            val order = db.serviceOrderDao().getById(invoiceId)
                ?: error("Invoice tidak ditemukan pada bisnis aktif.")
            val current = runCatching { ServiceWorkStatus.valueOf(order.workStatus) }
                .getOrDefault(ServiceWorkStatus.WAITING)
            require(ServiceInvoicePolicy.canMoveStatus(current, newStatus)) {
                "Status pekerjaan tidak dapat diubah dari ${current.label} ke ${newStatus.label}."
            }
            db.serviceOrderDao().updateWorkStatus(invoiceId, newStatus.name)
        }
    }

    /** Catat link hasil pekerjaan yang terkirim; order "Dikerjakan" otomatis menjadi "Selesai". */
    suspend fun markServiceResultSent(invoiceId: String, resultUrl: String, sentAt: Long) {
        val db = activeDatabase()
        db.withTransaction {
            val order = db.serviceOrderDao().getById(invoiceId)
                ?: error("Invoice tidak ditemukan pada bisnis aktif.")
            db.serviceOrderDao().updateResult(invoiceId, resultUrl, sentAt)
            if (order.workStatus == ServiceWorkStatus.IN_PROGRESS.name) {
                db.serviceOrderDao().updateWorkStatus(invoiceId, ServiceWorkStatus.COMPLETED.name)
            }
        }
    }

    suspend fun cancelTransaction(id: String, restoreStock: Boolean = true) {
        val db = activeDatabase()
        db.withTransaction {
            val entity = db.transactionDao().getById(id) ?: return@withTransaction
            if (entity.status != "SUKSES") return@withTransaction

            val transaction = entity.toDomain()
            db.transactionDao().updateStatus(id, "BATAL")
            if (restoreStock) {
                transaction.items.groupBy { it.productId }
                    .forEach { (productId, items) ->
                        db.productDao().restoreStock(productId, items.sumOf { it.quantity })
                    }
            }
        }
    }

    suspend fun authenticate(username: String, pin: String): User? {
        val entity = activeDatabase().userDao().getByUsername(username) ?: return null
        if (!PinHasher.verify(pin, entity.pinSalt, entity.pinHash)) return null
        return User(
            username = entity.username,
            role = UserRole.valueOf(entity.role),
            requiresPinChange = PinPolicy.requiresRotation(entity.username, pin)
        )
    }

    suspend fun changePin(username: String, newPin: String) {
        require(PinPolicy.isAcceptableNewPin(newPin)) {
            "PIN baru harus 4–6 digit dan tidak boleh memakai PIN bawaan."
        }
        val salt = PinHasher.generateSalt()
        val hash = PinHasher.hash(newPin, salt)
        if (username == "owner") {
            settingsStore.businesses.value.forEach { workspace ->
                val dao = databaseManager.databaseFor(workspace.id).userDao()
                val current = dao.getByUsername(username) ?: return@forEach
                dao.upsert(current.copy(pinSalt = salt, pinHash = hash))
            }
        } else {
            val dao = activeDatabase().userDao()
            val current = dao.getByUsername(username) ?: error("Pengguna tidak ditemukan.")
            dao.upsert(current.copy(pinSalt = salt, pinHash = hash))
        }
    }

    suspend fun listTransactions(): List<Transaction> =
        activeDatabase().transactionDao().getAll().map { it.toDomain() }

    fun nextInvoiceNumber(): String = settingsStore.nextInvoiceNumber()

    fun updatePrinterSettings(settings: PrinterSettings) = settingsStore.updatePrinter(settings)

    suspend fun getActiveShift(): ShiftRecord? =
        activeDatabase().shiftDao().getActiveShift()?.toDomain()

    suspend fun openShift(cashierName: String, startCash: Int): ShiftRecord {
        require(startCash >= 0) { "Saldo awal kas tidak boleh negatif." }
        val db = activeDatabase()
        val active = db.shiftDao().getActiveShift()
        check(active == null) { "Masih ada shift yang belum ditutup pada bisnis ini." }
        val shift = ShiftRecord(
            id = "SH-${System.currentTimeMillis()}",
            cashierName = cashierName,
            startTime = System.currentTimeMillis(),
            startCash = startCash,
            status = "OPEN"
        )
        db.shiftDao().upsert(shift.toEntity())
        return shift
    }

    suspend fun closeShift(
        shiftId: String,
        endCash: Int,
        transactions: List<Transaction>
    ): ShiftRecord? {
        require(endCash >= 0) { "Saldo akhir kas tidak boleh negatif." }
        val db = activeDatabase()
        val current = db.shiftDao().getActiveShift()?.toDomain() ?: return null
        if (current.id != shiftId) return null
        val closedAt = System.currentTimeMillis()
        val shiftTransactions = transactions.filter {
            it.dateTime in current.startTime..closedAt && it.status == "SUKSES"
        }
        val cashSales = shiftTransactions.filter { it.paymentMethod == PaymentMethod.CASH }.sumOf { it.total }
        val qrisSales = shiftTransactions.filter { it.paymentMethod == PaymentMethod.QRIS }.sumOf { it.total }
        val transferSales = shiftTransactions.filter { it.paymentMethod == PaymentMethod.TRANSFER }.sumOf { it.total }

        val closed = current.copy(
            endTime = closedAt,
            endCash = endCash,
            totalCashSales = cashSales,
            totalQrisSales = qrisSales,
            totalTransferSales = transferSales,
            totalTransactions = shiftTransactions.size,
            status = "CLOSED"
        )
        db.shiftDao().upsert(closed.toEntity())
        return closed
    }
}
