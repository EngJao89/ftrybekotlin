package br.com.ftrybe.domain.auth

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

private class FakeVault : AuthenticatedVault {
    val calls = mutableListOf<String>()
    var availability = BiometricAvailability.AVAILABLE
    var secret = byteArrayOf(1, 2, 3)

    override suspend fun availability() = availability.also { calls += "availability" }

    override suspend fun confirm(prompt: AuthPrompt): VaultResult<Unit> {
        calls += "confirm:${prompt.title}"
        return VaultResult.Success(Unit)
    }

    override suspend fun put(name: String, secret: ByteArray, prompt: AuthPrompt): VaultResult<Unit> {
        calls += "put:$name"
        this.secret = secret
        return VaultResult.Success(Unit)
    }

    override suspend fun get(name: String, prompt: AuthPrompt): VaultResult<ByteArray> {
        calls += "get:$name"
        return VaultResult.Success(secret)
    }

    override suspend fun contains(name: String) = true

    override suspend fun remove(name: String) {
        calls += "remove:$name"
    }

    override suspend fun reset() {
        calls += "reset"
    }
}

class AuthenticatedVaultUseCasesTest {
    private val vault = FakeVault()
    private val prompt = AuthPrompt(title = "Confirme", subtitle = "Operação sensível", cancelLabel = "Cancelar")

    @Test
    fun `availability use case reports what the vault reports`() = runTest {
        vault.availability = BiometricAvailability.NOT_ENROLLED

        assertEquals(BiometricAvailability.NOT_ENROLLED, GetBiometricAvailabilityUseCase(vault)())
    }

    @Test
    fun `confirm use case delegates to the vault`() = runTest {
        val result = ConfirmSensitiveOperationUseCase(vault)(prompt)

        assertTrue(result is VaultResult.Success)
        assertEquals(listOf("confirm:Confirme"), vault.calls)
    }

    @Test
    fun `protect and reveal use cases round trip through the vault`() = runTest {
        val secret = byteArrayOf(9, 8, 7)

        ProtectSecretUseCase(vault)("token", secret, prompt)
        val revealed = RevealSecretUseCase(vault)("token", prompt)

        assertArrayEquals(secret, (revealed as VaultResult.Success).value)
        assertEquals(listOf("put:token", "get:token"), vault.calls)
    }

    @Test
    fun `clear use case resets the vault`() = runTest {
        ClearProtectedSecretsUseCase(vault)()

        assertEquals(listOf("reset"), vault.calls)
    }

    @Test
    fun `auth prompt subtitle is optional`() {
        assertEquals(null, AuthPrompt(title = "t", cancelLabel = "c").subtitle)
    }
}
