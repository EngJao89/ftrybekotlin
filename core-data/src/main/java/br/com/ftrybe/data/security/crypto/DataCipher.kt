package br.com.ftrybe.data.security.crypto

/** Criptografia autenticada de blobs de bytes usada pelo armazenamento local. */
interface DataCipher {
    /** Retorna um payload autocontido (IV + texto cifrado + tag de autenticação). */
    fun encrypt(plain: ByteArray): ByteArray

    /** Reverte [encrypt]; lança [java.security.GeneralSecurityException] se o payload foi adulterado ou a chave é outra. */
    fun decrypt(payload: ByteArray): ByteArray
}
