package br.com.ftrybe.data.storage

import androidx.datastore.core.DataStore
import androidx.datastore.core.DataStoreFactory
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import br.com.ftrybe.data.security.crypto.AesGcmDataCipher
import br.com.ftrybe.data.security.crypto.DataCipher
import java.io.File
import javax.crypto.KeyGenerator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class DataStoreSecureStorageTest {

    private val key = KeyGenerator.getInstance("AES").apply { init(256) }.generateKey()
    private val cipher: DataCipher = AesGcmDataCipher({ key })
    private lateinit var file: File
    private lateinit var scope: CoroutineScope

    @Before
    fun setUp() {
        file = File.createTempFile("secure_store", ".enc").also { it.delete() }
        scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    }

    @After
    fun tearDown() {
        scope.cancel()
        file.delete()
    }

    private fun newDataStore(dataCipher: DataCipher = cipher): DataStore<SecureStoreDto> =
        DataStoreFactory.create(
            serializer = EncryptedSecureStoreSerializer(dataCipher),
            corruptionHandler = ReplaceFileCorruptionHandler { SecureStoreDto() },
            scope = scope,
            produceFile = { file },
        )

    @Test
    fun `stores and reads values`() = runBlocking {
        val storage = DataStoreSecureStorage(newDataStore())
        assertNull(storage.get("token"))
        storage.put("token", "abc123")
        storage.put("email", "usuario@ftrybe.com.br")
        assertEquals("abc123", storage.get("token"))
        storage.remove("token")
        assertNull(storage.get("token"))
        assertEquals("usuario@ftrybe.com.br", storage.get("email"))
        storage.clear()
        assertNull(storage.get("email"))
    }

    @Test
    fun `nothing sensitive is written to disk in plain text`() = runBlocking {
        DataStoreSecureStorage(newDataStore()).put("token", "valor-sensivel-xyz")
        val raw = file.readBytes().decodeToString()
        assertTrue(file.length() > 0)
        assertFalse(raw.contains("valor-sensivel-xyz"))
        assertFalse(raw.contains("token"))
    }

    @Test
    fun `data survives a new instance with the same key`() = runBlocking {
        DataStoreSecureStorage(newDataStore()).put("token", "abc123")
        scope.cancel()
        scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        assertEquals("abc123", DataStoreSecureStorage(newDataStore()).get("token"))
    }

    @Test
    fun `unreadable file (lost key) restarts empty instead of crashing`() = runBlocking {
        DataStoreSecureStorage(newDataStore()).put("token", "abc123")
        scope.cancel()
        scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        val otherKey = KeyGenerator.getInstance("AES").apply { init(256) }.generateKey()
        val storage = DataStoreSecureStorage(newDataStore(AesGcmDataCipher({ otherKey })))
        assertNull(storage.get("token"))
        storage.put("token", "novo")
        assertEquals("novo", storage.get("token"))
    }
}
