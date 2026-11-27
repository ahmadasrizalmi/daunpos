package com.daunpos.app.data.barcode

import com.daunpos.app.data.Product
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.BufferedReader
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.util.zip.GZIPInputStream

enum class BarcodeLookupSource(val label: String) {
    LOCAL_CACHE("Cache Lokal"),
    OFFLINE_CATALOG("Katalog Offline ID"),
    OPEN_FOOD_FACTS("Open Food Facts"),
    OPEN_BEAUTY_FACTS("Open Beauty Facts"),
    OPEN_PRODUCTS_FACTS("Open Products Facts")
}

data class BarcodeProductSuggestion(
    val barcode: String,
    val name: String,
    val brand: String = "",
    val category: String = "",
    val unitLabel: String = "",
    val description: String = "",
    val source: BarcodeLookupSource
)

sealed class BarcodeScanResolution {
    data class DuplicateInStore(val product: Product) : BarcodeScanResolution()
    data class FoundSuggestion(val suggestion: BarcodeProductSuggestion) : BarcodeScanResolution()
    data class NotFound(val barcode: String, val reason: String) : BarcodeScanResolution()
}

sealed class OfflineCatalogStatus {
    data object NotInstalled : OfflineCatalogStatus()
    data class Downloading(val progressPercent: Int) : OfflineCatalogStatus()
    data class Ready(
        val productCount: Int,
        val sizeBytes: Long,
        val updatedAtMillis: Long
    ) : OfflineCatalogStatus()
    data class Error(val message: String) : OfflineCatalogStatus()
}

/**
 * Local file-backed offline barcode catalog (TSV) + JSON lookup cache.
 * Zero APK bloat: the offline catalog is only stored when the user explicitly downloads it.
 */
class OfflineBarcodeCatalog(private val catalogDir: File) {

    private val catalogFile = File(catalogDir, "id_barcode_catalog.tsv")
    private val metaFile = File(catalogDir, "id_barcode_catalog.meta.json")
    private val cacheFile = File(catalogDir, "barcode_lookup_cache.json")

    @Volatile
    private var memoryIndex: Map<String, BarcodeProductSuggestion>? = null

    fun currentStatus(): OfflineCatalogStatus {
        if (!catalogFile.exists() || catalogFile.length() == 0L) {
            return OfflineCatalogStatus.NotInstalled
        }
        val meta = runCatching {
            if (metaFile.exists()) JSONObject(metaFile.readText(Charsets.UTF_8)) else null
        }.getOrNull()
        val count = meta?.optInt("productCount", -1)?.takeIf { it >= 0 }
            ?: runCatching { catalogFile.useLines { it.count { line -> line.isNotBlank() && !line.startsWith("#") } } }.getOrDefault(0)
        val updatedAt = meta?.optLong("updatedAt", catalogFile.lastModified()) ?: catalogFile.lastModified()
        return OfflineCatalogStatus.Ready(
            productCount = count,
            sizeBytes = catalogFile.length(),
            updatedAtMillis = updatedAt
        )
    }

    fun lookupInOfflineCatalog(barcode: String): BarcodeProductSuggestion? {
        val clean = normalizeBarcode(barcode)
        if (clean.isEmpty() || !catalogFile.exists()) return null
        val index = loadIndexIfNeeded()
        return index[clean]
    }

    fun lookupInCache(barcode: String): BarcodeProductSuggestion? {
        val clean = normalizeBarcode(barcode)
        if (clean.isEmpty() || !cacheFile.exists()) return null
        return runCatching {
            val root = JSONObject(cacheFile.readText(Charsets.UTF_8))
            val obj = root.optJSONObject(clean) ?: return null
            BarcodeProductSuggestion(
                barcode = clean,
                name = obj.optString("name", "").trim(),
                brand = obj.optString("brand", "").trim(),
                category = obj.optString("category", "").trim(),
                unitLabel = obj.optString("unitLabel", "").trim(),
                description = obj.optString("description", "").trim(),
                source = BarcodeLookupSource.LOCAL_CACHE
            ).takeIf { it.name.isNotBlank() }
        }.getOrNull()
    }

