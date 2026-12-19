package br.com.ftrybe.presentation.home

import br.com.ftrybe.domain.model.Highlight
import br.com.ftrybe.domain.repository.HighlightRepository
import br.com.ftrybe.domain.usecase.GetHighlightsUseCase
import br.com.ftrybe.presentation.base.LoadState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {

    private val data = listOf(Highlight("1", "Título", "Descrição"))

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    private class FakeRepository(var result: Result<List<Highlight>>) : HighlightRepository {
        override suspend fun getHighlights() = result
    }

    private fun viewModel(repository: HighlightRepository) = HomeViewModel(GetHighlightsUseCase(repository))

    @Test
    fun `loads content on init`() {
        val vm = viewModel(FakeRepository(Result.success(data)))

        assertEquals(HomeUiState(LoadState.Success(data)), vm.uiState.value)
    }

    @Test
    fun `emits error state on failure`() {
        val vm = viewModel(FakeRepository(Result.failure(IllegalStateException("boom"))))

        assertEquals(HomeUiState(LoadState.Error), vm.uiState.value)
    }

    @Test
    fun `retry recovers after failure`() {
        val repository = FakeRepository(Result.failure(IllegalStateException("boom")))
        val vm = viewModel(repository)

        repository.result = Result.success(data)
        vm.onEvent(HomeUiEvent.Retry)

        assertEquals(HomeUiState(LoadState.Success(data)), vm.uiState.value)
    }
}
