package br.com.ftrybe.presentation.security

import br.com.ftrybe.core.logging.AppLogger
import br.com.ftrybe.domain.integrity.IntegrityDecision
import br.com.ftrybe.domain.integrity.ObserveIntegrityDecisionUseCase
import br.com.ftrybe.domain.security.EvaluateDeviceIntegrityUseCase
import br.com.ftrybe.presentation.base.BaseViewModel
import br.com.ftrybe.presentation.base.NoUiEffect
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow

class SecurityViewModel(
    private val evaluateDeviceIntegrity: EvaluateDeviceIntegrityUseCase,
    private val observeIntegrityDecision: ObserveIntegrityDecisionUseCase,
) : BaseViewModel<SecurityUiState, SecurityUiEvent, NoUiEffect>(SecurityUiState()) {

    private val warningDismissed = MutableStateFlow(false)
    private val dismissedIntegrityDecision = MutableStateFlow<IntegrityDecision?>(null)

    /**
     * Estado derivado de um fluxo frio: a avaliação roda quando a UI começa a coletar e é compartilhada
     * entre coletores. Sobrevive à rotação (o upstream só para 5s depois do último coletor) e é
     * reavaliada se o app voltar de um segundo plano mais longo. A dispensa do aviso fica fora do fluxo
     * de avaliação, então é preservada nesse caso. A decisão de integridade vem do servidor (FTR-44).
     */
    override val uiState: StateFlow<SecurityUiState> = combine(
        flow {
            val report = evaluateDeviceIntegrity()
            AppLogger.i(TAG, "Device integrity: risk=${report.risk} signals=${report.signals}")
            emit(report)
        },
        warningDismissed,
        observeIntegrityDecision(),
        dismissedIntegrityDecision,
    ) { report, dismissed, decision, dismissedDecision ->
        SecurityUiState(
            report = report,
            warningDismissed = dismissed,
            integrityDecision = decision,
            dismissedIntegrityDecision = dismissedDecision,
        )
    }.stateInWhileSubscribed(SecurityUiState())

    override fun handleEvent(event: SecurityUiEvent) {
        when (event) {
            SecurityUiEvent.DismissWarning -> warningDismissed.value = true
            SecurityUiEvent.DismissIntegrityNotice ->
                dismissedIntegrityDecision.value = observeIntegrityDecision().value
        }
    }

    private companion object {
        const val TAG = "Security"
    }
}