    @Synchronized
    fun saveToCache(suggestion: BarcodeProductSuggestion) {
        val clean = normalizeBarcode(suggestion.barcode)
        if (clean.isEmpty() || suggestion.name.isBlank()) return
        runCatching {
            catalogDir.mkdirs()
            val root = if (cacheFile.exists()) {
                runCatching { JSONObject(cacheFile.readText(Charsets.UTF_8)) }.getOrDefault(JSONObject())
            } else {
                JSONObject()
            }
            root.put(
                clean,
                JSONObject().apply {
                    put("name", suggestion.name)
                    put("brand", suggestion.brand)
                    put("category", suggestion.category)
                    put("unitLabel", suggestion.unitLabel)
                    put("description", suggestion.description)
                }
            )
            cacheFile.writeText(root.toString(), Charsets.UTF_8)
        }
    }

    @Synchronized
    fun installFromTsvContent(tsvText: String): OfflineCatalogStatus.Ready {
        catalogDir.mkdirs()
        val tempFile = File(catalogDir, "id_barcode_catalog.tsv.tmp")
        var count = 0
        tempFile.bufferedWriter(Charsets.UTF_8).use { writer ->
            tsvText.lineSequence().forEach { line ->
                val trimmed = line.trim()
                if (trimmed.isNotEmpty() && !trimmed.startsWith("#") && !trimmed.startsWith("barcode\t", ignoreCase = true)) {
                    writer.write(trimmed)
                    writer.newLine()
                    count++
                }
            }
        }
        if (catalogFile.exists()) catalogFile.delete()
        check(tempFile.renameTo(catalogFile)) { "Gagal menyimpan file katalog offline." }
        val now = System.currentTimeMillis()
        metaFile.writeText(
            JSONObject().apply {
                put("productCount", count)
                put("updatedAt", now)
            }.toString(),
            Charsets.UTF_8
        )
        memoryIndex = null
        return OfflineCatalogStatus.Ready(
            productCount = count,
            sizeBytes = catalogFile.length(),
            updatedAtMillis = now
        )
    }

