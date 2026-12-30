package br.com.ftrybe.presentation.mvi

import br.com.ftrybe.presentation.base.UiEffect
import br.com.ftrybe.presentation.base.UiEvent
import br.com.ftrybe.presentation.base.UiState

/** Intenção enviada à store MVI: ação do usuário, ciclo de vida ou resultado assíncrono. */
interface MviIntent : UiEvent

/** Estado imutável da tela na store MVI. */
interface MviState : UiState

/** Efeito de única execução emitido pela store MVI. */
interface MviEffect : UiEffect

/** Resultado puro do reducer: próximo estado e efeitos a emitir. */
data class MviReduction<S : MviState, E : MviEffect>(val state: S, val effects: List<E> = emptyList())
