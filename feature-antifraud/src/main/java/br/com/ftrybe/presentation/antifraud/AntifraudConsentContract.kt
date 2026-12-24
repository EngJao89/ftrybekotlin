package br.com.ftrybe.presentation.antifraud

import br.com.ftrybe.domain.antifraud.ConsentStatus
import br.com.ftrybe.presentation.base.UiEvent
import br.com.ftrybe.presentation.base.UiState

/** [status] é `null` até o consentimento salvo ser lido; nesse intervalo nada é exibido. */
data class AntifraudConsentUiState(val status: ConsentStatus? = null) : UiState {
    /** O pedido aparece uma única vez: some assim que o usuário decide (aceitando ou recusando). */
    val showPrompt: Boolean get() = status == ConsentStatus.UNDECIDED
}

sealed interface AntifraudConsentUiEvent : UiEvent {
    data object Grant : AntifraudConsentUiEvent

    /** Recusa ou revoga: ambos apagam o identificador do aparelho (ver `SetAntifraudConsentUseCase`). */
    data object Deny : AntifraudConsentUiEvent
}
