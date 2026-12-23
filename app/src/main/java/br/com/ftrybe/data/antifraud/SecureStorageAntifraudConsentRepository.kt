package br.com.ftrybe.data.antifraud

import br.com.ftrybe.domain.antifraud.AntifraudConsentRepository
import br.com.ftrybe.domain.antifraud.ConsentStatus
import br.com.ftrybe.domain.storage.SecureStorage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Guarda a decisão do usuário no [SecureStorage] (criptografado) e a mantém em memória para que todas as
 * telas e o interceptor enxerguem a mesma decisão assim que ela muda. Deve ser um singleton.
 */
class SecureStorageAntifraudConsentRepository(
    private val storage: SecureStorage,
) : AntifraudConsentRepository {

    private val state = MutableStateFlow<ConsentStatus?>(null)
    private val mutex = Mutex()

    override val status: Flow<ConsentStatus> = flow {
        current()
        emitAll(state.filterNotNull())
    }

    override suspend fun current(): ConsentStatus =
        state.value ?: mutex.withLock { state.value ?: load().also { state.value = it } }

    override suspend fun setGranted(granted: Boolean) {
        mutex.withLock {
            storage.put(KEY, if (granted) GRANTED else DENIED)
            state.value = if (granted) ConsentStatus.GRANTED else ConsentStatus.DENIED
        }
    }

    private suspend fun load(): ConsentStatus = when (storage.get(KEY)) {
        GRANTED -> ConsentStatus.GRANTED
        DENIED -> ConsentStatus.DENIED
        else -> ConsentStatus.UNDECIDED
    }

    companion object {
        const val KEY = "antifraud_consent"
        private const val GRANTED = "granted"
        private const val DENIED = "denied"
    }
}
