package br.com.ftrybe.presentation.profile

import androidx.lifecycle.viewModelScope
import br.com.ftrybe.domain.usecase.GetProfileUseCase
import br.com.ftrybe.presentation.base.BaseViewModel
import br.com.ftrybe.presentation.base.LoadState
import br.com.ftrybe.presentation.base.NoUiEffect
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class ProfileViewModel(private val getProfile: GetProfileUseCase) :
    BaseViewModel<ProfileUiState, ProfileUiEvent, NoUiEffect>(ProfileUiState()) {

    init {
        load()
    }

    override fun handleEvent(event: ProfileUiEvent) {
        when (event) {
            ProfileUiEvent.Retry -> load()
        }
    }

    private fun load() {
        setState { copy(content = LoadState.Loading) }
        viewModelScope.launch {
            getProfile().first()
                .onSuccess { setState { copy(content = LoadState.Success(it)) } }
                .onFailure { setState { copy(content = LoadState.Error) } }
        }
    }
}
