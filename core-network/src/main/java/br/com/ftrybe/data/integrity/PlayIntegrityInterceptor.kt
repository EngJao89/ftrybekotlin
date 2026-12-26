package br.com.ftrybe.data.integrity

import br.com.ftrybe.core.logging.AppLogger
import br.com.ftrybe.domain.antifraud.SensitiveAction
import br.com.ftrybe.domain.integrity.IntegrityDecision
import br.com.ftrybe.domain.integrity.IntegrityDecisionStore
import br.com.ftrybe.domain.integrity.IntegrityEvidence
import br.com.ftrybe.domain.integrity.IntegrityUnavailableReason
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.Response

/**
 * Anexa a atestação da Play Integrity API às requisições sensíveis (FTR-44).
 *
 * Só age em requisições marcadas com `sensitiveAction(...)`. Para cada uma pede um nonce ao servidor, obtém
 * o token e o envia em [IntegrityHeaders.TOKEN] (ou o motivo da falha em [IntegrityHeaders.ERROR]).
 *
 * Princípios:
 * - **Token validado no servidor, nunca no cliente.** O interceptor não lê o veredito nem bloqueia nada.
 * - **A decisão é do servidor** e volta em [IntegrityHeaders.DECISION]; ela só é repassada ao
 *   [IntegrityDecisionStore] para a UI avisar o usuário. A resposta nunca é alterada.
 * - **Falha aberta no cliente:** sem token, a requisição segue com o motivo e o servidor aplica a política de
 *   falhas. Cabeçalhos com esses nomes vindos de fora são sempre descartados.
 */
class PlayIntegrityInterceptor(
    private val requestEvidence: suspend (SensitiveAction) -> IntegrityEvidence,
    private val decisions: IntegrityDecisionStore,
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val action = request.tag(SensitiveAction::class.java) ?: return chain.proceed(request)

        val evidence = try {
            // O OkHttp chama os interceptors em threads de rede, então bloquear aqui é seguro.
            runBlocking { requestEvidence(action) }
        } catch (e: InterruptedException) {
            Thread.currentThread().interrupt()
            IntegrityEvidence.Unavailable(IntegrityUnavailableReason.API_ERROR)
        } catch (e: Exception) {
            AppLogger.w(TAG, "Atestação indisponível; a requisição segue com o motivo", e)
            IntegrityEvidence.Unavailable(IntegrityUnavailableReason.API_ERROR)
        }

        val builder = request.newBuilder()
        IntegrityHeaders.requestHeaders.forEach(builder::removeHeader)
        when (evidence) {
            is IntegrityEvidence.Token -> builder.header(IntegrityHeaders.TOKEN, evidence.value)
            is IntegrityEvidence.Unavailable -> builder.header(IntegrityHeaders.ERROR, evidence.reason.wireName)
        }

        val response = chain.proceed(builder.build())
        IntegrityDecision.fromWireName(response.header(IntegrityHeaders.DECISION))?.let(decisions::update)
        return response
    }

    private companion object {
        const val TAG = "PlayIntegrity"
    }
}
