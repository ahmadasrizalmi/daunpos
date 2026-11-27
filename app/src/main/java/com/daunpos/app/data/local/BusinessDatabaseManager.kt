package com.daunpos.app.data.local

import android.content.Context
import com.daunpos.app.data.BusinessCategory
import com.daunpos.app.data.BusinessWorkspace
import com.daunpos.app.data.SettingsStore

/**
 * Keeps a Room database per business ID. Switching the active workspace changes
 * the database used by the repository; no business tables are shared.
 */
class BusinessDatabaseManager(context: Context) {

    private val appContext = context.applicationContext
    private val databases = mutableMapOf<String, DaunPOSDatabase>()

    fun databaseFor(businessId: String): DaunPOSDatabase {
        require(businessId.isNotBlank()) { "ID bisnis tidak valid." }
        return synchronized(databases) {
            databases.getOrPut(businessId) {
                val safeId = businessId.filter { it.isLetterOrDigit() || it == '-' }
                DaunPOSDatabase.build(appContext, "daunpos_business_$safeId.db")
            }
        }
    }

    /**
     * Safely migrates single-business installations created before multi-workspace
     * into a default workspace, preserving all merchant catalog and transaction records.
     */
    fun migrateLegacyDatabaseIfPresent(settingsStore: SettingsStore): Boolean {
        if (settingsStore.businesses.value.isNotEmpty()) return false

        val legacyDb = appContext.getDatabasePath("daunpos.db")
        if (!legacyDb.exists() || legacyDb.length() == 0L) return false

        val legacyId = "default"
        val targetDb = appContext.getDatabasePath("daunpos_business_$legacyId.db")

        if (!targetDb.exists()) {
            val moved = legacyDb.renameTo(targetDb)
            if (!moved) {
                legacyDb.copyTo(targetDb, overwrite = true)
                legacyDb.delete()
            }
            val legacyWal = appContext.getDatabasePath("daunpos.db-wal")
            val targetWal = appContext.getDatabasePath("daunpos_business_$legacyId.db-wal")
            if (legacyWal.exists()) {
                if (!legacyWal.renameTo(targetWal)) {
                    legacyWal.copyTo(targetWal, overwrite = true)
                    legacyWal.delete()
                }
            }
            val legacyShm = appContext.getDatabasePath("daunpos.db-shm")
            val targetShm = appContext.getDatabasePath("daunpos_business_$legacyId.db-shm")
            if (legacyShm.exists()) {
                if (!legacyShm.renameTo(targetShm)) {
                    legacyShm.copyTo(targetShm, overwrite = true)
                    legacyShm.delete()
                }
            }
        }

        val db = databaseFor(legacyId)
        val profile = db.storeProfileDao().getProfileSync()
        val storeName = profile?.storeName?.takeIf { it.isNotBlank() && it != "Nama Toko" } ?: "Bisnis Utama"
        val category = BusinessCategory.fromId(profile?.businessType ?: "FNB")

        settingsStore.registerBusiness(
            BusinessWorkspace(
                id = legacyId,
                storeName = storeName,
                businessCategory = category,
                createdAt = System.currentTimeMillis()
            ),
            activate = true
        )
        return true
    }

    fun close(businessId: String) {
        synchronized(databases) {
            databases.remove(businessId)?.close()
        }
    }

    fun closeAll() {
        synchronized(databases) {
            databases.values.forEach(DaunPOSDatabase::close)
            databases.clear()
        }
    }
}
