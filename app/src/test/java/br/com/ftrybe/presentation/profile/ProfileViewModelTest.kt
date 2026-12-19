package br.com.ftrybe.presentation.profile

import br.com.ftrybe.domain.model.UserProfile
import br.com.ftrybe.domain.repository.ProfileRepository
import br.com.ftrybe.domain.usecase.GetProfileUseCase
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
class ProfileViewModelTest {

    private val data = UserProfile("Ana", "ana@ftrybe.com.br", "Bio")

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    private class FakeRepository(var result: Result<UserProfile>) : ProfileRepository {
        override suspend fun getProfile() = result
    }

    private fun viewModel(repository: ProfileRepository) = ProfileViewModel(GetProfileUseCase(repository))

    @Test
    fun `loads content on init`() {
        val vm = viewModel(FakeRepository(Result.success(data)))

        assertEquals(ProfileUiState(LoadState.Success(data)), vm.uiState.value)
    }

    @Test
    fun `emits error state on failure`() {
        val vm = viewModel(FakeRepository(Result.failure(IllegalStateException("boom"))))

        assertEquals(ProfileUiState(LoadState.Error), vm.uiState.value)
    }

    @Test
    fun `retry recovers after failure`() {
        val repository = FakeRepository(Result.failure(IllegalStateException("boom")))
        val vm = viewModel(repository)

        repository.result = Result.success(data)
        vm.onEvent(ProfileUiEvent.Retry)

        assertEquals(ProfileUiState(LoadState.Success(data)), vm.uiState.value)
    }
}
