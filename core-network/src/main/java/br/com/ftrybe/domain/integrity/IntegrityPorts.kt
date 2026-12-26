package br.com.ftrybe.domain.integrity

import br.com.ftrybe.domain.antifraud.SensitiveAction
import kotlinx.coroutines.flow.StateFlow

/** Busca no **servidor** um nonce de uso único, vinculado à operação sensível (anti-replay). */
interface IntegrityNonceSource {
    val isConfigured: Boolean

    /** Lança exceção se o servidor não responder com um nonce. */
    suspend fun newNonce(action: SensitiveAction): String
}

/** Pede à Play Integrity API um token que embute o [nonce] recebido do servidor. */
interface IntegrityTokenProvider {
    val isConfigured: Boolean

    suspend fun requestToken(nonce: String): IntegrityEvidence
}

/** Última decisão de integridade informada pelo servidor nesta sessão (em memória). */
interface IntegrityDecisionStore {
    val decision: StateFlow<IntegrityDecision?>

    fun update(decision: IntegrityDecision)
}
