package br.com.ftrybe.testing

import br.com.ftrybe.domain.antifraud.AntifraudConsentRepository
import br.com.ftrybe.domain.antifraud.ConsentStatus
import br.com.ftrybe.domain.antifraud.DeviceIdProvider
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/** Consentimento em memória; [error] simula falha de leitura/gravação. */
class FakeAntifraudConsentRepository(
    initial: ConsentStatus = ConsentStatus.UNDECIDED,
    var error: Exception? = null,
) : AntifraudConsentRepository {
    private val state = MutableStateFlow(initial)
    override val status: Flow<ConsentStatus> = state.map { error?.let { e -> throw e } ?: it }
    override suspend fun current(): ConsentStatus = error?.let { throw it } ?: state.value
    override suspend fun setGranted(granted: Boolean) {
        error?.let { throw it }
        state.value = if (granted) ConsentStatus.GRANTED else ConsentStatus.DENIED
    }
}

class FakeDeviceIdProvider(var id: String = "device-id-de-teste", var error: Exception? = null) : DeviceIdProvider {
    var resets = 0
        private set
    var calls = 0
        private set

    override suspend fun get(): String {
        calls++
        return error?.let { throw it } ?: id
    }

    override suspend fun reset() {
        resets++
    }
}
