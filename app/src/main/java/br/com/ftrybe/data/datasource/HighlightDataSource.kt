package br.com.ftrybe.data.datasource

import br.com.ftrybe.data.model.HighlightDto
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

interface HighlightDataSource {
    suspend fun fetchHighlights(): List<HighlightDto>
}

/** Fonte em memória, usada até existir uma API real. */
class LocalHighlightDataSource(
    private val ioDispatcher: CoroutineDispatcher,
) : HighlightDataSource {

    override suspend fun fetchHighlights(): List<HighlightDto> = withContext(ioDispatcher) {
        delay(SIMULATED_LATENCY_MS)
        listOf(
            HighlightDto("1", "Bem-vindo ao FTrybe", "Conheça as principais novidades do app."),
            HighlightDto("2", "Arquitetura base", "MVVM + Clean Architecture com Koin."),
            HighlightDto("3", "Telas em Compose", "Interface declarativa com estado vindo do ViewModel."),
        )
    }

    private companion object {
        const val SIMULATED_LATENCY_MS = 500L
    }
}
