package com.daunpos.app.data

import com.daunpos.app.data.local.ServiceOrderEntity
import com.daunpos.app.data.local.ServiceOrderWithPayments
import com.daunpos.app.data.local.ServicePaymentEntity
import org.json.JSONArray
import org.json.JSONObject

private fun encodeServiceItems(items: List<OrderItem>): String {
    val array = JSONArray()
    items.forEach { item ->
        array.put(JSONObject().apply {
            put("productId", item.productId)
            put("name", item.name)
            put("price", item.price)
            put("quantity", item.quantity)
            put("emoji", item.emoji)
            put("note", item.note)
            put("staffName", item.staffName)
            if (item.costPrice == null) put("costPrice", JSONObject.NULL) else put("costPrice", item.costPrice)
            put("unitLabel", item.unitLabel)
            put("description", item.description)
            put("durationMinutes", item.durationMinutes)
            put("category", item.category)
        })
    }
    return array.toString()
}

private fun decodeServiceItems(raw: String): List<OrderItem> = runCatching {
    val array = JSONArray(raw)
    (0 until array.length()).map { index ->
        val item = array.getJSONObject(index)
        OrderItem(
            productId = item.optString("productId"),
            name = item.optString("name"),
            price = item.optInt("price"),
            quantity = item.optInt("quantity"),
            emoji = item.optString("emoji", "✦"),
            note = item.optString("note"),
            staffName = item.optString("staffName"),
            costPrice = if (item.has("costPrice") && !item.isNull("costPrice")) item.optInt("costPrice") else null,
            unitLabel = item.optString("unitLabel", "layanan"),
            description = item.optString("description"),
            durationMinutes = item.optInt("durationMinutes").coerceAtLeast(0),
            category = item.optString("category", "").trim()
        )
    }
}.getOrDefault(emptyList())

fun ServiceOrderWithPayments.toDomain(): ServiceInvoice {
    val paymentModels = payments.map { payment ->
        ServicePayment(
            id = payment.id,
            invoiceId = payment.invoiceId,
            paidAt = payment.paidAt,
            amount = payment.amount,
            method = runCatching { PaymentMethod.valueOf(payment.paymentMethod) }.getOrDefault(PaymentMethod.CASH),
            kind = runCatching { ServicePaymentKind.valueOf(payment.paymentKind) }.getOrDefault(ServicePaymentKind.INSTALLMENT),
            cashReceived = payment.cashReceived,
            change = payment.changeAmount,
            note = payment.note
        )
    }
    return ServiceInvoice(
        id = order.id,
        createdAt = order.createdAt,
        customerName = order.customerName,
        customerPhone = order.customerPhone,
        customerEmail = order.customerEmail,
        items = decodeServiceItems(order.itemsJson),
        subtotal = order.subtotal,
        discount = order.discount,
        tax = order.tax,
        total = order.total,
        note = order.note,
        workStatus = runCatching { ServiceWorkStatus.valueOf(order.workStatus) }.getOrDefault(ServiceWorkStatus.WAITING),
        payments = paymentModels,
        scheduledAt = order.scheduledAt,
        labelColorHex = order.labelColorHex,
        labelName = order.labelName,
        locationMapUrl = order.locationMapUrl,
        resultUrl = order.resultUrl,
        resultSentAt = order.resultSentAt
    )
}

fun ServiceInvoice.toEntity(): ServiceOrderEntity = ServiceOrderEntity(
    id = id,
    createdAt = createdAt,
    customerName = customerName,
    customerPhone = customerPhone,
    customerEmail = customerEmail,
    itemsJson = encodeServiceItems(items),
    subtotal = subtotal,
    discount = discount,
    tax = tax,
    total = total,
    note = note,
    workStatus = workStatus.name,
    scheduledAt = scheduledAt,
    labelColorHex = labelColorHex,
    labelName = labelName,
    locationMapUrl = locationMapUrl,
    resultUrl = resultUrl,
    resultSentAt = resultSentAt
)

fun ServicePayment.toEntity(): ServicePaymentEntity = ServicePaymentEntity(
    id = id,
    invoiceId = invoiceId,
    paidAt = paidAt,
    amount = amount,
    paymentMethod = method.name,
    paymentKind = kind.name,
    cashReceived = cashReceived,
    changeAmount = change,
    note = note
)
