package com.daunpos.app.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

/**
 * Stores only app-wide metadata. Operational data and merchant settings live in
 * each business workspace's own Room database.
 */
class SettingsStore(context: Context) {

    private val prefs = context.getSharedPreferences("daunpos_workspace_registry_v1", Context.MODE_PRIVATE)

    private val _businesses = MutableStateFlow(loadBusinesses())
    val businesses: StateFlow<List<BusinessWorkspace>> = _businesses.asStateFlow()

    private val _activeBusinessId = MutableStateFlow(
        prefs.getString("active_business_id", null)
            ?.takeIf { id -> _businesses.value.any { it.id == id } }
    )
    val activeBusinessId: StateFlow<String?> = _activeBusinessId.asStateFlow()

    private val _printer = MutableStateFlow(loadPrinter())
    val printer: StateFlow<PrinterSettings> = _printer.asStateFlow()

    private val _universalNotifMode = MutableStateFlow(prefs.getBoolean("universal_notif_mode", true))
    val universalNotifMode: StateFlow<Boolean> = _universalNotifMode.asStateFlow()

    private val _audioNotifEnabled = MutableStateFlow(prefs.getBoolean("audio_notif_enabled", true))
    val audioNotifEnabled: StateFlow<Boolean> = _audioNotifEnabled.asStateFlow()

    private val _onlineBarcodeLookupEnabled = MutableStateFlow(prefs.getBoolean("online_barcode_lookup_enabled", true))
    val onlineBarcodeLookupEnabled: StateFlow<Boolean> = _onlineBarcodeLookupEnabled.asStateFlow()

    private val _ownerLockConfig = MutableStateFlow(loadOwnerLockConfig())
    val ownerLockConfig: StateFlow<com.daunpos.app.data.security.OwnerLockConfig> = _ownerLockConfig.asStateFlow()

    private val _fnbTrackStock = MutableStateFlow(loadFnbTrackStock(_activeBusinessId.value))
    val fnbTrackStock: StateFlow<Boolean> = _fnbTrackStock.asStateFlow()

    private val _fnbBarcodeEnabled = MutableStateFlow(loadFnbBarcodeEnabled(_activeBusinessId.value))
    val fnbBarcodeEnabled: StateFlow<Boolean> = _fnbBarcodeEnabled.asStateFlow()

    private val _barcodeFormat = MutableStateFlow(loadBarcodeFormat(_activeBusinessId.value))
    val barcodeFormat: StateFlow<com.daunpos.app.data.barcode.BarcodeFormatOption> = _barcodeFormat.asStateFlow()

    private val _barcodePrefix = MutableStateFlow(loadBarcodePrefix(_activeBusinessId.value))
    val barcodePrefix: StateFlow<String> = _barcodePrefix.asStateFlow()

    private val _whatsappTemplate = MutableStateFlow(loadWhatsappTemplate(_activeBusinessId.value))
    val whatsappTemplate: StateFlow<String> = _whatsappTemplate.asStateFlow()

    private val _fnbTables = MutableStateFlow(loadFnbTables(_activeBusinessId.value))
    val fnbTables: StateFlow<List<String>> = _fnbTables.asStateFlow()

    private val _retailCustomerTiers = MutableStateFlow(loadRetailCustomerTiers(_activeBusinessId.value))
    val retailCustomerTiers: StateFlow<List<String>> = _retailCustomerTiers.asStateFlow()

    private val _promoRules = MutableStateFlow(loadPromoRules(_activeBusinessId.value))
    val promoRules: StateFlow<List<PromoRule>> = _promoRules.asStateFlow()

    companion object {
        const val DEFAULT_WHATSAPP_TEMPLATE =
            "Halo Kak {nama},\n\nBerikut terlampir struk digital (PDF) pesanan Anda di {toko} senilai {total} ({metode}).\nNo. Struk: {invoice}\n\nTerima kasih atas pesanan Anda!"
        val DEFAULT_FNB_TABLES = listOf("Take Away", "Meja 01", "Meja 02", "Meja 03", "Meja 04", "Meja 05", "Meja 06")
        val DEFAULT_RETAIL_TIERS = listOf("Pelanggan Umum", "Member", "Grosir", "Reseller")
    }

