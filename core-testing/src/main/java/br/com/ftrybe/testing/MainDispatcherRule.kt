package br.com.ftrybe.testing

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.rules.TestWatcher
import org.junit.runner.Description

/**
 * Substitui `Dispatchers.Main` (usado por `viewModelScope`) por um [TestDispatcher] durante o teste.
 *
 * O padrão é [StandardTestDispatcher]: corrotinas lançadas pelo ViewModel ficam na fila até o teste
 * avançar o scheduler (`runCurrent`/`advanceUntilIdle` ou suspendendo no `awaitItem` do Turbine), o
 * que permite observar estados intermediários como `Loading`. `runTest` reaproveita o scheduler do
 * Main, então o tempo virtual é o mesmo dentro e fora do ViewModel.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class MainDispatcherRule(
    val testDispatcher: TestDispatcher = StandardTestDispatcher(),
) : TestWatcher() {

    override fun starting(description: Description) {
        Dispatchers.setMain(testDispatcher)
    }

    override fun finished(description: Description) {
        Dispatchers.resetMain()
    }
}
