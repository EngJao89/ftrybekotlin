package br.com.ftrybe.feature.explore.di

import br.com.ftrybe.core.common.di.DefaultDispatcher
import br.com.ftrybe.core.common.di.IoDispatcher
import br.com.ftrybe.data.datasource.CategoryDataSource
import br.com.ftrybe.data.datasource.LocalCategoryDataSource
import br.com.ftrybe.data.repository.CategoryRepositoryImpl
import br.com.ftrybe.domain.repository.CategoryRepository
import br.com.ftrybe.domain.usecase.GetCategoriesUseCase
import br.com.ftrybe.presentation.explore.ExploreViewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

/** Dependências da feature explore: fonte de dados, repositório, caso de uso e ViewModel. */
val featureExploreModule = module {
    single<CategoryDataSource> { LocalCategoryDataSource(ioDispatcher = get(IoDispatcher)) }
    single<CategoryRepository> {
        CategoryRepositoryImpl(dataSource = get(), defaultDispatcher = get(DefaultDispatcher))
    }
    factory { GetCategoriesUseCase(repository = get()) }
    viewModelOf(::ExploreViewModel)
}
