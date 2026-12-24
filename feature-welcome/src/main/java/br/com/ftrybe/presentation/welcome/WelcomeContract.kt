package br.com.ftrybe.presentation.welcome

import br.com.ftrybe.domain.model.WelcomeMessage
import br.com.ftrybe.presentation.base.UiEffect
import br.com.ftrybe.presentation.base.UiEvent
import br.com.ftrybe.presentation.base.UiState

data class WelcomeUiState(
    val isLoading: Boolean = false,
    val message: WelcomeMessage? = null,
    val hasError: Boolean = false,
) : UiState

sealed interface WelcomeUiEvent : UiEvent {
    data object Retry : WelcomeUiEvent
}

sealed interface WelcomeUiEffect : UiEffect {
    data object ShowLoadError : WelcomeUiEffect
}
