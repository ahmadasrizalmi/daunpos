package com.daunpos.app.notification

data class NotificationParseResult(
    val event: BankNotificationEvent?,
    val status: String
)

object BankNotificationParser {

    private val KNOWN_BANK_PACKAGES = mapOf(
        "com.bca" to "BCA Mobile",
        "com.bca.mybca" to "myBCA",
        "com.bca.mybca.omni.android" to "myBCA",
        "com.bca.klikbca" to "KlikBCA",
        "com.bca.merchant" to "Merchant BCA",
        "com.bca.merchant.android" to "Merchant BCA",
        "id.co.bca.merchant" to "Merchant BCA",
        "id.bmri.livin" to "Mandiri Livin'",
        "id.bmri.livin.merchant" to "Livin' Merchant",
        "com.bankmandiri.mandirionline" to "Mandiri Online",
        "id.co.bri.brimo" to "BRImo (Bank BRI)",
        "id.co.bri.merchant" to "BRI Merchant",
        "com.bri" to "Bank BRI",
        "id.co.bni.newmobile" to "BNI Mobile",
        "id.co.bni.wondr" to "wondr by BNI",
        "src.com.bni" to "Bank BNI",
        "com.bsm.activity2" to "BSI Mobile",
        "com.bankbsi.byond" to "BYOND by BSI",
        "id.co.bankbsi.byond" to "BYOND by BSI",
        "com.bankbsi.merchant" to "BSI Merchant",
        "id.co.bankbsi.merchant" to "BSI Merchant",
        "com.bsi.merchant" to "BSI Merchant",
        "com.gojek.gobiz" to "GoBiz Merchant",
        "com.gojek.app" to "GoPay",
        "com.gojek.gopay" to "GoPay",
        "com.gojek.gopaymerchant" to "GoPay Merchant",
        "id.dana" to "DANA Bisnis",
        "id.dana.merchant" to "DANA Bisnis",
        "ovo.id" to "OVO Merchant",
        "com.ovo.merchant" to "OVO Merchant",
        "id.co.seabank.android" to "SeaBank",
        "com.shopee.id" to "ShopeePay",
        "com.shopeepay.id" to "ShopeePay",
        "com.shopee.merchant.id" to "Shopee Partner",
        "com.jago.digitalBanking" to "Bank Jago",
        "com.bcadigital.blu" to "blu by BCA",
        "com.telkom.mwallet" to "LinkAja",
        "id.flip" to "Flip",
        "id.co.cimbniaga.mobile.android" to "OCTO Mobile",
        "net.myinfosys.PermataMobileX" to "PermataMobile X",
        "com.bnc.finance" to "neobank",
        "id.co.bankmega.msmile" to "M-Smile",
        "com.allobank.app" to "Allo Bank",
        "com.qris.merchant" to "QRIS Merchant",
        "id.co.interactive.qris" to "QRIS.id",
        "com.mitrabukalapak.app" to "Mitra Bukalapak",
        "com.bukuwarung.app" to "BukuWarung"
    )

    /** Aplikasi khusus merchant/kasir di mana notifikasi "pembayaran ... berhasil" selalu berarti dana masuk. */
    private val MERCHANT_PACKAGES = setOf(
        "com.bca.merchant",
        "com.bca.merchant.android",
        "id.co.bca.merchant",
        "id.bmri.livin.merchant",
        "id.co.bri.merchant",
        "com.bankbsi.merchant",
        "id.co.bankbsi.merchant",
        "com.bsi.merchant",
        "com.gojek.gobiz",
        "com.gojek.gopaymerchant",
        "id.dana.merchant",
        "com.ovo.merchant",
        "com.shopee.merchant.id",
        "com.qris.merchant",
        "id.co.interactive.qris"
    )

    private val MERCHANT_SUCCESS_REGEX =
        """\b(?:pembayaran|transaksi|payment)\b.*\b(?:berhasil|sukses|success|paid|settled|selesai)\b""".toRegex(RegexOption.IGNORE_CASE)

    /** Strict privacy blacklist: personal messaging, email, social, & system apps are NEVER read. */
    private val PRIVACY_BLACKLIST_PACKAGES = setOf(
        "com.whatsapp",
        "com.whatsapp.w4b",
        "org.telegram.messenger",
        "org.telegram.messenger.web",
        "com.google.android.apps.messaging",
        "com.android.mms",
        "com.samsung.android.messaging",
        "com.google.android.gm",
        "com.microsoft.office.outlook",
        "com.instagram.android",
        "com.facebook.orca",
        "com.facebook.katana",
        "jp.naver.line.android",
        "com.discord",
        "com.android.systemui",
        "android",
        "com.daunpos.app"
    )

