package br.com.ftrybe.data.security.crypto

import java.security.GeneralSecurityException
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.fail
import org.junit.Test

class AesGcmDataCipherTest {

    private fun newKey(): SecretKey = KeyGenerator.getInstance("AES").apply { init(256) }.generateKey()

    private val key = newKey()
    private val cipher = AesGcmDataCipher({ key }, aad = "ctx".encodeToByteArray())
    private val secret = "token-super-secreto".encodeToByteArray()

    @Test
    fun `round trip returns the original bytes`() {
        assertArrayEquals(secret, cipher.decrypt(cipher.encrypt(secret)))
    }

    @Test
    fun `payload does not contain the plain text`() {
        val payload = cipher.encrypt(secret).decodeToString()
        assertFalse(payload.contains("token-super-secreto"))
    }

    @Test
    fun `each encryption uses a different IV`() {
        assertFalse(cipher.encrypt(secret).contentEquals(cipher.encrypt(secret)))
    }

    @Test
    fun `tampered payload is rejected`() {
        val payload = cipher.encrypt(secret)
        payload[payload.lastIndex] = (payload.last().toInt() xor 1).toByte()
        assertRejected { cipher.decrypt(payload) }
    }

    @Test
    fun `different key is rejected`() {
        val payload = cipher.encrypt(secret)
        val other = newKey()
        assertRejected { AesGcmDataCipher({ other }, aad = "ctx".encodeToByteArray()).decrypt(payload) }
    }

    @Test
    fun `different context is rejected`() {
        val payload = cipher.encrypt(secret)
        assertRejected { AesGcmDataCipher({ key }, aad = "outro".encodeToByteArray()).decrypt(payload) }
    }

    @Test
    fun `empty or truncated payload is rejected`() {
        assertRejected { cipher.decrypt(ByteArray(0)) }
        assertRejected { cipher.decrypt(cipher.encrypt(secret).copyOf(5)) }
    }

    private fun assertRejected(block: () -> Unit) {
        try {
            block()
            fail("Payload deveria ser rejeitado")
        } catch (_: GeneralSecurityException) {
            // esperado
        }
    }
}
