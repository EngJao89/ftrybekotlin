package br.com.ftrybe.data.antifraud

import br.com.ftrybe.domain.antifraud.ActionVelocity
import br.com.ftrybe.domain.antifraud.AntifraudSignals
import br.com.ftrybe.domain.antifraud.SensitiveAction
import br.com.ftrybe.domain.security.SecurityRisk
import java.io.IOException
import java.security.KeyPairGenerator
import java.security.Signature
import java.util.Base64
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.ByteString.Companion.encodeUtf8
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AntifraudInterceptorTest {

    private val keyPair = KeyPairGenerator.getInstance("EC").apply { initialize(256) }.generateKeyPair()
    private val signer = EcdsaPayloadSigner { keyPair }

    private val signals = AntifraudSignals(
        deviceId = "device-1",
        consentGranted = true,
        integrityRisk = SecurityRisk.NONE,
        integritySignals = emptySet(),
        rooted = false,
        vpnActive = false,
        location = null,
        velocity = ActionVelocity(1, 60, null),
        collectedAtMillis = 1_700_000_000_000L,
    )

    private var collectCalls = 0
    private var collect: suspend () -> AntifraudSignals = { signals }
    private var sentRequest: Request? = null
    private var serverResponseCode = 200

    /** O interceptor antifraude seguido de um "servidor" falso que só registra a requisição final. */
    private fun client(): OkHttpClient = OkHttpClient.Builder()
        .addInterceptor(
            AntifraudInterceptor(
                collectSignals = {
                    collectCalls++
                    collect()
                },
                envelopes = AntifraudEnvelopeFactory(signer),
            ),
        )
        .addInterceptor(
            Interceptor { chain ->
                sentRequest = chain.request()
                Response.Builder()
                    .request(chain.request())
                    .protocol(Protocol.HTTP_1_1)
                    .code(serverResponseCode)
                    .message("resposta simulada")
                    .body("".toResponseBody())
                    .build()
            },
        )
        .build()

    private fun loginRequest(sensitive: Boolean = true, configure: Request.Builder.() -> Unit = {}): Request =
        Request.Builder()
            .url("https://api.ftrybe.com.br/v1/login?next=home")
            .post("""{"user":"a"}""".toRequestBody())
            .apply { if (sensitive) sensitiveAction(SensitiveAction.LOGIN) }
            .apply(configure)
            .build()

    private fun decode(value: String) = Base64.getUrlDecoder().decode(value)

    @Test
    fun `sensitive requests carry the signals, the signature and the key id`() {
        client().newCall(loginRequest()).execute().close()

        val request = sentRequest!!
        val payload = request.header(AntifraudHeaders.SIGNALS)
        val signature = request.header(AntifraudHeaders.SIGNATURE)
        assertNotNull(payload)
        assertNotNull(signature)
        assertEquals(signer.keyId, request.header(AntifraudHeaders.KEY_ID))
        assertEquals(1, collectCalls)

        val verifier = Signature.getInstance("SHA256withECDSA").apply {
            initVerify(keyPair.public)
            update(decode(payload!!))
        }
        assertTrue(verifier.verify(decode(signature!!)))
    }

    @Test
    fun `signals are bound to the request method, host, path and body`() {
        client().newCall(loginRequest()).execute().close()

        val payload = Json.parseToJsonElement(
            decode(sentRequest!!.header(AntifraudHeaders.SIGNALS)!!).decodeToString(),
        ).jsonObject
        val binding = payload.getValue("request").jsonObject
        assertEquals("login", payload.getValue("action").jsonPrimitive.content)
        assertEquals("POST", binding.getValue("method").jsonPrimitive.content)
        assertEquals("api.ftrybe.com.br", binding.getValue("host").jsonPrimitive.content)
        assertEquals("/v1/login", binding.getValue("path").jsonPrimitive.content)
        assertEquals(
            """{"user":"a"}""".encodeUtf8().sha256().hex(),
            binding.getValue("bodySha256").jsonPrimitive.content,
        )
    }

    @Test
    fun `requests that are not sensitive pass through untouched`() {
        client().newCall(loginRequest(sensitive = false)).execute().close()

        val request = sentRequest!!
        assertNull(request.header(AntifraudHeaders.SIGNALS))
        assertNull(request.header(AntifraudHeaders.SIGNATURE))
        assertNull(request.header(AntifraudHeaders.KEY_ID))
        assertEquals(0, collectCalls)
    }

    @Test
    fun `each sensitive request gets its own nonce`() {
        val client = client()
        val nonces = List(2) {
            client.newCall(loginRequest()).execute().close()
            Json.parseToJsonElement(decode(sentRequest!!.header(AntifraudHeaders.SIGNALS)!!).decodeToString())
                .jsonObject.getValue("nonce").jsonPrimitive.content
        }

        assertEquals(2, nonces.toSet().size)
    }

    @Test
    fun `failure collecting signals does not break the request, which goes without them`() {
        collect = { throw IllegalStateException("falha simulada") }

        val response = client().newCall(loginRequest()).execute()

        assertEquals(200, response.code)
        assertNull(sentRequest!!.header(AntifraudHeaders.SIGNALS))
        assertNull(sentRequest!!.header(AntifraudHeaders.SIGNATURE))
    }

    @Test
    fun `forged antifraud headers are always discarded`() {
        collect = { throw IllegalStateException("falha simulada") }

        client().newCall(
            loginRequest {
                header(AntifraudHeaders.SIGNALS, "forjado")
                header(AntifraudHeaders.SIGNATURE, "forjado")
                header(AntifraudHeaders.KEY_ID, "forjado")
            },
        ).execute().close()

        assertNull(sentRequest!!.header(AntifraudHeaders.SIGNALS))
        assertNull(sentRequest!!.header(AntifraudHeaders.SIGNATURE))
        assertNull(sentRequest!!.header(AntifraudHeaders.KEY_ID))
    }

    @Test
    fun `forged headers are replaced by the real ones when signing works`() {
        client().newCall(
            loginRequest { header(AntifraudHeaders.SIGNALS, "forjado") },
        ).execute().close()

        assertTrue(sentRequest!!.header(AntifraudHeaders.SIGNALS) != "forjado")
        assertEquals(1, sentRequest!!.headers(AntifraudHeaders.SIGNALS).size)
    }

    @Test
    fun `the server decision is never altered by the client`() {
        serverResponseCode = 403

        val response = client().newCall(loginRequest()).execute()

        assertEquals(403, response.code)
    }

    @Test
    fun `network errors still propagate to the caller`() {
        val failing = OkHttpClient.Builder()
            .addInterceptor(AntifraudInterceptor({ signals }, AntifraudEnvelopeFactory(signer)))
            .addInterceptor(Interceptor { throw IOException("sem rede") })
            .build()

        try {
            failing.newCall(loginRequest()).execute()
            throw AssertionError("esperava IOException")
        } catch (e: IOException) {
            assertEquals("sem rede", e.message)
        }
    }
}
