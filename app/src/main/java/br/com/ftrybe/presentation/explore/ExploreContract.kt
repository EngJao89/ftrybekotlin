package br.com.ftrybe.presentation.explore

import br.com.ftrybe.domain.model.Category
import br.com.ftrybe.presentation.base.LoadState
import br.com.ftrybe.presentation.base.UiEvent
import br.com.ftrybe.presentation.base.UiState

data class ExploreUiState(
    val content: LoadState<List<Category>> = LoadState.Loading,
) : UiState

sealed interface ExploreUiEvent : UiEvent {
    data object Retry : ExploreUiEvent
}
