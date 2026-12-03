package com.daunpos.app.data.backup

import androidx.room.withTransaction
import com.daunpos.app.data.BusinessCategory
import com.daunpos.app.data.BusinessWorkspace
import com.daunpos.app.data.SettingsStore
import com.daunpos.app.data.local.BusinessDatabaseManager
import com.daunpos.app.data.local.DaunPOSDatabase
import com.daunpos.app.data.local.ProductEntity
import com.daunpos.app.data.local.ServiceOrderEntity
import com.daunpos.app.data.local.ServicePaymentEntity
import com.daunpos.app.data.local.ShiftEntity
import com.daunpos.app.data.local.StoreProfileEntity
import com.daunpos.app.data.local.StoreStaffEntity
import com.daunpos.app.data.local.TransactionEntity
import com.daunpos.app.data.local.UserEntity
import org.json.JSONArray
import org.json.JSONObject
import java.io.InputStream
import java.io.OutputStream
import java.nio.charset.StandardCharsets

/**
 * In-memory representation of an entire workspace dataset ready for serialization or persistence.
 */
data class WorkspaceBackupPayload(
    val workspace: BusinessWorkspace,
    val profile: StoreProfileEntity? = null,
    val products: List<ProductEntity> = emptyList(),
    val transactions: List<TransactionEntity> = emptyList(),
    val shifts: List<ShiftEntity> = emptyList(),
    val staff: List<StoreStaffEntity> = emptyList(),
    val users: List<UserEntity> = emptyList(),
    val serviceOrders: List<ServiceOrderEntity> = emptyList(),
    val servicePayments: List<ServicePaymentEntity> = emptyList()
)

/**
 * Robust JSON-based backup and restore utility for DaunPOS workspaces.
 * Operates offline-first and protects merchant database integrity with atomic Room transactions.
 */
object WorkspaceBackupManager {

    const val BACKUP_VERSION = 1
    const val MAGIC_HEADER_SINGLE = "DAUNPOS_WORKSPACE_BACKUP"
    const val MAGIC_HEADER_BUNDLE = "DAUNPOS_BUNDLE_BACKUP"

    /**
     * Serializes a WorkspaceBackupPayload into a formatted JSON string.
     */
    fun encodeWorkspacePayload(payload: WorkspaceBackupPayload): String {
        val root = JSONObject().apply {
            put("magic", MAGIC_HEADER_SINGLE)
            put("version", BACKUP_VERSION)
            put("exportedAt", System.currentTimeMillis())

            val wsJson = JSONObject().apply {
                put("id", payload.workspace.id)
                put("storeName", payload.workspace.storeName)
                put("businessCategory", payload.workspace.businessCategory.name)
                put("createdAt", payload.workspace.createdAt)
            }
            put("workspace", wsJson)

            if (payload.profile != null) {
                put("profile", profileToJson(payload.profile))
            }

            val prodArray = JSONArray()
            payload.products.forEach { prodArray.put(productToJson(it)) }
            put("products", prodArray)

            val txArray = JSONArray()
            payload.transactions.forEach { txArray.put(transactionToJson(it)) }
            put("transactions", txArray)

            val shiftArray = JSONArray()
            payload.shifts.forEach { shiftArray.put(shiftToJson(it)) }
            put("shifts", shiftArray)

            val staffArray = JSONArray()
            payload.staff.forEach { staffArray.put(staffToJson(it)) }
            put("staff", staffArray)

            val userArray = JSONArray()
            payload.users.forEach { userArray.put(userToJson(it)) }
            put("users", userArray)

            val orderArray = JSONArray()
            payload.serviceOrders.forEach { orderArray.put(serviceOrderToJson(it)) }
            put("serviceOrders", orderArray)

            val paymentArray = JSONArray()
            payload.servicePayments.forEach { paymentArray.put(servicePaymentToJson(it)) }
            put("servicePayments", paymentArray)
        }
        return root.toString(2)
    }