    @Synchronized
    fun registerBusiness(workspace: BusinessWorkspace, activate: Boolean = true) {
        require(workspace.id.isNotBlank()) { "ID bisnis wajib diisi." }
        require(workspace.storeName.isNotBlank()) { "Nama bisnis wajib diisi." }
        val updated = (_businesses.value.filterNot { it.id == workspace.id } + workspace)
            .sortedBy { it.createdAt }
        _businesses.value = updated
        persistBusinesses(updated)
        if (activate) setActiveBusinessId(workspace.id)
    }

    @Synchronized
    fun updateBusinessSummary(id: String, name: String, category: BusinessCategory) {
        val updated = _businesses.value.map { workspace ->
            if (workspace.id == id) workspace.copy(
                storeName = name.trim(),
                businessCategory = category
            ) else workspace
        }
        _businesses.value = updated
        persistBusinesses(updated)
    }

    @Synchronized
    fun setActiveBusinessId(id: String) {
        require(_businesses.value.any { it.id == id }) { "Workspace bisnis tidak ditemukan." }
        _activeBusinessId.value = id
        prefs.edit().putString("active_business_id", id).apply()
        reloadPerBusinessPrefs(id)
    }

    private fun reloadPerBusinessPrefs(businessId: String?) {
        _fnbTrackStock.value = loadFnbTrackStock(businessId)
        _fnbBarcodeEnabled.value = loadFnbBarcodeEnabled(businessId)
        _barcodeFormat.value = loadBarcodeFormat(businessId)
        _barcodePrefix.value = loadBarcodePrefix(businessId)
        _whatsappTemplate.value = loadWhatsappTemplate(businessId)
        _fnbTables.value = loadFnbTables(businessId)
        _retailCustomerTiers.value = loadRetailCustomerTiers(businessId)
        _promoRules.value = loadPromoRules(businessId)
    }

    fun setUniversalNotifMode(enabled: Boolean) {
        _universalNotifMode.value = enabled
        prefs.edit().putBoolean("universal_notif_mode", enabled).apply()
    }

    fun setAudioNotifEnabled(enabled: Boolean) {
        _audioNotifEnabled.value = enabled
        prefs.edit().putBoolean("audio_notif_enabled", enabled).apply()
    }

    fun setOnlineBarcodeLookupEnabled(enabled: Boolean) {
        _onlineBarcodeLookupEnabled.value = enabled
        prefs.edit().putBoolean("online_barcode_lookup_enabled", enabled).apply()
    }

    fun saveOwnerLockConfig(config: com.daunpos.app.data.security.OwnerLockConfig) {
        _ownerLockConfig.value = config
        val areasJson = JSONArray(config.lockedAreas.map { it.id }).toString()
        prefs.edit()
            .putBoolean("owner_lock_enabled", config.enabled)
            .putString("owner_lock_pin_hash", config.pinHash)
            .putString("owner_lock_pin_salt", config.pinSalt)
            .putString("owner_lock_areas", areasJson)
            .apply()
    }

    private fun loadOwnerLockConfig(): com.daunpos.app.data.security.OwnerLockConfig {
        val enabled = prefs.getBoolean("owner_lock_enabled", false)
        val hash = prefs.getString("owner_lock_pin_hash", "") ?: ""
        val salt = prefs.getString("owner_lock_pin_salt", "") ?: ""
        val areas = runCatching {
            val raw = prefs.getString("owner_lock_areas", null)
                ?: return@runCatching com.daunpos.app.data.security.ProtectedArea.defaultLockedSet()
            val arr = JSONArray(raw)
            (0 until arr.length())
                .mapNotNull { com.daunpos.app.data.security.ProtectedArea.fromId(arr.optString(it)) }
                .toSet()
        }.getOrDefault(com.daunpos.app.data.security.ProtectedArea.defaultLockedSet())
        return com.daunpos.app.data.security.OwnerLockConfig(
            enabled = enabled,
            pinHash = hash,
            pinSalt = salt,
            lockedAreas = areas
        )
    }

