package br.com.ftrybe.data.security.biometric

import br.com.ftrybe.core.logging.AppLogger
import br.com.ftrybe.domain.auth.AuthPrompt
import br.com.ftrybe.domain.auth.AuthenticatedVault
import br.com.ftrybe.domain.auth.BiometricAvailability
import br.com.ftrybe.domain.auth.VaultResult
import java.security.GeneralSecurityException
import javax.crypto.Cipher
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

/**
 * [AuthenticatedVault] sobre uma chave do Keystore que exige o usuário (FTR-41).
 *
 * Cada operação segue o mesmo caminho: pega uma [Cipher] da chave (ainda bloqueada) → o
 * [CipherAuthenticator] pede biometria/PIN e a libera → só então ela cifra/decifra. Segredos ficam em disco
 * como `[tamanhoIv][iv][cifrado+tag]`, com o nome do segredo como AAD (um blob não pode ser trocado por outro).
 *
 * Mudança de biometria/bloqueio de tela invalida a chave: o cofre apaga a chave e os blobs (inúteis sem ela) e
 * responde [VaultResult.KeyInvalidated]; a feature deve pedir ao usuário que reautentique e grave de novo.
 */
class KeystoreAuthenticatedVault(
    private val keyStore: AuthKeyStore,
    private val authenticator: CipherAuthenticator,
    private val blobs: ProtectedBlobStore,
    private val availabilityChecker: BiometricAvailabilityChecker,
    private val dispatcher: CoroutineDispatcher,
) : AuthenticatedVault {

    override suspend fun availability(): BiometricAvailability = availabilityChecker.check()

    override suspend fun confirm(prompt: AuthPrompt): VaultResult<Unit> =
        withAvailableAuthentication {
            when (val authorized = authorize(prompt) { keyStore.encryptCipher() }) {
                is Authorized.Ok -> VaultResult.Success(Unit)
                is Authorized.Stop -> authorized.result
            }
        }

    override suspend fun put(name: String, secret: ByteArray, prompt: AuthPrompt): VaultResult<Unit> {
        requireValid(name)
        return withAvailableAuthentication {
            when (val authorized = authorize(prompt) { keyStore.encryptCipher() }) {
                is Authorized.Stop -> authorized.result
                is Authorized.Ok -> seal(authorized.cipher, name, secret)
            }
        }
    }

    override suspend fun get(name: String, prompt: AuthPrompt): VaultResult<ByteArray> {
        requireValid(name)
        return withAvailableAuthentication {
            val blob = withContext(dispatcher) { blobs.get(name) }
                ?: return@withAvailableAuthentication VaultResult.NotFound
            val parsed = parse(blob) ?: return@withAvailableAuthentication VaultResult.Failed
            when (val authorized = authorize(prompt) { keyStore.decryptCipher(parsed.iv) }) {
                is Authorized.Stop -> authorized.result
                is Authorized.Ok -> open(authorized.cipher, name, parsed.ciphertext)
            }
        }
    }

    override suspend fun contains(name: String): Boolean {
        requireValid(name)
        return withContext(dispatcher) { blobs.contains(name) }
    }

    override suspend fun remove(name: String) {
        requireValid(name)
        withContext(dispatcher) { blobs.remove(name) }
    }

    private fun requireValid(name: String) =
        require(VALID_SECRET_NAME.matches(name)) { "Nome de segredo inválido (use $VALID_SECRET_NAME)" }

    override suspend fun reset() = withContext(dispatcher) {
        keyStore.delete()
        blobs.clear()
    }

    private suspend fun <T> withAvailableAuthentication(block: suspend () -> VaultResult<T>): VaultResult<T> {
        val availability = availabilityChecker.check()
        return if (availability == BiometricAvailability.AVAILABLE) block() else VaultResult.Unavailable(availability)
    }

    private sealed interface Authorized {
        data class Ok(val cipher: Cipher) : Authorized
        data class Stop(val result: VaultResult<Nothing>) : Authorized
    }

    private suspend fun authorize(prompt: AuthPrompt, newCipher: () -> Cipher): Authorized {
        val cipher = try {
            withContext(dispatcher) { newCipher() }
        } catch (_: KeyInvalidatedException) {
            AppLogger.w(TAG, "Chave invalidada pelo sistema; cofre reiniciado")
            reset()
            return Authorized.Stop(VaultResult.KeyInvalidated)
        } catch (_: KeyUnavailableException) {
            AppLogger.w(TAG, "Chave indisponível no Keystore")
            return Authorized.Stop(VaultResult.Failed)
        }
        return when (val result = authenticator.authenticate(cipher, prompt)) {
            is CipherAuthResult.Success -> Authorized.Ok(result.cipher)
            CipherAuthResult.Cancelled -> Authorized.Stop(VaultResult.Cancelled)
            CipherAuthResult.LockedOut -> Authorized.Stop(VaultResult.LockedOut)
            is CipherAuthResult.Unavailable -> Authorized.Stop(VaultResult.Unavailable(result.reason))
            CipherAuthResult.Failed -> Authorized.Stop(VaultResult.Failed)
        }
    }

    private suspend fun seal(cipher: Cipher, name: String, secret: ByteArray): VaultResult<Unit> =
        withContext(dispatcher) {
            try {
                cipher.updateAAD(name.toByteArray(Charsets.UTF_8))
                val ciphertext = cipher.doFinal(secret)
                blobs.put(name, pack(cipher.iv, ciphertext))
                VaultResult.Success(Unit)
            } catch (_: GeneralSecurityException) {
                AppLogger.w(TAG, "Falha ao cifrar o segredo")
                VaultResult.Failed
            }
        }

    private suspend fun open(cipher: Cipher, name: String, ciphertext: ByteArray): VaultResult<ByteArray> =
        withContext(dispatcher) {
            try {
                cipher.updateAAD(name.toByteArray(Charsets.UTF_8))
                VaultResult.Success(cipher.doFinal(ciphertext))
            } catch (_: GeneralSecurityException) {
                // Blob adulterado, trocado de nome ou corrompido: a autenticação do GCM falhou.
                AppLogger.w(TAG, "Falha ao decifrar o segredo")
                VaultResult.Failed
            }
        }

    private class Blob(val iv: ByteArray, val ciphertext: ByteArray)

    private fun pack(iv: ByteArray, ciphertext: ByteArray): ByteArray =
        byteArrayOf(iv.size.toByte()) + iv + ciphertext

    private fun parse(blob: ByteArray): Blob? {
        val ivLength = blob.firstOrNull()?.toInt()?.and(0xFF) ?: return null
        if (ivLength == 0 || blob.size <= 1 + ivLength) return null
        return Blob(blob.copyOfRange(1, 1 + ivLength), blob.copyOfRange(1 + ivLength, blob.size))
    }

    private companion object {
        const val TAG = "AuthenticatedVault"
    }
}
