package br.com.ftrybe.presentation.security

import app.cash.turbine.test
import br.com.ftrybe.data.integrity.InMemoryIntegrityDecisionStore
import br.com.ftrybe.domain.integrity.IntegrityDecision
import br.com.ftrybe.domain.integrity.ObserveIntegrityDecisionUseCase
import br.com.ftrybe.domain.security.DeviceIntegrityReport
import br.com.ftrybe.domain.security.EvaluateDeviceIntegrityUseCase
import br.com.ftrybe.domain.security.SecuritySignal
import br.com.ftrybe.presentation.base.BaseViewModel
import br.com.ftrybe.testing.FakeDeviceIntegrityChecker
import br.com.ftrybe.testing.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SecurityViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val checker = FakeDeviceIntegrityChecker()
    private val decisions = InMemoryIntegrityDecisionStore()

    private fun securityViewModel() =
        SecurityViewModel(EvaluateDeviceIntegrityUseCase(checker), ObserveIntegrityDecisionUseCase(decisions))

    private fun viewModel(vararg signals: SecuritySignal): SecurityViewModel {
        checker.report = DeviceIntegrityReport(signals.toSet())
        return securityViewModel()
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

        vm.uiState.test {
            assertEquals(SecurityUiState(), awaitItem())
            expectNoEvents()
            assertFalse(vm.uiState.value.showWarning)
        }
    }

    @Test
    fun `does not warn below high risk`() = runTest {
        val vm = viewModel(SecuritySignal.ROOT_SU_BINARY, SecuritySignal.ROOT_TEST_KEYS)

        vm.uiState.test {
            assertEquals(SecurityUiState(), awaitItem())
            assertFalse(awaitItem().showWarning)
        }
    }

    @Test
    fun `warns on high risk and can be dismissed`() = runTest {
        val vm = viewModel(SecuritySignal.ROOT_SU_BINARY, SecuritySignal.ROOT_MANAGEMENT_APP)

        vm.uiState.test {
            assertEquals(SecurityUiState(), awaitItem())
            assertTrue(awaitItem().showWarning)

            vm.onEvent(SecurityUiEvent.DismissWarning)

            val dismissed = awaitItem()
            assertFalse(dismissed.showWarning)
            assertTrue(SecuritySignal.ROOT_SU_BINARY in dismissed.report)
        }
    }

    @Test
    fun `a dismissal before the report arrives is kept`() = runTest {
        val vm = viewModel(SecuritySignal.SIGNATURE_MISMATCH)

        vm.uiState.test {
            assertEquals(SecurityUiState(), awaitItem())
            vm.onEvent(SecurityUiEvent.DismissWarning)

            val state = awaitItem() // um único estado: relatório já com a dispensa aplicada
            assertTrue(SecuritySignal.SIGNATURE_MISMATCH in state.report)
            assertTrue(state.warningDismissed)
            assertFalse(state.showWarning)
        }
    }

    @Test
    fun `detection failure does not warn the user`() = runTest {
        checker.error = IllegalStateException("falha simulada")
        val vm = securityViewModel()

        vm.uiState.test {
            assertEquals(SecurityUiState(), awaitItem())
            expectNoEvents()
        }
    }

    @Test
    fun `does not evaluate until the ui starts collecting`() = runTest {
        val vm = viewModel(SecuritySignal.EMULATOR)
        advanceUntilIdle()

        assertEquals(0, checker.calls)

        vm.uiState.test { skipItems(2) }
        assertEquals(1, checker.calls)
    }

    @Test
    fun `keeps the evaluation alive across a rotation (resubscription within 5s)`() = runTest {
        val vm = viewModel(SecuritySignal.EMULATOR)

        vm.uiState.test { skipItems(2) }
        advanceTimeBy(BaseViewModel.STOP_TIMEOUT_MILLIS - 1)
        vm.uiState.test {
            assertTrue(SecuritySignal.EMULATOR in awaitItem().report)
        }

        assertEquals(1, checker.calls)
    }

    @Test
    fun `evaluates again after being in the background for more than 5s and keeps the dismissal`() = runTest {
        val vm = viewModel(SecuritySignal.ROOT_SU_BINARY, SecuritySignal.ROOT_MANAGEMENT_APP)

        vm.uiState.test {
            skipItems(2)
            vm.onEvent(SecurityUiEvent.DismissWarning)
            assertTrue(awaitItem().warningDismissed)
        }
        advanceTimeBy(BaseViewModel.STOP_TIMEOUT_MILLIS + 1)
        runCurrent()

        vm.uiState.test {
            val state = awaitItem() // último valor em cache, com a dispensa preservada
            assertTrue(state.warningDismissed)
            assertFalse(state.showWarning)
            advanceUntilIdle()
            expectNoEvents() // a reavaliação devolve o mesmo estado: o StateFlow não reemite
        }
        assertEquals(2, checker.calls)
    }

    @Test
    fun `does not notify while the server has not decided or allows`() = runTest {
        val vm = viewModel()

        vm.uiState.test {
            assertEquals(SecurityUiState(), awaitItem())
            decisions.update(IntegrityDecision.ALLOW)
            val allowed = awaitItem()
            assertEquals(IntegrityDecision.ALLOW, allowed.integrityDecision)
            assertNull(allowed.integrityNotice)
        }
    }

    @Test
    fun `notifies the server decision and the dismissal only holds until it escalates`() = runTest {
        val vm = viewModel()

        vm.uiState.test {
            skipItems(1)
            decisions.update(IntegrityDecision.ALERT)
            assertEquals(IntegrityDecision.ALERT, awaitItem().integrityNotice)

            vm.onEvent(SecurityUiEvent.DismissIntegrityNotice)
            assertNull(awaitItem().integrityNotice)

            decisions.update(IntegrityDecision.BLOCK)
            assertEquals(IntegrityDecision.BLOCK, awaitItem().integrityNotice)
        }
    }

    @Test
    fun `the local high-risk warning takes precedence over the server notice`() = runTest {
        decisions.update(IntegrityDecision.LIMIT)
        val vm = viewModel(SecuritySignal.ROOT_SU_BINARY, SecuritySignal.ROOT_MANAGEMENT_APP)

        vm.uiState.test {
            skipItems(1)
            val warned = awaitItem()
            assertTrue(warned.showWarning)
            assertNull(warned.integrityNotice)

            vm.onEvent(SecurityUiEvent.DismissWarning)
            assertEquals(IntegrityDecision.LIMIT, awaitItem().integrityNotice)
        }
    }
}
