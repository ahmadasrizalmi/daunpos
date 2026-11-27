package com.daunpos.app

import com.daunpos.app.data.security.ActivityAuditEntry
import com.daunpos.app.data.security.ActivityAuditLogger
import com.daunpos.app.data.security.AuditAction
import com.daunpos.app.data.security.AuditSeverity
import com.daunpos.app.data.security.OwnerLockConfig
import com.daunpos.app.data.security.ProtectedArea
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class V210SecurityAuditTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun ownerLockConfig_verifiesSeparatePinAndCustomProtectedAreas() {
        val config = OwnerLockConfig.createWithPin(
            pin = "884422",
            enabled = true,
            lockedAreas = setOf(ProtectedArea.PAYMENT_FINANCE, ProtectedArea.CANCEL_TRANSACTION)
        )

        assertTrue(config.hasPinConfigured)
        assertTrue(config.verifyPin("884422"))
        assertFalse(config.verifyPin("567890"))
        assertTrue(config.isAreaProtected(ProtectedArea.PAYMENT_FINANCE))
        assertTrue(config.isAreaProtected(ProtectedArea.CANCEL_TRANSACTION))
        assertFalse(config.isAreaProtected(ProtectedArea.PRODUCT_PRICING))

        val disabled = config.copy(enabled = false)
        assertFalse(disabled.isAreaProtected(ProtectedArea.PAYMENT_FINANCE))
    }

    @Test
    fun activityAuditLogger_appendsAndLoadsNewestFirstWithExportReport() {
        val dir = tempFolder.newFolder("audit")
        val logger = ActivityAuditLogger(dir)

        logger.append(
            "biz_1",
            ActivityAuditEntry(
                timestamp = 1_700_000_001_000L,
                action = AuditAction.RECEIPT_PRINTED,
                summary = "Cetak struk #INV-0001",
                amount = 50000
            )
        )
        logger.append(
            "biz_1",
            ActivityAuditEntry(
                timestamp = 1_700_000_002_000L,
                action = AuditAction.TRANSACTION_CANCELLED,
                summary = "Pembatalan nota #INV-0001",
                detail = "Stok dikembalikan",
                amount = 50000
            )
        )

        val entries = logger.loadRecent("biz_1")
        assertEquals(2, entries.size)
        assertEquals(AuditAction.TRANSACTION_CANCELLED, entries[0].action)
        assertEquals(AuditSeverity.CRITICAL, entries[0].action.severity)
        assertEquals(AuditAction.RECEIPT_PRINTED, entries[1].action)

        val exportText = ActivityAuditLogger.formatExportReport("Bakery Daun", entries)
        assertTrue(exportText.contains("DAUN POS"))
        assertTrue(exportText.contains("Krusial: 1"))
        assertTrue(exportText.contains("Nota / Transaksi Dibatalkan"))
    }
}
