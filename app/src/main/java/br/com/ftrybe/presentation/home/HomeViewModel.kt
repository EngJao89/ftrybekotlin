package br.com.ftrybe.presentation.home

import androidx.lifecycle.viewModelScope
import br.com.ftrybe.domain.usecase.GetHighlightsUseCase
import br.com.ftrybe.presentation.base.BaseViewModel
import br.com.ftrybe.presentation.base.LoadState
import br.com.ftrybe.presentation.base.NoUiEffect
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class HomeViewModel(private val getHighlights: GetHighlightsUseCase) :
    BaseViewModel<HomeUiState, HomeUiEvent, NoUiEffect>(HomeUiState()) {

    init {
        load()
    }

    override fun handleEvent(event: HomeUiEvent) {
        when (event) {
            HomeUiEvent.Retry -> load()
        }
    }

    private fun load() {
        setState { copy(content = LoadState.Loading) }
        viewModelScope.launch {
            getHighlights().first()
                .onSuccess { setState { copy(content = LoadState.Success(it)) } }
                .onFailure { setState { copy(content = LoadState.Error) } }
        }
    }
}
