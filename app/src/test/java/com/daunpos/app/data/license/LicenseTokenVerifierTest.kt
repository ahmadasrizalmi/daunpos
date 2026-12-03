package com.daunpos.app.data.license

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.math.BigInteger
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.Signature
import java.security.spec.ECGenParameterSpec
import java.util.Base64

class LicenseTokenVerifierTest {

    private val keyPair: KeyPair = KeyPairGenerator.getInstance("EC").apply {
        initialize(ECGenParameterSpec("secp256r1"))
    }.generateKeyPair()

    private fun b64url(bytes: ByteArray) = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)

    /** Meniru worker: tanda tangan WebCrypto berformat raw r||s 64 byte. */
    private fun makeToken(deviceId: String, signer: KeyPair = keyPair): String {
        val payload = JSONObject()
            .put("c", "DPOS-AAAA-BBBB-CCCC").put("d", deviceId).put("p", "LIFETIME")
            .put("n", "Budi").put("iat", 1_000L).put("exp", 2_000L)
        val payloadB64 = b64url(payload.toString().toByteArray())
        val der = Signature.getInstance("SHA256withECDSA").run {
            initSign(signer.private)
            update(payloadB64.toByteArray())
            sign()
        }
        return "$payloadB64.${b64url(derToRaw(der))}"
    }

    private fun derToRaw(der: ByteArray): ByteArray {
        var i = 2
        val rLen = der[i + 1].toInt(); val r = der.copyOfRange(i + 2, i + 2 + rLen); i += 2 + rLen
        val sLen = der[i + 1].toInt(); val s = der.copyOfRange(i + 2, i + 2 + sLen)
        fun fixed(b: ByteArray) = BigInteger(1, b).toByteArray().let { if (it.size > 32) it.copyOfRange(it.size - 32, it.size) else ByteArray(32 - it.size) + it }
        return fixed(r) + fixed(s)
    }

    @Test
    fun acceptsValidTokenForThisDevice() {
        val info = LicenseTokenVerifier.verify(makeToken("a-device1"), "a-device1", keyPair.public)
        assertNotNull(info)
        assertEquals("DPOS-AAAA-BBBB-CCCC", info!!.code)
        assertEquals("Budi", info.holderName)
        assertEquals(2_000L, info.expiresAt)
    }

    @Test
    fun rejectsTokenFromAnotherDevice() {
        assertNull(LicenseTokenVerifier.verify(makeToken("a-device1"), "a-device2", keyPair.public))
    }

    @Test
    fun rejectsTamperedOrForeignSignedToken() {
        val token = makeToken("a-device1")
        val tampered = token.replaceFirst(token.substringBefore('.'), b64url("{\"d\":\"a-device1\",\"exp\":9999999999999}".toByteArray()))
        assertNull(LicenseTokenVerifier.verify(tampered, "a-device1", keyPair.public))

        val other = KeyPairGenerator.getInstance("EC").apply { initialize(ECGenParameterSpec("secp256r1")) }.generateKeyPair()
        assertNull(LicenseTokenVerifier.verify(makeToken("a-device1", other), "a-device1", keyPair.public))
        assertNull(LicenseTokenVerifier.verify("garbage", "a-device1", keyPair.public))
    }

    @Test
    fun embeddedPublicKeyParses() {
        assertNotNull(LicenseTokenVerifier.publicKey())
    }
}
