package br.com.ftrybe.data.security.crypto

import java.nio.ByteBuffer
import java.security.GeneralSecurityException
import javax.crypto.Cipher
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * AES-256-GCM. O IV é gerado aleatoriamente a cada [encrypt] (nunca reutilizado) e viaja junto do
 * payload: `[tamanho do IV: 1 byte][IV][texto cifrado + tag GCM de 128 bits]`.
 *
 * [aad] (dados associados) vincula o payload ao seu contexto: um blob cifrado para outra finalidade
 * com a mesma chave não é aceito aqui.
 *
 * A chave vem de [keyProvider], que em produção devolve uma chave do Android Keystore ([KeystoreKeyProvider]).
 */
class AesGcmDataCipher(
    private val keyProvider: () -> SecretKey,
    private val aad: ByteArray = ByteArray(0),
) : DataCipher {

    override fun encrypt(plain: ByteArray): ByteArray {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, keyProvider())
        if (aad.isNotEmpty()) cipher.updateAAD(aad)
        val iv = cipher.iv
        val encrypted = cipher.doFinal(plain)
        return ByteBuffer.allocate(1 + iv.size + encrypted.size)
            .put(iv.size.toByte())
            .put(iv)
            .put(encrypted)
            .array()
    }

    override fun decrypt(payload: ByteArray): ByteArray {
        if (payload.isEmpty()) throw GeneralSecurityException("Payload vazio")
        val buffer = ByteBuffer.wrap(payload)
        val ivSize = buffer.get().toInt() and 0xFF
        if (ivSize != IV_SIZE_BYTES || buffer.remaining() <= ivSize) {
            throw GeneralSecurityException("Payload inválido")
        }
        val iv = ByteArray(ivSize).also(buffer::get)
        val encrypted = ByteArray(buffer.remaining()).also(buffer::get)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, keyProvider(), GCMParameterSpec(TAG_SIZE_BITS, iv))
        if (aad.isNotEmpty()) cipher.updateAAD(aad)
        return cipher.doFinal(encrypted)
    }

    private companion object {
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val IV_SIZE_BYTES = 12
        const val TAG_SIZE_BITS = 128
    }
}
