package br.com.ftrybe.presentation.profile

import br.com.ftrybe.presentation.base.LoadState
import br.com.ftrybe.presentation.mvi.MviReduction

/** Reducer puro da POC MVI do Perfil: só transforma estado a partir da intenção. */
internal fun reduceProfile(state: ProfileUiState, intent: ProfileIntent): MviReduction<ProfileUiState, ProfileEffect> =
    when (intent) {
        ProfileIntent.ScreenStarted,
        ProfileIntent.Retry,
        -> MviReduction(state.copy(content = LoadState.Loading))

        is ProfileIntent.ProfileLoaded -> MviReduction(state.copy(content = LoadState.Success(intent.profile)))

        ProfileIntent.LoadFailed -> MviReduction(
            state = state.copy(content = LoadState.Error),
            effects = listOf(ProfileEffect.ShowLoadError),
        )
    }
