package com.daunpos.app

import com.daunpos.app.data.BarcodePolicy
import com.daunpos.app.data.BusinessCategory
import com.daunpos.app.data.StoreProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BusinessCategoryTest {

    @Test
    fun testBusinessCategoryFromId() {
        assertEquals(BusinessCategory.FNB, BusinessCategory.fromId("FNB"))
        assertEquals(BusinessCategory.FNB, BusinessCategory.fromId("fnb"))
        assertEquals(BusinessCategory.RETAIL, BusinessCategory.fromId("RETAIL"))
        assertEquals(BusinessCategory.RETAIL, BusinessCategory.fromId("retail"))
        assertEquals(BusinessCategory.SERVICE, BusinessCategory.fromId("SERVICE"))
        assertEquals(BusinessCategory.SERVICE, BusinessCategory.fromId("service"))
        // Unknown defaults to FNB
        assertEquals(BusinessCategory.FNB, BusinessCategory.fromId("UNKNOWN"))
    }

    @Test
    fun testCategoryProperties() {
        val fnb = BusinessCategory.FNB
        assertEquals("Kuliner (F&B)", fnb.title)
        assertEquals(0, fnb.defaultTax)
        assertEquals("Menu", fnb.itemLabel)
        assertTrue(fnb.defaultProductCategories.isEmpty())
        assertTrue(fnb.features.contains("Meja & Takeaway"))
        assertTrue(fnb.features.contains("Opsional Barcode"))
        assertFalse(fnb.features.any { it.contains("Split Bill", ignoreCase = true) })

        val retail = BusinessCategory.RETAIL
        assertEquals(0, retail.defaultTax)
        assertEquals("Barang", retail.itemLabel)
        assertTrue(retail.defaultProductCategories.isEmpty())
        assertTrue(retail.features.contains("SKU/Barcode"))
        assertTrue(retail.features.contains("Stok Barang"))
        assertFalse(retail.features.any { it.contains("Cetak Label", ignoreCase = true) })

        val service = BusinessCategory.SERVICE
        assertEquals(0, service.defaultTax)
        assertEquals("Layanan", service.itemLabel)
        assertTrue(service.defaultProductCategories.isEmpty())
        assertTrue(service.features.contains("Invoice & DP"))
        assertTrue(service.features.contains("Status Pengerjaan"))
        assertTrue(service.features.contains("Pelunasan"))
        assertFalse(service.features.any { it.contains("Staf", ignoreCase = true) })
    }

    @Test
    fun testStoreProfileInitialization() {
        val profile = StoreProfile(
            storeName = "Barbershop Bro",
            businessCategory = BusinessCategory.SERVICE,
            address = "Jl. Merdeka No. 1",
            phoneNumber = "081299998888",
            taxPercentage = 0,
            staticQris = "000201...",
            isMultiUserEnabled = true,
            isOnboardingCompleted = true
        )

        assertEquals("Barbershop Bro", profile.storeName)
        assertEquals(BusinessCategory.SERVICE, profile.businessCategory)
        assertTrue(profile.isMultiUserEnabled)
        assertTrue(profile.isOnboardingCompleted)
    }

    @Test
    fun testBarcodePolicyPerCategory() {
        assertTrue(BarcodePolicy.isEnabled(BusinessCategory.RETAIL, fnbBarcodeEnabled = false))
        assertTrue(BarcodePolicy.isEnabled(BusinessCategory.RETAIL, fnbBarcodeEnabled = true))
        assertFalse(BarcodePolicy.isEnabled(BusinessCategory.FNB, fnbBarcodeEnabled = false))
        assertTrue(BarcodePolicy.isEnabled(BusinessCategory.FNB, fnbBarcodeEnabled = true))
        assertFalse(BarcodePolicy.isEnabled(BusinessCategory.SERVICE, fnbBarcodeEnabled = false))
        assertFalse(BarcodePolicy.isEnabled(BusinessCategory.SERVICE, fnbBarcodeEnabled = true))
    }
}