    @Synchronized
    fun downloadFromUrl(
        downloadUrl: String,
        onProgress: (Int) -> Unit = {}
    ): OfflineCatalogStatus.Ready {
        catalogDir.mkdirs()
        val rawTemp = File(catalogDir, "catalog_download.tmp")
        val tsvTemp = File(catalogDir, "id_barcode_catalog.tsv.tmp")
        try {
            val conn = (URL(downloadUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                instanceFollowRedirects = true
                connectTimeout = 8000
                readTimeout = 15000
                setRequestProperty("User-Agent", USER_AGENT)
            }
            val code = conn.responseCode
            if (code == 404) {
                throw IllegalStateException("File katalog offline belum tersedia di server (HTTP 404). Auto-fill online tetap aktif saat scan.")
            }
            if (code !in 200..299) {
                throw IllegalStateException("Server mengembalikan status HTTP $code.")
            }
            val totalBytes = conn.contentLengthLong.coerceAtLeast(0L)
            BufferedInputStream(conn.inputStream).use { input ->
                FileOutputStream(rawTemp).use { output ->
                    val buf = ByteArray(8192)
                    var downloaded = 0L
                    while (true) {
                        val read = input.read(buf)
                        if (read <= 0) break
                        output.write(buf, 0, read)
                        downloaded += read
                        if (totalBytes > 0L) {
                            onProgress(((downloaded * 85L) / totalBytes).toInt().coerceIn(5, 85))
                        }
                    }
                }
            }
            conn.disconnect()
            onProgress(90)

            val isGzip = downloadUrl.endsWith(".gz", ignoreCase = true) || isGzipFile(rawTemp)
            var count = 0
            val readerStream = if (isGzip) GZIPInputStream(FileInputStream(rawTemp)) else FileInputStream(rawTemp)
            BufferedReader(InputStreamReader(readerStream, Charsets.UTF_8)).use { reader ->
                tsvTemp.bufferedWriter(Charsets.UTF_8).use { writer ->
                    while (true) {
                        val line = reader.readLine() ?: break
                        val trimmed = line.trim()
                        if (trimmed.isNotEmpty() && !trimmed.startsWith("#") && !trimmed.startsWith("barcode\t", ignoreCase = true)) {
                            writer.write(trimmed)
                            writer.newLine()
                            count++
                        }
                    }
                }
            }
            if (count == 0) {
                throw IllegalStateException("File katalog kosong atau format tidak dikenali.")
            }
            if (catalogFile.exists()) catalogFile.delete()
            check(tsvTemp.renameTo(catalogFile)) { "Gagal memasang katalog offline." }
            val now = System.currentTimeMillis()
            metaFile.writeText(
                JSONObject().apply {
                    put("productCount", count)
                    put("updatedAt", now)
                }.toString(),
                Charsets.UTF_8
            )
            memoryIndex = null
            onProgress(100)
            return OfflineCatalogStatus.Ready(
                productCount = count,
                sizeBytes = catalogFile.length(),
                updatedAtMillis = now
            )
        } finally {
            runCatching { rawTemp.delete() }
            runCatching { tsvTemp.delete() }
        }
    }

    @Synchronized
    fun deleteOfflineCatalog() {
        runCatching { catalogFile.delete() }
        runCatching { metaFile.delete() }
        memoryIndex = null
    }

    private fun loadIndexIfNeeded(): Map<String, BarcodeProductSuggestion> {
        memoryIndex?.let { return it }
        val built = HashMap<String, BarcodeProductSuggestion>()
        runCatching {
            catalogFile.forEachLine(Charsets.UTF_8) { line ->
                parseTsvLine(line)?.let { built[it.barcode] = it }
            }
        }
        memoryIndex = built
        return built
    }

    private fun isGzipFile(file: File): Boolean = runCatching {
        FileInputStream(file).use { fis ->
            val b0 = fis.read()
            val b1 = fis.read()
            b0 == 0x1F && b1 == 0x8B
        }
    }.getOrDefault(false)

    companion object {
        const val USER_AGENT = "DaunPOS-Android/2.10 (https://asridigital.com/daunpos)"
        const val DEFAULT_CATALOG_URL =
            "https://raw.githubusercontent.com/ahmadasrizalmi/daunpos/fix/service-qris-pdf-export/catalog/id_barcode_catalog.tsv.gz"

        fun normalizeBarcode(raw: String): String = raw.trim().replace(" ", "")

        fun parseTsvLine(line: String): BarcodeProductSuggestion? {
            val trimmed = line.trim()
            if (trimmed.isEmpty() || trimmed.startsWith("#") || trimmed.startsWith("barcode\t", ignoreCase = true)) {
                return null
            }
            val parts = trimmed.split('\t')
            if (parts.size < 2) return null
            val code = normalizeBarcode(parts[0])
            val name = parts[1].trim()
            if (code.isEmpty() || name.isEmpty()) return null
            val brand = parts.getOrNull(2)?.trim().orEmpty()
            val category = parts.getOrNull(3)?.trim().orEmpty()
            val unit = parts.getOrNull(4)?.trim().orEmpty()
            val desc = if (brand.isNotBlank() && !name.contains(brand, ignoreCase = true)) "Merk: $brand" else ""
            return BarcodeProductSuggestion(
                barcode = code,
                name = name,
                brand = brand,
                category = category,
                unitLabel = unit,
                description = desc,
                source = BarcodeLookupSource.OFFLINE_CATALOG
            )
        }
    }
}

/**
 * Hybrid Barcode Lookup Service:
 * 1. Check active store catalog (anti-duplicate)
 * 2. Check local cache & downloaded offline ID catalog (instant, offline)
 * 3. Query public Open Food / Beauty / Products Facts APIs (optional, online) & cache result
 * 4. Graceful fallback to manual entry
 */
class BarcodeLookupService(
    private val offlineCatalog: OfflineBarcodeCatalog,
    private val onlineFetcher: (String) -> BarcodeProductSuggestion? = { code -> fetchFromOpenFacts(code) }
) {

    fun resolveForProductForm(
        rawBarcode: String,
        existingProducts: List<Product>,
        onlineLookupEnabled: Boolean
    ): BarcodeScanResolution {
        val code = OfflineBarcodeCatalog.normalizeBarcode(rawBarcode)
        if (code.isEmpty()) {
            return BarcodeScanResolution.NotFound("", "Kode barcode kosong.")
        }

        // Layer 1: Duplicate check in active workspace
        val duplicate = existingProducts.firstOrNull {
            it.barcodeSku.trim().equals(code, ignoreCase = true)
        }
        if (duplicate != null) {
            return BarcodeScanResolution.DuplicateInStore(duplicate)
        }

        // Layer 2a: Local lookup cache
        offlineCatalog.lookupInCache(code)?.let { cached ->
            return BarcodeScanResolution.FoundSuggestion(cached)
        }

        // Layer 2b: Downloaded Indonesia Offline Catalog
        offlineCatalog.lookupInOfflineCatalog(code)?.let { offlineHit ->
            return BarcodeScanResolution.FoundSuggestion(offlineHit)
        }

        // Layer 3: Online Open Food / Beauty / Products Facts API
        if (onlineLookupEnabled) {
            val onlineHit = runCatching { onlineFetcher(code) }.getOrNull()
            if (onlineHit != null) {
                offlineCatalog.saveToCache(onlineHit)
                return BarcodeScanResolution.FoundSuggestion(onlineHit)
            }
        }

        // Layer 4: Graceful manual fallback
        val reason = if (onlineLookupEnabled) {
            "Detail produk belum terdaftar di katalog. Silakan lengkapi manual."
        } else {
            "Auto-fill online nonaktif & kode belum ada di katalog offline. Silakan isi manual."
        }
        return BarcodeScanResolution.NotFound(code, reason)
    }

    companion object {
        private val OPEN_FACTS_ENDPOINTS = listOf(
            "https://world.openfoodfacts.org/api/v2/product/%s.json?fields=product_name,product_name_id,brands,categories,quantity,generic_name" to BarcodeLookupSource.OPEN_FOOD_FACTS,
            "https://world.openbeautyfacts.org/api/v2/product/%s.json?fields=product_name,product_name_id,brands,categories,quantity,generic_name" to BarcodeLookupSource.OPEN_BEAUTY_FACTS,
            "https://world.openproductsfacts.org/api/v2/product/%s.json?fields=product_name,product_name_id,brands,categories,quantity,generic_name" to BarcodeLookupSource.OPEN_PRODUCTS_FACTS
        )

        fun fetchFromOpenFacts(barcode: String): BarcodeProductSuggestion? {
            val clean = OfflineBarcodeCatalog.normalizeBarcode(barcode)
            if (clean.length < 6) return null
            for ((template, source) in OPEN_FACTS_ENDPOINTS) {
                val hit = runCatching {
                    val conn = (URL(template.format(clean)).openConnection() as HttpURLConnection).apply {
                        requestMethod = "GET"
                        connectTimeout = 2800
                        readTimeout = 3500
                        setRequestProperty("User-Agent", OfflineBarcodeCatalog.USER_AGENT)
                    }
                    try {
                        if (conn.responseCode !in 200..299) return@runCatching null
                        val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                        parseOpenFactsJson(clean, body, source)
                    } finally {
                        conn.disconnect()
                    }
                }.getOrNull()
                if (hit != null) return hit
            }
            return null
        }

        fun parseOpenFactsJson(
            barcode: String,
            rawJson: String,
            source: BarcodeLookupSource
        ): BarcodeProductSuggestion? {
            val root = runCatching { JSONObject(rawJson) }.getOrNull() ?: return null
            if (root.optInt("status", 0) != 1) return null
            val prod = root.optJSONObject("product") ?: return null

            val nameId = prod.optString("product_name_id", "").trim()
            val nameDefault = prod.optString("product_name", "").trim()
            val generic = prod.optString("generic_name", "").trim()
            val brand = prod.optString("brands", "").split(',').firstOrNull()?.trim().orEmpty()
            val quantity = prod.optString("quantity", "").trim()

            val baseName = listOf(nameId, nameDefault, generic).firstOrNull { it.isNotBlank() } ?: return null
            val fullName = buildString {
                append(baseName)
                if (quantity.isNotBlank() && !baseName.contains(quantity, ignoreCase = true)) {
                    append(" ")
                    append(quantity)
                }
            }.trim().take(80)

            val rawCategory = prod.optString("categories", "")
                .split(',')
                .map { it.substringAfter(':').trim() }
                .firstOrNull { it.isNotBlank() }
                .orEmpty()
                .take(36)

            val inferredUnit = inferUnitLabel(quantity)
            val desc = buildList {
                if (brand.isNotBlank()) add("Merk: $brand")
                if (quantity.isNotBlank()) add("Kemasan: $quantity")
            }.joinToString(" · ")

            return BarcodeProductSuggestion(
                barcode = OfflineBarcodeCatalog.normalizeBarcode(barcode),
                name = fullName,
                brand = brand,
                category = rawCategory,
                unitLabel = inferredUnit,
                description = desc,
                source = source
            )
        }

        fun inferUnitLabel(quantity: String): String {
            val q = quantity.lowercase()
            return when {
                q.contains("ml") || q.contains("liter") || q.contains(" l") -> "botol"
                q.contains("kg") || q.contains("gr") || q.contains("g") -> "pcs"
                q.contains("pack") || q.contains("pak") -> "pack"
                q.contains("box") || q.contains("dus") -> "box"
                else -> "pcs"
            }
        }
    }
}
