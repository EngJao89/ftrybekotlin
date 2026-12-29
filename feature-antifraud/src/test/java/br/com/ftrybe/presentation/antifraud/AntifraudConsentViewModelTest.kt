package br.com.ftrybe.presentation.antifraud

import app.cash.turbine.test
import br.com.ftrybe.domain.antifraud.ConsentStatus
import br.com.ftrybe.domain.antifraud.ObserveAntifraudConsentUseCase
import br.com.ftrybe.domain.antifraud.SetAntifraudConsentUseCase
import br.com.ftrybe.testing.FakeAntifraudConsentRepository
import br.com.ftrybe.testing.FakeDeviceIdProvider
import br.com.ftrybe.testing.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AntifraudConsentViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeAntifraudConsentRepository(ConsentStatus.UNDECIDED)
    private val deviceIds = FakeDeviceIdProvider()

    private fun viewModel() = AntifraudConsentViewModel(
        observeConsent = ObserveAntifraudConsentUseCase(repository),
        setConsent = SetAntifraudConsentUseCase(repository, deviceIds),
    )

    @Test
    fun `starts without a status and then asks while undecided`() = runTest {
        viewModel().uiState.test {
            assertEquals(AntifraudConsentUiState(), awaitItem())
            val loaded = awaitItem()
            assertEquals(ConsentStatus.UNDECIDED, loaded.status)
            assertTrue(loaded.showPrompt)
        }
    }

    @Test
    fun `granting hides the prompt`() = runTest {
        val vm = viewModel()

        vm.uiState.test {
            skipItems(2)
            vm.onEvent(AntifraudConsentUiEvent.Grant)
            val granted = awaitItem()
            assertEquals(ConsentStatus.GRANTED, granted.status)
            assertFalse(granted.showPrompt)
        }
        assertEquals(0, deviceIds.resets)
    }

    @Test
    fun `declining hides the prompt and erases the device id`() = runTest {
        val vm = viewModel()

        vm.uiState.test {
            skipItems(2)
            vm.onEvent(AntifraudConsentUiEvent.Deny)
            val denied = awaitItem()
            assertEquals(ConsentStatus.DENIED, denied.status)
            assertFalse(denied.showPrompt)
        }
        assertEquals(1, deviceIds.resets)
    }

    @Test
    fun `a decision made elsewhere is reflected (profile and prompt share one source)`() = runTest {
        val vm = viewModel()

        vm.uiState.test {
            skipItems(2)
            repository.setGranted(true)
            assertEquals(ConsentStatus.GRANTED, awaitItem().status)
            vm.onEvent(AntifraudConsentUiEvent.Deny)
            assertEquals(ConsentStatus.DENIED, awaitItem().status)
        }
    }

    @Test
    fun `never prompts again once the user decided`() = runTest {
        val decided = FakeAntifraudConsentRepository(ConsentStatus.DENIED)
        val vm =
            AntifraudConsentViewModel(
                ObserveAntifraudConsentUseCase(decided),
                SetAntifraudConsentUseCase(decided, deviceIds),
            )

        vm.uiState.test {
            assertEquals(AntifraudConsentUiState(), awaitItem())
            assertFalse(awaitItem().showPrompt)
        }
    }

    @Test
    fun `unreadable consent shows nothing instead of crashing`() = runTest {
        repository.error = IllegalStateException("falha simulada")
        val vm = viewModel()

        vm.uiState.test {
            assertEquals(AntifraudConsentUiState(), awaitItem())
            expectNoEvents()
            assertFalse(vm.uiState.value.showPrompt)
        }
    }

    @Test
    fun `failure saving the decision does not crash`() = runTest {
        val vm = viewModel()

        vm.uiState.test {
            skipItems(2)
            repository.error = IllegalStateException("falha simulada")
            vm.onEvent(AntifraudConsentUiEvent.Grant)
            advanceUntilIdle()
            expectNoEvents()
            assertEquals(ConsentStatus.UNDECIDED, vm.uiState.value.status)
        }
    }
}
