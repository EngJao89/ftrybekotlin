package br.com.ftrybe.data.antifraud

import br.com.ftrybe.core.logging.AppLogger
import br.com.ftrybe.domain.antifraud.AntifraudSignals
import br.com.ftrybe.domain.antifraud.SensitiveAction
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.Response
import okio.Buffer

/**
 * Anexa os sinais antifraude **assinados** às requisições sensíveis (FTR-46).
 *
 * Uma requisição é sensível quando marcada com [sensitiveAction] (ex.: login, pagamento); as demais passam
 * intactas. Os sinais seguem em cabeçalhos [AntifraudHeaders], vinculados à requisição (método, host, path e
 * hash do corpo) e com `nonce` + horário para impedir replay.
 *
 * Princípios:
 * - **A decisão é do servidor.** O interceptor nunca bloqueia nem altera o resultado da chamada.
 * - **Falha aberta no cliente:** se coletar ou assinar falhar, a requisição segue sem os cabeçalhos
 *   (o servidor trata a ausência como sinal de risco). Cabeçalhos com esses nomes vindos de fora são
 *   sempre descartados, para que nada forje sinais.
 */
class AntifraudInterceptor(
    private val collectSignals: suspend () -> AntifraudSignals,
    private val envelopes: AntifraudEnvelopeFactory,
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val action = request.tag(SensitiveAction::class.java) ?: return chain.proceed(request)

        val signed = try {
            // O OkHttp chama os interceptors em threads de rede, então bloquear aqui é seguro.
            runBlocking { envelopes.create(collectSignals(), action, request.binding()) }
        } catch (e: InterruptedException) {
            Thread.currentThread().interrupt()
            null
        } catch (e: Exception) {
            AppLogger.w(TAG, "Sinais antifraude indisponíveis; a requisição segue sem eles", e)
            null
        }

        val builder = request.newBuilder()
            .removeHeader(AntifraudHeaders.SIGNALS)
            .removeHeader(AntifraudHeaders.SIGNATURE)
            .removeHeader(AntifraudHeaders.KEY_ID)
        if (signed != null) {
            builder
                .header(AntifraudHeaders.SIGNALS, signed.payload)
                .header(AntifraudHeaders.SIGNATURE, signed.signature)
                .header(AntifraudHeaders.KEY_ID, signed.keyId)
        }
        return chain.proceed(builder.build())
    }

    private fun Request.binding() = RequestBinding(
        method = method,
        host = url.host,
        path = url.encodedPath,
        bodySha256 = body?.sha256OrNull(),
    )

    private fun RequestBody.sha256OrNull(): String? {
        if (isOneShot() || isDuplex()) return null
        val length = contentLength()
        if (length < 0 || length > MAX_HASHED_BODY_BYTES) return null
        val buffer = Buffer()
        writeTo(buffer)
        return buffer.sha256().hex()
    }

    private companion object {
        const val TAG = "Antifraud"
        const val MAX_HASHED_BODY_BYTES = 1L * 1024 * 1024
    }
}

/** Marca a requisição como sensível: o [AntifraudInterceptor] anexará os sinais assinados. */
fun Request.Builder.sensitiveAction(action: SensitiveAction): Request.Builder =
    tag(SensitiveAction::class.java, action)
