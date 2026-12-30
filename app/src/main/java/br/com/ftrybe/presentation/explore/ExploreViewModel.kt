package br.com.ftrybe.presentation.explore

import androidx.lifecycle.viewModelScope
import br.com.ftrybe.domain.usecase.GetCategoriesUseCase
import br.com.ftrybe.presentation.base.BaseViewModel
import br.com.ftrybe.presentation.base.LoadState
import br.com.ftrybe.presentation.base.NoUiEffect
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class ExploreViewModel(private val getCategories: GetCategoriesUseCase) :
    BaseViewModel<ExploreUiState, ExploreUiEvent, NoUiEffect>(ExploreUiState()) {

    init {
        load()
    }

    override fun handleEvent(event: ExploreUiEvent) {
        when (event) {
            ExploreUiEvent.Retry -> load()
        }
    }

    private fun load() {
        setState { copy(content = LoadState.Loading) }
        viewModelScope.launch {
            getCategories().first()
                .onSuccess { setState { copy(content = LoadState.Success(it)) } }
                .onFailure { setState { copy(content = LoadState.Error) } }
        }
    }
}
