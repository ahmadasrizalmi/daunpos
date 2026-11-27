package com.daunpos.app.data

import java.util.Calendar
import java.util.TimeZone

data class PaymentTotals(
    val count: Int,
    val amount: Long
)

data class ReportSummary(
    val successfulTransactions: Int,
    val cancelledTransactions: Int,
    val pendingTransactions: Int,
    val itemsSold: Long,
    val revenue: Long,
    val grossProfit: Long?,
    val transactionsWithoutCost: Int,
    val paymentTotals: Map<PaymentMethod, PaymentTotals>
)

data class DailySalesBucket(
    val dayStartMillis: Long,
    val amount: Long,
    val transactionCount: Int
)

data class CategorySalesRow(
    val category: String,
    val itemSold: Long,
    val amount: Long,
    val transactionCount: Int
)

data class TopProductRow(
    val productId: String,
    val name: String,
    val category: String,
    val quantitySold: Long,
    val revenue: Long,
    val transactionCount: Int
)

data class CustomerInsightRow(
    val key: String,
    val name: String,
    val phone: String,
    val email: String,
    val visitCount: Int,
    val totalSpent: Long,
    val lastVisitAt: Long
)

data class PeakHourInsight(
    val hourOfDay: Int,
    val transactionCount: Int,
    val revenue: Long
) {
    val label: String
        get() {
            val start = hourOfDay.toString().padStart(2, '0')
            val end = ((hourOfDay + 1) % 24).toString().padStart(2, '0')
            return "$start:00–$end:00 ($transactionCount tx)"
        }
}

object ReportAnalytics {
    fun summarize(transactions: List<Transaction>): ReportSummary {
        val successful = transactions.filter { it.status == "SUKSES" }
        val payments = PaymentMethod.entries.associateWith { method ->
            val matching = successful.filter { it.paymentMethod == method }
            PaymentTotals(
                count = matching.size,
                amount = matching.sumOf { it.total.toLong() }
            )
        }

        // Never infer historical HPP from today's product master: cost basis is snapshotted at checkout.
        val completeCostTransactions = successful.filter { tx ->
            tx.items.isNotEmpty() && tx.items.all { it.costPrice != null && it.costPrice >= 0 }
        }
        val transactionsWithoutCost = successful.size - completeCostTransactions.size
        val grossProfit = if (transactionsWithoutCost == 0) {
            completeCostTransactions.sumOf { tx ->
                val costOfGoods = tx.items.sumOf { item ->
                    item.costPrice!!.toLong() * item.quantity.toLong()
                }
                (tx.subtotal.toLong() - tx.discount.toLong()) - costOfGoods
            }
        } else {
            null
        }

        return ReportSummary(
            successfulTransactions = successful.size,
            cancelledTransactions = transactions.count { it.status == "BATAL" },
            pendingTransactions = transactions.count { it.status != "SUKSES" && it.status != "BATAL" },
            itemsSold = successful.sumOf { tx -> tx.items.sumOf { it.quantity.toLong() } },
            revenue = successful.sumOf { (it.subtotal - it.discount).toLong() },
            grossProfit = grossProfit,
            transactionsWithoutCost = transactionsWithoutCost,
            paymentTotals = payments
        )
    }

    fun dailySales(
        transactions: List<Transaction>,
        timeZone: TimeZone = TimeZone.getDefault()
    ): List<DailySalesBucket> {
        return transactions
            .asSequence()
            .filter { it.status == "SUKSES" }
            .groupBy { transaction ->
                Calendar.getInstance(timeZone).apply {
                    timeInMillis = transaction.dateTime
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }.timeInMillis
            }
            .map { (dayStart, dayTransactions) ->
                DailySalesBucket(
                    dayStartMillis = dayStart,
                    amount = dayTransactions.sumOf { (it.subtotal - it.discount).toLong() },
                    transactionCount = dayTransactions.size
                )
            }
            .sortedBy { it.dayStartMillis }
    }

    /**
     * Penjualan per kategori dihitung dari snapshot kategori pada OrderItem saat checkout,
     * bukan dari kategori master produk saat ini. Dengan ini kategori yang dibuat, diubah,
     * atau dihapus di kemudian hari tidak akan menggeser data laporan historis.
     */
    fun salesByCategory(transactions: List<Transaction>): List<CategorySalesRow> {
        val successful = transactions.filter { it.status == "SUKSES" }
        data class Accumulator(var itemSold: Long = 0L, var amount: Long = 0L, val txIds: MutableSet<String> = mutableSetOf())
        val perCategory = LinkedHashMap<String, Accumulator>()
        for (tx in successful) {
            for (item in tx.items) {
                val category = item.category.ifBlank { "Tanpa kategori" }
                val acc = perCategory.getOrPut(category) { Accumulator() }
                acc.itemSold += item.quantity.toLong()
                acc.amount += item.price.toLong() * item.quantity.toLong()
                acc.txIds.add(tx.id)
            }
        }
        return perCategory.map { (category, acc) ->
            CategorySalesRow(
                category = category,
                itemSold = acc.itemSold,
                amount = acc.amount,
                transactionCount = acc.txIds.size
            )
        }.sortedByDescending { it.amount }
    }

