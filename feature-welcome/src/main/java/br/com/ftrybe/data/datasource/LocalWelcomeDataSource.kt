package br.com.ftrybe.data.datasource

import br.com.ftrybe.data.model.WelcomeMessageDto
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/** Fonte de dados em memória, usada apenas como referência até existirem API/banco reais. */
class LocalWelcomeDataSource(
    private val ioDispatcher: CoroutineDispatcher,
) : WelcomeDataSource {

    override suspend fun fetchWelcomeMessage(): WelcomeMessageDto = withContext(ioDispatcher) {
        delay(SIMULATED_LATENCY_MS)
        WelcomeMessageDto(
            title = "Bem-vindo ao FTrybe",
            description = "Arquitetura base com MVVM + Clean Architecture.",
        )
    }

    private companion object {
        const val SIMULATED_LATENCY_MS = 500L
    }
}
