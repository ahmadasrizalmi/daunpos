package com.daunpos.app.data

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

enum class PromoType(val label: String, val subtitle: String) {
    PERCENT_DISCOUNT("Diskon %", "Potongan persen transaksi/item"),
    FIXED_DISCOUNT("Potongan Rp", "Potongan nominal tetap"),
    BUNDLE_PRICE("Paket Bundle", "Beli kombinasi barang harga jadi X"),
    BUY_X_GET_Y("Beli X Gratis Y", "Bonus barang/hadiah gratis"),
    QTY_TIER("Harga Grosir", "Beli >= N pcs lebih murah/pcs")
}

data class PromoBundleItem(
    val productId: String,
    val productName: String,
    val quantity: Int
)

data class PromoRule(
    val id: String = "PRM-${UUID.randomUUID().toString().take(8)}",
    val name: String,
    val type: PromoType,
    val isActive: Boolean = true,
    /** Blank or "Semua" means applies to all customer tiers; otherwise matches e.g. "Member", "Grosir". */
    val targetCustomerTier: String = "Semua",
    /** Optional specific product ID for single-product PERCENT/FIXED/BUY_X_GET_Y/QTY_TIER promos. */
    val targetProductId: String = "",
    val targetProductName: String = "",
    /** For PERCENT_DISCOUNT (1..100). */
    val discountPercent: Int = 0,
    /** For FIXED_DISCOUNT or QTY_TIER per-unit discount (Rp). */
    val discountAmount: Int = 0,
    /** Minimum cart subtotal for PERCENT/FIXED discount. */
    val minSpend: Int = 0,
    /** For BUY_X_GET_Y and QTY_TIER: required quantity of targetProductId. */
    val requiredQty: Int = 1,
    /** For BUY_X_GET_Y: free reward label / product name & quantity. */
    val rewardName: String = "",
    val rewardQty: Int = 1,
    /** For BUNDLE_PRICE: required product combination & resulting fixed bundle price. */
    val bundleItems: List<PromoBundleItem> = emptyList(),
    val bundlePrice: Int = 0
)

data class AppliedPromoSummary(
    val ruleId: String,
    val ruleName: String,
    val discountAmount: Int,
    val bonusDescription: String = ""
)

data class PromoEvaluationResult(
    val totalDiscount: Int = 0,
    val appliedPromos: List<AppliedPromoSummary> = emptyList()
) {
    val bonusNotes: String
        get() = appliedPromos.mapNotNull { it.bonusDescription.takeIf(String::isNotBlank) }.joinToString("; ")
}

object PromoEngine {

