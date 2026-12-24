package br.com.ftrybe.core.common.di

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import org.koin.core.qualifier.named
import org.koin.dsl.module

/** Qualificador do dispatcher de I/O injetado nas fontes de dados (permite trocá-lo nos testes). */
val IoDispatcher = named("io")

/** Dependências básicas compartilhadas por todos os módulos. */
val coreCommonModule = module {
    single<CoroutineDispatcher>(IoDispatcher) { Dispatchers.IO }
}
