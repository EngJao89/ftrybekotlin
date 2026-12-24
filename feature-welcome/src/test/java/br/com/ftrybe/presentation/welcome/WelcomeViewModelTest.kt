package br.com.ftrybe.presentation.welcome

import app.cash.turbine.test
import br.com.ftrybe.domain.usecase.GetWelcomeMessageUseCase
import br.com.ftrybe.testing.FakeWelcomeRepository
import br.com.ftrybe.testing.MainDispatcherRule
import br.com.ftrybe.testing.TestData
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class WelcomeViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeWelcomeRepository()

    private fun viewModel() = WelcomeViewModel(GetWelcomeMessageUseCase(repository))

    @Test
    fun `shows loading and then the message on init`() = runTest {
        viewModel().uiState.test {
            assertEquals(WelcomeUiState(isLoading = true), awaitItem())
            assertEquals(WelcomeUiState(message = TestData.welcomeMessage), awaitItem())
        }
    }

    @Test
    fun `does not emit effects on success`() = runTest {
        val vm = viewModel()
        advanceUntilIdle()

        vm.effects.test { expectNoEvents() }
    }

    @Test
    fun `shows error and emits a one-shot effect on failure`() = runTest {
        repository.result = TestData.failure()
        val vm = viewModel()

        vm.uiState.test {
            assertEquals(WelcomeUiState(isLoading = true), awaitItem())
            assertEquals(WelcomeUiState(hasError = true), awaitItem())
        }
        vm.effects.test {
            assertEquals(WelcomeUiEffect.ShowLoadError, awaitItem())
            expectNoEvents()
        }
    }

    @Test
    fun `retry clears the error and recovers`() = runTest {
        repository.result = TestData.failure()
        val vm = viewModel()
        advanceUntilIdle()
        repository.result = Result.success(TestData.welcomeMessage)

        vm.uiState.test {
            assertEquals(WelcomeUiState(hasError = true), awaitItem())
            vm.onEvent(WelcomeUiEvent.Retry)
            assertEquals(WelcomeUiState(isLoading = true), awaitItem())
            assertEquals(WelcomeUiState(message = TestData.welcomeMessage), awaitItem())
        }
        assertEquals(2, repository.calls)
    }

    @Test
    fun `each failed attempt emits its own effect`() = runTest {
        repository.result = TestData.failure()
        val vm = viewModel()

        vm.effects.test {
            assertEquals(WelcomeUiEffect.ShowLoadError, awaitItem())
            vm.onEvent(WelcomeUiEvent.Retry)
            assertEquals(WelcomeUiEffect.ShowLoadError, awaitItem())
        }
    }
}
