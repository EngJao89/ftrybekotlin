package br.com.ftrybe.data.security.biometric

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyInfo
import android.security.keystore.KeyPermanentlyInvalidatedException
import android.security.keystore.KeyProperties
import android.security.keystore.StrongBoxUnavailableException
import androidx.annotation.RequiresApi
import java.security.GeneralSecurityException
import java.security.KeyStore
import java.security.ProviderException
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec

/**
 * Chave AES-256/GCM **vinculada ao usuário** no Android Keystore (FTR-41).
 *
 * - Não exportável: `key.encoded` é `null`; o material fica no TEE/StrongBox e nunca entra no processo.
 * - `setUserAuthenticationRequired(true)` com validade 0: **cada** uso exige uma autenticação nova, que o
 *   `BiometricPrompt` associa à operação por meio de um `CryptoObject`.
 * - Android 11+: aceita biometria forte **ou** credencial do aparelho (PIN/padrão/senha), o que viabiliza o
 *   fallback. Android 8-10: biometria forte apenas (o sistema não aceita credencial com `CryptoObject`).
 * - `setInvalidatedByBiometricEnrollment(true)`: cadastrar uma nova biometria invalida a chave, para que quem
 *   obtiver o PIN do aparelho não consiga incluir a própria digital e abrir segredos antigos.
 * - StrongBox quando o aparelho tem (Android 9+), com retorno ao TEE se o chip recusar a chave.
 */
class KeystoreAuthKeyStore(
    private val strongBoxSupported: Boolean,
    private val alias: String = DEFAULT_ALIAS,
) : AuthKeyStore {

    constructor(context: Context) : this(
        strongBoxSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.P &&
            context.applicationContext.packageManager.hasSystemFeature(PackageManager.FEATURE_STRONGBOX_KEYSTORE),
    )

    @Synchronized
    override fun encryptCipher(): Cipher = newCipher { init(Cipher.ENCRYPT_MODE, key()) }

    @Synchronized
    override fun decryptCipher(iv: ByteArray): Cipher =
        newCipher {
            // Sem a chave não há o que decifrar: criar outra só geraria dados irrecuperáveis.
            val key = existingKey() ?: throw KeyInvalidatedException()
            init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(TAG_SIZE_BITS, iv))
        }

    @Synchronized
    override fun delete() {
        val keyStore = keyStore()
        if (keyStore.containsAlias(alias)) keyStore.deleteEntry(alias)
    }

    /** Propriedades da chave segundo o próprio sistema; `null` se a chave ainda não existe. */
    @Synchronized
    @Suppress("DEPRECATION") // isInsideSecureHardware: ainda é a opção disponível antes do Android 12
    fun keyInfo(): AuthKeyInfo? {
        val key = existingKey() ?: return null
        val info = SecretKeyFactory.getInstance(key.algorithm, ANDROID_KEYSTORE)
            .getKeySpec(key, KeyInfo::class.java) as KeyInfo
        return AuthKeyInfo(
            userAuthenticationRequired = info.isUserAuthenticationRequired,
            insideSecureHardware = info.isInsideSecureHardware,
            strongBoxBacked = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                info.securityLevel == KeyProperties.SECURITY_LEVEL_STRONGBOX,
            invalidatedByBiometricEnrollment = info.isInvalidatedByBiometricEnrollment,
        )
    }

    private inline fun newCipher(init: Cipher.() -> Unit): Cipher =
        try {
            Cipher.getInstance(TRANSFORMATION).apply(init)
        } catch (e: KeyPermanentlyInvalidatedException) {
            throw KeyInvalidatedException(e)
        } catch (e: GeneralSecurityException) {
            throw KeyUnavailableException(e)
        } catch (e: ProviderException) {
            throw KeyUnavailableException(e)
        } catch (e: IllegalStateException) {
            // Ex.: "Secure lock screen must be enabled to create keys requiring user authentication".
            throw KeyUnavailableException(e)
        }

    private fun keyStore(): KeyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }

    private fun existingKey(): SecretKey? = keyStore().getKey(alias, null) as? SecretKey

    private fun key(): SecretKey = existingKey() ?: generateKey()

    private fun generateKey(): SecretKey {
        if (strongBoxSupported && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            generateInStrongBoxOrNull()?.let { return it }
        }
        return generate(strongBox = false)
    }

    /** `null` se o chip recusar a chave (ex.: parâmetros não suportados): o chamador segue no TEE. */
    @RequiresApi(Build.VERSION_CODES.P)
    private fun generateInStrongBoxOrNull(): SecretKey? =
        try {
            generate(strongBox = true)
        } catch (_: StrongBoxUnavailableException) {
            null
        }

    private fun generate(strongBox: Boolean): SecretKey {
        val spec = KeyGenParameterSpec.Builder(alias, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(KEY_SIZE_BITS)
            .setRandomizedEncryptionRequired(true)
            .setUserAuthenticationRequired(true)
            .setInvalidatedByBiometricEnrollment(true)
            .apply {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    setUserAuthenticationParameters(
                        0,
                        KeyProperties.AUTH_BIOMETRIC_STRONG or KeyProperties.AUTH_DEVICE_CREDENTIAL,
                    )
                } else {
                    @Suppress("DEPRECATION")
                    setUserAuthenticationValidityDurationSeconds(-1)
                }
                if (strongBox && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) setIsStrongBoxBacked(true)
            }
            .build()
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
            .apply { init(spec) }
            .generateKey()
    }

    companion object {
        const val DEFAULT_ALIAS = "br.com.ftrybe.user_auth_key"
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val KEY_SIZE_BITS = 256
        private const val TAG_SIZE_BITS = 128
    }
}
