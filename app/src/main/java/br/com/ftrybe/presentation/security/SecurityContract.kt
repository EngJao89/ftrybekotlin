package br.com.ftrybe.presentation.security

import br.com.ftrybe.domain.integrity.IntegrityDecision
import br.com.ftrybe.domain.security.DeviceIntegrityReport
import br.com.ftrybe.domain.security.SecurityRisk
import br.com.ftrybe.presentation.base.UiEvent
import br.com.ftrybe.presentation.base.UiState

data class SecurityUiState(
    val report: DeviceIntegrityReport = DeviceIntegrityReport.Clean,
    val warningDismissed: Boolean = false,
    val integrityDecision: IntegrityDecision? = null,
    val dismissedIntegrityDecision: IntegrityDecision? = null,
) : UiState {
    /**
     * O aviso é informativo e dispensável: só aparece com risco alto, ou seja, quando vários sinais
     * se somam. Um sinal isolado nunca bloqueia nem alerta o usuário.
     */
    val showWarning: Boolean
        get() = report.risk == SecurityRisk.HIGH && !warningDismissed

    /**
     * Aviso da decisão do **servidor** após validar a Play Integrity API (FTR-44). Dispensar vale só para a
     * decisão vista: se o servidor endurecer (ex.: `alert` → `block`), o aviso volta. O aviso local de risco
     * alto tem prioridade para nunca empilhar dois diálogos.
     */
    val integrityNotice: IntegrityDecision?
        get() = integrityDecision
            ?.takeIf { it.notifiesUser && it != dismissedIntegrityDecision && !showWarning }
}

sealed interface SecurityUiEvent : UiEvent {
    data object DismissWarning : SecurityUiEvent
    data object DismissIntegrityNotice : SecurityUiEvent
}
