package br.com.ftrybe.presentation.explore

import br.com.ftrybe.domain.model.Category
import br.com.ftrybe.domain.repository.CategoryRepository
import br.com.ftrybe.domain.usecase.GetCategoriesUseCase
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
class ExploreViewModelTest {

    private val data = listOf(Category("1", "Novidades", 3))

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    private class FakeRepository(var result: Result<List<Category>>) : CategoryRepository {
        override suspend fun getCategories() = result
    }

    private fun viewModel(repository: CategoryRepository) = ExploreViewModel(GetCategoriesUseCase(repository))

    @Test
    fun `loads content on init`() {
        val vm = viewModel(FakeRepository(Result.success(data)))

        assertEquals(ExploreUiState(LoadState.Success(data)), vm.uiState.value)
    }

    @Test
    fun `emits error state on failure`() {
        val vm = viewModel(FakeRepository(Result.failure(IllegalStateException("boom"))))

        assertEquals(ExploreUiState(LoadState.Error), vm.uiState.value)
    }

    @Test
    fun `retry recovers after failure`() {
        val repository = FakeRepository(Result.failure(IllegalStateException("boom")))
        val vm = viewModel(repository)

        repository.result = Result.success(data)
        vm.onEvent(ExploreUiEvent.Retry)

        assertEquals(ExploreUiState(LoadState.Success(data)), vm.uiState.value)
    }
}
