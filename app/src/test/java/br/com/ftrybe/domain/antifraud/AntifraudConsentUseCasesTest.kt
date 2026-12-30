package br.com.ftrybe.domain.antifraud

import app.cash.turbine.test
import br.com.ftrybe.testing.FakeAntifraudConsentRepository
import br.com.ftrybe.testing.FakeDeviceIdProvider
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class AntifraudConsentUseCasesTest {

    private val repository = FakeAntifraudConsentRepository(ConsentStatus.UNDECIDED)
    private val deviceIds = FakeDeviceIdProvider()
    private val setConsent = SetAntifraudConsentUseCase(repository, deviceIds)

    @Test
    fun `granting keeps the device id`() = runTest {
        setConsent(granted = true)

        assertEquals(ConsentStatus.GRANTED, repository.current())
        assertEquals(0, deviceIds.resets)
    }

    @Test
    fun `denying or revoking erases the device id`() = runTest {
        setConsent(granted = true)
        setConsent(granted = false)

        assertEquals(ConsentStatus.DENIED, repository.current())
        assertEquals(1, deviceIds.resets)
    }

    @Test
    fun `observing emits the current decision and then every change`() = runTest {
        ObserveAntifraudConsentUseCase(repository)().test {
            assertEquals(ConsentStatus.UNDECIDED, awaitItem())
            setConsent(granted = true)
            assertEquals(ConsentStatus.GRANTED, awaitItem())
            setConsent(granted = false)
            assertEquals(ConsentStatus.DENIED, awaitItem())
        }
    }

    @Test
    fun `coarse location is rounded to roughly 11 km`() {
        assertEquals(CoarseLocation(-23.6, -46.6), CoarseLocation.approximate(-23.5505, -46.6333))
        assertEquals(CoarseLocation(40.7, -74.0), CoarseLocation.approximate(40.7128, -74.0060))
    }
}
