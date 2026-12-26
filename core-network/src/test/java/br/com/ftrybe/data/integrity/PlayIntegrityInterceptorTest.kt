package br.com.ftrybe.data.integrity

import br.com.ftrybe.data.antifraud.sensitiveAction
import br.com.ftrybe.domain.antifraud.SensitiveAction
import br.com.ftrybe.domain.integrity.IntegrityDecision
import br.com.ftrybe.domain.integrity.IntegrityEvidence
import br.com.ftrybe.domain.integrity.IntegrityUnavailableReason
import java.io.IOException
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PlayIntegrityInterceptorTest {

    private val decisions = InMemoryIntegrityDecisionStore()
    private val requestedActions = mutableListOf<SensitiveAction>()
    private var evidence: suspend (SensitiveAction) -> IntegrityEvidence = { IntegrityEvidence.Token("token-opaco") }
    private var sentRequest: Request? = null
    private var serverResponseCode = 200
    private var serverDecision: String? = null

    /** O interceptor seguido de um "servidor" falso que registra a requisição e devolve a decisão configurada. */
    private fun client(): OkHttpClient = OkHttpClient.Builder()
        .addInterceptor(
            PlayIntegrityInterceptor(
                requestEvidence = { action ->
                    requestedActions += action
                    evidence(action)
                },
                decisions = decisions,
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
                    .apply { serverDecision?.let { header(IntegrityHeaders.DECISION, it) } }
                    .body("".toResponseBody())
                    .build()
            },
        )
        .build()

    private fun paymentRequest(sensitive: Boolean = true, configure: Request.Builder.() -> Unit = {}): Request =
        Request.Builder()
            .url("https://api.ftrybe.com.br/v1/payments")
            .post("""{"amount":10}""".toRequestBody())
            .apply { if (sensitive) sensitiveAction(SensitiveAction.PAYMENT) }
            .apply(configure)
            .build()

    @Test
    fun `sensitive requests carry the opaque token for their action`() {
        client().newCall(paymentRequest()).execute().close()

        assertEquals("token-opaco", sentRequest!!.header(IntegrityHeaders.TOKEN))
        assertNull(sentRequest!!.header(IntegrityHeaders.ERROR))
        assertEquals(listOf(SensitiveAction.PAYMENT), requestedActions)
    }

    @Test
    fun `requests that are not sensitive pass through untouched`() {
        client().newCall(paymentRequest(sensitive = false)).execute().close()

        assertNull(sentRequest!!.header(IntegrityHeaders.TOKEN))
        assertNull(sentRequest!!.header(IntegrityHeaders.ERROR))
        assertEquals(emptyList<SensitiveAction>(), requestedActions)
    }

    @Test
    fun `without a token the request goes on with the reason for the server to decide`() {
        evidence = { IntegrityEvidence.Unavailable(IntegrityUnavailableReason.PLAY_SERVICES_UNAVAILABLE) }

        val response = client().newCall(paymentRequest()).execute()

        assertEquals(200, response.code)
        assertNull(sentRequest!!.header(IntegrityHeaders.TOKEN))
        assertEquals("play_services_unavailable", sentRequest!!.header(IntegrityHeaders.ERROR))
    }

    @Test
    fun `unexpected failures fail open with api_error`() {
        evidence = { throw IllegalStateException("falha simulada") }

        val response = client().newCall(paymentRequest()).execute()

        assertEquals(200, response.code)
        assertEquals("api_error", sentRequest!!.header(IntegrityHeaders.ERROR))
    }

    @Test
    fun `forged integrity headers are always discarded`() {
        evidence = { IntegrityEvidence.Unavailable(IntegrityUnavailableReason.NETWORK_ERROR) }

        client().newCall(
            paymentRequest {
                header(IntegrityHeaders.TOKEN, "forjado")
                header(IntegrityHeaders.DECISION, "allow")
            },
        ).execute().close()

        assertNull(sentRequest!!.header(IntegrityHeaders.TOKEN))
        assertNull(sentRequest!!.header(IntegrityHeaders.DECISION))
        assertEquals(listOf("network_error"), sentRequest!!.headers(IntegrityHeaders.ERROR))
    }

    @Test
    fun `the server decision is stored for the ui and the response is never altered`() {
        serverResponseCode = 403
        serverDecision = "block"

        val response = client().newCall(paymentRequest()).execute()

        assertEquals(403, response.code)
        assertEquals("block", response.header(IntegrityHeaders.DECISION))
        assertEquals(IntegrityDecision.BLOCK, decisions.decision.value)
    }

    @Test
    fun `responses without a known decision keep the previous one`() {
        decisions.update(IntegrityDecision.ALERT)

        serverDecision = null
        client().newCall(paymentRequest()).execute().close()
        serverDecision = "desconhecida"
        client().newCall(paymentRequest()).execute().close()

        assertEquals(IntegrityDecision.ALERT, decisions.decision.value)
    }

    @Test
    fun `decisions on requests that are not sensitive are ignored`() {
        serverDecision = "block"

        client().newCall(paymentRequest(sensitive = false)).execute().close()

        assertNull(decisions.decision.value)
    }

    @Test
    fun `network errors still propagate to the caller`() {
        val failing = OkHttpClient.Builder()
            .addInterceptor(PlayIntegrityInterceptor({ IntegrityEvidence.Token("t") }, decisions))
            .addInterceptor(Interceptor { throw IOException("sem rede") })
            .build()

        try {
            failing.newCall(paymentRequest()).execute()
            throw AssertionError("esperava IOException")
        } catch (e: IOException) {
            assertEquals("sem rede", e.message)
        }
    }
}
