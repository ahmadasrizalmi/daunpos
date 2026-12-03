package com.daunpos.app.data

import com.daunpos.app.data.local.ProductEntity
import com.daunpos.app.data.local.ShiftEntity
import com.daunpos.app.data.local.StoreProfileEntity
import com.daunpos.app.data.local.StoreStaffEntity
import com.daunpos.app.data.local.TransactionEntity
import org.json.JSONArray

fun ProductEntity.toDomain(): Product = Product(
    id = id,
    name = name,
    category = category,
    price = price,
    costPrice = costPrice,
    available = available,
    stock = stock,
    barcodeSku = barcodeSku,
    durationMinutes = durationMinutes,
    emoji = emoji,
    colorHex = colorHex,
    imageUrl = imageUrl,
    description = description,
    unitLabel = unitLabel,
    isDigital = isDigital,
    digitalFileUrl = digitalFileUrl,
    digitalFileName = digitalFileName
)

fun Product.toEntity(): ProductEntity = ProductEntity(
    id = id,
    name = name,
    category = category,
    price = price,
    costPrice = costPrice,
    available = available,
    stock = stock,
    barcodeSku = barcodeSku,
    durationMinutes = durationMinutes,
    emoji = emoji,
    colorHex = colorHex,
    imageUrl = imageUrl,
    description = description,
    unitLabel = unitLabel,
    isDigital = isDigital,
    digitalFileUrl = digitalFileUrl,
    digitalFileName = digitalFileName
)

fun StoreProfileEntity.toDomain(): StoreProfile {
    val category = BusinessCategory.fromId(businessType)
    val headers = runCatching {
        val array = JSONArray(receiptHeaderLinesJson)
        (0 until array.length()).map { array.getString(it) }
    }.getOrDefault(listOf(storeName).filter { it.isNotBlank() })

    return StoreProfile(
        storeName = storeName,
        businessCategory = category,
        address = address,
        phoneNumber = phoneNumber,
        logoUri = logoUri,
        taxPercentage = receiptTaxPercentage.coerceIn(0, 100),
        staticQris = staticQrisRaw,
        isMultiUserEnabled = isMultiUserEnabled,
        isOnboardingCompleted = isOnboardingCompleted,
        bankAccountSettings = BankAccountSettings(
            bankName = bankName,
            accountNumber = bankAccountNumber,
            accountHolder = bankAccountHolder
        ),
        receiptSettings = ReceiptSettings(
            paperWidth = if (receiptPaperWidth == 80) 80 else 58,
            autoPrint = receiptAutoPrint,
            showLogo = receiptShowLogo,
            showQR = false,
            taxPercentage = receiptTaxPercentage.coerceIn(0, 100),
            headerLines = headers,
            footerText = receiptFooterText
        )
    )
}

fun StoreProfile.toEntity(): StoreProfileEntity {
    val receipt = receiptSettings.copy(
        taxPercentage = receiptSettings.taxPercentage.coerceIn(0, 100),
        paperWidth = if (receiptSettings.paperWidth == 80) 80 else 58,
        showQR = false
    )
    val normalizedBank = bankAccountSettings
    return StoreProfileEntity(
        id = 1,
        storeName = storeName.trim(),
        businessType = businessCategory.id,
        address = address.trim(),
        phoneNumber = phoneNumber.trim(),
        logoUri = logoUri,
        taxPercentage = receipt.taxPercentage,
        staticQrisRaw = staticQris,
        merchantNmid = "",
        isMultiUserEnabled = isMultiUserEnabled,
        isAutoVerificationEnabled = false,
        isOnboardingCompleted = isOnboardingCompleted,
        bankName = normalizedBank.bankName,
        bankAccountNumber = normalizedBank.accountNumber,
        bankAccountHolder = normalizedBank.accountHolder,
        receiptPaperWidth = receipt.paperWidth,
        receiptAutoPrint = receipt.autoPrint,
        receiptShowLogo = receipt.showLogo,
        receiptTaxPercentage = receipt.taxPercentage,
        receiptHeaderLinesJson = JSONArray(receipt.headerLines).toString(),
        receiptFooterText = receipt.footerText
    )
}

