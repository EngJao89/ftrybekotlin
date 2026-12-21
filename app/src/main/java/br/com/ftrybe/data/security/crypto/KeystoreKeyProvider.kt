package br.com.ftrybe.data.security.crypto

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.security.KeyStore
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey

/**
 * Obtém (ou cria na primeira vez) a chave AES-256 do app no Android Keystore.
 *
 * A chave é não exportável: o material nunca fica no processo do app nem no disco, e é
 * descartada junto com os dados do app ao desinstalar. Não é exigida autenticação do usuário para
 * não bloquear leituras em background.
 */
class KeystoreKeyProvider(
    private val alias: String = DEFAULT_ALIAS,
) : () -> SecretKey {

    @Synchronized
    override fun invoke(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        (keyStore.getKey(alias, null) as? SecretKey)?.let { return it }
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
            .apply {
                init(
                    KeyGenParameterSpec.Builder(
                        alias,
                        KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
                    )
                        .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                        .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                        .setKeySize(KEY_SIZE_BITS)
                        .setRandomizedEncryptionRequired(true)
                        .build(),
                )
            }
            .generateKey()
    }

    companion object {
        const val DEFAULT_ALIAS = "br.com.ftrybe.local_data_key"
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEY_SIZE_BITS = 256
    }
}
