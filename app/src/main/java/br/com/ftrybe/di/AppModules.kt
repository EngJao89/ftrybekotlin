package br.com.ftrybe.di

import br.com.ftrybe.BuildConfig
import br.com.ftrybe.data.datasource.CategoryDataSource
import br.com.ftrybe.data.datasource.HighlightDataSource
import br.com.ftrybe.data.datasource.LocalCategoryDataSource
import br.com.ftrybe.data.datasource.LocalHighlightDataSource
import br.com.ftrybe.data.datasource.LocalProfileDataSource
import br.com.ftrybe.data.datasource.LocalWelcomeDataSource
import br.com.ftrybe.data.datasource.ProfileDataSource
import br.com.ftrybe.data.datasource.WelcomeDataSource
import br.com.ftrybe.data.integrity.PlayIntegrityConfig
import br.com.ftrybe.data.repository.CategoryRepositoryImpl
import br.com.ftrybe.data.repository.HighlightRepositoryImpl
import br.com.ftrybe.data.repository.ProfileRepositoryImpl
import br.com.ftrybe.data.repository.WelcomeRepositoryImpl
import br.com.ftrybe.domain.repository.CategoryRepository
import br.com.ftrybe.domain.repository.HighlightRepository
import br.com.ftrybe.domain.repository.ProfileRepository
import br.com.ftrybe.domain.repository.WelcomeRepository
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
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

/**
 * Raiz de composição: liga os módulos Koin de infraestrutura, domínio e telas.
 * Os módulos de domínio (use cases) ficam separados da infraestrutura para que os testes de UI
 * possam trocar apenas a infraestrutura por fakes.
 */
val coreModules = listOf(
    coreCommonModule,
    coreDataModule(expectedSigningSha256 = BuildConfig.EXPECTED_SIGNING_SHA256),
    coreDataDomainModule,
    coreNetworkModule(
        playIntegrity = PlayIntegrityConfig(
            cloudProjectNumber = BuildConfig.PLAY_INTEGRITY_CLOUD_PROJECT_NUMBER,
            nonceUrl = BuildConfig.PLAY_INTEGRITY_NONCE_URL,
        ),
    ),
    coreNetworkDomainModule,
)

val featureWelcomeModule = module {
    single<WelcomeDataSource> { LocalWelcomeDataSource(ioDispatcher = get(IoDispatcher)) }
    single<WelcomeRepository> {
        WelcomeRepositoryImpl(dataSource = get(), defaultDispatcher = get(DefaultDispatcher))
    }
    factory { GetWelcomeMessageUseCase(repository = get()) }
    viewModelOf(::WelcomeViewModel)
}

val featureHomeModule = module {
    single<HighlightDataSource> { LocalHighlightDataSource(ioDispatcher = get(IoDispatcher)) }
    single<HighlightRepository> {
        HighlightRepositoryImpl(dataSource = get(), defaultDispatcher = get(DefaultDispatcher))
    }
    factory { GetHighlightsUseCase(repository = get()) }
    viewModelOf(::HomeViewModel)
}

val featureExploreModule = module {
    single<CategoryDataSource> { LocalCategoryDataSource(ioDispatcher = get(IoDispatcher)) }
    single<CategoryRepository> {
        CategoryRepositoryImpl(dataSource = get(), defaultDispatcher = get(DefaultDispatcher))
    }
    factory { GetCategoriesUseCase(repository = get()) }
    viewModelOf(::ExploreViewModel)
}

val featureProfileModule = module {
    single<ProfileDataSource> { LocalProfileDataSource(ioDispatcher = get(IoDispatcher)) }
    single<ProfileRepository> {
        ProfileRepositoryImpl(dataSource = get(), defaultDispatcher = get(DefaultDispatcher))
    }
    factory { GetProfileUseCase(repository = get()) }
    viewModelOf(::ProfileViewModel)
}

/** Aviso de integridade: use cases de `domain/security` e `domain/integrity`. */
val featureSecurityModule = module {
    viewModelOf(::SecurityViewModel)
}

/** Consentimento antifraude: os casos de uso vêm de `domain/antifraud`. */
val featureAntifraudModule = module {
    viewModelOf(::AntifraudConsentViewModel)
}

val featureModules = listOf(
    featureWelcomeModule,
    featureHomeModule,
    featureExploreModule,
    featureProfileModule,
    featureSecurityModule,
    featureAntifraudModule,
)

val appModules = coreModules + featureModules
