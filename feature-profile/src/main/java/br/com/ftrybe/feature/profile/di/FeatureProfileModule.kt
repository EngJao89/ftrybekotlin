package br.com.ftrybe.feature.profile.di

import br.com.ftrybe.core.common.di.DefaultDispatcher
import br.com.ftrybe.core.common.di.IoDispatcher
import br.com.ftrybe.data.datasource.LocalProfileDataSource
import br.com.ftrybe.data.datasource.ProfileDataSource
import br.com.ftrybe.data.repository.ProfileRepositoryImpl
import br.com.ftrybe.domain.repository.ProfileRepository
import br.com.ftrybe.domain.usecase.GetProfileUseCase
import br.com.ftrybe.presentation.profile.ProfileViewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

/** Dependências da feature profile: fonte de dados, repositório, caso de uso e ViewModel. */
val featureProfileModule = module {
    single<ProfileDataSource> { LocalProfileDataSource(ioDispatcher = get(IoDispatcher)) }
    single<ProfileRepository> {
        ProfileRepositoryImpl(dataSource = get(), defaultDispatcher = get(DefaultDispatcher))
    }
    factory { GetProfileUseCase(repository = get()) }
    viewModelOf(::ProfileViewModel)
}
