package br.com.ftrybe.data.security.biometric

import br.com.ftrybe.domain.auth.AuthPrompt
import br.com.ftrybe.domain.auth.BiometricAvailability
import br.com.ftrybe.domain.auth.VaultResult
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test

/** Chave AES em software: reproduz o contrato do Keystore (cifra pronta por operação) sem o aparelho. */
private class SoftwareAuthKeyStore : AuthKeyStore {
    private var key: SecretKey? = null
    var invalidated = false
    var deleteCalls = 0
        private set
    var unavailable = false

    private fun key(): SecretKey =
        key ?: KeyGenerator.getInstance("AES").apply { init(256) }.generateKey().also { key = it }

    override fun encryptCipher(): Cipher {
        if (invalidated) throw KeyInvalidatedException()
        if (unavailable) throw KeyUnavailableException()
        return Cipher.getInstance("AES/GCM/NoPadding").apply { init(Cipher.ENCRYPT_MODE, key()) }
    }

    override fun decryptCipher(iv: ByteArray): Cipher {
        if (invalidated || key == null) throw KeyInvalidatedException()
        if (unavailable) throw KeyUnavailableException()
        return Cipher.getInstance("AES/GCM/NoPadding")
            .apply { init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, iv)) }
    }

    override fun delete() {
        deleteCalls++
        key = null
        invalidated = false
    }
}

private fun VaultResult<*>.assertSuccess() =
    assertTrue("esperava Success, veio $this", this is VaultResult.Success<*>)

@Suppress("UNCHECKED_CAST")
private fun <T> VaultResult<T>.value(): T = (this as VaultResult.Success<T>).value

private class InMemoryBlobStore : ProtectedBlobStore {
    val data = mutableMapOf<String, ByteArray>()
    override suspend fun get(name: String) = data[name]
    override suspend fun put(name: String, blob: ByteArray) {
        data[name] = blob
    }

    override suspend fun contains(name: String) = name in data
    override suspend fun remove(name: String) {
        data.remove(name)
    }

    override suspend fun clear() = data.clear()
}

