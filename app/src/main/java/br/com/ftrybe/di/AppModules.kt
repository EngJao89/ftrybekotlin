package br.com.ftrybe.di

import br.com.ftrybe.data.datasource.LocalWelcomeDataSource
import br.com.ftrybe.data.datasource.WelcomeDataSource
import br.com.ftrybe.data.repository.WelcomeRepositoryImpl
import br.com.ftrybe.domain.repository.WelcomeRepository
import br.com.ftrybe.domain.usecase.GetWelcomeMessageUseCase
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
}

val domainModule = module {
    factory { GetWelcomeMessageUseCase(repository = get()) }
}

val presentationModule = module {
    viewModelOf(::WelcomeViewModel)
}

val appModules = listOf(coreModule, dataModule, domainModule, presentationModule)
