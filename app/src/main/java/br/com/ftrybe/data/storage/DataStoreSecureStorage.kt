package br.com.ftrybe.data.storage

import androidx.datastore.core.DataStore
import br.com.ftrybe.domain.storage.SecureStorage
import kotlinx.coroutines.flow.first

/** [SecureStorage] sobre um [DataStore] cujo arquivo é criptografado por [EncryptedSecureStoreSerializer]. */
class DataStoreSecureStorage(
    private val dataStore: DataStore<SecureStoreDto>,
) : SecureStorage {

    override suspend fun get(key: String): String? = dataStore.data.first().entries[key]

    override suspend fun put(key: String, value: String) {
        dataStore.updateData { it.copy(entries = it.entries + (key to value)) }
    }

    override suspend fun remove(key: String) {
        dataStore.updateData { it.copy(entries = it.entries - key) }
    }

    override suspend fun clear() {
        dataStore.updateData { SecureStoreDto() }
    }
}
