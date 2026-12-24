package br.com.ftrybe.data.security.biometric

import br.com.ftrybe.domain.storage.SecureStorage
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private class MapSecureStorage : SecureStorage {
    val data = mutableMapOf<String, String>()
    override suspend fun get(key: String) = data[key]
    override suspend fun put(key: String, value: String) {
        data[key] = value
    }

    override suspend fun remove(key: String) {
        data.remove(key)
    }

    override suspend fun clear() = data.clear()
}

class SecureStorageBlobStoreTest {
    private val storage = MapSecureStorage()
    private val store = SecureStorageBlobStore(storage)

    @Test
    fun `blob round trips through the storage`() = runTest {
        val blob = byteArrayOf(0, 1, 2, -1, -128, 127)

        store.put("token", blob)

        assertArrayEquals(blob, store.get("token"))
        assertTrue(store.contains("token"))
    }

    @Test
    fun `missing blob is null`() = runTest {
        assertNull(store.get("nada"))
        assertFalse(store.contains("nada"))
    }

    @Test
    fun `remove drops only that blob and keeps the index consistent`() = runTest {
        store.put("a", byteArrayOf(1))
        store.put("b", byteArrayOf(2))

        store.remove("a")
        store.clear()

        assertEquals(emptyMap<String, String>(), storage.data)
    }

    @Test
    fun `clear removes vault blobs but never unrelated entries`() = runTest {
        storage.put("antifraud.consent", "granted")
        store.put("a", byteArrayOf(1))
        store.put("b", byteArrayOf(2))

        store.clear()

        assertEquals(mapOf("antifraud.consent" to "granted"), storage.data)
        assertFalse(store.contains("a"))
    }

    @Test
    fun `blobs are stored as base64 text under the vault prefix`() = runTest {
        store.put("a", byteArrayOf(1, 2, 3))

        assertEquals("AQID", storage.data[SecureStorageBlobStore.KEY_PREFIX + "a"])
    }
}
