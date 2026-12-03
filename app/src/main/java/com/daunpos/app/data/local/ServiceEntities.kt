package com.daunpos.app.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "service_orders")
data class ServiceOrderEntity(
    @PrimaryKey val id: String,
    val createdAt: Long,
    val customerName: String,
    val customerPhone: String,
    val customerEmail: String = "",
    val itemsJson: String,
    val subtotal: Int,
    val discount: Int,
    val tax: Int,
    val total: Int,
    val note: String,
    val workStatus: String,
    val scheduledAt: Long? = null,
    val labelColorHex: Long = 0xFF2F7D32L,
    val labelName: String = "",
    val locationMapUrl: String = "",
    /** Link hasil pekerjaan (mis. folder Google Drive) yang terakhir dikirim ke pelanggan. */
    val resultUrl: String = "",
    val resultSentAt: Long? = null
)

@Entity(
    tableName = "service_payments",
    foreignKeys = [
        ForeignKey(
            entity = ServiceOrderEntity::class,
            parentColumns = ["id"],
            childColumns = ["invoiceId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["invoiceId"]), Index(value = ["paidAt"])]
)
data class ServicePaymentEntity(
    @PrimaryKey val id: String,
    val invoiceId: String,
    val paidAt: Long,
    val amount: Int,
    val paymentMethod: String,
    val paymentKind: String,
    val cashReceived: Int?,
    val changeAmount: Int?,
    val note: String
)