fun ShiftEntity.toDomain(): ShiftRecord = ShiftRecord(
    id = id,
    cashierName = cashierName,
    startTime = startTime,
    endTime = endTime,
    startCash = startCash,
    endCash = endCash,
    totalCashSales = totalCashSales,
    totalQrisSales = totalQrisSales,
    totalTransferSales = totalTransferSales,
    totalTransactions = totalTransactions,
    status = status
)

fun ShiftRecord.toEntity(): ShiftEntity = ShiftEntity(
    id = id,
    cashierName = cashierName,
    startTime = startTime,
    endTime = endTime,
    startCash = startCash,
    endCash = endCash,
    totalCashSales = totalCashSales,
    totalQrisSales = totalQrisSales,
    totalTransferSales = totalTransferSales,
    totalTransactions = totalTransactions,
    status = status
)

fun StoreStaffEntity.toDomain(): StoreStaff = StoreStaff(
    id = id,
    name = name,
    role = role,
    isActive = isActive
)

fun StoreStaff.toEntity(pinSalt: String = "", pinHash: String = ""): StoreStaffEntity = StoreStaffEntity(
    id = id,
    name = name,
    role = role,
    pinSalt = pinSalt,
    pinHash = pinHash,
    isActive = isActive
)

fun TransactionEntity.toDomain(): Transaction {
    val items = runCatching {
        val arr = JSONArray(itemsJson)
        (0 until arr.length()).map { i ->
            val obj = arr.getJSONObject(i)
            OrderItem(
                productId = obj.getString("productId"),
                name = obj.getString("name"),
                price = obj.getInt("price"),
                quantity = obj.getInt("quantity"),
                emoji = obj.optString("emoji", "🍽️"),
                note = obj.optString("note", ""),
                staffName = obj.optString("staffName", ""),
                costPrice = if (obj.has("costPrice") && !obj.isNull("costPrice")) obj.optInt("costPrice").takeIf { it >= 0 } else null,
                unitLabel = obj.optString("unitLabel", "unit"),
                description = obj.optString("description", ""),
                durationMinutes = obj.optInt("durationMinutes", 0).coerceAtLeast(0),
                category = obj.optString("category", "").trim()
            )
        }
    }.getOrDefault(emptyList())

    return Transaction(
        id = id,
        dateTime = dateTime,
        items = items,
        subtotal = subtotal,
        discount = discount,
        tax = tax,
        total = total,
        paymentMethod = runCatching { PaymentMethod.valueOf(paymentMethod) }.getOrDefault(PaymentMethod.CASH),
        cashReceived = cashReceived,
        change = change,
        status = status,
        note = note,
        tableNumber = tableNumber,
        customerName = customerName,
        customerPhone = customerPhone,
        customerEmail = customerEmail
    )
}

fun Transaction.toEntity(): TransactionEntity {
    val arr = JSONArray()
    items.forEach { item ->
        arr.put(
            org.json.JSONObject().apply {
                put("productId", item.productId)
                put("name", item.name)
                put("price", item.price)
                put("quantity", item.quantity)
                put("emoji", item.emoji)
                put("note", item.note)
                put("staffName", item.staffName)
                put("unitLabel", item.unitLabel)
                put("description", item.description)
                put("durationMinutes", item.durationMinutes)
                put("category", item.category)
                if (item.costPrice == null) put("costPrice", org.json.JSONObject.NULL) else put("costPrice", item.costPrice)
            }
        )
    }
    return TransactionEntity(
        id = id,
        dateTime = dateTime,
        itemsJson = arr.toString(),
        subtotal = subtotal,
        discount = discount,
        tax = tax,
        total = total,
        paymentMethod = paymentMethod.name,
        cashReceived = cashReceived,
        change = change,
        status = status,
        note = note,
        tableNumber = tableNumber,
        customerName = customerName,
        customerPhone = customerPhone,
        customerEmail = customerEmail
    )
}
