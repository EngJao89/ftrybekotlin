package br.com.ftrybe.performance

import androidx.benchmark.macro.CompilationMode
import androidx.benchmark.macro.FrameTimingMetric
import androidx.benchmark.macro.StartupMode
import androidx.benchmark.macro.StartupTimingMetric
import androidx.benchmark.macro.junit4.MacrobenchmarkRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import br.com.ftrybe.performance.CriticalJourneys.openCriticalScreens
import br.com.ftrybe.performance.CriticalJourneys.startup
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Macrobenchmark de startup e das abas principais (FTR-48).
 *
 * Desligado no CI de UI (`androidx.benchmark.enabledRules=None`). Rode no variant `benchmark`:
 * ```
 * ./gradlew :app:connectedBenchmarkAndroidTest \
 *   -Pandroid.testInstrumentationRunnerArguments.androidx.benchmark.enabledRules=Macrobenchmark
 * ```
 */
@RunWith(AndroidJUnit4::class)
class StartupMacrobenchmark {

    @get:Rule
    val benchmarkRule = MacrobenchmarkRule()

    @Test
    fun coldStartup() = benchmarkRule.measureRepeated(
        packageName = CriticalJourneys.PACKAGE_NAME,
        metrics = listOf(StartupTimingMetric()),
        compilationMode = CompilationMode.Partial(),
        startupMode = StartupMode.COLD,
        iterations = 5,
    ) {
        startup()
    }

    @Test
    fun navigateCriticalTabs() = benchmarkRule.measureRepeated(
        packageName = CriticalJourneys.PACKAGE_NAME,
        metrics = listOf(FrameTimingMetric()),
        compilationMode = CompilationMode.Partial(),
        startupMode = StartupMode.WARM,
        iterations = 5,
    ) {
        openCriticalScreens()
    }
}
