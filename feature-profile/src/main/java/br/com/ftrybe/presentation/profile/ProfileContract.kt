package br.com.ftrybe.presentation.profile

import br.com.ftrybe.domain.model.UserProfile
import br.com.ftrybe.presentation.base.LoadState
import br.com.ftrybe.presentation.base.UiEvent
import br.com.ftrybe.presentation.base.UiState

data class ProfileUiState(
    val content: LoadState<UserProfile> = LoadState.Loading,
) : UiState

sealed interface ProfileUiEvent : UiEvent {
    data object Retry : ProfileUiEvent
}