private class ScriptedAuthenticator(var next: (Cipher) -> CipherAuthResult = { CipherAuthResult.Success(it) }) :
    CipherAuthenticator {
    var calls = 0
        private set

    override suspend fun authenticate(cipher: Cipher, prompt: AuthPrompt): CipherAuthResult {
        calls++
        return next(cipher)
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class KeystoreAuthenticatedVaultTest {
    private val prompt = AuthPrompt(title = "Confirme", cancelLabel = "Cancelar")
    private val keys = SoftwareAuthKeyStore()
    private val blobs = InMemoryBlobStore()
    private val authenticator = ScriptedAuthenticator()
    private var availability = BiometricAvailability.AVAILABLE
    private lateinit var vault: KeystoreAuthenticatedVault

    @Before
    fun setUp() {
        vault = KeystoreAuthenticatedVault(
            keyStore = keys,
            authenticator = authenticator,
            blobs = blobs,
            availabilityChecker = { availability },
            dispatcher = UnconfinedTestDispatcher(),
        )
    }

    private fun secret() = ByteArray(32).also(SecureRandom()::nextBytes)

    @Test
    fun `put e get devolvem o segredo original`() = runTest {
        val secret = secret()
        vault.put("token", secret, prompt).assertSuccess()

        val result = vault.get("token", prompt)

        assertArrayEquals(secret, result.value())
        assertEquals(2, authenticator.calls)
    }

    @Test
    fun `o blob em disco nao contem o segredo em claro`() = runTest {
        val secret = "segredo-super-reconhecivel".encodeToByteArray()
        vault.put("token", secret, prompt)

        val blob = blobs.get("token")!!

        assertFalse(String(blob, Charsets.ISO_8859_1).contains("segredo-super-reconhecivel"))
        assertTrue(blob.size > secret.size)
    }

    @Test
    fun `cada gravacao usa um IV novo`() = runTest {
        val secret = secret()
        vault.put("a", secret, prompt)
        vault.put("b", secret, prompt)

        val ivA = blobs.get("a")!!.copyOfRange(1, 13)
        val ivB = blobs.get("b")!!.copyOfRange(1, 13)

        assertFalse(ivA.contentEquals(ivB))
    }

    @Test
    fun `get de segredo inexistente devolve NotFound sem pedir autenticacao`() = runTest {
        assertEquals(VaultResult.NotFound, vault.get("nada", prompt))
        assertEquals(0, authenticator.calls)
    }

    @Test
    fun `usuario cancela na gravacao e nada e salvo`() = runTest {
        authenticator.next = { CipherAuthResult.Cancelled }

        assertEquals(VaultResult.Cancelled, vault.put("token", secret(), prompt))
        assertFalse(vault.contains("token"))
    }

    @Test
    fun `usuario cancela na leitura e o segredo continua guardado`() = runTest {
        vault.put("token", secret(), prompt)
        authenticator.next = { CipherAuthResult.Cancelled }

        assertEquals(VaultResult.Cancelled, vault.get("token", prompt))
        assertTrue(vault.contains("token"))
    }

    @Test
    fun `bloqueio por tentativas e repassado`() = runTest {
        authenticator.next = { CipherAuthResult.LockedOut }

        assertEquals(VaultResult.LockedOut, vault.confirm(prompt))
    }

    @Test
    fun `sem biometria cadastrada nao chega a mostrar o dialogo`() = runTest {
        availability = BiometricAvailability.NOT_ENROLLED

        assertEquals(VaultResult.Unavailable(BiometricAvailability.NOT_ENROLLED), vault.put("t", secret(), prompt))
        assertEquals(VaultResult.Unavailable(BiometricAvailability.NOT_ENROLLED), vault.get("t", prompt))
        assertEquals(VaultResult.Unavailable(BiometricAvailability.NOT_ENROLLED), vault.confirm(prompt))
        assertEquals(0, authenticator.calls)
    }

    @Test
    fun `indisponibilidade informada pelo dialogo e repassada`() = runTest {
        authenticator.next = { CipherAuthResult.Unavailable(BiometricAvailability.TEMPORARILY_UNAVAILABLE) }

        assertEquals(
            VaultResult.Unavailable(BiometricAvailability.TEMPORARILY_UNAVAILABLE),
            vault.confirm(prompt),
        )
    }

    @Test
    fun `falha do dialogo vira Failed`() = runTest {
        authenticator.next = { CipherAuthResult.Failed }

        assertEquals(VaultResult.Failed, vault.confirm(prompt))
    }

    @Test
    fun `confirm autoriza quando o usuario se autentica`() = runTest {
        vault.confirm(prompt).assertSuccess()
        assertEquals(1, authenticator.calls)
    }

    @Test
    fun `chave invalidada apaga chave e segredos e pede nova gravacao`() = runTest {
        vault.put("token", secret(), prompt)
        vault.put("outro", secret(), prompt)
        keys.invalidated = true

        assertEquals(VaultResult.KeyInvalidated, vault.get("token", prompt))

        assertFalse(vault.contains("token"))
        assertFalse(vault.contains("outro"))
        assertEquals(1, keys.deleteCalls)
        // Depois do reset o cofre volta a funcionar com uma chave nova.
        val fresh = secret()
        vault.put("token", fresh, prompt).assertSuccess()
        assertArrayEquals(fresh, vault.get("token", prompt).value())
    }

    @Test
    fun `chave invalidada na gravacao tambem reinicia o cofre`() = runTest {
        keys.invalidated = true

        assertEquals(VaultResult.KeyInvalidated, vault.put("token", secret(), prompt))
        assertEquals(1, keys.deleteCalls)
    }

    @Test
    fun `chave indisponivel vira Failed sem apagar nada`() = runTest {
        vault.put("token", secret(), prompt)
        keys.unavailable = true

        assertEquals(VaultResult.Failed, vault.get("token", prompt))
        assertTrue(vault.contains("token"))
        assertEquals(0, keys.deleteCalls)
    }

    @Test
    fun `blob adulterado nao e decifrado`() = runTest {
        vault.put("token", secret(), prompt)
        val blob = blobs.get("token")!!
        blob[blob.lastIndex] = (blob.last().toInt() xor 0x01).toByte()
        blobs.put("token", blob)

        assertEquals(VaultResult.Failed, vault.get("token", prompt))
    }

    @Test
    fun `blob de outro nome nao e aceito (AAD)`() = runTest {
        vault.put("a", secret(), prompt)
        blobs.put("b", blobs.get("a")!!)

        assertEquals(VaultResult.Failed, vault.get("b", prompt))
    }

    @Test
    fun `blob corrompido ou curto demais vira Failed`() = runTest {
        blobs.put("vazio", byteArrayOf())
        blobs.put("iv-zero", byteArrayOf(0, 1, 2))
        blobs.put("curto", byteArrayOf(12, 1, 2, 3))

        assertEquals(VaultResult.Failed, vault.get("vazio", prompt))
        assertEquals(VaultResult.Failed, vault.get("iv-zero", prompt))
        assertEquals(VaultResult.Failed, vault.get("curto", prompt))
        assertEquals(0, authenticator.calls)
    }

    @Test
    fun `remove apaga apenas o segredo indicado`() = runTest {
        vault.put("a", secret(), prompt)
        vault.put("b", secret(), prompt)

        vault.remove("a")

        assertFalse(vault.contains("a"))
        assertTrue(vault.contains("b"))
    }

    @Test
    fun `reset apaga chave e todos os segredos`() = runTest {
        vault.put("a", secret(), prompt)
        vault.put("b", secret(), prompt)

        vault.reset()

        assertFalse(vault.contains("a"))
        assertFalse(vault.contains("b"))
        assertEquals(1, keys.deleteCalls)
        assertEquals(VaultResult.NotFound, vault.get("a", prompt))
    }

    @Test
    fun `nomes fora do padrao sao rejeitados`() = runTest {
        listOf("", "com espaco", "quebra\nde-linha", "a".repeat(65), "../etc").forEach { invalid ->
            try {
                vault.put(invalid, secret(), prompt)
                fail("Nome inválido deveria ser rejeitado: '$invalid'")
            } catch (_: IllegalArgumentException) {
                // esperado
            }
        }
        assertEquals(0, authenticator.calls)
    }

    @Test
    fun `availability reflete o verificador do sistema`() = runTest {
        availability = BiometricAvailability.NO_HARDWARE

        assertEquals(BiometricAvailability.NO_HARDWARE, vault.availability())
    }
}
