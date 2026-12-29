package br.com.ftrybe.domain.antifraud

import br.com.ftrybe.domain.security.DeviceIntegrityReport
import br.com.ftrybe.domain.security.EvaluateDeviceIntegrityUseCase
import br.com.ftrybe.domain.security.SecurityRisk
import br.com.ftrybe.domain.security.SecuritySignal
import br.com.ftrybe.testing.FakeAntifraudConsentRepository
import br.com.ftrybe.testing.FakeDeviceIdProvider
import br.com.ftrybe.testing.FakeDeviceIntegrityChecker
import br.com.ftrybe.testing.FakeLocationSource
import br.com.ftrybe.testing.FakeNetworkSignalSource
import br.com.ftrybe.testing.FakeTimeSource
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class CollectAntifraudSignalsUseCaseTest {

    private val checker = FakeDeviceIntegrityChecker()
    private val consent = FakeAntifraudConsentRepository(ConsentStatus.GRANTED)
    private val deviceIds = FakeDeviceIdProvider("device-1")
    private val network = FakeNetworkSignalSource(vpn = true)
    private val location = FakeLocationSource(CoarseLocation.approximate(-23.5505, -46.6333))
    private val tracker = ActionVelocityTracker()
    private val time = FakeTimeSource(now = 1_000_000L)

    private val useCase
        get() = CollectAntifraudSignalsUseCase(
            evaluateIntegrity = EvaluateDeviceIntegrityUseCase(checker),
            consent = consent,
            deviceIds = deviceIds,
            network = network,
            location = location,
            velocityTracker = tracker,
            time = time,
        )

    @Test
    fun `with consent collects device id, vpn, coarse location, integrity and velocity`() = runTest {
        checker.report = DeviceIntegrityReport(
            setOf(SecuritySignal.ROOT_SU_BINARY, SecuritySignal.ROOT_MANAGEMENT_APP, SecuritySignal.EMULATOR),
        )

        val signals = useCase()

        assertEquals("device-1", signals.deviceId)
        assertTrue(signals.consentGranted)
        assertEquals(true, signals.vpnActive)
        assertEquals(CoarseLocation(-23.6, -46.6), signals.location)
        assertEquals(SecurityRisk.HIGH, signals.integrityRisk)
        assertEquals(
            setOf(SecuritySignal.ROOT_SU_BINARY, SecuritySignal.ROOT_MANAGEMENT_APP, SecuritySignal.EMULATOR),
            signals.integritySignals,
        )
        assertTrue(signals.rooted)
        assertEquals(1, signals.velocity.actionsInWindow)
        assertEquals(1_000_000L, signals.collectedAtMillis)
    }

    @Test
    fun `rooted is false when only non-root signals exist`() = runTest {
        checker.report = DeviceIntegrityReport(setOf(SecuritySignal.EMULATOR))

        assertFalse(useCase().rooted)
    }

    @Test
    fun `denied consent never even queries the identifying sources`() = runTest {
        consent.setGranted(false)

        val signals = useCase()

        assertFalse(signals.consentGranted)
        assertNull(signals.deviceId)
        assertNull(signals.vpnActive)
        assertNull(signals.location)
        assertEquals(0, deviceIds.calls)
        assertEquals(0, network.calls)
        assertEquals(0, location.calls)
    }

    @Test
    fun `undecided consent is treated as not granted`() = runTest {
        val undecided = FakeAntifraudConsentRepository(ConsentStatus.UNDECIDED)

        val signals = CollectAntifraudSignalsUseCase(
            EvaluateDeviceIntegrityUseCase(checker),
            undecided,
            deviceIds,
            network,
            location,
            tracker,
            time,
        ).invoke()

        assertNull(signals.deviceId)
        assertFalse(signals.consentGranted)
    }

    @Test
    fun `without consent integrity and velocity are still reported`() = runTest {
        consent.setGranted(false)
        checker.report = DeviceIntegrityReport(setOf(SecuritySignal.SIGNATURE_MISMATCH))

        val signals = useCase()

        assertEquals(SecurityRisk.HIGH, signals.integrityRisk)
        assertEquals(1, signals.velocity.actionsInWindow)
    }

    @Test
    fun `each collection counts as one more action`() = runTest {
        useCase()
        time.now += 2_000
        val signals = useCase()

        assertEquals(2, signals.velocity.actionsInWindow)
        assertEquals(2_000L, signals.velocity.millisSincePreviousAction)
    }

    @Test
    fun `a failing source only removes its own signal`() = runTest {
        deviceIds.error = IllegalStateException("falha simulada")
        location.error = SecurityException("falha simulada")

        val signals = useCase()

        assertNull(signals.deviceId)
        assertNull(signals.location)
        assertEquals(true, signals.vpnActive)
        assertTrue(signals.consentGranted)
    }

    @Test
    fun `unreadable consent counts as not granted instead of failing`() = runTest {
        consent.error = IllegalStateException("falha simulada")

        val signals = useCase()

        assertFalse(signals.consentGranted)
        assertNull(signals.deviceId)
    }

    @Test
    fun `integrity detection failure is reported as clean`() = runTest {
        checker.error = IllegalStateException("falha simulada")

        val signals = useCase()

        assertEquals(SecurityRisk.NONE, signals.integrityRisk)
        assertTrue(signals.integritySignals.isEmpty())
    }

    @Test
    fun `cancellation is not swallowed`() = runTest {
        deviceIds.error = CancellationException("cancelado")

        try {
            useCase()
            fail("esperava CancellationException")
        } catch (_: CancellationException) {
            // esperado
        }
    }
}
