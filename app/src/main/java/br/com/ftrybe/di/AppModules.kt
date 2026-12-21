package br.com.ftrybe.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.DataStoreFactory
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.dataStoreFile
import br.com.ftrybe.BuildConfig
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
import br.com.ftrybe.data.security.crypto.AesGcmDataCipher
import br.com.ftrybe.data.security.crypto.DataCipher
import br.com.ftrybe.data.security.crypto.KeystoreKeyProvider
import br.com.ftrybe.data.storage.DataStoreSecureStorage
import br.com.ftrybe.data.storage.EncryptedSecureStoreSerializer
import br.com.ftrybe.data.storage.SecureStoreDto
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
import org.koin.core.module.dsl.viewModelOf
import org.koin.core.qualifier.named
import org.koin.dsl.module

val IoDispatcher = named("io")

private const val SECURE_STORE_FILE_NAME = "secure_store.enc"
private val SECURE_STORE_AAD = "br.com.ftrybe.secure_store.v1".encodeToByteArray()

val coreModule = module {
    single<CoroutineDispatcher>(IoDispatcher) { Dispatchers.IO }
}

val dataModule = module {
    // Rede: única fábrica de cliente HTTP (somente TLS 1.2+; sem texto claro).
    single<OkHttpClient> { SecureHttpClientFactory.create() }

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
}

val domainModule = module {
    factory { GetWelcomeMessageUseCase(repository = get()) }
    factory { GetHighlightsUseCase(repository = get()) }
    factory { GetCategoriesUseCase(repository = get()) }
    factory { GetProfileUseCase(repository = get()) }
    factory { EvaluateDeviceIntegrityUseCase(checker = get()) }
}

val presentationModule = module {
    viewModelOf(::WelcomeViewModel)
    viewModelOf(::HomeViewModel)
    viewModelOf(::ExploreViewModel)
    viewModelOf(::ProfileViewModel)
    viewModelOf(::SecurityViewModel)
}

val appModules = listOf(coreModule, dataModule, domainModule, presentationModule)
