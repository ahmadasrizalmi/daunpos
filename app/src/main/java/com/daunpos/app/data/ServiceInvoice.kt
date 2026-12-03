package com.daunpos.app.data

/**
 * A service invoice is a commercial order, not a POS receipt.
 * Payments are immutable ledger entries; the outstanding balance is derived from them.
 */
enum class ServiceWorkStatus(val label: String) {
    WAITING("Menunggu"),
    IN_PROGRESS("Dikerjakan"),
    COMPLETED("Selesai"),
    CANCELLED("Dibatalkan")
}

enum class ServicePaymentKind(val label: String) {
    DP("Uang muka / DP"),
    INSTALLMENT("Cicilan"),
    SETTLEMENT("Pelunasan")
}

data class ServicePayment(
    val id: String,
    val invoiceId: String,
    val paidAt: Long,
    val amount: Int,
    val method: PaymentMethod,
    val kind: ServicePaymentKind,
    val cashReceived: Int? = null,
    val change: Int? = null,
    val note: String = ""
)

data class ServiceInvoice(
    val id: String,
    val createdAt: Long,
    val customerName: String,
    val customerPhone: String = "",
    val customerEmail: String = "",
    val items: List<OrderItem>,
    val subtotal: Int,
    val discount: Int = 0,
    val tax: Int = 0,
    val total: Int,
    val note: String = "",
    val workStatus: ServiceWorkStatus = ServiceWorkStatus.WAITING,
    val payments: List<ServicePayment> = emptyList(),
    val scheduledAt: Long? = null,
    val labelColorHex: Long = 0xFF2F7D32L,
    val labelName: String = "",
    val locationMapUrl: String = "",
    val resultUrl: String = "",
    val resultSentAt: Long? = null
) {
    val paidAmount: Int get() = payments.sumOf { it.amount.toLong() }
        .coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
    val balance: Int get() = (total.toLong() - paidAmount.toLong())
        .coerceAtLeast(0L).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
    val paymentStatus: String get() = when {
        paidAmount <= 0 -> "BELUM BAYAR"
        balance > 0 -> "BELUM LUNAS"
        else -> "LUNAS"
    }
}

object ServiceInvoicePolicy {
    fun normalizeInitialPayment(amount: Int, total: Int): Int {
        require(total > 0) { "Total invoice harus lebih besar dari nol." }
        require(amount >= 0) { "DP tidak boleh negatif." }
        require(amount <= total) { "DP tidak boleh melebihi total invoice." }
        return amount
    }

    fun remaining(total: Int, paid: Int): Int {
        require(total > 0) { "Total invoice harus lebih besar dari nol." }
        require(paid >= 0) { "Total pembayaran tidak boleh negatif." }
        require(paid <= total) { "Pembayaran melebihi total invoice." }
        return total - paid
    }

    fun paymentKind(paidBefore: Int, amount: Int, total: Int): ServicePaymentKind {
        require(amount > 0) { "Pembayaran harus lebih besar dari nol." }
        require(paidBefore >= 0 && total > 0 && paidBefore <= total) { "Saldo invoice tidak valid." }
        require(amount <= total - paidBefore) { "Pembayaran melebihi sisa tagihan." }
        return when {
            paidBefore == 0 && amount < total -> ServicePaymentKind.DP
            paidBefore + amount == total -> ServicePaymentKind.SETTLEMENT
            else -> ServicePaymentKind.INSTALLMENT
        }
    }

    fun canMoveStatus(from: ServiceWorkStatus, to: ServiceWorkStatus): Boolean {
        if (from == to) return true
        return when (from) {
            ServiceWorkStatus.WAITING -> to == ServiceWorkStatus.IN_PROGRESS || to == ServiceWorkStatus.CANCELLED
            ServiceWorkStatus.IN_PROGRESS -> to == ServiceWorkStatus.COMPLETED || to == ServiceWorkStatus.CANCELLED
            ServiceWorkStatus.COMPLETED, ServiceWorkStatus.CANCELLED -> false
        }
    }
}
