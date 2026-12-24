package br.com.ftrybe.data.security.biometric

import br.com.ftrybe.domain.auth.AuthPrompt
import br.com.ftrybe.domain.auth.BiometricAvailability
import javax.crypto.Cipher

/** Resultado de pedir ao usuário que autorize o uso de um [Cipher] vinculado à chave. */
sealed interface CipherAuthResult {
    /** [cipher] já está autorizado: o sistema só o libera após a autenticação do usuário. */
    data class Success(val cipher: Cipher) : CipherAuthResult

    data object Cancelled : CipherAuthResult

    data object LockedOut : CipherAuthResult

    data class Unavailable(val reason: BiometricAvailability) : CipherAuthResult

    data object Failed : CipherAuthResult
}

/** Mostra o diálogo do sistema e devolve o [Cipher] autorizado (`BiometricPrompt` + `CryptoObject`). */
fun interface CipherAuthenticator {
    suspend fun authenticate(cipher: Cipher, prompt: AuthPrompt): CipherAuthResult
}
