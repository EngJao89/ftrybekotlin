package br.com.ftrybe.presentation.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.flow.Flow

/**
 * Coleta os efeitos de única execução de um ViewModel (`BaseViewModel.effects`) apenas enquanto a tela
 * está, no mínimo, `STARTED`.
 *
 * Fora desse intervalo (tela em segundo plano ou Activity sendo recriada na rotação) não há coletor,
 * então os efeitos ficam no buffer do `Channel` do ViewModel e são entregues, uma única vez, quando a
 * coleta recomeça. O `onEffect` mais recente é sempre usado, sem reiniciar a coleta a cada recomposição.
 */
@Composable
fun <T> ObserveEffects(
    effects: Flow<T>,
    lifecycleOwner: LifecycleOwner = LocalLifecycleOwner.current,
    onEffect: suspend (T) -> Unit,
) {
    val currentOnEffect by rememberUpdatedState(onEffect)
    LaunchedEffect(effects, lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            effects.collect { currentOnEffect(it) }
        }
    }
}