    fun setFnbTrackStock(enabled: Boolean) {
        val bid = _activeBusinessId.value ?: "default"
        _fnbTrackStock.value = enabled
        prefs.edit().putBoolean("fnb_track_stock_$bid", enabled).apply()
    }

    fun setFnbBarcodeEnabled(enabled: Boolean) {
        val bid = _activeBusinessId.value ?: "default"
        _fnbBarcodeEnabled.value = enabled
        prefs.edit().putBoolean("fnb_barcode_enabled_$bid", enabled).apply()
    }

    fun setBarcodeFormat(format: com.daunpos.app.data.barcode.BarcodeFormatOption) {
        val bid = _activeBusinessId.value ?: "default"
        _barcodeFormat.value = format
        prefs.edit().putString("barcode_format_$bid", format.id).apply()
    }

    fun setBarcodePrefix(prefix: String) {
        val bid = _activeBusinessId.value ?: "default"
        val clean = com.daunpos.app.data.barcode.BarcodeGenerator.sanitizePrefix(prefix)
        _barcodePrefix.value = clean
        prefs.edit().putString("barcode_prefix_$bid", clean).apply()
    }

    fun setWhatsappTemplate(template: String) {
        val bid = _activeBusinessId.value ?: "default"
        val clean = template.trim().ifBlank { DEFAULT_WHATSAPP_TEMPLATE }
        _whatsappTemplate.value = clean
        prefs.edit().putString("wa_template_$bid", clean).apply()
    }

    fun saveFnbTables(tables: List<String>) {
        val bid = _activeBusinessId.value ?: "default"
        val clean = tables.map { it.trim() }.filter { it.isNotBlank() }.distinct().ifEmpty { listOf("Take Away") }
        _fnbTables.value = clean
        prefs.edit().putString("fnb_tables_$bid", JSONArray(clean).toString()).apply()
    }

    fun saveRetailCustomerTiers(tiers: List<String>) {
        val bid = _activeBusinessId.value ?: "default"
        val clean = tiers.map { it.trim() }.filter { it.isNotBlank() }.distinct().ifEmpty { listOf("Pelanggan Umum") }
        _retailCustomerTiers.value = clean
        prefs.edit().putString("retail_tiers_$bid", JSONArray(clean).toString()).apply()
    }

    fun savePromoRules(rules: List<PromoRule>) {
        val bid = _activeBusinessId.value ?: "default"
        _promoRules.value = rules
        prefs.edit().putString("promo_rules_$bid", PromoEngine.encodeRules(rules)).apply()
    }

    private fun loadFnbTrackStock(businessId: String?): Boolean {
        val bid = businessId ?: "default"
        return prefs.getBoolean("fnb_track_stock_$bid", false)
    }

    private fun loadFnbBarcodeEnabled(businessId: String?): Boolean {
        val bid = businessId ?: "default"
        return prefs.getBoolean("fnb_barcode_enabled_$bid", false)
    }

    private fun loadBarcodeFormat(businessId: String?): com.daunpos.app.data.barcode.BarcodeFormatOption {
        val bid = businessId ?: "default"
        return com.daunpos.app.data.barcode.BarcodeFormatOption.fromId(
            prefs.getString("barcode_format_$bid", null)
        )
    }

    private fun loadBarcodePrefix(businessId: String?): String {
        val bid = businessId ?: "default"
        return com.daunpos.app.data.barcode.BarcodeGenerator.sanitizePrefix(
            prefs.getString("barcode_prefix_$bid", "DP-") ?: "DP-"
        )
    }

    private fun loadWhatsappTemplate(businessId: String?): String {
        val bid = businessId ?: "default"
        return prefs.getString("wa_template_$bid", null)?.takeIf { it.isNotBlank() } ?: DEFAULT_WHATSAPP_TEMPLATE
    }

