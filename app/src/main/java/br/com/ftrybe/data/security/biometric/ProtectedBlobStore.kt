package br.com.ftrybe.data.security.biometric

import br.com.ftrybe.domain.storage.SecureStorage
import java.util.Base64
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Nomes de segredos aceitos: sem separadores nem espaços, para que o índice do storage seja inequívoco. */
val VALID_SECRET_NAME = Regex("[A-Za-z0-9._-]{1,64}")

/**
 * Guarda os blobs **já cifrados** pelo cofre. Nada aqui é segredo em claro: sem a chave do Keystore (que
 * exige o usuário) os bytes não valem nada.
 */
interface ProtectedBlobStore {
    suspend fun get(name: String): ByteArray?

    suspend fun put(name: String, blob: ByteArray)

    suspend fun contains(name: String): Boolean

    suspend fun remove(name: String)

    /** Remove todos os blobs deste cofre (e só eles). */
    suspend fun clear()
}

/**
 * [ProtectedBlobStore] sobre o [SecureStorage] do app (DataStore criptografado com chave do Keystore): os blobs
 * ficam sob o prefixo [KEY_PREFIX] e os nomes são indexados para que [clear] não apague o resto do storage.
 * Defesa em profundidade: o blob já vem cifrado pela chave com autenticação do usuário.
 */
class SecureStorageBlobStore(private val storage: SecureStorage) : ProtectedBlobStore {
    private val mutex = Mutex()

    override suspend fun get(name: String): ByteArray? =
        storage.get(KEY_PREFIX + name)?.let { Base64.getDecoder().decode(it) }

    override suspend fun put(name: String, blob: ByteArray) = mutex.withLock {
        storage.put(KEY_PREFIX + name, Base64.getEncoder().encodeToString(blob))
        writeIndex(readIndex() + name)
    }

    override suspend fun contains(name: String): Boolean = storage.get(KEY_PREFIX + name) != null

    override suspend fun remove(name: String) = mutex.withLock {
        storage.remove(KEY_PREFIX + name)
        writeIndex(readIndex() - name)
    }

    override suspend fun clear() = mutex.withLock {
        readIndex().forEach { storage.remove(KEY_PREFIX + it) }
        storage.remove(INDEX_KEY)
    }

    private suspend fun readIndex(): Set<String> =
        storage.get(INDEX_KEY)?.split(SEPARATOR)?.filter { it.isNotEmpty() }?.toSet() ?: emptySet()

    private suspend fun writeIndex(names: Set<String>) {
        if (names.isEmpty()) storage.remove(INDEX_KEY) else storage.put(INDEX_KEY, names.joinToString(SEPARATOR))
    }

    companion object {
        const val KEY_PREFIX = "vault.blob."
        private const val INDEX_KEY = "vault.index"
        private const val SEPARATOR = "\n"
    }
}
