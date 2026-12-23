package br.com.ftrybe.presentation.security

import app.cash.turbine.test
import br.com.ftrybe.domain.security.DeviceIntegrityReport
import br.com.ftrybe.domain.security.EvaluateDeviceIntegrityUseCase
import br.com.ftrybe.domain.security.SecuritySignal
import br.com.ftrybe.testing.FakeDeviceIntegrityChecker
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
class SecurityViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val checker = FakeDeviceIntegrityChecker()

    private fun viewModel(vararg signals: SecuritySignal): SecurityViewModel {
        checker.report = DeviceIntegrityReport(signals.toSet())
        return SecurityViewModel(EvaluateDeviceIntegrityUseCase(checker))
    }

    @Test
    fun `starts clean and then exposes the evaluated report`() = runTest {
        val vm = viewModel(SecuritySignal.EMULATOR)

        vm.uiState.test {
            assertEquals(SecurityUiState(), awaitItem())
            assertEquals(SecurityUiState(report = DeviceIntegrityReport(setOf(SecuritySignal.EMULATOR))), awaitItem())
        }
    }

    @Test
    fun `does not warn when there are no signals`() = runTest {
        val vm = viewModel()
        advanceUntilIdle()

        assertFalse(vm.uiState.value.showWarning)
    }

    @Test
    fun `does not warn below high risk`() = runTest {
        val vm = viewModel(SecuritySignal.ROOT_SU_BINARY, SecuritySignal.ROOT_TEST_KEYS)
        advanceUntilIdle()

        assertFalse(vm.uiState.value.showWarning)
    }

    @Test
    fun `warns on high risk and can be dismissed`() = runTest {
        val vm = viewModel(SecuritySignal.ROOT_SU_BINARY, SecuritySignal.ROOT_MANAGEMENT_APP)
        advanceUntilIdle()
        assertTrue(vm.uiState.value.showWarning)

        vm.onEvent(SecurityUiEvent.DismissWarning)

        assertFalse(vm.uiState.value.showWarning)
        assertTrue(SecuritySignal.ROOT_SU_BINARY in vm.uiState.value.report)
    }

    @Test
    fun `a dismissal before the report arrives is kept`() = runTest {
        val vm = viewModel(SecuritySignal.SIGNATURE_MISMATCH)

        vm.onEvent(SecurityUiEvent.DismissWarning)
        advanceUntilIdle()

        assertFalse(vm.uiState.value.showWarning)
    }

    @Test
    fun `detection failure does not warn the user`() = runTest {
        checker.error = IllegalStateException("falha simulada")
        val vm = SecurityViewModel(EvaluateDeviceIntegrityUseCase(checker))
        advanceUntilIdle()

        assertEquals(SecurityUiState(), vm.uiState.value)
    }
}
