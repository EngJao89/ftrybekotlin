package br.com.ftrybe.performance

import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import br.com.ftrybe.performance.CriticalJourneys.openCriticalScreens
import br.com.ftrybe.performance.CriticalJourneys.startup
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Gera o Baseline Profile em aparelho/emulador (FTR-48). Copie o arquivo gerado para
 * `app/src/main/baselineProfiles/baseline-prof.txt`.
 *
 * ```
 * ./gradlew :app:connectedBenchmarkAndroidTest \
 *   -Pandroid.testInstrumentationRunnerArguments.androidx.benchmark.enabledRules=BaselineProfile
 * ```
 */
@RunWith(AndroidJUnit4::class)
class BaselineProfileGenerator {

    @get:Rule
    val baselineProfileRule = BaselineProfileRule()

    @Test
    fun startupProfile() = baselineProfileRule.collect(
        packageName = CriticalJourneys.PACKAGE_NAME,
        includeInStartupProfile = true,
    ) {
        startup()
    }

    @Test
    fun criticalJourneysProfile() = baselineProfileRule.collect(
        packageName = CriticalJourneys.PACKAGE_NAME,
        includeInStartupProfile = false,
    ) {
        openCriticalScreens()
    }
}
