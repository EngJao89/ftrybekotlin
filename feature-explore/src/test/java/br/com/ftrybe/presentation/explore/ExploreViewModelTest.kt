package br.com.ftrybe.presentation.explore

import app.cash.turbine.test
import br.com.ftrybe.domain.usecase.GetCategoriesUseCase
import br.com.ftrybe.presentation.base.LoadState
import br.com.ftrybe.testing.FakeCategoryRepository
import br.com.ftrybe.testing.MainDispatcherRule
import br.com.ftrybe.testing.TestData
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ExploreViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeCategoryRepository()

    private fun viewModel() = ExploreViewModel(GetCategoriesUseCase(repository))

    @Test
    fun `shows loading and then the categories on init`() = runTest {
        viewModel().uiState.test {
            assertEquals(ExploreUiState(LoadState.Loading), awaitItem())
            assertEquals(ExploreUiState(LoadState.Success(TestData.categories)), awaitItem())
        }
        assertEquals(1, repository.calls)
    }

    @Test
    fun `an empty list is a success`() = runTest {
        repository.result = Result.success(emptyList())

        viewModel().uiState.test {
            assertEquals(ExploreUiState(LoadState.Loading), awaitItem())
            assertEquals(ExploreUiState(LoadState.Success(emptyList())), awaitItem())
        }
    }

    @Test
    fun `shows error when loading fails`() = runTest {
        repository.result = TestData.failure()

        viewModel().uiState.test {
            assertEquals(ExploreUiState(LoadState.Loading), awaitItem())
            assertEquals(ExploreUiState(LoadState.Error), awaitItem())
        }
    }

    @Test
    fun `retry goes through loading and recovers after a failure`() = runTest {
        repository.result = TestData.failure()
        val vm = viewModel()
        advanceUntilIdle()
        repository.result = Result.success(TestData.categories)

        vm.uiState.test {
            assertEquals(ExploreUiState(LoadState.Error), awaitItem())
            vm.onEvent(ExploreUiEvent.Retry)
            assertEquals(ExploreUiState(LoadState.Loading), awaitItem())
            assertEquals(ExploreUiState(LoadState.Success(TestData.categories)), awaitItem())
        }
        assertEquals(2, repository.calls)
    }
}