    private val INCOMING_KEYWORDS = listOf(
        "transfer masuk",
        "dana masuk",
        "uang masuk",
        "saldo masuk",
        "setoran masuk",
        "top up masuk",
        "telah masuk",
        "sudah masuk",
        "berhasil masuk",
        "masuk ke rekening",
        "masuk ke saldo",
        "masuk sebesar",
        "pembayaran qris",
        "qris berhasil",
        "qris masuk",
        "transaksi qris",
        "menerima pembayaran",
        "menerima transfer",
        "menerima dana",
        "kamu menerima",
        "anda menerima",
        "telah menerima",
        "baru saja menerima",
        "kamu dapat",
        "berhasil diterima",
        "pembayaran diterima",
        "uang diterima",
        "dana diterima",
        "transfer diterima",
        "diterima sebesar",
        "pembayaran sebesar",
        "transaksi berhasil",
        "transaksi sukses: masuk",
        "kredit",
        "payment received",
        "money received",
        "transfer received",
        "incoming transfer",
        "you received",
        "credited",
        "qris payment"
    )

    private val INCOMING_REGEX_PATTERNS = listOf(
        """\b(?:menerima|diterima|terima|dapat|received|credited)\s+(?:uang\s+|dana\s+|transfer\s+|pembayaran\s+)?(?:sebesar\s+)?(?:rp\.?|idr|\+)""".toRegex(RegexOption.IGNORE_CASE),
        """\bqris\b.*\b(?:berhasil|sukses|diterima|masuk|success|received|paid)\b""".toRegex(RegexOption.IGNORE_CASE),
        """\b(?:rp\.?|idr)\s*[0-9.,]+\s+(?:telah\s+|sudah\s+|berhasil\s+)?(?:masuk|diterima)\b""".toRegex(RegexOption.IGNORE_CASE)
    )

    /** Kata kunci yang pasti merupakan transaksi keluar / OTP / non-pemasukan. */
    private val STRICT_OUTGOING_KEYWORDS = listOf(
        "transfer keluar",
        "uang keluar",
        "mentransfer",
        "telah mentransfer",
        "transaksi debit",
        "kartu debit",
        "terdebit",
        "kamu telah membayar",
        "anda telah membayar",
        "pembayaran berhasil ke",
        "pulsa berhasil",
        "pembelian",
        "tagihan anda",
        "penarikan",
        "tarik tunai",
        "kode otp",
        "jangan berikan kode",
        "otp anda"
    )

    /** Kata kunci keluar yang lunak (hanya menolak jika TIDAK ada sinyal masuk eksplisit). */
    private val SOFT_OUTGOING_KEYWORDS = listOf(
        "debit",
        "pembayaran ke",
        "transfer ke",
        "pembayaran merchant",
        "pembayaran di"
    )

    fun isBlacklistedPackage(packageName: String): Boolean {
        return PRIVACY_BLACKLIST_PACKAGES.contains(packageName)
    }

    /**
     * Memeriksa apakah package aplikasi terdaftar sebagai aplikasi perbankan / e-wallet resmi.
     */
    fun isKnownBankPackage(packageName: String): Boolean {
        return KNOWN_BANK_PACKAGES.containsKey(packageName)
    }

    fun isAllowedPackage(packageName: String, universalMode: Boolean): Boolean {
        if (PRIVACY_BLACKLIST_PACKAGES.contains(packageName)) return false
        if (KNOWN_BANK_PACKAGES.containsKey(packageName)) return true
        return universalMode
    }

    fun looksPotentiallyFinancial(text: String): Boolean {
        val lower = text.lowercase()
        return lower.contains("rp") ||
            lower.contains("idr") ||
            lower.contains("qris") ||
            lower.contains("transfer") ||
            lower.contains("pembayaran") ||
            lower.contains("masuk")
    }

    fun parseNotification(
        packageName: String,
        title: String?,
        text: String?
    ): BankNotificationEvent? {
        return parseNotificationWithStatus(packageName, title, text).event
    }

