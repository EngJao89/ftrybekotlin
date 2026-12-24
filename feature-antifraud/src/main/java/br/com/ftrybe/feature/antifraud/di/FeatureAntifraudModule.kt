package br.com.ftrybe.feature.antifraud.di

import br.com.ftrybe.presentation.antifraud.AntifraudConsentViewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

/** Consentimento antifraude: os casos de uso vêm do `core-network`. */
val featureAntifraudModule = module {
    viewModelOf(::AntifraudConsentViewModel)
}
