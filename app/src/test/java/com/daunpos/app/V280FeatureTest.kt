package com.daunpos.app

import com.daunpos.app.data.BusinessCategory
import com.daunpos.app.data.CartItem
import com.daunpos.app.data.InventoryPolicy
import com.daunpos.app.data.OrderItem
import com.daunpos.app.data.PaymentMethod
import com.daunpos.app.data.Product
import com.daunpos.app.data.PromoBundleItem
import com.daunpos.app.data.PromoEngine
import com.daunpos.app.data.PromoRule
import com.daunpos.app.data.PromoType
import com.daunpos.app.data.ReceiptSettings
import com.daunpos.app.data.StoreProfile
import com.daunpos.app.data.Transaction
import com.daunpos.app.notification.BankNotificationParser
import com.daunpos.app.printer.ThermalPrinter
import com.daunpos.app.ui.receipt.ReceiptSharing
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class V280FeatureTest {

    @Test
    fun thermalPrinter_centersStoreNameWithoutLeadingSpacesAndIncludesFooterBranding() {
        val tx = Transaction(
            id = "#INV-0215",
            dateTime = 1700000000000L,
            items = listOf(OrderItem("P1", "Paket Pop Spageti", 20000, 1, "🍝")),
            subtotal = 20000,
            total = 20000,
            paymentMethod = PaymentMethod.CASH,
            cashReceived = 100000,
            change = 80000
        )
        val settings = ReceiptSettings(
            paperWidth = 58,
            headerLines = listOf("POP SPAGETI", "PAKOWON MALL YOGYAKARTA"),
            footerText = "TERIMAKASIH SUDAH BERBELANJA"
        )
        val raw = String(ThermalPrinter.buildReceiptBytes(tx, settings, showBranding = true), Charsets.US_ASCII)
        // Must contain store name directly without double-width manual space padding
        assertTrue(raw.contains("POP SPAGETI\n"))
        assertFalse(raw.contains("          POP SPAGETI"))
        assertTrue(raw.contains("Powered by DaunPOS"))
        assertTrue(raw.contains("asridigital.com/daunpos"))
    }

    @Test
    fun bankNotificationParser_supportsBsiMerchantAndBlocksWhatsAppPrivacy() {
        assertTrue(BankNotificationParser.isAllowedPackage("com.bankbsi.merchant", universalMode = false))
        assertTrue(BankNotificationParser.isAllowedPackage("com.unknown.qris.merchant", universalMode = true))
        assertFalse(BankNotificationParser.isAllowedPackage("com.whatsapp", universalMode = true))
        assertFalse(BankNotificationParser.isAllowedPackage("com.google.android.apps.messaging", universalMode = true))

        val event = BankNotificationParser.parseNotification(
            packageName = "com.bankbsi.merchant",
            title = "BSI Merchant",
            text = "Transaksi QRIS berhasil diterima sebesar Rp 20.000"
        )
        assertNotNull(event)
        assertEquals(20000, event!!.amount)
        assertEquals("BSI Merchant", event.bankName)
    }

    @Test
    fun promoEngine_evaluatesBundleBuyXGetYMemberOnlyAndQtyTier() {
        val mie = Product("P1", "Indomie", "Mie", 4000, available = true, stock = 50)
        val teh = Product("P2", "Es Teh", "Minum", 5000, available = true, stock = 50)
        val sabun = Product("P3", "Sabun Cuci", "Rumah", 18000, available = true, stock = 50)
        val cart = listOf(
            CartItem(mie, 2),      // 8000
            CartItem(teh, 1),      // 5000 -> normal bundle = 13000, bundle price = 10000 -> save 3000
            CartItem(sabun, 3)     // 54000 -> Buy 3 Get 1 Piring Cantik + Member 10% off total (67000 -> 6700)
        )
        val rules = listOf(
            PromoRule(
                name = "Paket Mie Teh",
                type = PromoType.BUNDLE_PRICE,
                bundleItems = listOf(
                    PromoBundleItem("P1", "Indomie", 2),
                    PromoBundleItem("P2", "Es Teh", 1)
                ),
                bundlePrice = 10000
            ),
            PromoRule(
                name = "Beli 3 Gratis Piring",
                type = PromoType.BUY_X_GET_Y,
                targetProductId = "P3",
                targetProductName = "Sabun Cuci",
                requiredQty = 3,
                rewardName = "Piring Cantik",
                rewardQty = 1
            ),
            PromoRule(
                name = "Diskon Member 10%",
                type = PromoType.PERCENT_DISCOUNT,
                targetCustomerTier = "Member",
                discountPercent = 10
            )
        )

        val memberResult = PromoEngine.evaluate(cart, "Member", rules)
        assertEquals(3000 + 6700, memberResult.totalDiscount)
        assertTrue(memberResult.bonusNotes.contains("Gratis 1x Piring Cantik"))

        val umumResult = PromoEngine.evaluate(cart, "Pelanggan Umum", rules)
        assertEquals(3000, umumResult.totalDiscount)
    }

    @Test
    fun inventoryPolicy_makesFnbStockOptionalAndRetailMandatory() {
        assertFalse(InventoryPolicy.tracksStock(BusinessCategory.FNB, fnbTrackStock = false))
        assertTrue(InventoryPolicy.tracksStock(BusinessCategory.FNB, fnbTrackStock = true))
        assertTrue(InventoryPolicy.tracksStock(BusinessCategory.RETAIL, fnbTrackStock = false))
        assertFalse(InventoryPolicy.tracksStock(BusinessCategory.SERVICE, fnbTrackStock = true))
    }

    @Test
    fun receiptSharing_appliesCustomWhatsAppTemplate() {
        val tx = Transaction(
            id = "#INV-0999",
            dateTime = 1700000000000L,
            items = listOf(OrderItem("P1", "Kopi", 15000, 1, "☕")),
            subtotal = 15000,
            total = 15000,
            paymentMethod = PaymentMethod.QRIS,
            customerName = "Rina"
        )
        val msg = ReceiptSharing.buildCompanionMessage(
            transaction = tx,
            storeProfile = StoreProfile(storeName = "POP SPAGETI"),
            template = "Halo {nama}! Pesanan {invoice} di {toko} senilai {total} via {metode}."
        )
        assertTrue(msg.contains("Halo Rina!"))
        assertTrue(msg.contains("#INV-0999"))
        assertTrue(msg.contains("POP SPAGETI"))
        assertTrue(msg.contains("15.000"))
        assertTrue(msg.contains("QRIS"))
    }
}
