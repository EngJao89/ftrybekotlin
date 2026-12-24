package br.com.ftrybe.presentation.home

import app.cash.turbine.test
import br.com.ftrybe.domain.usecase.GetHighlightsUseCase
import br.com.ftrybe.presentation.base.LoadState
import br.com.ftrybe.testing.FakeHighlightRepository
import br.com.ftrybe.testing.MainDispatcherRule
import br.com.ftrybe.testing.TestData
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeHighlightRepository()

    private fun viewModel() = HomeViewModel(GetHighlightsUseCase(repository))

    @Test
    fun `shows loading and then the highlights on init`() = runTest {
        viewModel().uiState.test {
            assertEquals(HomeUiState(LoadState.Loading), awaitItem())
            assertEquals(HomeUiState(LoadState.Success(TestData.highlights)), awaitItem())
        }
        assertEquals(1, repository.calls)
    }

    @Test
    fun `an empty list is a success`() = runTest {
        repository.result = Result.success(emptyList())

        viewModel().uiState.test {
            assertEquals(HomeUiState(LoadState.Loading), awaitItem())
            assertEquals(HomeUiState(LoadState.Success(emptyList())), awaitItem())
        }
    }

    @Test
    fun `shows error when loading fails`() = runTest {
        repository.result = TestData.failure()

        viewModel().uiState.test {
            assertEquals(HomeUiState(LoadState.Loading), awaitItem())
            assertEquals(HomeUiState(LoadState.Error), awaitItem())
        }
    }

    @Test
    fun `retry goes through loading and recovers after a failure`() = runTest {
        repository.result = TestData.failure()
        val vm = viewModel()
        advanceUntilIdle()
        repository.result = Result.success(TestData.highlights)

        vm.uiState.test {
            assertEquals(HomeUiState(LoadState.Error), awaitItem())
            vm.onEvent(HomeUiEvent.Retry)
            assertEquals(HomeUiState(LoadState.Loading), awaitItem())
            assertEquals(HomeUiState(LoadState.Success(TestData.highlights)), awaitItem())
        }
        assertEquals(2, repository.calls)
    }
}
