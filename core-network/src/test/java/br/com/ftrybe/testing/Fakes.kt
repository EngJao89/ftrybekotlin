package br.com.ftrybe.testing

import br.com.ftrybe.domain.antifraud.AntifraudConsentRepository
import br.com.ftrybe.domain.antifraud.CoarseLocation
import br.com.ftrybe.domain.antifraud.ConsentStatus
import br.com.ftrybe.domain.antifraud.DeviceIdProvider
import br.com.ftrybe.domain.antifraud.LocationSource
import br.com.ftrybe.domain.antifraud.NetworkSignalSource
import br.com.ftrybe.domain.antifraud.TimeSource
import br.com.ftrybe.domain.security.DeviceIntegrityChecker
import br.com.ftrybe.domain.security.DeviceIntegrityReport
import br.com.ftrybe.domain.storage.SecureStorage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/** [SecureStorage] em memória (a criptografia real é coberta por `DataStoreSecureStorageTest`). */
class InMemorySecureStorage : SecureStorage {
    val entries = mutableMapOf<String, String>()
    override suspend fun get(key: String) = entries[key]
    override suspend fun put(key: String, value: String) {
        entries[key] = value
    }
    override suspend fun remove(key: String) {
        entries.remove(key)
    }
    override suspend fun clear() = entries.clear()
}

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

class FakeNetworkSignalSource(var vpn: Boolean? = false, var error: Exception? = null) : NetworkSignalSource {
    var calls = 0
        private set

    override fun isVpnActive(): Boolean? {
        calls++
        return error?.let { throw it } ?: vpn
    }
}

class FakeLocationSource(var location: CoarseLocation? = null, var error: Exception? = null) : LocationSource {
    var calls = 0
        private set

    override suspend fun coarseLocation(): CoarseLocation? {
        calls++
        return error?.let { throw it } ?: location
    }
}

/** Relógio controlável. */
class FakeTimeSource(var now: Long = 1_700_000_000_000L) : TimeSource {
    override fun nowMillis() = now
}

/** Devolve [report] ou, se [error] estiver definido, lança-o (simula falha na detecção). Conta as chamadas. */
class FakeDeviceIntegrityChecker(
    var report: DeviceIntegrityReport = DeviceIntegrityReport.Clean,
    var error: Exception? = null,
) : DeviceIntegrityChecker {
    var calls = 0
        private set

    override suspend fun check(): DeviceIntegrityReport {
        calls++
        return error?.let { throw it } ?: report
    }
}
