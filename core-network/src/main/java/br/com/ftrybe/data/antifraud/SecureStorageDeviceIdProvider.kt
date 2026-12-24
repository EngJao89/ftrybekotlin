package br.com.ftrybe.data.antifraud

import br.com.ftrybe.domain.antifraud.DeviceIdProvider
import br.com.ftrybe.domain.storage.SecureStorage
import java.util.UUID
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Identificador do app neste aparelho: um UUID aleatório criado na primeira consulta e guardado no
 * [SecureStorage]. Propositalmente **não** usa `ANDROID_ID`, IMEI ou número de série (minimização/LGPD): não
 * é um identificador de hardware, não é compartilhado com outros apps e some ao reinstalar o app ou revogar
 * o consentimento.
 */
class SecureStorageDeviceIdProvider(
    private val storage: SecureStorage,
    private val generate: () -> String = { UUID.randomUUID().toString() },
) : DeviceIdProvider {

    private val mutex = Mutex()

    override suspend fun get(): String = mutex.withLock {
        storage.get(KEY) ?: generate().also { storage.put(KEY, it) }
    }

    override suspend fun reset() {
        mutex.withLock { storage.remove(KEY) }
    }

    companion object {
        const val KEY = "antifraud_device_id"
    }
}
