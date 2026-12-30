package br.com.ftrybe.core.data.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.DataStoreFactory
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.dataStoreFile
import br.com.ftrybe.core.common.di.IoDispatcher
import br.com.ftrybe.core.common.di.MainDispatcher
import br.com.ftrybe.data.security.AndroidDeviceIntegrityChecker
import br.com.ftrybe.data.security.biometric.AndroidBiometricAvailabilityChecker
import br.com.ftrybe.data.security.biometric.AuthKeyStore
import br.com.ftrybe.data.security.biometric.BiometricAvailabilityChecker
import br.com.ftrybe.data.security.biometric.BiometricPromptAuthenticator
import br.com.ftrybe.data.security.biometric.CipherAuthenticator
import br.com.ftrybe.data.security.biometric.CurrentActivityProvider
import br.com.ftrybe.data.security.biometric.KeystoreAuthKeyStore
import br.com.ftrybe.data.security.biometric.KeystoreAuthenticatedVault
import br.com.ftrybe.data.security.biometric.ProtectedBlobStore
import br.com.ftrybe.data.security.biometric.SecureStorageBlobStore
import br.com.ftrybe.data.security.crypto.AesGcmDataCipher
import br.com.ftrybe.data.security.crypto.DataCipher
import br.com.ftrybe.data.security.crypto.KeystoreKeyProvider
import br.com.ftrybe.data.storage.DataStoreSecureStorage
import br.com.ftrybe.data.storage.EncryptedSecureStoreSerializer
import br.com.ftrybe.data.storage.SecureStoreDto
import br.com.ftrybe.domain.auth.AuthenticatedVault
import br.com.ftrybe.domain.auth.ClearProtectedSecretsUseCase
import br.com.ftrybe.domain.auth.ConfirmSensitiveOperationUseCase
import br.com.ftrybe.domain.auth.GetBiometricAvailabilityUseCase
import br.com.ftrybe.domain.auth.ProtectSecretUseCase
import br.com.ftrybe.domain.auth.RevealSecretUseCase
import br.com.ftrybe.domain.security.DeviceIntegrityChecker
import br.com.ftrybe.domain.security.EvaluateDeviceIntegrityUseCase
import br.com.ftrybe.domain.storage.SecureStorage
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import org.koin.android.ext.koin.androidApplication
import org.koin.dsl.module

private const val SECURE_STORE_FILE_NAME = "secure_store.enc"
private val SECURE_STORE_AAD = "br.com.ftrybe.secure_store.v1".encodeToByteArray()

/**
 * Infraestrutura de dados e segurança do aparelho.
 *
 * [expectedSigningSha256] é o `BuildConfig.EXPECTED_SIGNING_SHA256` do app (SHA-256 do certificado de
 * assinatura esperado, separado por vírgula; vazio desativa a verificação).
 */
fun coreDataModule(expectedSigningSha256: String) = module {
    // Dados locais sensíveis: AES-256-GCM com chave do Android Keystore; nada em texto puro em disco.
    single<DataCipher> {
        AesGcmDataCipher(
            keyProvider = KeystoreKeyProvider(),
            aad = SECURE_STORE_AAD,
        )
    }
    single<DataStore<SecureStoreDto>> {
        val context = get<Context>()
        DataStoreFactory.create(
            serializer = EncryptedSecureStoreSerializer(cipher = get()),
            corruptionHandler = ReplaceFileCorruptionHandler { SecureStoreDto() },
            scope = CoroutineScope(get<CoroutineDispatcher>(IoDispatcher) + SupervisorJob()),
            produceFile = { context.dataStoreFile(SECURE_STORE_FILE_NAME) },
        )
    }
    single<SecureStorage> { DataStoreSecureStorage(dataStore = get()) }

    single<DeviceIntegrityChecker> {
        AndroidDeviceIntegrityChecker.create(
            context = get<Context>(),
            expectedSigningSha256 = expectedSigningSha256,
            dispatcher = get(IoDispatcher),
        )
    }

    // Keystore + biometria (FTR-41): chave AES/GCM que exige o usuário a cada uso; `BiometricPrompt` com
    // `CryptoObject`. O rastreador da Activity visível nasce com o app para ver a primeira Activity.
    single(createdAtStart = true) { CurrentActivityProvider(application = androidApplication()) }
    single<AuthKeyStore> { KeystoreAuthKeyStore(context = get<Context>()) }
    single<ProtectedBlobStore> { SecureStorageBlobStore(storage = get()) }
    single<BiometricAvailabilityChecker> { AndroidBiometricAvailabilityChecker(context = get<Context>()) }
    single<CipherAuthenticator> {
        BiometricPromptAuthenticator(activities = get(), mainDispatcher = get(MainDispatcher))
    }
    single<AuthenticatedVault> {
        KeystoreAuthenticatedVault(
            keyStore = get(),
            authenticator = get(),
            blobs = get(),
            availabilityChecker = get(),
            dispatcher = get(IoDispatcher),
        )
    }
}

/** Casos de uso de integridade do aparelho e do cofre autenticado. */
val coreDataDomainModule = module {
    factory { EvaluateDeviceIntegrityUseCase(checker = get()) }

    // Cofre autenticado (FTR-41): ainda sem tela consumidora; os use cases são o ponto de entrada.
    factory { GetBiometricAvailabilityUseCase(vault = get()) }
    factory { ConfirmSensitiveOperationUseCase(vault = get()) }
    factory { ProtectSecretUseCase(vault = get()) }
    factory { RevealSecretUseCase(vault = get()) }
    factory { ClearProtectedSecretsUseCase(vault = get()) }
}
