package br.com.ftrybe.feature.security.di

import br.com.ftrybe.presentation.security.SecurityViewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

/**
 * Avisos de integridade: o `EvaluateDeviceIntegrityUseCase` vem do `core-data` e o
 * `ObserveIntegrityDecisionUseCase` (decisão do servidor sobre a Play Integrity) do `core-network`.
 */
val featureSecurityModule = module {
    viewModelOf(::SecurityViewModel)
}
