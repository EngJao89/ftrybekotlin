package br.com.ftrybe.presentation.mvi

import app.cash.turbine.test
import br.com.ftrybe.testing.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class BaseMviViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private data class CounterState(val count: Int = 0) : MviState

    private sealed interface CounterIntent : MviIntent {
        data object Increment : CounterIntent
        data object Notify : CounterIntent
    }

    private data class Toast(val id: Int) : MviEffect

    private class CounterStore : BaseMviViewModel<CounterIntent, CounterState, Toast>(CounterState()) {
        private var nextId = 0

        override fun reduce(state: CounterState, intent: CounterIntent): MviReduction<CounterState, Toast> =
            when (intent) {
                CounterIntent.Increment -> MviReduction(state.copy(count = state.count + 1))
                CounterIntent.Notify -> MviReduction(state, effects = listOf(Toast(nextId++)))
            }
    }

    @Test
    fun `processes intents in order and publishes immutable state`() = runTest {
        val store = CounterStore()

        store.uiState.test {
            assertEquals(CounterState(0), awaitItem())
            store.process(CounterIntent.Increment)
            assertEquals(CounterState(1), awaitItem())
            store.process(CounterIntent.Increment)
            assertEquals(CounterState(2), awaitItem())
        }
    }

    @Test
    fun `effects from the reducer are delivered once`() = runTest {
        val store = CounterStore()
        store.process(CounterIntent.Notify)
        store.process(CounterIntent.Notify)
        advanceUntilIdle()

        store.effects.test {
            assertEquals(Toast(0), awaitItem())
            assertEquals(Toast(1), awaitItem())
            expectNoEvents()
        }
    }
}