    /**
     * Deserializes a WorkspaceBackupPayload from a JSON string.
     */
    fun decodeWorkspacePayload(jsonString: String): WorkspaceBackupPayload {
        val root = JSONObject(jsonString)
        val magic = root.optString("magic")
        require(magic == MAGIC_HEADER_SINGLE) { "Format file cadangan tidak valid (header: $magic)" }

        val wsJson = root.getJSONObject("workspace")
        val workspace = BusinessWorkspace(
            id = wsJson.getString("id"),
            storeName = wsJson.getString("storeName"),
            businessCategory = runCatching {
                BusinessCategory.valueOf(wsJson.getString("businessCategory"))
            }.getOrDefault(BusinessCategory.FNB),
            createdAt = wsJson.optLong("createdAt", System.currentTimeMillis())
        )

        val profile = if (root.has("profile")) jsonToProfile(root.getJSONObject("profile")) else null

        val products = mutableListOf<ProductEntity>()
        if (root.has("products")) {
            val array = root.getJSONArray("products")
            for (i in 0 until array.length()) {
                products.add(jsonToProduct(array.getJSONObject(i)))
            }
        }

        val transactions = mutableListOf<TransactionEntity>()
        if (root.has("transactions")) {
            val array = root.getJSONArray("transactions")
            for (i in 0 until array.length()) {
                transactions.add(jsonToTransaction(array.getJSONObject(i)))
            }
        }

        val shifts = mutableListOf<ShiftEntity>()
        if (root.has("shifts")) {
            val array = root.getJSONArray("shifts")
            for (i in 0 until array.length()) {
                shifts.add(jsonToShift(array.getJSONObject(i)))
            }
        }

        val staff = mutableListOf<StoreStaffEntity>()
        if (root.has("staff")) {
            val array = root.getJSONArray("staff")
            for (i in 0 until array.length()) {
                staff.add(jsonToStaff(array.getJSONObject(i)))
            }
        }

        val users = mutableListOf<UserEntity>()
        if (root.has("users")) {
            val array = root.getJSONArray("users")
            for (i in 0 until array.length()) {
                users.add(jsonToUser(array.getJSONObject(i)))
            }
        }

        val serviceOrders = mutableListOf<ServiceOrderEntity>()
        if (root.has("serviceOrders")) {
            val array = root.getJSONArray("serviceOrders")
            for (i in 0 until array.length()) {
                serviceOrders.add(jsonToServiceOrder(array.getJSONObject(i)))
            }
        }

        val servicePayments = mutableListOf<ServicePaymentEntity>()
        if (root.has("servicePayments")) {
            val array = root.getJSONArray("servicePayments")
            for (i in 0 until array.length()) {
                servicePayments.add(jsonToServicePayment(array.getJSONObject(i)))
            }
        }

        return WorkspaceBackupPayload(
            workspace = workspace,
            profile = profile,
            products = products,
            transactions = transactions,
            shifts = shifts,
            staff = staff,
            users = users,
            serviceOrders = serviceOrders,
            servicePayments = servicePayments
        )
    }

    /**
     * Serializes multiple WorkspaceBackupPayloads into a bundle JSON string.
     */
    fun encodeBundlePayload(payloads: List<WorkspaceBackupPayload>): String {
        val bundle = JSONObject().apply {
            put("magic", MAGIC_HEADER_BUNDLE)
            put("version", BACKUP_VERSION)
            put("exportedAt", System.currentTimeMillis())
            val wsArray = JSONArray()
            for (p in payloads) {
                val singleStr = encodeWorkspacePayload(p)
                wsArray.put(JSONObject(singleStr))
            }
            put("workspaces", wsArray)
        }
        return bundle.toString(2)
    }

    /**
     * Deserializes a bundle JSON string into multiple WorkspaceBackupPayloads.
     */
    fun decodeBundlePayload(bundleJsonString: String): List<WorkspaceBackupPayload> {
        val bundle = JSONObject(bundleJsonString)
        val magic = bundle.optString("magic")
        require(magic == MAGIC_HEADER_BUNDLE) { "Format bundel cadangan tidak valid (header: $magic)" }

        val wsArray = bundle.getJSONArray("workspaces")
        val result = mutableListOf<WorkspaceBackupPayload>()
        for (i in 0 until wsArray.length()) {
            val singleObj = wsArray.getJSONObject(i)
            result.add(decodeWorkspacePayload(singleObj.toString()))
        }
        return result
    }

