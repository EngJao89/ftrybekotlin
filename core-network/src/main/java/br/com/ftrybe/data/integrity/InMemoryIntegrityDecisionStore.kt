package br.com.ftrybe.data.integrity

import br.com.ftrybe.domain.integrity.IntegrityDecision
import br.com.ftrybe.domain.integrity.IntegrityDecisionStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Guarda só em memória a última decisão do servidor: ela vale para a sessão e é recalculada pelo backend a
 * cada operação sensível. Não persistir: uma decisão antiga não pode liberar nem bloquear o usuário depois.
 */
class InMemoryIntegrityDecisionStore : IntegrityDecisionStore {
    private val state = MutableStateFlow<IntegrityDecision?>(null)

    override val decision: StateFlow<IntegrityDecision?> = state.asStateFlow()

    override fun update(decision: IntegrityDecision) {
        state.value = decision
    }
}
