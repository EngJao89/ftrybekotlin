package br.com.ftrybe.presentation.base

import app.cash.turbine.test
import br.com.ftrybe.testing.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test

/**
 * Contrato de estado e efeitos do [BaseViewModel] (FTR-33): `StateFlow` imutável para estado e `Channel`
 * para efeitos de única execução, sem perda de eventos quando a UI é recriada (rotação de tela).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class BaseViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private data class CounterState(val count: Int = 0) : UiState

    private sealed interface CounterEvent : UiEvent {
        data object Increment : CounterEvent
        data object Notify : CounterEvent
    }

    private data class Toast(val id: Int) : UiEffect

    private class CounterViewModel : BaseViewModel<CounterState, CounterEvent, Toast>(CounterState()) {
        private var nextId = 0

        override fun handleEvent(event: CounterEvent) {
            when (event) {
                CounterEvent.Increment -> setState { copy(count = count + 1) }
                CounterEvent.Notify -> sendEffect(Toast(nextId++))
            }
        }
    }

    @Test
    fun `ui state is exposed as a read-only StateFlow`() {
        val state = CounterViewModel().uiState

        assertFalse("uiState não pode expor o MutableStateFlow", state is MutableStateFlow<*>)
        assertEquals(CounterState(), state.value)
    }

    @Test
    fun `state updates are emitted as new immutable values`() = runTest {
        val vm = CounterViewModel()

        vm.uiState.test {
            assertEquals(CounterState(0), awaitItem())
            vm.onEvent(CounterEvent.Increment)
            assertEquals(CounterState(1), awaitItem())
            vm.onEvent(CounterEvent.Increment)
            assertEquals(CounterState(2), awaitItem())
        }
    }

    @Test
    fun `a new collector gets the current state (rotation keeps the state)`() = runTest {
        val vm = CounterViewModel()
        vm.onEvent(CounterEvent.Increment)

        vm.uiState.test { assertEquals(CounterState(1), awaitItem()) }
        vm.uiState.test { assertEquals(CounterState(1), awaitItem()) }
    }

    @Test
    fun `effects sent while nobody is collecting are delivered once, in order, to the next collector`() = runTest {
        val vm = CounterViewModel()
        vm.onEvent(CounterEvent.Notify)
        vm.onEvent(CounterEvent.Notify)
        advanceUntilIdle()

        vm.effects.test {
            assertEquals(Toast(0), awaitItem())
            assertEquals(Toast(1), awaitItem())
            expectNoEvents()
        }
    }

    @Test
    fun `an effect emitted during a rotation gap is not lost and not repeated`() = runTest {
        val vm = CounterViewModel()

        vm.effects.test {
            vm.onEvent(CounterEvent.Notify)
            assertEquals(Toast(0), awaitItem())
            cancel() // Activity destruída: coletor encerrado.
        }
        vm.onEvent(CounterEvent.Notify) // emitido sem coletor
        advanceUntilIdle()

        vm.effects.test {
            // Activity recriada: novo coletor
            assertEquals(Toast(1), awaitItem())
            expectNoEvents()
        }
        vm.effects.test { expectNoEvents() } // nenhum replay do efeito já consumido
    }

    @Test
    fun `stop timeout is 5 seconds`() {
        assertEquals(5_000L, BaseViewModel.STOP_TIMEOUT_MILLIS)
    }
}