    fun evaluate(
        cart: List<CartItem>,
        selectedTier: String,
        rules: List<PromoRule>
    ): PromoEvaluationResult {
        if (cart.isEmpty() || rules.isEmpty()) return PromoEvaluationResult()

        val cartSubtotal = cart.sumOf { it.product.price.toLong() * it.quantity.toLong() }
            .coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
        val qtyByProductId = cart.associate { it.product.id to it.quantity }
        val priceByProductId = cart.associate { it.product.id to it.product.price }

        var totalDiscount = 0L
        val applied = mutableListOf<AppliedPromoSummary>()

        for (rule in rules) {
            if (!rule.isActive) continue
            val tierMatch = rule.targetCustomerTier.isBlank() ||
                rule.targetCustomerTier.equals("Semua", ignoreCase = true) ||
                rule.targetCustomerTier.equals(selectedTier.trim(), ignoreCase = true)
            if (!tierMatch) continue

            when (rule.type) {
                PromoType.PERCENT_DISCOUNT -> {
                    val pct = rule.discountPercent.coerceIn(0, 100)
                    if (pct <= 0) continue
                    val eligibleAmount = if (rule.targetProductId.isNotBlank()) {
                        val q = qtyByProductId[rule.targetProductId] ?: 0
                        val p = priceByProductId[rule.targetProductId] ?: 0
                        q.toLong() * p.toLong()
                    } else {
                        if (cartSubtotal < rule.minSpend) 0L else cartSubtotal.toLong()
                    }
                    if (eligibleAmount > 0L) {
                        val disc = ((eligibleAmount * pct) / 100L).toInt()
                        if (disc > 0) {
                            totalDiscount += disc
                            applied += AppliedPromoSummary(rule.id, rule.name, disc)
                        }
                    }
                }

                PromoType.FIXED_DISCOUNT -> {
                    if (rule.discountAmount <= 0) continue
                    if (rule.targetProductId.isNotBlank()) {
                        val q = qtyByProductId[rule.targetProductId] ?: 0
                        if (q > 0) {
                            val disc = (rule.discountAmount.toLong() * q).coerceAtMost(
                                (priceByProductId[rule.targetProductId] ?: 0).toLong() * q
                            ).toInt()
                            if (disc > 0) {
                                totalDiscount += disc
                                applied += AppliedPromoSummary(rule.id, rule.name, disc)
                            }
                        }
                    } else if (cartSubtotal >= rule.minSpend) {
                        val disc = rule.discountAmount.coerceAtMost(cartSubtotal)
                        if (disc > 0) {
                            totalDiscount += disc
                            applied += AppliedPromoSummary(rule.id, rule.name, disc)
                        }
                    }
                }

                PromoType.BUNDLE_PRICE -> {
                    if (rule.bundleItems.isEmpty() || rule.bundlePrice <= 0) continue
                    val bundleSets = rule.bundleItems.minOfOrNull { req ->
                        if (req.quantity <= 0) 0 else (qtyByProductId[req.productId] ?: 0) / req.quantity
                    } ?: 0
                    if (bundleSets > 0) {
                        val normalOneSet = rule.bundleItems.sumOf { req ->
                            (priceByProductId[req.productId] ?: 0).toLong() * req.quantity
                        }
                        val savingPerSet = (normalOneSet - rule.bundlePrice).coerceAtLeast(0L)
                        val disc = (savingPerSet * bundleSets).toInt()
                        if (disc > 0) {
                            totalDiscount += disc
                            applied += AppliedPromoSummary(rule.id, rule.name, disc)
                        }
                    }
                }

                PromoType.BUY_X_GET_Y -> {
                    if (rule.targetProductId.isBlank() || rule.requiredQty <= 0 || rule.rewardName.isBlank()) continue
                    val bought = qtyByProductId[rule.targetProductId] ?: 0
                    val sets = bought / rule.requiredQty
                    if (sets > 0) {
                        val freeCount = sets * rule.rewardQty.coerceAtLeast(1)
                        applied += AppliedPromoSummary(
                            ruleId = rule.id,
                            ruleName = rule.name,
                            discountAmount = 0,
                            bonusDescription = "Gratis ${freeCount}x ${rule.rewardName}"
                        )
                    }
                }

                PromoType.QTY_TIER -> {
                    if (rule.targetProductId.isBlank() || rule.requiredQty <= 0 || rule.discountAmount <= 0) continue
                    val bought = qtyByProductId[rule.targetProductId] ?: 0
                    if (bought >= rule.requiredQty) {
                        val disc = (rule.discountAmount.toLong() * bought).coerceAtMost(
                            (priceByProductId[rule.targetProductId] ?: 0).toLong() * bought
                        ).toInt()
                        if (disc > 0) {
                            totalDiscount += disc
                            applied += AppliedPromoSummary(rule.id, rule.name, disc)
                        }
                    }
                }
            }
        }

        val cappedDiscount = totalDiscount.coerceAtMost(cartSubtotal.toLong()).toInt()
        return PromoEvaluationResult(totalDiscount = cappedDiscount, appliedPromos = applied)
    }

    fun encodeRules(rules: List<PromoRule>): String {
        val arr = JSONArray()
        rules.forEach { r ->
            arr.put(JSONObject().apply {
                put("id", r.id)
                put("name", r.name)
                put("type", r.type.name)
                put("isActive", r.isActive)
                put("targetCustomerTier", r.targetCustomerTier)
                put("targetProductId", r.targetProductId)
                put("targetProductName", r.targetProductName)
                put("discountPercent", r.discountPercent)
                put("discountAmount", r.discountAmount)
                put("minSpend", r.minSpend)
                put("requiredQty", r.requiredQty)
                put("rewardName", r.rewardName)
                put("rewardQty", r.rewardQty)
                put("bundlePrice", r.bundlePrice)
                val bArr = JSONArray()
                r.bundleItems.forEach { b ->
                    bArr.put(JSONObject().apply {
                        put("productId", b.productId)
                        put("productName", b.productName)
                        put("quantity", b.quantity)
                    })
                }
                put("bundleItems", bArr)
            })
        }
        return arr.toString()
    }

    fun decodeRules(raw: String): List<PromoRule> = runCatching {
        val arr = JSONArray(raw)
        (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            val type = runCatching { PromoType.valueOf(o.optString("type")) }.getOrNull() ?: return@mapNotNull null
            val bArr = o.optJSONArray("bundleItems")
            val bundles = if (bArr != null) {
                (0 until bArr.length()).mapNotNull { j ->
                    val bo = bArr.optJSONObject(j) ?: return@mapNotNull null
                    PromoBundleItem(
                        productId = bo.optString("productId"),
                        productName = bo.optString("productName"),
                        quantity = bo.optInt("quantity", 1)
                    )
                }
            } else emptyList()
            PromoRule(
                id = o.optString("id"),
                name = o.optString("name"),
                type = type,
                isActive = o.optBoolean("isActive", true),
                targetCustomerTier = o.optString("targetCustomerTier", "Semua"),
                targetProductId = o.optString("targetProductId", ""),
                targetProductName = o.optString("targetProductName", ""),
                discountPercent = o.optInt("discountPercent", 0),
                discountAmount = o.optInt("discountAmount", 0),
                minSpend = o.optInt("minSpend", 0),
                requiredQty = o.optInt("requiredQty", 1),
                rewardName = o.optString("rewardName", ""),
                rewardQty = o.optInt("rewardQty", 1),
                bundleItems = bundles,
                bundlePrice = o.optInt("bundlePrice", 0)
            )
        }
    }.getOrDefault(emptyList())
}
