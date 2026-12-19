package br.com.ftrybe.presentation.security

import br.com.ftrybe.domain.security.DeviceIntegrityChecker
import br.com.ftrybe.domain.security.DeviceIntegrityReport
import br.com.ftrybe.domain.security.EvaluateDeviceIntegrityUseCase
import br.com.ftrybe.domain.security.SecuritySignal
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SecurityViewModelTest {

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun viewModel(vararg signals: SecuritySignal) = SecurityViewModel(
        EvaluateDeviceIntegrityUseCase(
            object : DeviceIntegrityChecker {
                override suspend fun check() = DeviceIntegrityReport(signals.toSet())
            },
        ),
    )

    @Test
    fun `does not warn when there are no signals`() = runTest {
        assertFalse(viewModel().uiState.value.showWarning)
    }

    @Test
    fun `does not warn for a single low weight signal`() = runTest {
        assertFalse(viewModel(SecuritySignal.EMULATOR).uiState.value.showWarning)
    }

    @Test
    fun `warns on high risk and can be dismissed`() = runTest {
        val vm = viewModel(SecuritySignal.ROOT_SU_BINARY, SecuritySignal.ROOT_MANAGEMENT_APP)
        assertTrue(vm.uiState.value.showWarning)

        vm.onEvent(SecurityUiEvent.DismissWarning)

        assertFalse(vm.uiState.value.showWarning)
    }
}
