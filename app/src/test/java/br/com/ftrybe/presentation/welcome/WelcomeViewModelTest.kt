package br.com.ftrybe.presentation.welcome

import br.com.ftrybe.domain.model.WelcomeMessage
import br.com.ftrybe.domain.repository.WelcomeRepository
import br.com.ftrybe.domain.usecase.GetWelcomeMessageUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class WelcomeViewModelTest {

    private val message = WelcomeMessage(title = "Olá", description = "Mundo")

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    private class FakeRepository(var result: Result<WelcomeMessage>) : WelcomeRepository {
        override suspend fun getWelcomeMessage() = result
    }

    private fun viewModel(repository: WelcomeRepository) =
        WelcomeViewModel(GetWelcomeMessageUseCase(repository))

    @Test
    fun `loads message on init`() = runTest {
        val vm = viewModel(FakeRepository(Result.success(message)))

        assertEquals(WelcomeUiState(isLoading = false, message = message), vm.uiState.value)
    }

    @Test
    fun `emits error state and effect on failure`() = runTest {
        val vm = viewModel(FakeRepository(Result.failure(IllegalStateException("boom"))))

        assertEquals(true, vm.uiState.value.hasError)
        assertFalse(vm.uiState.value.isLoading)
        assertNull(vm.uiState.value.message)
        assertEquals(WelcomeUiEffect.ShowLoadError, vm.effects.first())
    }

    @Test
    fun `retry recovers after failure`() = runTest {
        val repository = FakeRepository(Result.failure(IllegalStateException("boom")))
        val vm = viewModel(repository)

        repository.result = Result.success(message)
        vm.onEvent(WelcomeUiEvent.Retry)

        assertEquals(WelcomeUiState(message = message), vm.uiState.value)
    }
}
