package br.com.ftrybe.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.DataStoreFactory
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.dataStoreFile
import br.com.ftrybe.BuildConfig
import br.com.ftrybe.data.antifraud.AndroidLocationSource
import br.com.ftrybe.data.antifraud.AndroidNetworkSignalSource
import br.com.ftrybe.data.antifraud.AntifraudEnvelopeFactory
import br.com.ftrybe.data.antifraud.AntifraudInterceptor
import br.com.ftrybe.data.antifraud.EcdsaPayloadSigner
import br.com.ftrybe.data.antifraud.KeystoreSigningKeyProvider
import br.com.ftrybe.data.antifraud.PayloadSigner
import br.com.ftrybe.data.antifraud.SecureStorageAntifraudConsentRepository
import br.com.ftrybe.data.antifraud.SecureStorageDeviceIdProvider
import br.com.ftrybe.data.datasource.CategoryDataSource
import br.com.ftrybe.data.datasource.HighlightDataSource
import br.com.ftrybe.data.datasource.LocalCategoryDataSource
import br.com.ftrybe.data.datasource.LocalHighlightDataSource
import br.com.ftrybe.data.datasource.LocalProfileDataSource
import br.com.ftrybe.data.datasource.LocalWelcomeDataSource
import br.com.ftrybe.data.datasource.ProfileDataSource
import br.com.ftrybe.data.datasource.WelcomeDataSource
import br.com.ftrybe.data.network.SecureHttpClientFactory
import br.com.ftrybe.data.repository.CategoryRepositoryImpl
import br.com.ftrybe.data.repository.HighlightRepositoryImpl
import br.com.ftrybe.data.repository.ProfileRepositoryImpl
import br.com.ftrybe.data.repository.WelcomeRepositoryImpl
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
import br.com.ftrybe.domain.antifraud.ActionVelocityTracker
import br.com.ftrybe.domain.antifraud.AntifraudConsentRepository
import br.com.ftrybe.domain.antifraud.CollectAntifraudSignalsUseCase
import br.com.ftrybe.domain.antifraud.DeviceIdProvider
import br.com.ftrybe.domain.antifraud.LocationSource
import br.com.ftrybe.domain.antifraud.NetworkSignalSource
import br.com.ftrybe.domain.antifraud.ObserveAntifraudConsentUseCase
import br.com.ftrybe.domain.antifraud.SetAntifraudConsentUseCase
import br.com.ftrybe.domain.antifraud.TimeSource
import br.com.ftrybe.domain.auth.AuthenticatedVault
import br.com.ftrybe.domain.auth.ClearProtectedSecretsUseCase
import br.com.ftrybe.domain.auth.ConfirmSensitiveOperationUseCase
import br.com.ftrybe.domain.auth.GetBiometricAvailabilityUseCase
import br.com.ftrybe.domain.auth.ProtectSecretUseCase
import br.com.ftrybe.domain.auth.RevealSecretUseCase
import br.com.ftrybe.domain.repository.CategoryRepository
import br.com.ftrybe.domain.repository.HighlightRepository
import br.com.ftrybe.domain.repository.ProfileRepository
import br.com.ftrybe.domain.repository.WelcomeRepository
import br.com.ftrybe.domain.security.DeviceIntegrityChecker
import br.com.ftrybe.domain.security.EvaluateDeviceIntegrityUseCase
import br.com.ftrybe.domain.storage.SecureStorage
import br.com.ftrybe.domain.usecase.GetCategoriesUseCase
import br.com.ftrybe.domain.usecase.GetHighlightsUseCase
import br.com.ftrybe.domain.usecase.GetProfileUseCase
import br.com.ftrybe.domain.usecase.GetWelcomeMessageUseCase
import br.com.ftrybe.presentation.antifraud.AntifraudConsentViewModel
import br.com.ftrybe.presentation.explore.ExploreViewModel
import br.com.ftrybe.presentation.home.HomeViewModel
import br.com.ftrybe.presentation.profile.ProfileViewModel
import br.com.ftrybe.presentation.security.SecurityViewModel
import br.com.ftrybe.presentation.welcome.WelcomeViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import okhttp3.OkHttpClient
import org.koin.android.ext.koin.androidApplication
import org.koin.core.module.dsl.viewModelOf
import org.koin.core.qualifier.named
import org.koin.dsl.module

val IoDispatcher = named("io")

private const val SECURE_STORE_FILE_NAME = "secure_store.enc"
private val SECURE_STORE_AAD = "br.com.ftrybe.secure_store.v1".encodeToByteArray()

val coreModule = module {
    single<CoroutineDispatcher>(IoDispatcher) { Dispatchers.IO }
    single<TimeSource> { TimeSource { System.currentTimeMillis() } }
}

