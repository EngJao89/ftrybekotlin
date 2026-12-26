package br.com.ftrybe.data.integrity

import br.com.ftrybe.domain.antifraud.SensitiveAction
import br.com.ftrybe.domain.integrity.IntegrityNonceSource
import java.io.IOException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.HttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

/**
 * Pede ao backend um nonce de uso único para a operação sensível (FTR-44).
 *
 * Contrato: `POST {endpoint}` com `{"action":"login"}` → `200 {"nonce":"<base64url>"}`. O servidor guarda o
 * nonce com validade curta e o consome ao validar o token, então o mesmo token não pode ser reutilizado.
 * O nonce **nunca** é gerado no aparelho.
 */
class HttpIntegrityNonceSource(
    private val client: OkHttpClient,
    private val endpoint: HttpUrl?,
    private val dispatcher: CoroutineDispatcher,
) : IntegrityNonceSource {

    override val isConfigured: Boolean get() = endpoint != null

    override suspend fun newNonce(action: SensitiveAction): String = withContext(dispatcher) {
        val url = endpoint ?: throw IllegalStateException("Endpoint do nonce não configurado")
        val request = Request.Builder()
            .url(url)
            .post(json.encodeToString(NonceRequest(action.wireName)).toRequestBody(JSON_MEDIA_TYPE))
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw IOException("Nonce recusado pelo servidor: HTTP ${response.code}")
            val body = response.body?.string() ?: throw IOException("Resposta do nonce sem corpo")
            json.decodeFromString<NonceResponse>(body).nonce
        }
    }

    @Serializable
    private data class NonceRequest(val action: String)

    @Serializable
    private data class NonceResponse(val nonce: String)

    private companion object {
        val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
        val json = Json { ignoreUnknownKeys = true }
    }
}
