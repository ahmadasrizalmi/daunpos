package com.daunpos.app.data.entitlement

/**
 * Footer-only branding policy for newly generated receipts/invoices.
 * Historical documents are immutable and should not be regenerated on changes.
 */
object ReceiptBrandingPolicy {
    const val BRANDING_LINE = "Powered by DaunPOS"
    const val BRANDING_URL = "https://asridigital.com/daunpos"
    const val BRANDING_DISPLAY_URL = "asridigital.com/daunpos"

    fun footerLines(
        merchantFooter: List<String>,
        entitlements: EffectiveEntitlements
    ): List<String> = buildList {
        addAll(merchantFooter.filter { it.isNotBlank() })
        if (entitlements.brandingRequired) add(BRANDING_LINE)
    }
}
