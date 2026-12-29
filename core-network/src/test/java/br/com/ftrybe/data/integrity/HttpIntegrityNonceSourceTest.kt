package br.com.ftrybe.data.integrity

import br.com.ftrybe.domain.antifraud.SensitiveAction
import java.io.IOException
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HttpIntegrityNonceSourceTest {

    private val endpoint = "https://api.ftrybe.com.br/v1/integrity/nonce".toHttpUrl()
    private var sentRequest: Request? = null
    private var responseCode = 200
    private val serverNonce = "nonce-de-teste-do-servidor"
    private var responseBody = """{"nonce":"$serverNonce","expiresIn":60}"""

    private val client = OkHttpClient.Builder()
        .addInterceptor(
            Interceptor { chain ->
                sentRequest = chain.request()
                Response.Builder()
                    .request(chain.request())
                    .protocol(Protocol.HTTP_1_1)
                    .code(responseCode)
                    .message("resposta simulada")
                    .body(responseBody.toResponseBody())
                    .build()
            },
        )
        .build()

    @Test
    fun `posts the action and returns the nonce issued by the server`() = runTest {
        val source = HttpIntegrityNonceSource(client, endpoint, StandardTestDispatcher(testScheduler))

        val nonce = source.newNonce(SensitiveAction.PASSWORD_RESET)

        assertEquals(serverNonce, nonce)
        val request = sentRequest!!
        assertEquals("POST", request.method)
        assertEquals(endpoint, request.url)
        val body = Buffer().also { request.body!!.writeTo(it) }.readUtf8()
        assertEquals(
            "password_reset",
            Json.parseToJsonElement(body).jsonObject.getValue("action").jsonPrimitive.content,
        )
    }

    @Test(expected = IOException::class)
    fun `an error status from the server is a failure`() = runTest {
        responseCode = 503
        HttpIntegrityNonceSource(
            client,
            endpoint,
            StandardTestDispatcher(testScheduler),
        ).newNonce(SensitiveAction.LOGIN)
    }

    @Test(expected = Exception::class)
    fun `a response without nonce is a failure`() = runTest {
        responseBody = """{"erro":"x"}"""
        HttpIntegrityNonceSource(
            client,
            endpoint,
            StandardTestDispatcher(testScheduler),
        ).newNonce(SensitiveAction.LOGIN)
    }

    @Test
    fun `is only configured with an endpoint`() {
        assertTrue(HttpIntegrityNonceSource(client, endpoint, StandardTestDispatcher()).isConfigured)
        assertFalse(HttpIntegrityNonceSource(client, null, StandardTestDispatcher()).isConfigured)
    }

    @Test
    fun `config is enabled only with a cloud project number and an https endpoint`() {
        assertTrue(PlayIntegrityConfig(123456789L, " https://api.ftrybe.com.br/nonce ").isEnabled)
        assertFalse(PlayIntegrityConfig(0, "https://api.ftrybe.com.br/nonce").isEnabled)
        assertFalse(PlayIntegrityConfig(123456789L, "").isEnabled)
        assertFalse(PlayIntegrityConfig(123456789L, "não é url").isEnabled)
        assertFalse(PlayIntegrityConfig.DISABLED.isEnabled)
    }
}