    private fun loadFnbTables(businessId: String?): List<String> {
        val bid = businessId ?: "default"
        return runCatching {
            val raw = prefs.getString("fnb_tables_$bid", null) ?: return DEFAULT_FNB_TABLES
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { arr.optString(it).takeIf(String::isNotBlank) }
                .ifEmpty { DEFAULT_FNB_TABLES }
        }.getOrDefault(DEFAULT_FNB_TABLES)
    }

    private fun loadRetailCustomerTiers(businessId: String?): List<String> {
        val bid = businessId ?: "default"
        return runCatching {
            val raw = prefs.getString("retail_tiers_$bid", null) ?: return DEFAULT_RETAIL_TIERS
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { arr.optString(it).takeIf(String::isNotBlank) }
                .ifEmpty { DEFAULT_RETAIL_TIERS }
        }.getOrDefault(DEFAULT_RETAIL_TIERS)
    }

    private fun loadPromoRules(businessId: String?): List<PromoRule> {
        val bid = businessId ?: "default"
        val raw = prefs.getString("promo_rules_$bid", null) ?: return emptyList()
        return PromoEngine.decodeRules(raw)
    }

    @Synchronized
    fun nextInvoiceNumber(): String {
        val businessId = _activeBusinessId.value
            ?: error("Pilih atau buat bisnis sebelum membuat nomor invoice.")
        val key = "next_invoice_$businessId"
        val next = prefs.getInt(key, 1).coerceAtLeast(1)
        check(prefs.edit().putInt(key, next + 1).commit()) {
            "Nomor invoice gagal disimpan."
        }
        return "#INV-" + next.toString().padStart(4, '0')
    }

    fun updatePrinter(settings: PrinterSettings) {
        _printer.value = settings
        prefs.edit()
            .putBoolean("printer_connected", settings.connected)
            .putString("printer_name", settings.deviceName)
            .putString("printer_address", settings.deviceAddress)
            .putString("printer_scan_type", settings.scanType)
            .putString("printer_found", JSONArray(settings.foundDevices).toString())
            .apply()
    }

    private fun loadBusinesses(): List<BusinessWorkspace> = runCatching {
        val raw = prefs.getString("business_workspaces", "[]") ?: "[]"
        val array = JSONArray(raw)
        (0 until array.length()).mapNotNull { index ->
            val item = array.optJSONObject(index) ?: return@mapNotNull null
            val id = item.optString("id")
            val name = item.optString("storeName")
            if (id.isBlank() || name.isBlank()) return@mapNotNull null
            BusinessWorkspace(
                id = id,
                storeName = name,
                businessCategory = BusinessCategory.fromId(item.optString("category", "FNB")),
                createdAt = item.optLong("createdAt", 0L)
            )
        }
    }.getOrDefault(emptyList())

    private fun persistBusinesses(workspaces: List<BusinessWorkspace>) {
        val array = JSONArray()
        workspaces.forEach { workspace ->
            array.put(JSONObject().apply {
                put("id", workspace.id)
                put("storeName", workspace.storeName)
                put("category", workspace.businessCategory.id)
                put("createdAt", workspace.createdAt)
            })
        }
        check(prefs.edit().putString("business_workspaces", array.toString()).commit()) {
            "Daftar workspace gagal disimpan."
        }
    }

    private fun loadPrinter(): PrinterSettings {
        val found = runCatching {
            val raw = prefs.getString("printer_found", null) ?: return@runCatching null
            val array = JSONArray(raw)
            (0 until array.length()).map { array.getString(it) }
        }.getOrNull() ?: emptyList()

        return PrinterSettings(
            connected = prefs.getBoolean("printer_connected", false),
            deviceName = prefs.getString("printer_name", "") ?: "",
            deviceAddress = prefs.getString("printer_address", "") ?: "",
            scanType = prefs.getString("printer_scan_type", "Bluetooth") ?: "Bluetooth",
            foundDevices = found
        )
    }
}
