package br.com.ftrybe.presentation.security

import br.com.ftrybe.core.logging.AppLogger
import br.com.ftrybe.domain.security.EvaluateDeviceIntegrityUseCase
import br.com.ftrybe.presentation.base.BaseViewModel
import br.com.ftrybe.presentation.base.NoUiEffect
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow

class SecurityViewModel(
    private val evaluateDeviceIntegrity: EvaluateDeviceIntegrityUseCase,
) : BaseViewModel<SecurityUiState, SecurityUiEvent, NoUiEffect>(SecurityUiState()) {

    private val warningDismissed = MutableStateFlow(false)

    /**
     * Estado derivado de um fluxo frio: a avaliação roda quando a UI começa a coletar e é compartilhada
     * entre coletores. Sobrevive à rotação (o upstream só para 5s depois do último coletor) e é
     * reavaliada se o app voltar de um segundo plano mais longo. A dispensa do aviso fica fora do fluxo
     * de avaliação, então é preservada nesse caso.
     */
    override val uiState: StateFlow<SecurityUiState> = combine(
        flow {
            val report = evaluateDeviceIntegrity()
            AppLogger.i(TAG, "Device integrity: risk=${report.risk} signals=${report.signals}")
            emit(report)
        },
        warningDismissed,
    ) { report, dismissed ->
        SecurityUiState(report = report, warningDismissed = dismissed)
    }.stateInWhileSubscribed(SecurityUiState())

    override fun handleEvent(event: SecurityUiEvent) {
        when (event) {
            SecurityUiEvent.DismissWarning -> warningDismissed.value = true
        }
    }

    private companion object {
        const val TAG = "Security"
    }
}
