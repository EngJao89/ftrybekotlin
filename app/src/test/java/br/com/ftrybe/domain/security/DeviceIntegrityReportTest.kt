package br.com.ftrybe.domain.security

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DeviceIntegrityReportTest {

    @Test
    fun `no signals means no risk`() {
        assertEquals(SecurityRisk.NONE, DeviceIntegrityReport.Clean.risk)
        assertEquals(0, DeviceIntegrityReport.Clean.score)
    }

    @Test
    fun `risk grows with the summed weight of signals`() {
        assertEquals(SecurityRisk.LOW, DeviceIntegrityReport(setOf(SecuritySignal.EMULATOR)).risk)
        assertEquals(SecurityRisk.MEDIUM, DeviceIntegrityReport(setOf(SecuritySignal.ROOT_SU_BINARY)).risk)
        assertEquals(
            SecurityRisk.HIGH,
            DeviceIntegrityReport(setOf(SecuritySignal.ROOT_SU_BINARY, SecuritySignal.ROOT_MANAGEMENT_APP)).risk,
        )
    }

    @Test
    fun `a signature mismatch alone is high risk`() {
        assertEquals(SecurityRisk.HIGH, DeviceIntegrityReport(setOf(SecuritySignal.SIGNATURE_MISMATCH)).risk)
    }

    @Test
    fun `no signal other than tampering is high risk on its own`() {
        val alone = SecuritySignal.entries
            .filter { it != SecuritySignal.SIGNATURE_MISMATCH }
            .map { DeviceIntegrityReport(setOf(it)).risk }
        assertTrue("Sinal isolado não pode ser decisão única", alone.none { it == SecurityRisk.HIGH })
    }

    @Test
    fun `every signal has a positive weight`() {
        assertTrue(SecuritySignal.entries.all { it.weight > 0 })
    }

    @Test
    fun `use case falls back to a clean report when detection fails`() = runTest {
        val failing = object : DeviceIntegrityChecker {
            override suspend fun check(): DeviceIntegrityReport = error("boom")
        }
        assertEquals(DeviceIntegrityReport.Clean, EvaluateDeviceIntegrityUseCase(failing)())
    }
}
