package br.com.ftrybe.presentation.home

import br.com.ftrybe.domain.model.Highlight
import br.com.ftrybe.presentation.base.LoadState
import br.com.ftrybe.presentation.base.UiEvent
import br.com.ftrybe.presentation.base.UiState

data class HomeUiState(
    val content: LoadState<List<Highlight>> = LoadState.Loading,
) : UiState

sealed interface HomeUiEvent : UiEvent {
    data object Retry : HomeUiEvent
}
