package br.com.ftrybe.performance

import androidx.benchmark.macro.MacrobenchmarkScope
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Until

/** Jornadas usadas pelo Macrobenchmark e pela geração de Baseline Profile (FTR-48). */
internal object CriticalJourneys {
    const val PACKAGE_NAME = "br.com.ftrybe"
    private const val TIMEOUT_MS = 5_000L

    fun MacrobenchmarkScope.startup() {
        pressHome()
        startActivityAndWait()
        dismissConsentIfPresent()
        device.wait(Until.hasObject(By.text("Início")), TIMEOUT_MS)
    }

    fun MacrobenchmarkScope.openCriticalScreens() {
        startup()
        clickTab("Explorar")
        device.wait(Until.hasObject(By.text("Explorar")), TIMEOUT_MS)
        clickTab("Perfil")
        device.wait(Until.hasObject(By.text("Perfil")), TIMEOUT_MS)
        clickTab("Início")
    }

    private fun MacrobenchmarkScope.dismissConsentIfPresent() {
        val decline = device.findObject(By.text("Não permitir"))
        decline?.click()
        device.waitForIdle()
    }

    private fun MacrobenchmarkScope.clickTab(label: String) {
        device.findObject(By.text(label))?.click()
        device.waitForIdle()
    }
}
