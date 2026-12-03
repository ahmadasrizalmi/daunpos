package com.daunpos.app

import com.daunpos.app.data.security.ActivityAuditEntry
import com.daunpos.app.data.security.ActivityAuditLogger
import com.daunpos.app.data.security.AuditAction
import com.daunpos.app.data.security.AuditWatermarkUtils
import com.daunpos.app.data.security.OwnerLockConfig
import com.daunpos.app.data.security.ProtectedArea
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.io.path.createTempDirectory

class OwnerSecurityAndAuditTest {

    @Test
    fun testOwnerLockMandatorySecurityAreaAndCashierMode() {
        val config = OwnerLockConfig.createWithPin(
            pin = "4829",
            enabled = true,
            lockedAreas = setOf(ProtectedArea.FINANCIAL_REPORTS)
        )
        assertTrue(config.verifyPin("4829"))
        assertFalse(config.verifyPin("0000"))

        // SECURITY_AND_PROFILE wajib selalu terkunci meskipun tidak dimasukkan di set awal
        assertTrue(config.isAreaProtected(ProtectedArea.SECURITY_AND_PROFILE, isCashierMode = false))
        assertTrue(config.isAreaProtected(ProtectedArea.FINANCIAL_REPORTS, isCashierMode = false))
        assertFalse(config.isAreaProtected(ProtectedArea.PROMO_DISCOUNT, isCashierMode = false))

        // Di Mode Kasir, walaupun ownerLock.enabled = false, area tetap terkunci
        val disabledLock = config.copy(enabled = false)
        assertFalse(disabledLock.isAreaProtected(ProtectedArea.FINANCIAL_REPORTS, isCashierMode = false))
        assertTrue(disabledLock.isAreaProtected(ProtectedArea.FINANCIAL_REPORTS, isCashierMode = true))
        assertTrue(disabledLock.isAreaProtected(ProtectedArea.SECURITY_AND_PROFILE, isCashierMode = true))
    }

    @Test
    fun testSelfieTriggerPolicyRespectsCheckoutToggle() {
        assertTrue(AuditAction.TRANSACTION_CANCELLED.shouldTriggerSelfie(selfieOnCheckout = false))
        assertTrue(AuditAction.INVOICE_CANCELLED.shouldTriggerSelfie(selfieOnCheckout = false))
        assertTrue(AuditAction.PIN_ACCESS_DENIED.shouldTriggerSelfie(selfieOnCheckout = false))
        assertTrue(AuditAction.ITEM_VOID.shouldTriggerSelfie(selfieOnCheckout = false))
        assertTrue(AuditAction.MANUAL_DISCOUNT.shouldTriggerSelfie(selfieOnCheckout = false))
        assertTrue(AuditAction.RECEIPT_REPRINTED.shouldTriggerSelfie(selfieOnCheckout = false))

        // SALE_COMPLETED default mati, baru aktif bila selfieOnCheckout = true
        assertFalse(AuditAction.SALE_COMPLETED.shouldTriggerSelfie(selfieOnCheckout = false))
        assertTrue(AuditAction.SALE_COMPLETED.shouldTriggerSelfie(selfieOnCheckout = true))
    }

    @Test
    fun testAuditLoggerAppendAttachPhotoAndExport() {
        val tempDir = createTempDirectory("daunpos_audit_test").toFile()
        try {
            val logger = ActivityAuditLogger(tempDir)
            val entry = ActivityAuditEntry(
                id = "entry001",
                action = AuditAction.ITEM_VOID,
                summary = "Hapus item keranjang: 2x Es Teh",
                detail = "Meja 01",
                amount = 16000,
                actorName = "Kasir: Rina"
            )
            logger.append("biz_1", entry)
            assertTrue(logger.attachPhoto("biz_1", "entry001", "/data/audit_logs/2026-11/AUDIT_1.jpg"))

            val loaded = logger.loadRecent("biz_1")
            assertEquals(1, loaded.size)
            assertEquals("Kasir: Rina", loaded.first().actorName)
            assertEquals("/data/audit_logs/2026-11/AUDIT_1.jpg", loaded.first().photoPath)

            val report = ActivityAuditLogger.formatExportReport("Kopi Daun", loaded)
            assertTrue(report.contains("[Kasir: Rina]"))
            assertTrue(report.contains("[FOTO]"))
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun testCleanupExpiredAuditPhotosDeletesOnlyOldFiles() {
        val tempDir = createTempDirectory("daunpos_photos_test").toFile()
        try {
            val now = System.currentTimeMillis()
            val oldFile = AuditWatermarkUtils.buildAuditPhotoFile(tempDir, now - 75L * 24 * 60 * 60 * 1000, "old1")
            oldFile.writeBytes(byteArrayOf(1, 2, 3))
            oldFile.setLastModified(now - 75L * 24 * 60 * 60 * 1000)

            val recentFile = AuditWatermarkUtils.buildAuditPhotoFile(tempDir, now - 5L * 24 * 60 * 60 * 1000, "new1")
            recentFile.writeBytes(byteArrayOf(4, 5, 6))
            recentFile.setLastModified(now - 5L * 24 * 60 * 60 * 1000)

            val deleted = ActivityAuditLogger.cleanupExpiredPhotos(tempDir, retentionDays = 60, nowMs = now)
            assertEquals(1, deleted)
            assertFalse("Foto > 60 hari harus dihapus", oldFile.exists())
            assertTrue("Foto < 60 hari harus dipertahankan", recentFile.exists())
        } finally {
            tempDir.deleteRecursively()
        }
    }
}
