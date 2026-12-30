package br.com.ftrybe.data.antifraud

import app.cash.turbine.test
import br.com.ftrybe.domain.antifraud.ConsentStatus
import br.com.ftrybe.testing.InMemorySecureStorage
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AntifraudConsentAndDeviceIdTest {

    private val storage = InMemorySecureStorage()

    // --- Consentimento -----------------------------------------------------------------------------

    @Test
    fun `consent starts undecided`() = runTest {
        assertEquals(ConsentStatus.UNDECIDED, SecureStorageAntifraudConsentRepository(storage).current())
    }

    @Test
    fun `consent decision is persisted in the secure storage and survives a new instance`() = runTest {
        SecureStorageAntifraudConsentRepository(storage).setGranted(true)

        assertEquals("granted", storage.entries[SecureStorageAntifraudConsentRepository.KEY])
        assertEquals(ConsentStatus.GRANTED, SecureStorageAntifraudConsentRepository(storage).current())

        SecureStorageAntifraudConsentRepository(storage).setGranted(false)
        assertEquals(ConsentStatus.DENIED, SecureStorageAntifraudConsentRepository(storage).current())
    }

    @Test
    fun `unknown stored value is treated as undecided`() = runTest {
        storage.put(SecureStorageAntifraudConsentRepository.KEY, "lixo")

        assertEquals(ConsentStatus.UNDECIDED, SecureStorageAntifraudConsentRepository(storage).current())
    }

    @Test
    fun `status flow emits the stored decision and then every change`() = runTest {
        storage.put(SecureStorageAntifraudConsentRepository.KEY, "denied")
        val repository = SecureStorageAntifraudConsentRepository(storage)

        repository.status.test {
            assertEquals(ConsentStatus.DENIED, awaitItem())
            repository.setGranted(true)
            assertEquals(ConsentStatus.GRANTED, awaitItem())
        }
    }

    // --- Identificador do aparelho -------------------------------------------------------------------

    @Test
    fun `device id is generated once and then reused`() = runTest {
        var generated = 0
        val provider = SecureStorageDeviceIdProvider(storage, generate = { "id-${++generated}" })

        assertEquals("id-1", provider.get())
        assertEquals("id-1", provider.get())
        assertEquals("id-1", SecureStorageDeviceIdProvider(storage, generate = { "outro" }).get())
        assertEquals(1, generated)
    }

    @Test
    fun `reset erases the id and the next one is different`() = runTest {
        val provider = SecureStorageDeviceIdProvider(storage)
        val first = provider.get()

        provider.reset()

        assertNull(storage.entries[SecureStorageDeviceIdProvider.KEY])
        assertNotEquals(first, provider.get())
    }

    @Test
    fun `default device id is a random uuid, not a hardware identifier`() = runTest {
        val id = SecureStorageDeviceIdProvider(storage).get()

        assertEquals(36, id.length)
        assertEquals(5, id.split("-").size)
    }
}