    /**
     * Exports a single workspace database into a JSON string.
     */
    suspend fun exportWorkspaceToJson(db: DaunPOSDatabase, workspace: BusinessWorkspace): String {
        val payload = WorkspaceBackupPayload(
            workspace = workspace,
            profile = db.storeProfileDao().getProfile(),
            products = db.productDao().getAll(),
            transactions = db.transactionDao().getAll(),
            shifts = db.shiftDao().getAll(),
            staff = db.storeStaffDao().getAll(),
            users = db.userDao().getAll(),
            serviceOrders = db.serviceOrderDao().getAll(),
            servicePayments = db.servicePaymentDao().getAll()
        )
        return encodeWorkspacePayload(payload)
    }

    /**
     * Exports a single workspace database to an OutputStream.
     */
    suspend fun exportWorkspace(db: DaunPOSDatabase, workspace: BusinessWorkspace, outputStream: OutputStream) {
        val json = exportWorkspaceToJson(db, workspace)
        outputStream.write(json.toByteArray(StandardCharsets.UTF_8))
        outputStream.flush()
    }

    /**
     * Imports a single workspace from a JSON string into the specified Room database.
     * Restores all entities atomically inside a Room transaction.
     */
    suspend fun importWorkspaceFromJson(db: DaunPOSDatabase, jsonString: String): BusinessWorkspace {
        val payload = decodeWorkspacePayload(jsonString)

        db.withTransaction {
            payload.profile?.let { db.storeProfileDao().upsert(it) }
            payload.products.forEach { db.productDao().upsert(it) }
            payload.transactions.forEach { db.transactionDao().upsert(it) }
            payload.shifts.forEach { db.shiftDao().upsert(it) }
            payload.staff.forEach { db.storeStaffDao().upsert(it) }
            payload.users.forEach { db.userDao().upsert(it) }
            payload.serviceOrders.forEach { db.serviceOrderDao().upsert(it) }
            payload.servicePayments.forEach { db.servicePaymentDao().upsert(it) }
        }

        return payload.workspace
    }

    /**
     * Imports a single workspace from an InputStream into the specified Room database.
     */
    suspend fun importWorkspace(db: DaunPOSDatabase, inputStream: InputStream): BusinessWorkspace {
        val json = inputStream.bufferedReader(StandardCharsets.UTF_8).use { it.readText() }
        return importWorkspaceFromJson(db, json)
    }

    /**
     * Exports all registered workspaces into a multi-workspace bundle.
     */
    suspend fun exportAllWorkspacesToJson(
        dbManager: BusinessDatabaseManager,
        workspaces: List<BusinessWorkspace>
    ): String {
        val payloads = workspaces.map { ws ->
            val db = dbManager.databaseFor(ws.id)
            WorkspaceBackupPayload(
                workspace = ws,
                profile = db.storeProfileDao().getProfile(),
                products = db.productDao().getAll(),
                transactions = db.transactionDao().getAll(),
                shifts = db.shiftDao().getAll(),
                staff = db.storeStaffDao().getAll(),
                users = db.userDao().getAll(),
                serviceOrders = db.serviceOrderDao().getAll(),
                servicePayments = db.servicePaymentDao().getAll()
            )
        }
        return encodeBundlePayload(payloads)
    }

    /**
     * Exports all registered workspaces to an OutputStream.
     */
    suspend fun exportAllWorkspaces(
        dbManager: BusinessDatabaseManager,
        workspaces: List<BusinessWorkspace>,
        outputStream: OutputStream
    ) {
        val json = exportAllWorkspacesToJson(dbManager, workspaces)
        outputStream.write(json.toByteArray(StandardCharsets.UTF_8))
        outputStream.flush()
    }

