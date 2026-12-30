package br.com.ftrybe.presentation.profile

import androidx.lifecycle.viewModelScope
import br.com.ftrybe.domain.usecase.GetProfileUseCase
import br.com.ftrybe.presentation.mvi.BaseMviViewModel
import br.com.ftrybe.presentation.mvi.MviReduction
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * POC MVI (FTR-27) da tela de Perfil: intenções entram em [process], o reducer puro atualiza o estado
 * e a carga assíncrona devolve [ProfileIntent.ProfileLoaded] ou [ProfileIntent.LoadFailed].
 */
class ProfileViewModel(private val getProfile: GetProfileUseCase) :
    BaseMviViewModel<ProfileIntent, ProfileUiState, ProfileEffect>(ProfileUiState()) {

    init {
        process(ProfileIntent.ScreenStarted)
    }

    override fun reduce(state: ProfileUiState, intent: ProfileIntent): MviReduction<ProfileUiState, ProfileEffect> =
        reduceProfile(state, intent)

    override fun onIntentProcessed(intent: ProfileIntent, state: ProfileUiState) {
        when (intent) {
            ProfileIntent.ScreenStarted,
            ProfileIntent.Retry,
            -> load()
            is ProfileIntent.ProfileLoaded,
            ProfileIntent.LoadFailed,
            -> Unit
        }
    }

    private fun load() {
        viewModelScope.launch {
            getProfile().first()
                .onSuccess { process(ProfileIntent.ProfileLoaded(it)) }
                .onFailure { process(ProfileIntent.LoadFailed) }
        }
    }
}
