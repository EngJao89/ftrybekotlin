package br.com.ftrybe.feature.welcome.di

import br.com.ftrybe.core.common.di.DefaultDispatcher
import br.com.ftrybe.core.common.di.IoDispatcher
import br.com.ftrybe.data.datasource.LocalWelcomeDataSource
import br.com.ftrybe.data.datasource.WelcomeDataSource
import br.com.ftrybe.data.repository.WelcomeRepositoryImpl
import br.com.ftrybe.domain.repository.WelcomeRepository
import br.com.ftrybe.domain.usecase.GetWelcomeMessageUseCase
import br.com.ftrybe.presentation.welcome.WelcomeViewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

/** Dependências da feature welcome: fonte de dados, repositório, caso de uso e ViewModel. */
val featureWelcomeModule = module {
    single<WelcomeDataSource> { LocalWelcomeDataSource(ioDispatcher = get(IoDispatcher)) }
    single<WelcomeRepository> {
        WelcomeRepositoryImpl(dataSource = get(), defaultDispatcher = get(DefaultDispatcher))
    }
    factory { GetWelcomeMessageUseCase(repository = get()) }
    viewModelOf(::WelcomeViewModel)
}
