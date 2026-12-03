package com.daunpos.app.data.local

import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Relation
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

data class ServiceOrderWithPayments(
    @Embedded val order: ServiceOrderEntity,
    @Relation(parentColumn = "id", entityColumn = "invoiceId")
    val payments: List<ServicePaymentEntity>
)

@Dao
interface ServiceOrderDao {
    @Transaction
    @Query("SELECT * FROM service_orders ORDER BY createdAt DESC")
    fun observeAllWithPayments(): Flow<List<ServiceOrderWithPayments>>

    @Transaction
    @Query("SELECT * FROM service_orders WHERE id = :id LIMIT 1")
    suspend fun getWithPayments(id: String): ServiceOrderWithPayments?

    @Query("SELECT * FROM service_orders WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): ServiceOrderEntity?

    @Query("SELECT * FROM service_orders ORDER BY createdAt DESC")
    suspend fun getAll(): List<ServiceOrderEntity>

    @Insert
    suspend fun insert(order: ServiceOrderEntity)

    @Upsert
    suspend fun upsert(order: ServiceOrderEntity)

    @Query("UPDATE service_orders SET workStatus = :status WHERE id = :id")
    suspend fun updateWorkStatus(id: String, status: String): Int

    @Query("UPDATE service_orders SET resultUrl = :url, resultSentAt = :sentAt WHERE id = :id")
    suspend fun updateResult(id: String, url: String, sentAt: Long): Int
}

@Dao
interface ServicePaymentDao {
    @Insert
    suspend fun insert(payment: ServicePaymentEntity)

    @Upsert
    suspend fun upsert(payment: ServicePaymentEntity)

    @Query("SELECT COALESCE(SUM(amount), 0) FROM service_payments WHERE invoiceId = :invoiceId")
    suspend fun sumByInvoice(invoiceId: String): Long

    @Query("SELECT * FROM service_payments ORDER BY paidAt ASC")
    suspend fun getAll(): List<ServicePaymentEntity>

    @Query("SELECT * FROM service_payments WHERE invoiceId = :invoiceId ORDER BY paidAt ASC")
    suspend fun getByInvoice(invoiceId: String): List<ServicePaymentEntity>
}
