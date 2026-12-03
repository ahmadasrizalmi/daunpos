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
        "id.bmri.livinmerchant" to "Livin' Merchant",
        "com.bankmandiri.mandirionline" to "Mandiri Online",
        "id.co.bri.brimo" to "BRImo (Bank BRI)",
        "id.co.bri.merchant" to "BRI Merchant",
        "id.co.bri.brimerchant" to "BRI Merchant",
        "com.bri" to "Bank BRI",
        "id.co.bni.newmobile" to "BNI Mobile",
        "id.co.bni.wondr" to "wondr by BNI",
        "id.co.bni.merchant" to "BNI Merchant",
        "src.com.bni" to "Bank BNI",
        "com.bsm.activity2" to "BSI Mobile",
        "com.bankbsi.byond" to "BYOND by BSI",
        "id.co.bankbsi.byond" to "BYOND by BSI",
        "co.id.bankbsi.superapp" to "BYOND by BSI",
        "com.bankbsi.merchant" to "BSI Merchant",
        "id.co.bankbsi.merchant" to "BSI Merchant",
        "co.id.bankbsi.merchant" to "BSI Merchant",
        "id.co.bankbsi.byondmerchant" to "BYOND Merchant",
        "com.bankbsi.byondmerchant" to "BYOND Merchant",
        "co.id.bankbsi.byondmerchant" to "BYOND Merchant",
        "id.co.bankbsi.qris" to "BSI Merchant",
        "com.bsi.merchant" to "BSI Merchant",
        "com.bsi.qris" to "BSI Merchant",
        "com.gojek.gobiz" to "GoBiz Merchant",
        "com.gojek.merchant" to "GoBiz Merchant",
        "com.gojek.app" to "GoPay",
        "com.gojek.gopay" to "GoPay",
        "com.gojek.gopaymerchant" to "GoPay Merchant",
        "com.gojek.gopay.merchant" to "GoPay Merchant",
        "id.dana" to "DANA Bisnis",
        "id.dana.merchant" to "DANA Bisnis",
        "ovo.id" to "OVO Merchant",
        "id.co.ovo" to "OVO",
        "com.ovo.merchant" to "OVO Merchant",
        "id.co.seabank.android" to "SeaBank",
        "com.seabank.app" to "SeaBank",
        "com.shopee.id" to "ShopeePay",
        "com.shopeepay.id" to "ShopeePay",
        "com.shopee.merchant.id" to "Shopee Partner",
        "com.jago.digitalBanking" to "Bank Jago",
        "com.jago.digitalbank" to "Bank Jago",
        "com.bcadigital.blu" to "blu by BCA",
        "com.telkom.mwallet" to "LinkAja",
        "id.flip" to "Flip",
        "id.co.cimbniaga.mobile.android" to "OCTO Mobile",
        "id.co.cimbniaga.octomerchant" to "OCTO Merchant",
        "net.myinfosys.PermataMobileX" to "PermataMobile X",
        "com.bnc.finance" to "neobank",
        "id.co.bankmega.msmile" to "M-Smile",
        "com.allobank.app" to "Allo Bank",
        "com.qris.merchant" to "QRIS Merchant",
        "id.co.interactive.qris" to "QRIS.id",
        "com.otto.merchant" to "OttoPay Merchant",
        "id.co.yokke.merchant" to "YokkeBiz",
        "com.mitrabukalapak.app" to "Mitra Bukalapak",
        "com.bukuwarung.app" to "BukuWarung"
    )

    /** Aplikasi khusus merchant/kasir di mana notifikasi "pembayaran ... berhasil" selalu berarti dana masuk. */
    private val MERCHANT_PACKAGES = setOf(
        "com.bca.merchant",
        "com.bca.merchant.android",
        "id.co.bca.merchant",
        "id.bmri.livin.merchant",
        "id.bmri.livinmerchant",
        "id.co.bri.merchant",
        "id.co.bri.brimerchant",
        "id.co.bni.merchant",
        "id.co.cimbniaga.octomerchant",
        "com.bankbsi.merchant",
        "id.co.bankbsi.merchant",
        "co.id.bankbsi.merchant",
        "id.co.bankbsi.byondmerchant",
        "com.bankbsi.byondmerchant",
        "co.id.bankbsi.byondmerchant",
        "id.co.bankbsi.qris",
        "com.bsi.merchant",
        "com.bsi.qris",
        "com.gojek.gobiz",
        "com.gojek.merchant",
        "com.gojek.gopaymerchant",
        "com.gojek.gopay.merchant",
        "id.dana.merchant",
        "com.ovo.merchant",
        "com.shopee.merchant.id",
        "com.qris.merchant",
        "id.co.interactive.qris",
        "com.otto.merchant",
        "id.co.yokke.merchant"
    )

    private val MERCHANT_SUCCESS_PATTERNS = listOf(
        """\b(?:pembayaran|transaksi|payment|qris)\b.*\b(?:berhasil|sukses|success|paid|selesai|diterima|masuk)\b""".toRegex(RegexOption.IGNORE_CASE),
        """\b(?:berhasil|sukses|success|paid|selesai|diterima|masuk)\b.*\b(?:pembayaran|transaksi|payment|qris)\b""".toRegex(RegexOption.IGNORE_CASE)
    )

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
        "transfer dari",
        "dana masuk",
        "uang masuk",
        "saldo masuk",
        "saldo bertambah",
        "saldo kamu bertambah",
        "saldo anda bertambah",
        "dana bertambah",
        "setoran masuk",
        "top up masuk",
        "top up berhasil",
        "topup berhasil",
        "telah masuk",
        "sudah masuk",
        "udah masuk",
        "berhasil masuk",
        "masuk ke rekening",
        "masuk ke saldo",
        "masuk sebesar",
        "pembayaran qris",
        "pembayaran masuk",
        "pembayaran dari",
        "notifikasi pembayaran",
        "qris berhasil",
        "qris sukses",
        "qris masuk",
        "transaksi qris",
        "menerima pembayaran",
        "menerima transfer",
        "menerima dana",
        "terima pembayaran",
        "terima dana",
        "terima transfer",
        "kamu menerima",
        "anda menerima",
        "telah menerima",
        "baru saja menerima",
        "kamu dapat",
        "kamu dapet",
        "mendapatkan transfer",
        "mendapatkan pembayaran",
        "mendapat transfer",
        "mendapat pembayaran",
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
        """\b(?:menerima|diterima|terima|dapat|dapet|mendapat|mendapatkan|received|credited)\s+(?:uang\s+|dana\s+|transfer\s+|pembayaran\s+)?(?:sebesar\s+|senilai\s+)?(?:rp\.?|idr|\+)""".toRegex(RegexOption.IGNORE_CASE),
        """\bqris\b.*\b(?:berhasil|sukses|diterima|masuk|success|received|paid)\b""".toRegex(RegexOption.IGNORE_CASE),
        """\b(?:berhasil|sukses|diterima|masuk|success|received|paid)\b.*\bqris\b""".toRegex(RegexOption.IGNORE_CASE),
        """\b(?:rp\.?|idr)\s*[0-9.,]+\s+(?:telah\s+|sudah\s+|udah\s+|berhasil\s+)?(?:masuk|diterima)\b""".toRegex(RegexOption.IGNORE_CASE),
        """\b(?:dana|uang|saldo|transfer|pembayaran)\b.{0,45}\b(?:masuk|bertambah|diterima|dikreditkan)\b""".toRegex(RegexOption.IGNORE_CASE),
        """\b(?:cr|credit)\s*(?::|\s)\s*(?:rp\.?|idr|\+)?\s*[0-9]""".toRegex(RegexOption.IGNORE_CASE)
    )

    /** Kata kunci promo/iklan yang tidak boleh dianggap pembayaran masuk. */
    private val PROMO_KEYWORDS = listOf(
        "cashback",
        "kode promo",
        "promo spesial",
        "diskon",
        "voucher",
        "kupon",
        "undian"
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
        "pulsa berhasil",
        "tagihan anda",
        "penarikan",
        "tarik tunai",
        "pencairan dana",
        "kode otp",
        "jangan berikan kode",
        "otp anda"
    )

    /** Kata kunci keluar yang lunak (hanya menolak jika TIDAK ada sinyal masuk eksplisit). */
    private val SOFT_OUTGOING_KEYWORDS = listOf(
        "debit",
        "pembelian",
        "pembayaran berhasil ke",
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
            lower.contains("transaksi") ||
            lower.contains("masuk") ||
            lower.contains("saldo") ||
            lower.contains("dana") ||
            lower.contains("nominal") ||
            lower.contains("merchant")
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
        text: String?,
        appRule: MonitoredAppRule? = null
    ): NotificationParseResult {
        val safeTitle = title?.trim() ?: ""
        val safeText = text?.trim() ?: ""
        val combined = "$safeTitle $safeText".trim()

        if (combined.isBlank()) return NotificationParseResult(null, "IGNORED_EMPTY")

        val lowerCombined = combined.lowercase()

        // 0. Cek kata kunci pengecualian khusus aplikasi (jika diatur pengguna)
        val customExcludes = appRule?.excludeKeywords
            ?.split(",")
            ?.map { it.trim().lowercase() }
            ?.filter { it.isNotEmpty() }
            .orEmpty()
        if (customExcludes.any { lowerCombined.contains(it) }) {
            return NotificationParseResult(null, "IGNORED_EXCLUDED")
        }

        // 1. Tolak transaksi keluar yang eksplisit, OTP, atau promo/cashback
        if (STRICT_OUTGOING_KEYWORDS.any { lowerCombined.contains(it) }) {
            return NotificationParseResult(null, "IGNORED_OUTGOING")
        }
        if (PROMO_KEYWORDS.any { lowerCombined.contains(it) }) {
            return NotificationParseResult(null, "IGNORED_PROMO")
        }

        val customIncludes = appRule?.customKeywords
            ?.split(",")
            ?.map { it.trim().lowercase() }
            ?.filter { it.isNotEmpty() }
            .orEmpty()
        val matchedCustomKeyword = customIncludes.any { lowerCombined.contains(it) }

        val isMerchantApp = MERCHANT_PACKAGES.contains(packageName) ||
            (packageName.contains("merchant", ignoreCase = true) && (KNOWN_BANK_PACKAGES.containsKey(packageName) || appRule != null))
        val hasIncoming = matchedCustomKeyword ||
            INCOMING_KEYWORDS.any { lowerCombined.contains(it) } ||
            INCOMING_REGEX_PATTERNS.any { it.containsMatchIn(combined) } ||
            (isMerchantApp && MERCHANT_SUCCESS_PATTERNS.any { it.containsMatchIn(combined) })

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
        val bankName = appRule?.displayName?.takeIf { it.isNotBlank() }
            ?: KNOWN_BANK_PACKAGES[packageName]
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
     * - sebesar Rp 100.000 / Nominal: 100.000 / Transfer masuk 50.000
     * - Mengabaikan nominal 0 (mis. "Biaya admin Rp 0") dan memprioritaskan nominal transaksi
     *   dibandingkan nominal saldo/biaya jika terdapat lebih dari satu angka Rupiah.
     */
    fun extractAmount(text: String): Int? {
        val normalized = text
            .replace('\u00A0', ' ')
            .replace('\u202F', ' ')

        val primaryRegex =
            """(?:Rp\.?|IDR|(?:sebesar|senilai|nominal|jumlah|total)\s*:?)\s*\+?\s*([0-9]{1,3}(?:[.,][0-9]{3})+(?:[.,][0-9]{1,2})?|[0-9]+(?:[.,][0-9]{1,2})?)"""
                .toRegex(RegexOption.IGNORE_CASE)

        val secondaryContextRegex =
            """\b(?:saldo|balance|biaya|admin|fee|potongan|mdr)\s*(?:akhir|tersedia|rekening|saat ini|transaksi)?\s*:?\s*$"""
                .toRegex(RegexOption.IGNORE_CASE)

        var fallbackCandidate: Int? = null
        for (match in primaryRegex.findAll(normalized)) {
            val parsed = parseRupiahDigits(match.groupValues[1]) ?: continue
            val prefixWindow = normalized.substring(maxOf(0, match.range.first - 28), match.range.first)
            if (!secondaryContextRegex.containsMatchIn(prefixWindow)) {
                return parsed
            }
            if (fallbackCandidate == null) {
                fallbackCandidate = parsed
            }
        }
        if (fallbackCandidate != null) return fallbackCandidate

        // Fallback 2: angka berformat ribuan (mis. "Transfer masuk 50.000" atau "+25.000")
        val thousandFormattedRegex =
            """(?:^|[\s:+])([0-9]{1,3}(?:[.,][0-9]{3})+(?:[.,][0-9]{1,2})?)(?=$|[\s,;!?/-]|\.(?:\s|$))"""
                .toRegex()
        for (match in thousandFormattedRegex.findAll(normalized)) {
            val parsed = parseRupiahDigits(match.groupValues[1]) ?: continue
            val prefixWindow = normalized.substring(maxOf(0, match.range.first - 28), match.range.first)
            if (!secondaryContextRegex.containsMatchIn(prefixWindow)) {
                return parsed
            }
            if (fallbackCandidate == null) {
                fallbackCandidate = parsed
            }
        }
        if (fallbackCandidate != null) return fallbackCandidate

        // Fallback 3: angka polos tanpa Rp/IDR dan tanpa pemisah ribuan yang langsung berdekatan
        // dengan kata kerja penerimaan dana (mis. BYOND Merchant BSI: "5 diterima BSI, Alhamdulillah"
        // atau "10000 diterima BSI, Alhamdulillah"). Mengabaikan jam (04.41 / 04:41), tanggal, & %
        val plainBeforeIncomingRegex =
            """(?:^|[\s:+])([0-9]{1,9})(?=\s+(?:telah\s+|sudah\s+|udah\s+|berhasil\s+)?(?:diterima|masuk|sukses|berhasil|received|credited|paid)\b)"""
                .toRegex(RegexOption.IGNORE_CASE)
        for (match in plainBeforeIncomingRegex.findAll(normalized)) {
            val parsed = match.groupValues[1].toIntOrNull()?.takeIf { it > 0 } ?: continue
            val prefixWindow = normalized.substring(maxOf(0, match.range.first - 28), match.range.first)
            if (!secondaryContextRegex.containsMatchIn(prefixWindow)) {
                return parsed
            }
            if (fallbackCandidate == null) {
                fallbackCandidate = parsed
            }
        }
        if (fallbackCandidate != null) return fallbackCandidate

        val plainAfterIncomingRegex =
            """\b(?:diterima|menerima|terima|masuk|pembayaran|qris|received|credited)\s+(?:sebesar\s+|senilai\s+|nominal\s+)?\+?([0-9]{1,9})(?=$|[\s,;!?]|\.(?:\s|$))"""
                .toRegex(RegexOption.IGNORE_CASE)
        for (match in plainAfterIncomingRegex.findAll(normalized)) {
            val parsed = match.groupValues[1].toIntOrNull()?.takeIf { it > 0 } ?: continue
            val prefixWindow = normalized.substring(maxOf(0, match.range.first - 28), match.range.first)
            if (!secondaryContextRegex.containsMatchIn(prefixWindow)) {
                return parsed
            }
            if (fallbackCandidate == null) {
                fallbackCandidate = parsed
            }
        }
        return fallbackCandidate
    }

    private fun parseRupiahDigits(raw: String): Int? {
        var rawDigits = raw.trim()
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
