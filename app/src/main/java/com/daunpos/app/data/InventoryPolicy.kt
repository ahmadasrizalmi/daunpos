package com.daunpos.app.data

object InventoryPolicy {
    fun tracksStock(category: BusinessCategory, fnbTrackStock: Boolean = true): Boolean = when (category) {
        BusinessCategory.RETAIL -> true
        BusinessCategory.FNB -> fnbTrackStock
        BusinessCategory.SERVICE -> false
    }

    fun canSell(
        product: Product,
        category: BusinessCategory,
        quantityInCart: Int = 0,
        fnbTrackStock: Boolean = true
    ): Boolean {
        if (!product.available || quantityInCart < 0) return false
        if (!tracksStock(category, fnbTrackStock)) return true
        return product.stock > quantityInCart
    }
}

object BarcodePolicy {
    fun isEnabled(category: BusinessCategory, fnbBarcodeEnabled: Boolean = false): Boolean = when (category) {
        BusinessCategory.RETAIL -> true
        BusinessCategory.FNB -> fnbBarcodeEnabled
        BusinessCategory.SERVICE -> false
    }
}
