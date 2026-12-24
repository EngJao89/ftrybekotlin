package br.com.ftrybe.presentation.base

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Base dos ViewModels (FTR-33): padroniza estado, eventos e efeitos.
 *
 * - **Estado**: [uiState] é sempre um [StateFlow] somente leitura; a mutação fica restrita ao ViewModel
 *   ([setState]) e o estado sobrevive à rotação de tela porque vive no ViewModel.
 * - **Eventos da UI**: entram por [onEvent].
 * - **Efeitos de única execução** (snackbar, navegação): [effects] é um [Channel] bufferizado exposto
 *   como [Flow]. Diferente de um `SharedFlow` sem replay, o Channel guarda o efeito emitido enquanto
 *   não há coletor (por exemplo, durante a recriação da Activity na rotação) e o entrega uma única
 *   vez ao próximo coletor, sem perda nem repetição. Colete na UI com `ObserveEffects`.
 * - **Estado derivado de fluxos frios**: use [stateInWhileSubscribed] e sobrescreva [uiState].
 */
abstract class BaseViewModel<S : UiState, E : UiEvent, F : UiEffect>(
    initialState: S,
) : ViewModel() {

    private val _uiState = MutableStateFlow(initialState)

    /** Estado imutável da tela. Sobrescreva apenas para derivá-lo de fluxos com [stateInWhileSubscribed]. */
    open val uiState: StateFlow<S> = _uiState.asStateFlow()

    private val _effects = Channel<F>(Channel.BUFFERED)
    val effects: Flow<F> = _effects.receiveAsFlow()

    /** Ponto único de entrada para eventos vindos da UI. */
    fun onEvent(event: E) {
        handleEvent(event)
    }

    protected abstract fun handleEvent(event: E)

    protected fun setState(reducer: S.() -> S) {
        _uiState.update { it.reducer() }
    }

    protected fun sendEffect(effect: F) {
        viewModelScope.launch { _effects.send(effect) }
    }

    /**
     * Converte um [Flow] frio em [StateFlow] compartilhado, ativo só enquanto houver coletores e por
     * [STOP_TIMEOUT_MILLIS] ms depois do último. Esse intervalo cobre a recriação da Activity na rotação
     * (o upstream não reinicia) e ainda libera recursos quando o app vai para segundo plano.
     */
    protected fun <T> Flow<T>.stateInWhileSubscribed(initialValue: T): StateFlow<T> =
        stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), initialValue)

    companion object {
        /** Tempo que o upstream continua ativo sem coletores (recomendação para sobreviver à rotação). */
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