    /**
     * Top produk/menu/layanan terlaris berdasarkan jumlah terjual dan omzet.
     */
    fun topSellingProducts(
        transactions: List<Transaction>,
        limit: Int = 5
    ): List<TopProductRow> {
        val successful = transactions.filter { it.status == "SUKSES" }
        data class Acc(
            var name: String,
            var category: String,
            var qty: Long = 0L,
            var revenue: Long = 0L,
            val txIds: MutableSet<String> = mutableSetOf()
        )
        val map = LinkedHashMap<String, Acc>()
        for (tx in successful) {
            for (item in tx.items) {
                val key = item.productId.ifBlank { item.name.lowercase() }
                val acc = map.getOrPut(key) {
                    Acc(name = item.name, category = item.category.ifBlank { "Umum" })
                }
                acc.qty += item.quantity.toLong()
                acc.revenue += item.price.toLong() * item.quantity.toLong()
                acc.txIds.add(tx.id)
            }
        }
        return map.map { (id, acc) ->
            TopProductRow(
                productId = id,
                name = acc.name,
                category = acc.category,
                quantitySold = acc.qty,
                revenue = acc.revenue,
                transactionCount = acc.txIds.size
            )
        }
            .sortedWith(compareByDescending<TopProductRow> { it.quantitySold }.thenByDescending { it.revenue })
            .take(limit.coerceAtLeast(1))
    }

    /**
     * Agregasi database pelanggan dari transaksi POS & invoice jasa.
     * Dikelompokkan berdasarkan nomor WhatsApp ternormalisasi (atau nama jika nomor kosong).
     */
    fun customerInsights(
        transactions: List<Transaction>,
        serviceInvoices: List<ServiceInvoice> = emptyList()
    ): List<CustomerInsightRow> {
        data class Acc(
            var name: String = "",
            var phone: String = "",
            var email: String = "",
            var visitCount: Int = 0,
            var totalSpent: Long = 0L,
            var lastVisitAt: Long = 0L
        )

        fun normalizePhoneKey(raw: String): String {
            val digits = raw.filter { it.isDigit() }
            if (digits.length < 7) return ""
            return when {
                digits.startsWith("0") -> "62" + digits.drop(1)
                digits.startsWith("8") -> "62$digits"
                else -> digits
            }
        }

        val map = LinkedHashMap<String, Acc>()

        fun record(name: String, phone: String, email: String, spent: Long, timestamp: Long) {
            val cleanName = name.trim()
            val cleanPhone = phone.trim()
            val cleanEmail = email.trim()
            if (cleanName.isBlank() && cleanPhone.isBlank() && cleanEmail.isBlank()) return

            val phoneKey = normalizePhoneKey(cleanPhone)
            val key = when {
                phoneKey.isNotBlank() -> "tel:$phoneKey"
                cleanEmail.isNotBlank() -> "mail:${cleanEmail.lowercase()}"
                else -> "name:${cleanName.lowercase()}"
            }
            val acc = map.getOrPut(key) { Acc() }
            if (cleanName.isNotBlank() && (acc.name.isBlank() || timestamp >= acc.lastVisitAt)) {
                acc.name = cleanName
            }
            if (cleanPhone.isNotBlank() && (acc.phone.isBlank() || timestamp >= acc.lastVisitAt)) {
                acc.phone = cleanPhone
            }
            if (cleanEmail.isNotBlank() && (acc.email.isBlank() || timestamp >= acc.lastVisitAt)) {
                acc.email = cleanEmail
            }
            acc.visitCount += 1
            acc.totalSpent += spent.coerceAtLeast(0L)
            if (timestamp > acc.lastVisitAt) acc.lastVisitAt = timestamp
        }

        transactions
            .filter { it.status == "SUKSES" }
            .forEach { tx ->
                record(
                    name = tx.customerName,
                    phone = tx.customerPhone,
                    email = tx.customerEmail,
                    spent = tx.total.toLong(),
                    timestamp = tx.dateTime
                )
            }

        serviceInvoices
            .filter { it.workStatus != ServiceWorkStatus.CANCELLED }
            .forEach { inv ->
                record(
                    name = inv.customerName,
                    phone = inv.customerPhone,
                    email = inv.customerEmail,
                    spent = inv.paidAmount.toLong().takeIf { it > 0L } ?: inv.total.toLong(),
                    timestamp = inv.createdAt
                )
            }

        return map.map { (key, acc) ->
            CustomerInsightRow(
                key = key,
                name = acc.name.ifBlank { acc.phone.ifBlank { "Pelanggan" } },
                phone = acc.phone,
                email = acc.email,
                visitCount = acc.visitCount,
                totalSpent = acc.totalSpent,
                lastVisitAt = acc.lastVisitAt
            )
        }.sortedWith(
            compareByDescending<CustomerInsightRow> { it.totalSpent }
                .thenByDescending { it.visitCount }
                .thenByDescending { it.lastVisitAt }
        )
    }

    /**
     * Jam paling ramai berdasarkan jumlah transaksi sukses pada periode terpilih.
     */
    fun peakHour(
        transactions: List<Transaction>,
        timeZone: TimeZone = TimeZone.getDefault()
    ): PeakHourInsight? {
        val successful = transactions.filter { it.status == "SUKSES" }
        if (successful.isEmpty()) return null
        val grouped = successful.groupBy { tx ->
            Calendar.getInstance(timeZone).apply { timeInMillis = tx.dateTime }.get(Calendar.HOUR_OF_DAY)
        }
        val best = grouped.entries.maxWithOrNull(
            compareBy<Map.Entry<Int, List<Transaction>>> { it.value.size }
                .thenBy { entry -> entry.value.sumOf { it.total.toLong() } }
        ) ?: return null
        return PeakHourInsight(
            hourOfDay = best.key,
            transactionCount = best.value.size,
            revenue = best.value.sumOf { it.total.toLong() }
        )
    }
}
