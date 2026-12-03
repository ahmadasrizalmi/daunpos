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

    private val _webhookEnabled = MutableStateFlow(loadWebhookEnabled(_activeBusinessId.value))
    val webhookEnabled: StateFlow<Boolean> = _webhookEnabled.asStateFlow()

    private val _webhookUrl = MutableStateFlow(loadWebhookUrl(_activeBusinessId.value))
    val webhookUrl: StateFlow<String> = _webhookUrl.asStateFlow()

    private val _webhookApiKey = MutableStateFlow(loadWebhookApiKey(_activeBusinessId.value))
    val webhookApiKey: StateFlow<String> = _webhookApiKey.asStateFlow()

    private val _webhookWhatsAppEnabled = MutableStateFlow(loadWebhookWhatsAppEnabled(_activeBusinessId.value))
    val webhookWhatsAppEnabled: StateFlow<Boolean> = _webhookWhatsAppEnabled.asStateFlow()

    private val _telegramSyncToken = MutableStateFlow(loadTelegramSyncToken(_activeBusinessId.value))
    val telegramSyncToken: StateFlow<String> = _telegramSyncToken.asStateFlow()

    private val _telegramChatTitle = MutableStateFlow(loadTelegramChatTitle(_activeBusinessId.value))
    val telegramChatTitle: StateFlow<String> = _telegramChatTitle.asStateFlow()

    private val _onlineBarcodeLookupEnabled = MutableStateFlow(prefs.getBoolean("online_barcode_lookup_enabled", true))
    val onlineBarcodeLookupEnabled: StateFlow<Boolean> = _onlineBarcodeLookupEnabled.asStateFlow()

    private val _ownerLockConfig = MutableStateFlow(loadOwnerLockConfig())
    val ownerLockConfig: StateFlow<com.daunpos.app.data.security.OwnerLockConfig> = _ownerLockConfig.asStateFlow()

    private val _hasOwnerRecoveryPhrase = MutableStateFlow(
        !prefs.getString("owner_recovery_phrase_hash", null).isNullOrBlank()
    )
    val hasOwnerRecoveryPhrase: StateFlow<Boolean> = _hasOwnerRecoveryPhrase.asStateFlow()

    private val _isCashierMode = MutableStateFlow(prefs.getBoolean("cashier_delegation_mode", false))
    val isCashierMode: StateFlow<Boolean> = _isCashierMode.asStateFlow()

    private val _activeCashierName = MutableStateFlow(prefs.getString("active_cashier_name", "Kasir") ?: "Kasir")
    val activeCashierName: StateFlow<String> = _activeCashierName.asStateFlow()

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
        _webhookEnabled.value = loadWebhookEnabled(businessId)
        _webhookUrl.value = loadWebhookUrl(businessId)
        _webhookApiKey.value = loadWebhookApiKey(businessId)
        _webhookWhatsAppEnabled.value = loadWebhookWhatsAppEnabled(businessId)
        _telegramSyncToken.value = loadTelegramSyncToken(businessId)
        _telegramChatTitle.value = loadTelegramChatTitle(businessId)
    }

    fun setUniversalNotifMode(enabled: Boolean) {
        _universalNotifMode.value = enabled
        prefs.edit().putBoolean("universal_notif_mode", enabled).apply()
    }

    fun setAudioNotifEnabled(enabled: Boolean) {
        _audioNotifEnabled.value = enabled
        prefs.edit().putBoolean("audio_notif_enabled", enabled).apply()
    }

    fun saveWebhookConfig(enabled: Boolean, url: String, apiKey: String) {
        val bid = _activeBusinessId.value ?: "default"
        val cleanUrl = url.trim()
        val cleanKey = apiKey.trim()
        _webhookEnabled.value = enabled
        _webhookUrl.value = cleanUrl
        _webhookApiKey.value = cleanKey
        prefs.edit()
            .putBoolean("byok_webhook_enabled_$bid", enabled)
            .putString("byok_webhook_url_$bid", cleanUrl)
            .putString("byok_webhook_api_key_$bid", cleanKey)
            .apply()
    }

    private fun loadWebhookEnabled(businessId: String?): Boolean {
        val bid = businessId ?: "default"
        return prefs.getBoolean("byok_webhook_enabled_$bid", false)
    }

    private fun loadWebhookUrl(businessId: String?): String {
        val bid = businessId ?: "default"
        return prefs.getString("byok_webhook_url_$bid", "") ?: ""
    }

    private fun loadWebhookApiKey(businessId: String?): String {
        val bid = businessId ?: "default"
        return prefs.getString("byok_webhook_api_key_$bid", "") ?: ""
    }

    fun setWebhookWhatsAppEnabled(enabled: Boolean) {
        val bid = _activeBusinessId.value ?: "default"
        _webhookWhatsAppEnabled.value = enabled
        prefs.edit().putBoolean("byok_webhook_whatsapp_enabled_$bid", enabled).apply()
    }

    private fun loadWebhookWhatsAppEnabled(businessId: String?): Boolean {
        val bid = businessId ?: "default"
        return prefs.getBoolean("byok_webhook_whatsapp_enabled_$bid", false)
    }

    fun saveTelegramPairing(syncToken: String, chatTitle: String) {
        val bid = _activeBusinessId.value ?: "default"
        val cleanToken = syncToken.trim()
        val cleanTitle = chatTitle.trim().ifBlank { "Owner Telegram" }
        _telegramSyncToken.value = cleanToken
        _telegramChatTitle.value = cleanTitle
        prefs.edit()
            .putString("tg_sync_token_$bid", cleanToken)
            .putString("tg_chat_title_$bid", cleanTitle)
            .apply()
    }

    fun clearTelegramPairing() {
        val bid = _activeBusinessId.value ?: "default"
        _telegramSyncToken.value = ""
        _telegramChatTitle.value = ""
        prefs.edit()
            .remove("tg_sync_token_$bid")
            .remove("tg_chat_title_$bid")
            .apply()
    }

    private fun loadTelegramSyncToken(businessId: String?): String {
        val bid = businessId ?: "default"
        return prefs.getString("tg_sync_token_$bid", "") ?: ""
    }

    private fun loadTelegramChatTitle(businessId: String?): String {
        val bid = businessId ?: "default"
        return prefs.getString("tg_chat_title_$bid", "") ?: ""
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
            .putBoolean("owner_lock_selfie_enabled", config.selfieAuditEnabled)
            .putBoolean("owner_lock_selfie_checkout", config.selfieOnCheckout)
            .putInt("owner_lock_retention_days", config.retentionDays)
            .apply()
    }

    fun setCashierMode(enabled: Boolean, cashierName: String? = null) {
        _isCashierMode.value = enabled
        val cleanName = cashierName?.trim()?.takeIf { it.isNotBlank() } ?: _activeCashierName.value
        _activeCashierName.value = cleanName
        prefs.edit()
            .putBoolean("cashier_delegation_mode", enabled)
            .putString("active_cashier_name", cleanName)
            .apply()
    }

    fun saveOwnerRecoveryPhrase(phrase: String) {
        val normalized = phrase.trim().lowercase()
        if (normalized.length < 4) return
        val hash = sha256Hex("daunpos_recovery_v1:$normalized")
        prefs.edit().putString("owner_recovery_phrase_hash", hash).apply()
        _hasOwnerRecoveryPhrase.value = true
    }

    fun verifyOwnerRecoveryPhrase(phrase: String): Boolean {
        val saved = prefs.getString("owner_recovery_phrase_hash", null) ?: return false
        val normalized = phrase.trim().lowercase()
        if (normalized.isBlank()) return false
        return saved == sha256Hex("daunpos_recovery_v1:$normalized")
    }

    private fun sha256Hex(input: String): String {
        val digest = java.security.MessageDigest.getInstance("SHA-256")
        return digest.digest(input.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
    }

    private fun loadOwnerLockConfig(): com.daunpos.app.data.security.OwnerLockConfig {
        val enabled = prefs.getBoolean("owner_lock_enabled", false)
        val hash = prefs.getString("owner_lock_pin_hash", "") ?: ""
        val salt = prefs.getString("owner_lock_pin_salt", "") ?: ""
        val selfieEnabled = prefs.getBoolean("owner_lock_selfie_enabled", false)
        val selfieCheckout = prefs.getBoolean("owner_lock_selfie_checkout", false)
        val retentionDays = prefs.getInt("owner_lock_retention_days", 60).coerceIn(7, 365)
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
            lockedAreas = areas + com.daunpos.app.data.security.ProtectedArea.SECURITY_AND_PROFILE,
            selfieAuditEnabled = selfieEnabled,
            selfieOnCheckout = selfieCheckout,
            retentionDays = retentionDays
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
