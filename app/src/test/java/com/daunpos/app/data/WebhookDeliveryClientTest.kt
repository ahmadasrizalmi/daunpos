package com.daunpos.app.data

import org.junit.Assert.assertEquals
import org.junit.Test

class WebhookDeliveryClientTest {

    @Test
    fun normalizesIndonesianWhatsAppNumbers() {
        assertEquals("6281234567890", WebhookDeliveryClient.normalizeWhatsAppNumber("081234567890"))
        assertEquals("6281234567890", WebhookDeliveryClient.normalizeWhatsAppNumber("+62 812-3456-7890"))
        assertEquals("6281234567890", WebhookDeliveryClient.normalizeWhatsAppNumber("81234567890"))
        assertEquals("6281234567890", WebhookDeliveryClient.normalizeWhatsAppNumber("6281234567890"))
    }

    @Test
    fun rejectsImplausibleWhatsAppNumbers() {
        assertEquals("", WebhookDeliveryClient.normalizeWhatsAppNumber(""))
        assertEquals("", WebhookDeliveryClient.normalizeWhatsAppNumber("0812"))
        assertEquals("", WebhookDeliveryClient.normalizeWhatsAppNumber("abc"))
    }

    @Test
    fun derivesServerBaseUrlFromWebhookUrl() {
        assertEquals("https://dl.asridigital.com", WebhookDeliveryClient.serverBaseUrl("https://dl.asridigital.com/api/fulfill"))
        assertEquals("https://dl.asridigital.com", WebhookDeliveryClient.serverBaseUrl("https://dl.asridigital.com/api/fulfill/"))
        assertEquals("https://dl.asridigital.com", WebhookDeliveryClient.serverBaseUrl("https://dl.asridigital.com/"))
    }
}
