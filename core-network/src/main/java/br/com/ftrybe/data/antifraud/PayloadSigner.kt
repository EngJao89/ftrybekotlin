package br.com.ftrybe.data.antifraud

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.KeyStore
import java.security.MessageDigest
import java.security.PrivateKey
import java.security.Signature
import java.security.spec.ECGenParameterSpec

/**
 * Assina os sinais antifraude para que o servidor saiba que vieram deste app/aparelho e não foram
 * alterados no caminho. A assinatura é **assimétrica**: o servidor só precisa da chave pública (registrada
 * uma vez por [keyId]) e nenhum segredo compartilhado fica no APK.
 */
interface PayloadSigner {
    /** Identifica a chave pública (16 primeiros hex do SHA-256 da chave X.509) para o servidor localizá-la. */
    val keyId: String

    /** Assinatura ECDSA P-256/SHA-256 em DER (formato padrão do JCA) de [data]. */
    fun sign(data: ByteArray): ByteArray

    /** Chave pública em X.509/DER, para registro no servidor. */
    fun publicKey(): ByteArray
}

/** [PayloadSigner] ECDSA (P-256 + SHA-256) sobre um [KeyPair] fornecido (Android Keystore em produção). */
class EcdsaPayloadSigner(
    private val keyPairProvider: () -> KeyPair,
) : PayloadSigner {

    private val keyPair: KeyPair by lazy(keyPairProvider)

    override val keyId: String by lazy {
        MessageDigest.getInstance("SHA-256").digest(publicKey())
            .joinToString(separator = "") { "%02x".format(it) }
            .take(KEY_ID_LENGTH)
    }

    override fun sign(data: ByteArray): ByteArray =
        Signature.getInstance(ALGORITHM).run {
            initSign(keyPair.private)
            update(data)
            sign()
        }

    override fun publicKey(): ByteArray = keyPair.public.encoded

    private companion object {
        const val ALGORITHM = "SHA256withECDSA"
        const val KEY_ID_LENGTH = 16
    }
}

/**
 * Obtém (ou cria na primeira vez) o par de chaves ECDSA P-256 de assinatura no Android Keystore. A chave
 * privada não é exportável e nunca sai do ambiente seguro; some com os dados do app ao desinstalar.
 */
class KeystoreSigningKeyProvider(
    private val alias: String = DEFAULT_ALIAS,
) : () -> KeyPair {

    @Synchronized
    override fun invoke(): KeyPair {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = keyStore.getKey(alias, null) as? PrivateKey
        val certificate = keyStore.getCertificate(alias)
        if (existing != null && certificate != null) return KeyPair(certificate.publicKey, existing)
        return KeyPairGenerator.getInstance(KeyProperties.KEY_ALGORITHM_EC, ANDROID_KEYSTORE)
            .apply {
                initialize(
                    KeyGenParameterSpec.Builder(alias, KeyProperties.PURPOSE_SIGN)
                        .setAlgorithmParameterSpec(ECGenParameterSpec(CURVE))
                        .setDigests(KeyProperties.DIGEST_SHA256)
                        .build(),
                )
            }
            .generateKeyPair()
    }

    companion object {
        const val DEFAULT_ALIAS = "br.com.ftrybe.antifraud_signing_key"
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val CURVE = "secp256r1"
    }
}
