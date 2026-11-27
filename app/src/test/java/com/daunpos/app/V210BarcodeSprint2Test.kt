package com.daunpos.app

import com.daunpos.app.data.Product
import com.daunpos.app.data.barcode.BarcodeLookupService
import com.daunpos.app.data.barcode.BarcodeLookupSource
import com.daunpos.app.data.barcode.BarcodeProductSuggestion
import com.daunpos.app.data.barcode.BarcodeScanResolution
import com.daunpos.app.data.barcode.OfflineBarcodeCatalog
import com.daunpos.app.data.barcode.OfflineCatalogStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class V210BarcodeSprint2Test {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun parseOpenFactsJson_extractsIndonesianNameBrandCategoryAndUnit() {
        val sampleJson = """
            {
              "status": 1,
              "product": {
                "product_name": "Indomie Mi Goreng",
                "product_name_id": "Indomie Goreng Original",
                "brands": "Indofood, Indomie",
                "categories": "en:Instant noodles, Makanan Instan",
                "quantity": "85 g"
              }
            }
        """.trimIndent()

        val result = BarcodeLookupService.parseOpenFactsJson(
            barcode = "8992761136024",
            rawJson = sampleJson,
            source = BarcodeLookupSource.OPEN_FOOD_FACTS
        )

        assertNotNull(result)
        assertEquals("8992761136024", result!!.barcode)
        assertEquals("Indomie Goreng Original 85 g", result.name)
        assertEquals("Indofood", result.brand)
        assertEquals("Instant noodles", result.category)
        assertEquals("pcs", result.unitLabel)
        assertEquals(BarcodeLookupSource.OPEN_FOOD_FACTS, result.source)
    }

    @Test
    fun parseOpenFactsJson_returnsNullWhenNotFoundOrMalformed() {
        assertNull(
            BarcodeLookupService.parseOpenFactsJson(
                "8990000000000",
                """{"status": 0}""",
                BarcodeLookupSource.OPEN_FOOD_FACTS
            )
        )
        assertNull(
            BarcodeLookupService.parseOpenFactsJson(
                "8990000000000",
                "not-json",
                BarcodeLookupSource.OPEN_FOOD_FACTS
            )
        )
    }

    @Test
    fun offlineCatalog_installsLooksUpAndDeletesCleanly() {
        val dir = tempFolder.newFolder("catalog")
        val catalog = OfflineBarcodeCatalog(dir)
        assertTrue(catalog.currentStatus() is OfflineCatalogStatus.NotInstalled)

        val tsv = """
            barcode	name	brand	category	unit
            8992761136024	Indomie Goreng Original 85g	Indofood	Makanan Instan	pcs
            8999999036812	Teh Botol Sosro 450ml	Sosro	Minuman	botol
        """.trimIndent()
        val ready = catalog.installFromTsvContent(tsv)
        assertEquals(2, ready.productCount)
        assertTrue(catalog.currentStatus() is OfflineCatalogStatus.Ready)

        val hit = catalog.lookupInOfflineCatalog("8999999036812")
        assertNotNull(hit)
        assertEquals("Teh Botol Sosro 450ml", hit!!.name)
        assertEquals("botol", hit.unitLabel)
        assertEquals(BarcodeLookupSource.OFFLINE_CATALOG, hit.source)

        catalog.deleteOfflineCatalog()
        assertTrue(catalog.currentStatus() is OfflineCatalogStatus.NotInstalled)
        assertNull(catalog.lookupInOfflineCatalog("8999999036812"))
    }

    @Test
    fun hybridResolution_prioritizesDuplicateThenOfflineThenOnlineWithCaching() {
        val dir = tempFolder.newFolder("hybrid")
        val catalog = OfflineBarcodeCatalog(dir)
        catalog.installFromTsvContent(
            "barcode\tname\tbrand\tcategory\tunit\n8991111111111\tRoti Tawar Offline\tSari Roti\tBakery\tpcs"
        )

        var onlineCalls = 0
        val service = BarcodeLookupService(catalog) { code ->
            onlineCalls++
            if (code == "8992222222222") {
                BarcodeProductSuggestion(
                    barcode = code,
                    name = "Kopi Susu Online 250ml",
                    brand = "Daun",
                    category = "Minuman",
                    unitLabel = "botol",
                    source = BarcodeLookupSource.OPEN_FOOD_FACTS
                )
            } else {
                null
            }
        }

        val existingProduct = Product(
            id = "p1",
            name = "Croissant Butter",
            category = "Pastry",
            price = 18000,
            stock = 12,
            barcodeSku = "DP-000142"
        )

        // Layer 1: Duplicate in store wins
        val dup = service.resolveForProductForm("DP-000142", listOf(existingProduct), onlineLookupEnabled = true)
        assertTrue(dup is BarcodeScanResolution.DuplicateInStore)
        assertEquals("p1", (dup as BarcodeScanResolution.DuplicateInStore).product.id)
        assertEquals(0, onlineCalls)

        // Layer 2: Offline catalog wins without calling online
        val offlineRes = service.resolveForProductForm("8991111111111", listOf(existingProduct), onlineLookupEnabled = true)
        assertTrue(offlineRes is BarcodeScanResolution.FoundSuggestion)
        assertEquals(BarcodeLookupSource.OFFLINE_CATALOG, (offlineRes as BarcodeScanResolution.FoundSuggestion).suggestion.source)
        assertEquals(0, onlineCalls)

        // Layer 3: Online fetch + automatic local cache
        val onlineRes1 = service.resolveForProductForm("8992222222222", listOf(existingProduct), onlineLookupEnabled = true)
        assertTrue(onlineRes1 is BarcodeScanResolution.FoundSuggestion)
        assertEquals(BarcodeLookupSource.OPEN_FOOD_FACTS, (onlineRes1 as BarcodeScanResolution.FoundSuggestion).suggestion.source)
        assertEquals(1, onlineCalls)

        // Second scan hits local cache even when onlineLookupEnabled = false!
        val cachedRes = service.resolveForProductForm("8992222222222", listOf(existingProduct), onlineLookupEnabled = false)
        assertTrue(cachedRes is BarcodeScanResolution.FoundSuggestion)
        assertEquals(BarcodeLookupSource.LOCAL_CACHE, (cachedRes as BarcodeScanResolution.FoundSuggestion).suggestion.source)
        assertEquals(1, onlineCalls)

        // Layer 4: Graceful NotFound fallback
        val miss = service.resolveForProductForm("8999999999999", listOf(existingProduct), onlineLookupEnabled = true)
        assertTrue(miss is BarcodeScanResolution.NotFound)
        assertEquals("8999999999999", (miss as BarcodeScanResolution.NotFound).barcode)
    }
}