    /**
     * Restores a multi-workspace bundle. Creates and populates databases for each workspace,
     * and registers them in SettingsStore.
     */
    suspend fun importAllWorkspacesFromJson(
        dbManager: BusinessDatabaseManager,
        settingsStore: SettingsStore,
        bundleJsonString: String
    ): List<BusinessWorkspace> {
        val payloads = decodeBundlePayload(bundleJsonString)
        val restoredWorkspaces = mutableListOf<BusinessWorkspace>()

        for ((index, payload) in payloads.withIndex()) {
            val db = dbManager.databaseFor(payload.workspace.id)
            db.withTransaction {
                payload.profile?.let { db.storeProfileDao().upsert(it) }
                payload.products.forEach { db.productDao().upsert(it) }
                payload.transactions.forEach { db.transactionDao().upsert(it) }
                payload.shifts.forEach { db.shiftDao().upsert(it) }
                payload.staff.forEach { db.storeStaffDao().upsert(it) }
                payload.users.forEach { db.userDao().upsert(it) }
                payload.serviceOrders.forEach { db.serviceOrderDao().upsert(it) }
                payload.servicePayments.forEach { db.servicePaymentDao().upsert(it) }
            }
            settingsStore.registerBusiness(payload.workspace, activate = (index == 0))
            restoredWorkspaces.add(payload.workspace)
        }

        return restoredWorkspaces
    }

    // --- Entity Serializers & Deserializers ---

    internal fun profileToJson(p: StoreProfileEntity): JSONObject = JSONObject().apply {
        put("id", p.id)
        put("storeName", p.storeName)
        put("businessType", p.businessType)
        put("address", p.address)
        put("phoneNumber", p.phoneNumber)
        if (p.logoUri != null) put("logoUri", p.logoUri)
        put("taxPercentage", p.taxPercentage)
        put("staticQrisRaw", p.staticQrisRaw)
        put("merchantNmid", p.merchantNmid)
        put("isMultiUserEnabled", p.isMultiUserEnabled)
        put("isAutoVerificationEnabled", p.isAutoVerificationEnabled)
        put("isOnboardingCompleted", p.isOnboardingCompleted)
        put("bankName", p.bankName)
        put("bankAccountNumber", p.bankAccountNumber)
        put("bankAccountHolder", p.bankAccountHolder)
        put("receiptPaperWidth", p.receiptPaperWidth)
        put("receiptAutoPrint", p.receiptAutoPrint)
        put("receiptShowLogo", p.receiptShowLogo)
        put("receiptTaxPercentage", p.receiptTaxPercentage)
        put("receiptHeaderLinesJson", p.receiptHeaderLinesJson)
        put("receiptFooterText", p.receiptFooterText)
    }

    internal fun jsonToProfile(obj: JSONObject): StoreProfileEntity = StoreProfileEntity(
        id = obj.optInt("id", 1),
        storeName = obj.optString("storeName", "Nama Toko"),
        businessType = obj.optString("businessType", "FNB"),
        address = obj.optString("address", ""),
        phoneNumber = obj.optString("phoneNumber", ""),
        logoUri = if (obj.has("logoUri") && !obj.isNull("logoUri")) obj.getString("logoUri") else null,
        taxPercentage = obj.optInt("taxPercentage", 0),
        staticQrisRaw = obj.optString("staticQrisRaw", ""),
        merchantNmid = obj.optString("merchantNmid", ""),
        isMultiUserEnabled = obj.optBoolean("isMultiUserEnabled", false),
        isAutoVerificationEnabled = obj.optBoolean("isAutoVerificationEnabled", false),
        isOnboardingCompleted = obj.optBoolean("isOnboardingCompleted", true),
        bankName = obj.optString("bankName", ""),
        bankAccountNumber = obj.optString("bankAccountNumber", ""),
        bankAccountHolder = obj.optString("bankAccountHolder", ""),
        receiptPaperWidth = obj.optInt("receiptPaperWidth", 58),
        receiptAutoPrint = obj.optBoolean("receiptAutoPrint", false),
        receiptShowLogo = obj.optBoolean("receiptShowLogo", false),
        receiptTaxPercentage = obj.optInt("receiptTaxPercentage", 0),
        receiptHeaderLinesJson = obj.optString("receiptHeaderLinesJson", "[\"Nama Toko\"]"),
        receiptFooterText = obj.optString("receiptFooterText", "Terima kasih telah berbelanja.")
    )

