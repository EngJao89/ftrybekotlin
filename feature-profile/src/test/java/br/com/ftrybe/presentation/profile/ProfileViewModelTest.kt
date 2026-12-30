package br.com.ftrybe.presentation.profile

import app.cash.turbine.test
import br.com.ftrybe.domain.usecase.GetProfileUseCase
import br.com.ftrybe.presentation.base.LoadState
import br.com.ftrybe.testing.FakeProfileRepository
import br.com.ftrybe.testing.MainDispatcherRule
import br.com.ftrybe.testing.TestData
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ProfileViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeProfileRepository()

    private fun viewModel() = ProfileViewModel(GetProfileUseCase(repository))

    @Test
    fun `shows loading and then the profile on init`() = runTest {
        viewModel().uiState.test {
            assertEquals(ProfileUiState(LoadState.Loading), awaitItem())
            assertEquals(ProfileUiState(LoadState.Success(TestData.profile)), awaitItem())
        }
        assertEquals(1, repository.calls)
    }

    @Test
    fun `shows error and emits a one-shot effect when loading fails`() = runTest {
        repository.result = TestData.failure()
        val vm = viewModel()

        vm.uiState.test {
            assertEquals(ProfileUiState(LoadState.Loading), awaitItem())
            assertEquals(ProfileUiState(LoadState.Error), awaitItem())
        }
        vm.effects.test {
            assertEquals(ProfileEffect.ShowLoadError, awaitItem())
            expectNoEvents()
        }
    }

    @Test
    fun `retry goes through loading and recovers after a failure`() = runTest {
        repository.result = TestData.failure()
        val vm = viewModel()
        advanceUntilIdle()
        repository.result = Result.success(TestData.profile)

        vm.uiState.test {
            assertEquals(ProfileUiState(LoadState.Error), awaitItem())
            vm.process(ProfileIntent.Retry)
            assertEquals(ProfileUiState(LoadState.Loading), awaitItem())
            assertEquals(ProfileUiState(LoadState.Success(TestData.profile)), awaitItem())
        }
        assertEquals(2, repository.calls)
    }

    @Test
    fun `retry after a success reloads the profile`() = runTest {
        val vm = viewModel()
        advanceUntilIdle()
        val updated = TestData.profile.copy(bio = "Bio atualizada")
        repository.result = Result.success(updated)

        vm.process(ProfileIntent.Retry)
        advanceUntilIdle()

        assertEquals(ProfileUiState(LoadState.Success(updated)), vm.uiState.value)
        assertEquals(2, repository.calls)
    }
}
