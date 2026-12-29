package br.com.ftrybe.data.antifraud

import br.com.ftrybe.domain.antifraud.ActionVelocity
import br.com.ftrybe.domain.antifraud.AntifraudSignals
import br.com.ftrybe.domain.antifraud.CoarseLocation
import br.com.ftrybe.domain.antifraud.SensitiveAction
import br.com.ftrybe.domain.security.SecurityRisk
import br.com.ftrybe.domain.security.SecuritySignal
import java.security.KeyPairGenerator
import java.security.Signature
import java.util.Base64
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AntifraudEnvelopeFactoryTest {

    private val keyPair = KeyPairGenerator.getInstance("EC").apply { initialize(256) }.generateKeyPair()
    private val signer = EcdsaPayloadSigner { keyPair }
    private val binding = RequestBinding("POST", "api.ftrybe.com.br", "/v1/login", bodySha256 = "abc123")

    private val fullSignals = AntifraudSignals(
        deviceId = "device-1",
        consentGranted = true,
        integrityRisk = SecurityRisk.HIGH,
        integritySignals = setOf(SecuritySignal.ROOT_SU_BINARY, SecuritySignal.EMULATOR),
        rooted = true,
        vpnActive = true,
        location = CoarseLocation(-23.6, -46.6),
        velocity = ActionVelocity(actionsInWindow = 3, windowSeconds = 60, millisSincePreviousAction = 1_200),
        collectedAtMillis = 1_700_000_000_000L,
    )

    private val minimalSignals = fullSignals.copy(
        deviceId = null,
        consentGranted = false,
        vpnActive = null,
        location = null,
        integritySignals = emptySet(),
        integrityRisk = SecurityRisk.NONE,
        rooted = false,
    )

    private fun decode(value: String) = Base64.getUrlDecoder().decode(value)

    private fun payloadOf(signed: SignedSignals): JsonElement =
        Json.parseToJsonElement(decode(signed.payload).decodeToString())

    private fun factory(nonce: () -> String = { "nonce-fixo" }) = AntifraudEnvelopeFactory(signer, nonce)

    @Test
    fun `signature verifies with the public key over the exact payload bytes`() {
        val signed = factory().create(fullSignals, SensitiveAction.LOGIN, binding)

        val verifier = Signature.getInstance("SHA256withECDSA").apply {
            initVerify(keyPair.public)
            update(decode(signed.payload))
        }
        assertTrue(verifier.verify(decode(signed.signature)))
        assertEquals(signer.keyId, signed.keyId)
    }

    @Test
    fun `tampering with the payload invalidates the signature`() {
        val signed = factory().create(fullSignals, SensitiveAction.LOGIN, binding)
        val tampered = decode(signed.payload).decodeToString().replace("\"rooted\":true", "\"rooted\":false")

        val verifier = Signature.getInstance("SHA256withECDSA").apply {
            initVerify(keyPair.public)
            update(tampered.encodeToByteArray())
        }
        assertFalse(verifier.verify(decode(signed.signature)))
    }

    @Test
    fun `payload carries every signal, the action and the request binding`() {
        val payload = payloadOf(factory().create(fullSignals, SensitiveAction.PAYMENT, binding)).jsonObject

        assertEquals(1, payload.getValue("version").jsonPrimitive.int)
        assertEquals("payment", payload.getValue("action").jsonPrimitive.content)
        assertEquals(1_700_000_000_000L, payload.getValue("timestampMillis").jsonPrimitive.long)
        assertEquals("nonce-fixo", payload.getValue("nonce").jsonPrimitive.content)
        assertTrue(payload.getValue("consent").jsonPrimitive.boolean)

        val request = payload.getValue("request").jsonObject
        assertEquals("POST", request.getValue("method").jsonPrimitive.content)
        assertEquals("api.ftrybe.com.br", request.getValue("host").jsonPrimitive.content)
        assertEquals("/v1/login", request.getValue("path").jsonPrimitive.content)
        assertEquals("abc123", request.getValue("bodySha256").jsonPrimitive.content)

        val device = payload.getValue("device").jsonObject
        assertEquals("device-1", device.getValue("id").jsonPrimitive.content)
        assertTrue(device.getValue("rooted").jsonPrimitive.boolean)
        assertEquals("HIGH", device.getValue("integrityRisk").jsonPrimitive.content)
        assertEquals(
            listOf("EMULATOR", "ROOT_SU_BINARY"),
            device.getValue("integritySignals").jsonArray.map { it.jsonPrimitive.content },
        )
        assertTrue(device.getValue("vpn").jsonPrimitive.boolean)

        val location = payload.getValue("location").jsonObject
        assertEquals(-23.6, location.getValue("latitude").jsonPrimitive.content.toDouble(), 0.0)
        assertEquals(-46.6, location.getValue("longitude").jsonPrimitive.content.toDouble(), 0.0)

        val behavior = payload.getValue("behavior").jsonObject
        assertEquals(3, behavior.getValue("actionsInWindow").jsonPrimitive.int)
        assertEquals(60, behavior.getValue("windowSeconds").jsonPrimitive.int)
        assertEquals(1_200L, behavior.getValue("millisSincePreviousAction").jsonPrimitive.long)
    }

    @Test
    fun `without consent the identifying fields are explicitly null`() {
        val payload = payloadOf(factory().create(minimalSignals, SensitiveAction.LOGIN, binding)).jsonObject
        val device = payload.getValue("device").jsonObject

        assertFalse(payload.getValue("consent").jsonPrimitive.boolean)
        assertEquals(JsonNull, device.getValue("id"))
        assertEquals(JsonNull, device.getValue("vpn"))
        assertEquals(JsonNull, payload.getValue("location"))
        // o estado de integridade e o ritmo seguem sendo enviados
        assertEquals("NONE", device.getValue("integrityRisk").jsonPrimitive.content)
        assertEquals(3, payload.getValue("behavior").jsonObject.getValue("actionsInWindow").jsonPrimitive.int)
    }

    @Test
    fun `every envelope gets a fresh nonce by default`() {
        val factory = AntifraudEnvelopeFactory(signer)
        val nonces = List(20) {
            payloadOf(factory.create(fullSignals, SensitiveAction.LOGIN, binding))
                .jsonObject.getValue("nonce").jsonPrimitive.content
        }

        assertEquals(20, nonces.toSet().size)
        assertTrue(nonces.all { it.length >= 20 })
    }

    @Test
    fun `header values are url safe base64 without padding`() {
        val signed = factory().create(fullSignals, SensitiveAction.LOGIN, binding)

        listOf(signed.payload, signed.signature).forEach { value ->
            assertTrue(value.matches(Regex("[A-Za-z0-9_-]+")))
        }
    }

    @Test
    fun `key id identifies the public key`() {
        val other =
            EcdsaPayloadSigner { KeyPairGenerator.getInstance("EC").apply { initialize(256) }.generateKeyPair() }

        assertEquals(16, signer.keyId.length)
        assertNotEquals(signer.keyId, other.keyId)
        assertEquals(keyPair.public.encoded.toList(), signer.publicKey().toList())
    }
}
