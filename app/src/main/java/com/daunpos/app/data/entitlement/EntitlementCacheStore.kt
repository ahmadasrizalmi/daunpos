package com.daunpos.app.data.entitlement

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest

/**
 * Stores verified entitlement snapshots with HMAC integrity protection and
 * enforces a 7-day offline tolerance window.
 */
class EntitlementCacheStore(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(
        "daunpos_entitlement_secure_cache_v1",
        Context.MODE_PRIVATE
    )

    companion object {
        const val OFFLINE_TOLERANCE_MILLIS = 7L * 24 * 3600 * 1000L // 7 days offline tolerance
        private const val SECRET_SALT = "DaunPOS_Entitlement_Integrity_Salt_v1"

        fun computeIntegritySignature(payloadJson: String): String {
            val combined = "$payloadJson:$SECRET_SALT"
            val digest = MessageDigest.getInstance("SHA-256")
            val hashBytes = digest.digest(combined.toByteArray(Charsets.UTF_8))
            return hashBytes.joinToString("") { "%02x".format(it) }
        }
    }

    @Synchronized
    fun saveSnapshot(snapshot: EntitlementSnapshot) {
        val json = serializeSnapshot(snapshot)
        val signature = computeIntegritySignature(json)
        prefs.edit()
            .putString("cached_snapshot_json", json)
            .putString("cached_snapshot_signature", signature)
            .apply()
    }

    @Synchronized
    fun loadSnapshot(nowEpochMillis: Long = System.currentTimeMillis()): EntitlementSnapshot {
        val json = prefs.getString("cached_snapshot_json", null) ?: return EntitlementSnapshot()
        val signature = prefs.getString("cached_snapshot_signature", null) ?: return EntitlementSnapshot()

        if (computeIntegritySignature(json) != signature) {
            // Tampered cache: return unverified fallback
            return EntitlementSnapshot()
        }

        val deserialized = deserializeSnapshot(json)
        if (!deserialized.isVerified) return EntitlementSnapshot()

        // Apply offline tolerance to grants
        val adjustedGrants = deserialized.grants.map { grant ->
            val expiry = grant.expiresAtEpochMillis
            if (expiry != null && nowEpochMillis > expiry && nowEpochMillis <= expiry + OFFLINE_TOLERANCE_MILLIS) {
                // Within 7 days offline tolerance: preserve access
                grant.copy(status = EntitlementStatus.GRACE_PERIOD)
            } else {
                grant
            }
        }

        return deserialized.copy(grants = adjustedGrants)
    }

    @Synchronized
    fun clear() {
        prefs.edit().clear().apply()
    }

    private fun serializeSnapshot(snapshot: EntitlementSnapshot): String {
        val root = JSONObject()
        root.put("isVerified", snapshot.isVerified)
        root.put("verifiedAt", snapshot.verifiedAtEpochMillis ?: 0L)

        val array = JSONArray()
        snapshot.grants.forEach { grant ->
            val item = JSONObject()
            item.put("product", grant.product.name)
            item.put("status", grant.status.name)
            item.put("quantity", grant.quantity)
            item.put("expiresAt", grant.expiresAtEpochMillis ?: -1L)
            array.put(item)
        }
        root.put("grants", array)
        return root.toString()
    }

    private fun deserializeSnapshot(json: String): EntitlementSnapshot = runCatching {
        val root = JSONObject(json)
        val isVerified = root.optBoolean("isVerified", false)
        val verifiedAt = root.optLong("verifiedAt", 0L).takeIf { it > 0 }
        val array = root.optJSONArray("grants") ?: JSONArray()

        val grants = (0 until array.length()).mapNotNull { i ->
            val obj = array.optJSONObject(i) ?: return@mapNotNull null
            val productStr = obj.optString("product")
            val statusStr = obj.optString("status")
            val quantity = obj.optInt("quantity", 1).coerceAtLeast(1)
            val expiresAt = obj.optLong("expiresAt", -1L).takeIf { it > 0 }

            val product = runCatching { EntitlementProduct.valueOf(productStr) }.getOrNull()
                ?: return@mapNotNull null
            val status = runCatching { EntitlementStatus.valueOf(statusStr) }.getOrDefault(EntitlementStatus.UNKNOWN)

            EntitlementGrant(
                product = product,
                status = status,
                quantity = quantity,
                expiresAtEpochMillis = expiresAt
            )
        }

        EntitlementSnapshot(grants = grants, isVerified = isVerified, verifiedAtEpochMillis = verifiedAt)
    }.getOrDefault(EntitlementSnapshot())
}
