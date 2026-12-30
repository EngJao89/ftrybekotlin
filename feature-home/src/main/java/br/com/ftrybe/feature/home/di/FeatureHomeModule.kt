package br.com.ftrybe.feature.home.di

import br.com.ftrybe.core.common.di.DefaultDispatcher
import br.com.ftrybe.core.common.di.IoDispatcher
import br.com.ftrybe.data.datasource.HighlightDataSource
import br.com.ftrybe.data.datasource.LocalHighlightDataSource
import br.com.ftrybe.data.repository.HighlightRepositoryImpl
import br.com.ftrybe.domain.repository.HighlightRepository
import br.com.ftrybe.domain.usecase.GetHighlightsUseCase
import br.com.ftrybe.presentation.home.HomeViewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

/** Dependências da feature home: fonte de dados, repositório, caso de uso e ViewModel. */
val featureHomeModule = module {
    single<HighlightDataSource> { LocalHighlightDataSource(ioDispatcher = get(IoDispatcher)) }
    single<HighlightRepository> {
        HighlightRepositoryImpl(dataSource = get(), defaultDispatcher = get(DefaultDispatcher))
    }
    factory { GetHighlightsUseCase(repository = get()) }
    viewModelOf(::HomeViewModel)
}
