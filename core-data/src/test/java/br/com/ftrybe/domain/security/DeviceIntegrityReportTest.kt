package br.com.ftrybe.domain.security

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
    fun `score sums the weights and contains checks membership`() {
        val report = DeviceIntegrityReport(setOf(SecuritySignal.EMULATOR, SecuritySignal.ROOT_TEST_KEYS))

        assertEquals(2, report.score)
        assertTrue(SecuritySignal.EMULATOR in report)
        assertFalse(SecuritySignal.SIGNATURE_MISMATCH in report)
    }
}
