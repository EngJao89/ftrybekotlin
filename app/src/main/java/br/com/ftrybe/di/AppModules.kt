package br.com.ftrybe.di

import android.content.Context
import br.com.ftrybe.BuildConfig
import br.com.ftrybe.data.datasource.CategoryDataSource
import br.com.ftrybe.data.datasource.HighlightDataSource
import br.com.ftrybe.data.datasource.LocalCategoryDataSource
import br.com.ftrybe.data.datasource.LocalHighlightDataSource
import br.com.ftrybe.data.datasource.LocalProfileDataSource
import br.com.ftrybe.data.datasource.LocalWelcomeDataSource
import br.com.ftrybe.data.datasource.ProfileDataSource
import br.com.ftrybe.data.datasource.WelcomeDataSource
import br.com.ftrybe.data.repository.CategoryRepositoryImpl
import br.com.ftrybe.data.repository.HighlightRepositoryImpl
import br.com.ftrybe.data.repository.ProfileRepositoryImpl
import br.com.ftrybe.data.repository.WelcomeRepositoryImpl
import br.com.ftrybe.data.security.AndroidDeviceIntegrityChecker
import br.com.ftrybe.domain.repository.CategoryRepository
import br.com.ftrybe.domain.repository.HighlightRepository
import br.com.ftrybe.domain.repository.ProfileRepository
import br.com.ftrybe.domain.repository.WelcomeRepository
import br.com.ftrybe.domain.security.DeviceIntegrityChecker
import br.com.ftrybe.domain.security.EvaluateDeviceIntegrityUseCase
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
import kotlinx.coroutines.Dispatchers
import org.koin.core.module.dsl.viewModelOf
import org.koin.core.qualifier.named
import org.koin.dsl.module

val IoDispatcher = named("io")

val coreModule = module {
    single<CoroutineDispatcher>(IoDispatcher) { Dispatchers.IO }
}

val dataModule = module {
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
