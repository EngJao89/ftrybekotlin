package br.com.ftrybe.presentation.profile

import br.com.ftrybe.domain.model.UserProfile
import br.com.ftrybe.presentation.base.LoadState
import br.com.ftrybe.presentation.base.UiEvent
import br.com.ftrybe.presentation.mvi.MviEffect
import br.com.ftrybe.presentation.mvi.MviIntent
import br.com.ftrybe.presentation.mvi.MviState

data class ProfileUiState(val content: LoadState<UserProfile> = LoadState.Loading) : MviState

/** Eventos da UI; a store traduz cada um para uma [ProfileIntent]. */
sealed interface ProfileUiEvent : UiEvent {
    data object Retry : ProfileUiEvent
}

/** Intenções da store: ciclo de vida, ação do usuário e resultado da carga. */
sealed interface ProfileIntent : MviIntent {
    data object ScreenStarted : ProfileIntent
    data object Retry : ProfileIntent
    data class ProfileLoaded(val profile: UserProfile) : ProfileIntent
    data object LoadFailed : ProfileIntent
}

sealed interface ProfileEffect : MviEffect {
    data object ShowLoadError : ProfileEffect
}