val dataModule = module {
    // Rede: única fábrica de cliente HTTP (somente TLS 1.2+; sem texto claro). O interceptor antifraude
    // (FTR-46) só age em requisições marcadas com `sensitiveAction(...)`; as demais passam intactas.
    single<OkHttpClient> { SecureHttpClientFactory.create { addInterceptor(get<AntifraudInterceptor>()) } }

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

    single<WelcomeDataSource> { LocalWelcomeDataSource(ioDispatcher = get(IoDispatcher)) }
    single<WelcomeRepository> { WelcomeRepositoryImpl(dataSource = get()) }

    single<HighlightDataSource> { LocalHighlightDataSource(ioDispatcher = get(IoDispatcher)) }
    single<HighlightRepository> { HighlightRepositoryImpl(dataSource = get()) }

    single<CategoryDataSource> { LocalCategoryDataSource(ioDispatcher = get(IoDispatcher)) }
    single<CategoryRepository> { CategoryRepositoryImpl(dataSource = get()) }

    single<ProfileDataSource> { LocalProfileDataSource(ioDispatcher = get(IoDispatcher)) }
    single<ProfileRepository> { ProfileRepositoryImpl(dataSource = get()) }

    single<DeviceIntegrityChecker> {
        AndroidDeviceIntegrityChecker.create(
            context = get<Context>(),
            expectedSigningSha256 = BuildConfig.EXPECTED_SIGNING_SHA256,
            dispatcher = get(IoDispatcher),
        )
    }

    // Antifraude (FTR-46): sinais de dispositivo/comportamento assinados nas requisições sensíveis.
    single<AntifraudConsentRepository> { SecureStorageAntifraudConsentRepository(storage = get()) }
    single<DeviceIdProvider> { SecureStorageDeviceIdProvider(storage = get()) }
    single<NetworkSignalSource> { AndroidNetworkSignalSource(context = get<Context>()) }
    single<LocationSource> { AndroidLocationSource(context = get<Context>(), dispatcher = get(IoDispatcher)) }
    single<PayloadSigner> { EcdsaPayloadSigner(keyPairProvider = KeystoreSigningKeyProvider()) }
    single { AntifraudEnvelopeFactory(signer = get()) }
    single {
        val collect = get<CollectAntifraudSignalsUseCase>()
        AntifraudInterceptor(collectSignals = { collect() }, envelopes = get())
    }

    // Keystore + biometria (FTR-41): chave AES/GCM que exige o usuário a cada uso; `BiometricPrompt` com
    // `CryptoObject`. O rastreador da Activity visível nasce com o app para ver a primeira Activity.
    single(createdAtStart = true) { CurrentActivityProvider(application = androidApplication()) }
    single<AuthKeyStore> { KeystoreAuthKeyStore(context = get<Context>()) }
    single<ProtectedBlobStore> { SecureStorageBlobStore(storage = get()) }
    single<BiometricAvailabilityChecker> { AndroidBiometricAvailabilityChecker(context = get<Context>()) }
    single<CipherAuthenticator> { BiometricPromptAuthenticator(activities = get()) }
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

val domainModule = module {
    factory { GetWelcomeMessageUseCase(repository = get()) }
    factory { GetHighlightsUseCase(repository = get()) }
    factory { GetCategoriesUseCase(repository = get()) }
    factory { GetProfileUseCase(repository = get()) }
    factory { EvaluateDeviceIntegrityUseCase(checker = get()) }

    // Antifraude (FTR-46): o ritmo das ações vive na sessão do app, por isso o tracker é singleton.
    single { ActionVelocityTracker() }
    factory {
        CollectAntifraudSignalsUseCase(
            evaluateIntegrity = get(),
            consent = get(),
            deviceIds = get(),
            network = get(),
            location = get(),
            velocityTracker = get(),
            time = get(),
        )
    }
    factory { ObserveAntifraudConsentUseCase(repository = get()) }
    factory { SetAntifraudConsentUseCase(repository = get(), deviceIds = get()) }

    // Cofre autenticado (FTR-41): ainda sem tela consumidora; os use cases são o ponto de entrada.
    factory { GetBiometricAvailabilityUseCase(vault = get()) }
    factory { ConfirmSensitiveOperationUseCase(vault = get()) }
    factory { ProtectSecretUseCase(vault = get()) }
    factory { RevealSecretUseCase(vault = get()) }
    factory { ClearProtectedSecretsUseCase(vault = get()) }
}

val presentationModule = module {
    viewModelOf(::WelcomeViewModel)
    viewModelOf(::HomeViewModel)
    viewModelOf(::ExploreViewModel)
    viewModelOf(::ProfileViewModel)
    viewModelOf(::SecurityViewModel)
    viewModelOf(::AntifraudConsentViewModel)
}

val appModules = listOf(coreModule, dataModule, domainModule, presentationModule)
