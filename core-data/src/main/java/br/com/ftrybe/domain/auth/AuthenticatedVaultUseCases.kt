package br.com.ftrybe.domain.auth

/** Indica se o aparelho consegue autenticar o usuário (para decidir se oferece a opção na UI). */
class GetBiometricAvailabilityUseCase(private val vault: AuthenticatedVault) {
    suspend operator fun invoke(): BiometricAvailability = vault.availability()
}

/**
 * Passo extra de autenticação antes de uma operação sensível (MASVS-AUTH-3). A operação só deve seguir com
 * [VaultResult.Success]; qualquer outro resultado significa "não autorizada".
 */
class ConfirmSensitiveOperationUseCase(private val vault: AuthenticatedVault) {
    suspend operator fun invoke(prompt: AuthPrompt): VaultResult<Unit> = vault.confirm(prompt)
}

/** Guarda um segredo (token, chave de sessão) cifrado e liberado só com o usuário presente. */
class ProtectSecretUseCase(private val vault: AuthenticatedVault) {
    suspend operator fun invoke(name: String, secret: ByteArray, prompt: AuthPrompt): VaultResult<Unit> =
        vault.put(name, secret, prompt)
}

/** Recupera um segredo protegido. O chamador deve zerar o array depois de usá-lo. */
class RevealSecretUseCase(private val vault: AuthenticatedVault) {
    suspend operator fun invoke(name: String, prompt: AuthPrompt): VaultResult<ByteArray> =
        vault.get(name, prompt)
}

/** Descarta chave e segredos protegidos (logout, troca de conta, reset). */
class ClearProtectedSecretsUseCase(private val vault: AuthenticatedVault) {
    suspend operator fun invoke() = vault.reset()
}
