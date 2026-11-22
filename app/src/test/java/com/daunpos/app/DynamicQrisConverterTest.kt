package com.daunpos.app

import com.daunpos.app.data.qris.DynamicQrisConverter
import com.daunpos.app.data.qris.QrisConverter
import com.daunpos.app.data.qris.QrisTlv
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Verifikasi QRIS dinamis mengikuti teknik BITS-QRIS-Converter:
 * - Tag 01 berubah dari '11' (statis) menjadi '12' (dinamis).
 * - Tag 54 (nominal) tertanam sesuai jumlah transaksi.
 * - CRC16 dihitung ulang dan payload lolos validasi penuh.
 */
class DynamicQrisConverterTest {

    private val converter = DynamicQrisConverter()

    private fun tlv(tag: String, value: String): QrisTlv {
        val padded = value.length.toString().padStart(2, '0')
        return QrisTlv(tag, value.length, value)
    }

    private fun buildPayload(vararg tlvs: QrisTlv): String {
        val sb = StringBuilder()
        for (t in tlvs) {
            sb.append(t.tag).append(t.length.toString().padStart(2, '0')).append(t.value)
        }
        sb.append("6304")
        sb.append(QrisConverter.calculateCrc16(sb.toString()))
        return sb.toString()
    }

    // QRIS statis valid yang dibangun programatik agar TLV & CRC pasti benar.
    private val sampleStatic: String = buildPayload(
        tlv("00", "01"),
        tlv("01", "11"),
        tlv("26", "0014ID.CO.BCA.WWW" + "011893600014000000123456"),
        tlv("52", "5812"),
        tlv("53", "360"),
        tlv("58", "ID"),
        tlv("59", "BCA TEST MERCHANT"),
        tlv("60", "JAKARTA")
    )

    @Test
    fun `sample statis test valid`() {
        assertTrue(QrisConverter.validateQris(sampleStatic).isValid)
    }

    @Test
    fun `dynamic qris menanamkan nominal transaksi pada tag 54`() {
        val dynamic = converter.generateDynamicQris(sampleStatic, 50000.0)

        val info = QrisConverter.parseMerchantInfo(dynamic)
        assertEquals(50000, info.amount)
        assertTrue(info.isDynamic)
    }

    @Test
    fun `tag 01 berubah menjadi 12 (dynamic)`() {
        val dynamic = converter.generateDynamicQris(sampleStatic, 15000.0)
        val tlvs = QrisConverter.parseTlvs(dynamic)

        assertEquals("12", tlvs.first { it.tag == "01" }.value)
    }

    @Test
    fun `payload dinamis lolos validasi crc dan struktur`() {
        val dynamic = converter.generateDynamicQris(sampleStatic, 27500.0)

        val validation = QrisConverter.validateQris(dynamic)
        assertTrue(validation.errors.joinToString(), validation.isValid)
    }

    @Test
    fun `nominal berbeda menghasilkan payload berbeda`() {
        val a = converter.generateDynamicQris(sampleStatic, 10000.0)
        val b = converter.generateDynamicQris(sampleStatic, 20000.0)

        assertNotEquals(a, b)
    }

    @Test
    fun `verifyDynamicQris mengenali payload valid dan menolak yang rusak`() {
        val dynamic = converter.generateDynamicQris(sampleStatic, 1000.0)

        assertTrue(converter.verifyDynamicQris(dynamic))
        assertTrue(!converter.verifyDynamicQris(dynamic.dropLast(2) + "XX"))
    }

    @Test
    fun `extractAmount mengembalikan nominal tertanam`() {
        val dynamic = converter.generateDynamicQris(sampleStatic, 123456.0)

        assertNotNull(converter.extractAmount(dynamic))
        assertEquals(123456.0, converter.extractAmount(dynamic)!!, 0.01)
    }
}
