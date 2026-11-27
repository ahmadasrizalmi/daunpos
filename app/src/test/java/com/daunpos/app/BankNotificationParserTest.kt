package com.daunpos.app

import com.daunpos.app.notification.BankNotificationParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BankNotificationParserTest {

    @Test
    fun testBcaMobileTransferMasuk() {
        val event = BankNotificationParser.parseNotification(
            packageName = "com.bca",
            title = "Transfer Masuk",
            text = "Anda menerima transfer Rp 50.000 dari SITI AMINAH"
        )
        assertNotNull(event)
        assertEquals(50000, event?.amount)
        assertEquals("BCA Mobile", event?.bankName)
        assertEquals("SITI AMINAH", event?.senderName)
    }

    @Test
    fun testMandiriLivinDanaMasukWithCents() {
        val event = BankNotificationParser.parseNotification(
            packageName = "id.bmri.livin",
            title = "Dana Masuk",
            text = "Dana masuk sebesar Rp 125.000,00 dari BUDI SANTOSO ke tabungan Anda"
        )
        assertNotNull(event)
        assertEquals(125000, event?.amount)
        assertEquals("Mandiri Livin'", event?.bankName)
        assertEquals("BUDI SANTOSO", event?.senderName)
    }

    @Test
    fun testBriBrimoTransferMasuk() {
        val event = BankNotificationParser.parseNotification(
            packageName = "id.co.bri.brimo",
            title = "Transaksi Sukses",
            text = "Transfer masuk sebesar Rp 35.000 dari AHMAD RIZAL"
        )
        assertNotNull(event)
        assertEquals(35000, event?.amount)
        assertEquals("BRImo (Bank BRI)", event?.bankName)
        assertEquals("AHMAD RIZAL", event?.senderName)
    }

    @Test
    fun testBniMobileTransferMasuk() {
        val event = BankNotificationParser.parseNotification(
            packageName = "id.co.bni.newmobile",
            title = "BNI Notifikasi",
            text = "Uang masuk Rp 80.000 dari DONI PRATAMA"
        )
        assertNotNull(event)
        assertEquals(80000, event?.amount)
        assertEquals("BNI Mobile", event?.bankName)
        assertEquals("DONI PRATAMA", event?.senderName)
    }

    @Test
    fun testGoBizQrisPayment() {
        val event = BankNotificationParser.parseNotification(
            packageName = "com.gojek.gobiz",
            title = "Pembayaran QRIS Berhasil",
            text = "Menerima pembayaran QRIS Rp 45.000 di outlet DaunPOS"
        )
        assertNotNull(event)
        assertEquals(45000, event?.amount)
        assertEquals("GoBiz Merchant", event?.bankName)
    }

    @Test
    fun testDanaBisnisIncome() {
        val event = BankNotificationParser.parseNotification(
            packageName = "id.dana",
            title = "DANA Bisnis",
            text = "Uang Masuk Rp 60.000 dari Pelanggan DANA"
        )
        assertNotNull(event)
        assertEquals(60000, event?.amount)
        assertEquals("DANA Bisnis", event?.bankName)
    }

    @Test
    fun testOvoMerchantQris() {
        val event = BankNotificationParser.parseNotification(
            packageName = "ovo.id",
            title = "OVO Merchant",
            text = "Pembayaran QRIS sebesar Rp 22.500 berhasil diterima"
        )
        assertNotNull(event)
        assertEquals(22500, event?.amount)
        assertEquals("OVO Merchant", event?.bankName)
    }

    @Test
    fun testSeaBankTransferMasuk() {
        val event = BankNotificationParser.parseNotification(
            packageName = "id.co.seabank.android",
            title = "Transfer Masuk",
            text = "Kamu menerima transfer Rp 150.000 dari RIAN"
        )
        assertNotNull(event)
        assertEquals(150000, event?.amount)
        assertEquals("SeaBank", event?.bankName)
        assertEquals("RIAN", event?.senderName)
    }

    @Test
    fun testRejectOutgoingTransactions() {
        val outgoingBca = BankNotificationParser.parseNotification(
            packageName = "com.bca",
            title = "Transfer Berhasil",
            text = "Kamu telah mentransfer Rp 50.000 ke REKENING 12345678"
        )
        assertNull("Notifikasi transfer keluar harus ditolak", outgoingBca)

        val debitMandiri = BankNotificationParser.parseNotification(
            packageName = "id.bmri.livin",
            title = "Transaksi Debit",
            text = "Transaksi debit kartu sebesar Rp 100.000 berhasil"
        )
        assertNull("Notifikasi debit harus ditolak", debitMandiri)
    }

    @Test
    fun testRejectOtpAndGeneralChatNotifications() {
        val otpNotif = BankNotificationParser.parseNotification(
            packageName = "com.bca",
            title = "Kode OTP Anda",
            text = "Jangan berikan kode OTP 592812 kepada siapapun termasuk petugas bank"
        )
        assertNull("Notifikasi OTP harus ditolak", otpNotif)

        val chatNotif = BankNotificationParser.parseNotification(
            packageName = "com.whatsapp",
            title = "Andi",
            text = "Halo, apakah pesanan saya sudah selesai?"
        )
        assertNull("Notifikasi non-bank non-pembayaran harus ditolak", chatNotif)
    }

    @Test
    fun testExtractAmountFormats() {
        assertEquals(1500000, BankNotificationParser.extractAmount("Transfer masuk Rp 1.500.000 dari PT ABC"))
        assertEquals(50000, BankNotificationParser.extractAmount("Rp50.000,00 diterima"))
        assertEquals(75000, BankNotificationParser.extractAmount("IDR 75000 berhasil"))
        assertEquals(20000, BankNotificationParser.extractAmount("sebesar Rp 20.000.00 ke dompet"))
    }

    @Test
    fun testRejectBankNotificationWithoutIncomingKeyword() {
        // Notifikasi dari bank dikenal tetapi tidak memiliki kata kunci masuk eksplisit harus ditolak
        val debitWithoutKeyword = BankNotificationParser.parseNotification(
            packageName = "com.bca",
            title = "BCA Info",
            text = "Pembayaran merchant di INDOMARET Rp 30.000"
        )
        assertNull("Debit/pembelian tanpa sinyal masuk harus ditolak", debitWithoutKeyword)

        val saldoInfo = BankNotificationParser.parseNotification(
            packageName = "id.bmri.livin",
            title = "Info Saldo",
            text = "Saldo rekening Anda saat ini Rp 5.000.000"
        )
        assertNull("Info saldo tanpa sinyal masuk harus ditolak", saldoInfo)

        val promoInfo = BankNotificationParser.parseNotification(
            packageName = "com.gojek.gobiz",
            title = "Promo Spesial",
            text = "Dapatkan cashback 50% hingga Rp 20.000 untuk transaksi hari ini"
        )
        assertNull("Promo/marketing bank harus ditolak", promoInfo)
    }

    @Test
    fun testKnownBankPackagePrivacyWhitelist() {
        // Whitelist privasi harus hanya mengizinkan package perbankan & e-wallet
        assertTrue(BankNotificationParser.isKnownBankPackage("com.bca"))
        assertTrue(BankNotificationParser.isKnownBankPackage("id.bmri.livin"))
        assertTrue(BankNotificationParser.isKnownBankPackage("id.co.bri.brimo"))
        assertTrue(BankNotificationParser.isKnownBankPackage("id.co.bni.newmobile"))
        assertTrue(BankNotificationParser.isKnownBankPackage("com.gojek.gobiz"))
        assertTrue(BankNotificationParser.isKnownBankPackage("id.dana"))
        assertTrue(BankNotificationParser.isKnownBankPackage("ovo.id"))
        assertTrue(BankNotificationParser.isKnownBankPackage("id.co.seabank.android"))

        // Aplikasi non-finansial tidak boleh diizinkan (early-return)
        org.junit.Assert.assertFalse(BankNotificationParser.isKnownBankPackage("com.whatsapp"))
        org.junit.Assert.assertFalse(BankNotificationParser.isKnownBankPackage("org.telegram.messenger"))
        org.junit.Assert.assertFalse(BankNotificationParser.isKnownBankPackage("com.google.android.apps.messaging"))
        org.junit.Assert.assertFalse(BankNotificationParser.isKnownBankPackage("com.instagram.android"))
    }

    @Test
    fun testNotificationConsumptionTracking() {
        val event = com.daunpos.app.notification.BankNotificationEvent(
            sourcePackage = "com.bca",
            bankName = "BCA Mobile",
            amount = 50000
        )
        org.junit.Assert.assertFalse("Notifikasi baru belum boleh dikonsumsi", com.daunpos.app.notification.PaymentNotificationBridge.isConsumed(event.id))
        com.daunpos.app.notification.PaymentNotificationBridge.markConsumed(event.id)
        assertTrue("Notifikasi yang sudah dipakai harus ditandai dikonsumsi", com.daunpos.app.notification.PaymentNotificationBridge.isConsumed(event.id))
    }

    @Test
    fun testRealWorldMerchantAndEwalletNotificationsNoFalseRejection() {
        // Sebelumnya ditolak karena mengandung "pembayaran merchant" atau "pembayaran di"
        val bsiMerchant = BankNotificationParser.parseNotification(
            packageName = "com.bankbsi.merchant",
            title = "Pembayaran Merchant QRIS",
            text = "Pembayaran QRIS berhasil diterima di outlet Kopi Daun sebesar Rp 35.000"
        )
        assertNotNull("Notifikasi merchant QRIS dengan kata 'pembayaran merchant' harus diterima", bsiMerchant)
        assertEquals(35000, bsiMerchant?.amount)

        // Sebelumnya ditolak karena "menerima Rp..." tanpa kata pembayaran/transfer di tengah
        val danaShort = BankNotificationParser.parseNotification(
            packageName = "id.dana",
            title = "DANA",
            text = "Kamu menerima Rp25.000 dari Andi"
        )
        assertNotNull("Notifikasi DANA 'Kamu menerima Rp25.000' harus diterima", danaShort)
        assertEquals(25000, danaShort?.amount)

        // Sebelumnya ditolak karena "QRIS" dan "berhasil" terpisah nominal
        val gopaySplit = BankNotificationParser.parseNotification(
            packageName = "com.gojek.gopaymerchant",
            title = "GoPay Merchant",
            text = "QRIS +Rp 18.500 berhasil masuk ke saldo"
        )
        assertNotNull("Notifikasi GoPay dengan +Rp dan QRIS terpisah harus diterima", gopaySplit)
        assertEquals(18500, gopaySplit?.amount)

        // Bahasa Inggris (myBCA / SeaBank / Jago English locale)
        val englishNotif = BankNotificationParser.parseNotification(
            packageName = "com.bca.mybca.omni.android",
            title = "Incoming Transfer",
            text = "You received Rp 120.000,50 from JOHN DOE"
        )
        assertNotNull("Notifikasi berbahasa Inggris harus diterima", englishNotif)
        assertEquals(120000, englishNotif?.amount)
        assertEquals("myBCA", englishNotif?.bankName)

        // Notifikasi merchant GoBiz / Shopee Partner ("Pembayaran GoPay/ShopeePay Rp X berhasil")
        val gobizGopay = BankNotificationParser.parseNotification(
            packageName = "com.gojek.gobiz",
            title = "GoBiz",
            text = "Pembayaran GoPay Rp 15.000 berhasil!"
        )
        assertNotNull("Notifikasi GoBiz 'Pembayaran GoPay Rp 15.000 berhasil!' harus diterima", gobizGopay)
        assertEquals(15000, gobizGopay?.amount)

        val shopeePartner = BankNotificationParser.parseNotification(
            packageName = "com.shopee.merchant.id",
            title = "Shopee Partner",
            text = "Pembayaran ShopeePay senilai 20.000 berhasil"
        )
        assertNotNull("Notifikasi Shopee Partner dengan 'senilai 20.000' harus diterima", shopeePartner)
        assertEquals(20000, shopeePartner?.amount)
    }

    @Test
    fun testExtractAmountWithNonZeroCentsDoesNotMultiplyBy100() {
        assertEquals(15500, BankNotificationParser.extractAmount("Dana masuk Rp 15.500,50"))
        assertEquals(50000, BankNotificationParser.extractAmount("QRIS +Rp50.000,- berhasil"))
        assertEquals(25000, BankNotificationParser.extractAmount("You received IDR 25,000.75"))
    }

    @Test
    fun testBridgeFindRecentMatchingPaymentPreventsRaceCondition() {
        val now = System.currentTimeMillis()
        val event = com.daunpos.app.notification.BankNotificationEvent(
            sourcePackage = "com.gojek.gobiz",
            bankName = "GoBiz Merchant",
            amount = 47500,
            rawTitle = "Pembayaran QRIS Berhasil",
            rawText = "Menerima pembayaran QRIS Rp 47.500",
            timestamp = now - 5_000L
        )
        com.daunpos.app.notification.PaymentNotificationBridge.postPayment(event)
        val matched = com.daunpos.app.notification.PaymentNotificationBridge.findRecentMatchingPayment(
            amount = 47500,
            sinceTimestamp = now - 60_000L
        )
        assertNotNull("Event yang masuk sebelum tab QRIS dibuka harus tetap ditemukan", matched)
        assertEquals(event.id, matched?.id)

        com.daunpos.app.notification.PaymentNotificationBridge.markConsumed(event.id)
        val afterConsume = com.daunpos.app.notification.PaymentNotificationBridge.findRecentMatchingPayment(
            amount = 47500,
            sinceTimestamp = now - 60_000L
        )
        assertNull("Event yang sudah dikonsumsi tidak boleh cocok lagi", afterConsume)
    }
}