    internal fun productToJson(p: ProductEntity): JSONObject = JSONObject().apply {
        put("id", p.id)
        put("name", p.name)
        put("category", p.category)
        put("price", p.price)
        put("costPrice", p.costPrice)
        put("available", p.available)
        put("stock", p.stock)
        put("barcodeSku", p.barcodeSku)
        put("durationMinutes", p.durationMinutes)
        put("emoji", p.emoji)
        put("colorHex", p.colorHex)
        if (p.imageUrl != null) put("imageUrl", p.imageUrl)
        put("description", p.description)
        put("unitLabel", p.unitLabel)
        put("isDigital", p.isDigital)
        put("digitalFileUrl", p.digitalFileUrl)
        put("digitalFileName", p.digitalFileName)
    }

    internal fun jsonToProduct(obj: JSONObject): ProductEntity = ProductEntity(
        id = obj.getString("id"),
        name = obj.getString("name"),
        category = obj.optString("category", ""),
        price = obj.getInt("price"),
        costPrice = obj.optInt("costPrice", 0),
        available = obj.optBoolean("available", true),
        stock = obj.optInt("stock", 0),
        barcodeSku = obj.optString("barcodeSku", ""),
        durationMinutes = obj.optInt("durationMinutes", 0),
        emoji = obj.optString("emoji", "📦"),
        colorHex = obj.optLong("colorHex", 0xFF6FC08DL),
        imageUrl = if (obj.has("imageUrl") && !obj.isNull("imageUrl")) obj.getString("imageUrl") else null,
        description = obj.optString("description", ""),
        unitLabel = obj.optString("unitLabel", "unit"),
        isDigital = obj.optBoolean("isDigital", false),
        digitalFileUrl = obj.optString("digitalFileUrl", ""),
        digitalFileName = obj.optString("digitalFileName", "")
    )

    internal fun transactionToJson(tx: TransactionEntity): JSONObject = JSONObject().apply {
        put("id", tx.id)
        put("dateTime", tx.dateTime)
        put("itemsJson", tx.itemsJson)
        put("subtotal", tx.subtotal)
        put("discount", tx.discount)
        put("tax", tx.tax)
        put("total", tx.total)
        put("paymentMethod", tx.paymentMethod)
        if (tx.cashReceived != null) put("cashReceived", tx.cashReceived)
        if (tx.change != null) put("change", tx.change)
        put("status", tx.status)
        put("note", tx.note)
        put("tableNumber", tx.tableNumber)
    }

    internal fun jsonToTransaction(obj: JSONObject): TransactionEntity = TransactionEntity(
        id = obj.getString("id"),
        dateTime = obj.getLong("dateTime"),
        itemsJson = obj.getString("itemsJson"),
        subtotal = obj.getInt("subtotal"),
        discount = obj.optInt("discount", 0),
        tax = obj.optInt("tax", 0),
        total = obj.getInt("total"),
        paymentMethod = obj.getString("paymentMethod"),
        cashReceived = if (obj.has("cashReceived") && !obj.isNull("cashReceived")) obj.getInt("cashReceived") else null,
        change = if (obj.has("change") && !obj.isNull("change")) obj.getInt("change") else null,
        status = obj.optString("status", "SUCCESS"),
        note = obj.optString("note", ""),
        tableNumber = obj.optString("tableNumber", "Take Away")
    )

    internal fun shiftToJson(s: ShiftEntity): JSONObject = JSONObject().apply {
        put("id", s.id)
        put("cashierName", s.cashierName)
        put("startTime", s.startTime)
        if (s.endTime != null) put("endTime", s.endTime)
        put("startCash", s.startCash)
        if (s.endCash != null) put("endCash", s.endCash)
        put("totalCashSales", s.totalCashSales)
        put("totalQrisSales", s.totalQrisSales)
        put("totalTransferSales", s.totalTransferSales)
        put("totalTransactions", s.totalTransactions)
        put("status", s.status)
    }

