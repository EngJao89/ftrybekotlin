package br.com.ftrybe.domain.integrity

import br.com.ftrybe.domain.antifraud.SensitiveAction
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.flow.StateFlow

/**
 * Obtém a evidência de integridade de uma operação sensível: nonce do servidor → token da Play Integrity API.
 *
 * Nunca lança (exceto cancelamento): qualquer falha vira [IntegrityEvidence.Unavailable] com o motivo, e o
 * servidor decide o que fazer com ela. Assim um defeito do cliente não bloqueia o usuário sozinho.
 */
class RequestIntegrityEvidenceUseCase(
    private val nonces: IntegrityNonceSource,
    private val tokens: IntegrityTokenProvider,
) {
    suspend operator fun invoke(action: SensitiveAction): IntegrityEvidence {
        if (!nonces.isConfigured || !tokens.isConfigured) {
            return IntegrityEvidence.Unavailable(IntegrityUnavailableReason.NOT_CONFIGURED)
        }
        val nonce = try {
            nonces.newNonce(action).takeIf { NONCE_FORMAT.matches(it) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        } ?: return IntegrityEvidence.Unavailable(IntegrityUnavailableReason.NONCE_UNAVAILABLE)

        return try {
            tokens.requestToken(nonce)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            IntegrityEvidence.Unavailable(IntegrityUnavailableReason.API_ERROR)
        }
    }

    private companion object {
        /** Formato exigido pela Play Integrity API: base64 URL-safe sem quebra, de 16 a 500 caracteres. */
        val NONCE_FORMAT = Regex("^[A-Za-z0-9_-]{16,500}={0,2}$")
    }
}

/** Decisão do servidor para a UI reagir (avisar, limitar ou informar o bloqueio). */
class ObserveIntegrityDecisionUseCase(private val store: IntegrityDecisionStore) {
    operator fun invoke(): StateFlow<IntegrityDecision?> = store.decision
}
