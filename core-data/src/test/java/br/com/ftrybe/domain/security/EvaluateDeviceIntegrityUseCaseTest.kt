package br.com.ftrybe.domain.security

import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EvaluateDeviceIntegrityUseCaseTest {

    private val checker = mockk<DeviceIntegrityChecker>()
    private val useCase = EvaluateDeviceIntegrityUseCase(checker)

    @Test
    fun `returns the report from the checker`() = runTest {
        val report = DeviceIntegrityReport(setOf(SecuritySignal.ROOT_SU_BINARY, SecuritySignal.EMULATOR))
        coEvery { checker.check() } returns report

        assertEquals(report, useCase())
        coVerify(exactly = 1) { checker.check() }
    }

    @Test
    fun `falls back to a clean report when detection fails`() = runTest {
        coEvery { checker.check() } throws SecurityException("sem permissão")

        assertEquals(DeviceIntegrityReport.Clean, useCase())
    }

    @Test
    fun `does not swallow cancellation`() = runTest {
        coEvery { checker.check() } throws CancellationException("cancelado")

        val error = runCatching { useCase() }.exceptionOrNull()

        assertTrue(error is CancellationException)
    }
}