    internal fun jsonToShift(obj: JSONObject): ShiftEntity = ShiftEntity(
        id = obj.getString("id"),
        cashierName = obj.getString("cashierName"),
        startTime = obj.getLong("startTime"),
        endTime = if (obj.has("endTime") && !obj.isNull("endTime")) obj.getLong("endTime") else null,
        startCash = obj.getInt("startCash"),
        endCash = if (obj.has("endCash") && !obj.isNull("endCash")) obj.getInt("endCash") else null,
        totalCashSales = obj.optInt("totalCashSales", 0),
        totalQrisSales = obj.optInt("totalQrisSales", 0),
        totalTransferSales = obj.optInt("totalTransferSales", 0),
        totalTransactions = obj.optInt("totalTransactions", 0),
        status = obj.optString("status", "OPEN")
    )

    internal fun staffToJson(st: StoreStaffEntity): JSONObject = JSONObject().apply {
        put("id", st.id)
        put("name", st.name)
        put("role", st.role)
        put("pinSalt", st.pinSalt)
        put("pinHash", st.pinHash)
        put("isActive", st.isActive)
    }

    internal fun jsonToStaff(obj: JSONObject): StoreStaffEntity = StoreStaffEntity(
        id = obj.getString("id"),
        name = obj.getString("name"),
        role = obj.getString("role"),
        pinSalt = obj.getString("pinSalt"),
        pinHash = obj.getString("pinHash"),
        isActive = obj.optBoolean("isActive", true)
    )

    internal fun userToJson(u: UserEntity): JSONObject = JSONObject().apply {
        put("username", u.username)
        put("pinHash", u.pinHash)
        put("pinSalt", u.pinSalt)
        put("role", u.role)
    }

    internal fun jsonToUser(obj: JSONObject): UserEntity = UserEntity(
        username = obj.getString("username"),
        pinHash = obj.getString("pinHash"),
        pinSalt = obj.getString("pinSalt"),
        role = obj.getString("role")
    )

    internal fun serviceOrderToJson(o: ServiceOrderEntity): JSONObject = JSONObject().apply {
        put("id", o.id)
        put("createdAt", o.createdAt)
        put("customerName", o.customerName)
        put("customerPhone", o.customerPhone)
        put("itemsJson", o.itemsJson)
        put("subtotal", o.subtotal)
        put("discount", o.discount)
        put("tax", o.tax)
        put("total", o.total)
        put("note", o.note)
        put("workStatus", o.workStatus)
    }

    internal fun jsonToServiceOrder(obj: JSONObject): ServiceOrderEntity = ServiceOrderEntity(
        id = obj.getString("id"),
        createdAt = obj.getLong("createdAt"),
        customerName = obj.getString("customerName"),
        customerPhone = obj.optString("customerPhone", ""),
        itemsJson = obj.getString("itemsJson"),
        subtotal = obj.getInt("subtotal"),
        discount = obj.optInt("discount", 0),
        tax = obj.optInt("tax", 0),
        total = obj.getInt("total"),
        note = obj.optString("note", ""),
        workStatus = obj.optString("workStatus", "PENDING")
    )

    internal fun servicePaymentToJson(p: ServicePaymentEntity): JSONObject = JSONObject().apply {
        put("id", p.id)
        put("invoiceId", p.invoiceId)
        put("paidAt", p.paidAt)
        put("amount", p.amount)
        put("paymentMethod", p.paymentMethod)
        put("paymentKind", p.paymentKind)
        if (p.cashReceived != null) put("cashReceived", p.cashReceived)
        if (p.changeAmount != null) put("changeAmount", p.changeAmount)
        put("note", p.note)
    }

    internal fun jsonToServicePayment(obj: JSONObject): ServicePaymentEntity = ServicePaymentEntity(
        id = obj.getString("id"),
        invoiceId = obj.getString("invoiceId"),
        paidAt = obj.getLong("paidAt"),
        amount = obj.getInt("amount"),
        paymentMethod = obj.getString("paymentMethod"),
        paymentKind = obj.getString("paymentKind"),
        cashReceived = if (obj.has("cashReceived") && !obj.isNull("cashReceived")) obj.getInt("cashReceived") else null,
        changeAmount = if (obj.has("changeAmount") && !obj.isNull("changeAmount")) obj.getInt("changeAmount") else null,
        note = obj.optString("note", "")
    )
}
