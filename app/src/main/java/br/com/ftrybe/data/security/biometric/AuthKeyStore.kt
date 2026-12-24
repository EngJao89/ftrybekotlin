package br.com.ftrybe.data.security.biometric

import javax.crypto.Cipher

/** A chave foi invalidada pelo sistema (biometria cadastrada/alterada ou bloqueio de tela removido). */
class KeyInvalidatedException(cause: Throwable? = null) : Exception("Chave invalidada pelo sistema", cause)

/** Não foi possível obter ou criar a chave (sem bloqueio de tela seguro, Keystore indisponível etc.). */
class KeyUnavailableException(cause: Throwable? = null) : Exception("Chave indisponível", cause)

/**
 * Fábrica de [Cipher]s AES/GCM sobre a chave de autenticação do usuário. O material da chave nunca é exposto:
 * quem usa só recebe cifras prontas, que o sistema só deixa operar depois que o usuário se autentica.
 */
interface AuthKeyStore {
    /** Cifra para criptografar; o IV é gerado pelo provedor (`cipher.iv`). */
    @Throws(KeyInvalidatedException::class, KeyUnavailableException::class)
    fun encryptCipher(): Cipher

    /** Cifra para descriptografar com o [iv] usado na criptografia. */
    @Throws(KeyInvalidatedException::class, KeyUnavailableException::class)
    fun decryptCipher(iv: ByteArray): Cipher

    /** Remove a chave (a próxima operação cria outra). */
    fun delete()
}

/** O que o sistema garante sobre a chave: usado em logs de diagnóstico e nos testes em aparelho. */
data class AuthKeyInfo(
    val userAuthenticationRequired: Boolean,
    val insideSecureHardware: Boolean,
    val strongBoxBacked: Boolean,
    val invalidatedByBiometricEnrollment: Boolean,
)
