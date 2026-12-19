package br.com.ftrybe.presentation.security

import br.com.ftrybe.domain.security.DeviceIntegrityReport
import br.com.ftrybe.domain.security.SecurityRisk
import br.com.ftrybe.presentation.base.UiEvent
import br.com.ftrybe.presentation.base.UiState

data class SecurityUiState(
    val report: DeviceIntegrityReport = DeviceIntegrityReport.Clean,
    val warningDismissed: Boolean = false,
) : UiState {
    /**
     * O aviso é informativo e dispensável: só aparece com risco alto, ou seja, quando vários sinais
     * se somam. Um sinal isolado nunca bloqueia nem alerta o usuário.
     */
    val showWarning: Boolean
        get() = report.risk == SecurityRisk.HIGH && !warningDismissed
}

sealed interface SecurityUiEvent : UiEvent {
    data object DismissWarning : SecurityUiEvent
}
