package br.com.ftrybe.data.security.biometric

import android.app.KeyguardManager
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import java.security.KeyStore
import javax.crypto.SecretKey
import org.junit.After
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test

/**
 * Propriedades da chave de autenticação no Keystore **real** do aparelho/emulador (FTR-41).
 *
 * Exigem bloqueio de tela seguro (PIN/padrão/senha) — o Android recusa criar chaves vinculadas ao usuário
 * sem ele; nesse caso os testes são ignorados (`assume`). Não cobrem o diálogo biométrico: veja
 * `docs/security/BIOMETRIC_TEST_PLAN.md` para o roteiro manual.
 */
class KeystoreAuthKeyStoreInstrumentedTest {
    private val alias = "br.com.ftrybe.test.user_auth_key"
    private lateinit var keys: KeystoreAuthKeyStore

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val keyguard = context.getSystemService(KeyguardManager::class.java)
        assumeTrue("Defina um PIN/padrão no aparelho para criar chaves com autenticação", keyguard.isDeviceSecure)
        keys = KeystoreAuthKeyStore(strongBoxSupported = false, alias = alias)
        keys.delete()
    }

    @After
    fun tearDown() {
        if (::keys.isInitialized) keys.delete()
    }

    @Test
    fun key_requires_user_authentication_and_is_invalidated_by_new_biometrics() {
        keys.encryptCipher()

        val info = checkNotNull(keys.keyInfo()) { "A chave deveria existir" }
        assertTrue("A chave deve exigir autenticação do usuário", info.userAuthenticationRequired)
        assertTrue("Nova biometria deve invalidar a chave", info.invalidatedByBiometricEnrollment)
    }

    @Test
    fun key_never_leaves_the_keystore() {
        keys.encryptCipher()

        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        val key = keyStore.getKey(alias, null) as SecretKey

        assertNull("O material da chave não pode ser exportado", key.encoded)
    }

    @Test
    fun cipher_cannot_be_used_without_the_user_authenticating() {
        val cipher = keys.encryptCipher()

        try {
            cipher.doFinal(byteArrayOf(1, 2, 3))
            fail("A cifra não pode operar sem autenticação do usuário")
        } catch (_: Exception) {
            // Esperado: UserNotAuthenticatedException / IllegalBlockSizeException do Keystore.
        }
    }

    @Test
    fun delete_removes_the_key_and_decrypt_does_not_recreate_it() {
        keys.encryptCipher()
        keys.delete()

        assertNull(keys.keyInfo())
        try {
            keys.decryptCipher(ByteArray(12))
            fail("Decifrar sem chave deve indicar chave invalidada")
        } catch (_: KeyInvalidatedException) {
            assertNull(keys.keyInfo())
        }
    }
}