    /**
     * Mem-parsing notifikasi status bar Android beserta status diagnostiknya.
     */
    fun parseNotificationWithStatus(
        packageName: String,
        title: String?,
        text: String?
    ): NotificationParseResult {
        val safeTitle = title?.trim() ?: ""
        val safeText = text?.trim() ?: ""
        val combined = "$safeTitle $safeText".trim()

        if (combined.isBlank()) return NotificationParseResult(null, "IGNORED_EMPTY")

        val lowerCombined = combined.lowercase()

        // 1. Tolak transaksi keluar yang eksplisit atau OTP
        if (STRICT_OUTGOING_KEYWORDS.any { lowerCombined.contains(it) }) {
            return NotificationParseResult(null, "IGNORED_OUTGOING")
        }

        val isMerchantApp = MERCHANT_PACKAGES.contains(packageName)
        val hasIncoming = INCOMING_KEYWORDS.any { lowerCombined.contains(it) } ||
            INCOMING_REGEX_PATTERNS.any { it.containsMatchIn(combined) } ||
            (isMerchantApp && MERCHANT_SUCCESS_REGEX.containsMatchIn(combined))

        if (!hasIncoming) {
            val isSoftOutgoing = SOFT_OUTGOING_KEYWORDS.any { lowerCombined.contains(it) }
            return NotificationParseResult(
                null,
                if (isSoftOutgoing) "IGNORED_OUTGOING" else "IGNORED_NO_INCOMING_KEYWORD"
            )
        }

        // 2. Extract nominal amount in Rupiah
        val amount = extractAmount(combined)
            ?: return NotificationParseResult(null, "IGNORED_NO_AMOUNT")
        if (amount <= 0) return NotificationParseResult(null, "IGNORED_NO_AMOUNT")

        // 3. Determine bank / source name
        val bankName = KNOWN_BANK_PACKAGES[packageName]
            ?: detectBankFromText(combined)
            ?: "Bank / E-Wallet"

        // 4. Extract sender name if available
        val sender = extractSender(combined)

        return NotificationParseResult(
            event = BankNotificationEvent(
                sourcePackage = packageName,
                bankName = bankName,
                amount = amount,
                senderName = sender,
                rawTitle = safeTitle,
                rawText = safeText
            ),
            status = "MATCHED"
        )
    }

    /**
     * Mengekstrak angka nominal Rupiah dari teks notifikasi.
     * Mendukung format seperti:
     * - Rp 50.000 / +Rp50.000 / Rp. 50.000,-
     * - Rp45.000,00 / Rp 15.500,50 (sen diabaikan agar tidak melipatgandakan 100x)
     * - IDR 25000 / IDR 25,000.00
     * - sebesar Rp 100.000 / sebesar 100.000
     */
    fun extractAmount(text: String): Int? {
        val normalized = text.replace('\u00A0', ' ')
        val regex = """(?:Rp\.?|IDR|sebesar|senilai|nominal)\s*\+?\s*([0-9]{1,3}(?:[.,][0-9]{3})+(?:[.,][0-9]{1,2})?|[0-9]+(?:[.,][0-9]{1,2})?)""".toRegex(RegexOption.IGNORE_CASE)
        val match = regex.find(normalized) ?: return null
        var rawDigits = match.groupValues[1].trim()

        // Hapus bagian sen/desimal di ujung (1-2 digit setelah koma/titik, misal ,00 / .00 / ,50)
        // Tidak akan memotong ribuan karena ribuan selalu 3 digit ([0-9]{3})
        val decimalSuffix = """[.,][0-9]{1,2}$""".toRegex()
        if (decimalSuffix.containsMatchIn(rawDigits)) {
            rawDigits = rawDigits.replace(decimalSuffix, "")
        }

        val cleanDigits = rawDigits.replace("[.,]".toRegex(), "")
        return cleanDigits.toLongOrNull()?.takeIf { it in 1..Int.MAX_VALUE }?.toInt()
    }

    /**
     * Mengekstrak nama pengirim jika terdeteksi pola "dari <NAMA>".
     */
    fun extractSender(text: String): String {
        val regex = """(?:dari|from)\s+([A-Za-z0-9\s]{2,30}?)(?:\s+(?:ke|pada|sebesar|di|melalui|untuk|dengan|telah|berhasil)|[.,;|]|$)""".toRegex(RegexOption.IGNORE_CASE)
        val match = regex.find(text) ?: return ""
        val candidate = match.groupValues[1].trim()
        if (candidate.equals("QRIS", ignoreCase = true) || candidate.startsWith("rekening", ignoreCase = true)) {
            return ""
        }
        return candidate
    }

    private fun detectBankFromText(text: String): String? {
        val lower = text.lowercase()
        return when {
            lower.contains("bsi") || lower.contains("byond") -> "Bank BSI"
            lower.contains("bca") -> "Bank BCA"
            lower.contains("mandiri") || lower.contains("livin") -> "Bank Mandiri"
            lower.contains("brimo") || lower.contains("bri") -> "Bank BRI"
            lower.contains("bni") || lower.contains("wondr") -> "Bank BNI"
            lower.contains("dana") -> "DANA"
            lower.contains("gopay") || lower.contains("gobiz") -> "GoPay"
            lower.contains("ovo") -> "OVO"
            lower.contains("seabank") -> "SeaBank"
            lower.contains("shopeepay") || lower.contains("shopee") -> "ShopeePay"
            lower.contains("cimb") || lower.contains("octo") -> "CIMB Niaga"
            lower.contains("jago") -> "Bank Jago"
            lower.contains("qris") -> "QRIS Merchant"
            else -> null
        }
    }
}
