package br.com.ftrybe.feature.security.di

import br.com.ftrybe.presentation.security.SecurityViewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

/** Aviso de integridade do aparelho: o `EvaluateDeviceIntegrityUseCase` vem do `core-data`. */
val featureSecurityModule = module {
    viewModelOf(::SecurityViewModel)
}
