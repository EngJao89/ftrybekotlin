package br.com.ftrybe.presentation.welcome

import androidx.lifecycle.viewModelScope
import br.com.ftrybe.domain.usecase.GetWelcomeMessageUseCase
import br.com.ftrybe.presentation.base.BaseViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class WelcomeViewModel(private val getWelcomeMessage: GetWelcomeMessageUseCase) :
    BaseViewModel<WelcomeUiState, WelcomeUiEvent, WelcomeUiEffect>(WelcomeUiState()) {

    init {
        load()
    }

    override fun handleEvent(event: WelcomeUiEvent) {
        when (event) {
            WelcomeUiEvent.Retry -> load()
        }
    }

    private fun load() {
        setState { copy(isLoading = true, hasError = false) }
        viewModelScope.launch {
            getWelcomeMessage().first()
                .onSuccess { message ->
                    setState { copy(isLoading = false, message = message) }
                }
                .onFailure {
                    setState { copy(isLoading = false, hasError = true) }
                    sendEffect(WelcomeUiEffect.ShowLoadError)
                }
        }
    }
}
