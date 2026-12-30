package br.com.ftrybe.presentation.mvi

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

/**
 * Store MVI (FTR-27): intenções entram por [process], o [reduce] puro calcula o próximo estado e os
 * efeitos, e o trabalho assíncrono fica em [onIntentProcessed]. As intenções são tratadas em sequência
 * no [viewModelScope], então o cancelamento acompanha o ciclo de vida do ViewModel.
 */
abstract class BaseMviViewModel<I : MviIntent, S : MviState, E : MviEffect>(initialState: S) : ViewModel() {

    private val _uiState = MutableStateFlow(initialState)
    val uiState: StateFlow<S> = _uiState.asStateFlow()

    private val _effects = Channel<E>(Channel.BUFFERED)
    val effects: Flow<E> = _effects.receiveAsFlow()

    private val intents = Channel<I>(Channel.UNLIMITED)

    init {
        viewModelScope.launch {
            intents.receiveAsFlow().collect { intent ->
                val reduction = reduce(_uiState.value, intent)
                _uiState.value = reduction.state
                reduction.effects.forEach { _effects.send(it) }
                onIntentProcessed(intent, reduction.state)
            }
        }
    }

    /** Ponto único de entrada das intenções (UI, ciclo de vida e resultados assíncronos). */
    fun process(intent: I) {
        intents.trySend(intent)
    }

    /** Reducer puro: sem I/O, sem corrotinas. */
    protected abstract fun reduce(state: S, intent: I): MviReduction<S, E>

    /** Dispara cargas ou outros efeitos colaterais depois que o estado já foi reduzido. */
    protected open fun onIntentProcessed(intent: I, state: S) = Unit

    protected fun sendEffect(effect: E) {
        viewModelScope.launch { _effects.send(effect) }
    }
}
