package com.daunpos.app.data.qris

import android.util.Log
import java.util.Locale

/**
 * EMV QRIS (Dynamic) Generator
 * Based on Indonesian Banking Standard for QRIS
 * Reference: BITS-QRIS-Converter & Bank Indonesia specs
 */
class DynamicQrisConverter {
    
    companion object {
        private const val TAG = "DynamicQrisConverter"
        
        // QRIS TLV Tags
        const val TAG_PAYLOAD_FORMAT = "00"
        const val TAG_INITIATION = "01"
        const val TAG_MERCHANT_ID = "26"
        const val TAG_AMOUNT = "54"
        const val TAG_CURRENCY = "53"
        const val TAG_COUNTRY = "58"
        const val TAG_MERCHANT_NAME = "59"
        const val TAG_CITY = "60"
        const val TAG_CRC = "63"
    }
    
    /**
     * Generate dynamic QRIS for a transaction
     * @param staticQris Base static QRIS from merchant
     * @param amount Transaction amount in rupiah
     * @param transactionId Unique transaction reference
     * @return Dynamic QRIS string ready to be encoded to QR code
     */
    fun generateDynamicQris(
        staticQris: String,
        amount: Double,
        transactionId: String = ""
    ): String {
        try {
            val clean = QrisConverter.normalizeRawQris(staticQris)
            if (clean.isBlank()) {
                throw QrisGenerationException("Static QRIS cannot be empty")
            }
            
            // Parse existing TLVs
            val tlvs = QrisConverter.parseTlvs(clean)
            if (tlvs.isEmpty()) {
                throw QrisGenerationException("Failed to parse static QRIS")
            }
            
            // Build new dynamic QRIS
            val result = mutableListOf<QrisTlv>()
            var amountInserted = false
            var hasTag53 = tlvs.any { it.tag == "53" }
            var hasTag58 = tlvs.any { it.tag == "58" }
            
            val amountStr = amount.toInt().coerceAtLeast(1).toString()
            
            for (tlv in tlvs) {
                // Skip managed tags (will be recreated)
                if (tlv.tag in setOf("54", "55", "56", "57", "63")) continue
                
                // Change Tag 01 to '12' (dynamic)
                if (tlv.tag == "01") {
                    result.add(QrisTlv("01", 2, "12"))
                    continue
                }
                
                // Insert Tag 53 (currency) before Tag 58 if missing
                if (tlv.tag == "58" && !hasTag53) {
                    result.add(QrisTlv("53", 3, "360")) // IDR
                    hasTag53 = true
                }
                
                // Insert Tag 54 (amount) before Tag 58
                if (tlv.tag == "58" && !amountInserted) {
                    result.add(QrisTlv("54", amountStr.length, amountStr))
                    amountInserted = true
                }
                
                result.add(tlv)
            }
            
            // Fallback if Tag 58 not found
            if (!amountInserted) {
                result.add(QrisTlv("54", amountStr.length, amountStr))
            }
            if (!hasTag58) {
                result.add(QrisTlv("58", 2, "ID"))
            }
            
            // Build string without CRC
            val sb = StringBuilder()
            for (tlv in result) {
                sb.append(tlv.tag)
                sb.append(tlv.length.toString().padStart(2, '0'))
                sb.append(tlv.value)
            }
            
            // Add CRC placeholder
            sb.append("6304")
            
            // Calculate and append CRC
            val crc = QrisConverter.calculateCrc16(sb.toString())
            sb.append(crc)
            
            val dynamicQris = sb.toString()
            
            Log.d(TAG, "Generated dynamic QRIS: ${dynamicQris.take(50)}...")
            Log.d(TAG, "Amount: $amount, Transaction: $transactionId")
            
            return dynamicQris
            
        } catch (e: Exception) {
            Log.e(TAG, "Error generating dynamic QRIS: ${e.message}", e)
            throw QrisGenerationException("Failed to generate dynamic QRIS: ${e.message}", e)
        }
    }
    
    /**
     * Verify that generated QRIS is valid
     */
    fun verifyDynamicQris(qris: String): Boolean {
        return try {
            val validation = QrisConverter.validateQris(qris)
            validation.isValid
        } catch (e: Exception) {
            false
        }
    }
    
    /**
     * Extract amount from dynamic QRIS
     */
    fun extractAmount(qris: String): Double? {
        return try {
            val merchantInfo = QrisConverter.parseMerchantInfo(qris)
            merchantInfo.amount?.toDouble()
        } catch (e: Exception) {
            null
        }
    }
}

/**
 * Custom exception for QRIS generation errors
 */
class QrisGenerationException(message: String, cause: Throwable? = null) : 
    Exception(message, cause)
