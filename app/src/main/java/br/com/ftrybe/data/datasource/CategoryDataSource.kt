package br.com.ftrybe.data.datasource

import br.com.ftrybe.data.model.CategoryDto
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

interface CategoryDataSource {
    suspend fun fetchCategories(): List<CategoryDto>
}

/** Fonte em memória, usada até existir uma API real. */
class LocalCategoryDataSource(
    private val ioDispatcher: CoroutineDispatcher,
) : CategoryDataSource {

    override suspend fun fetchCategories(): List<CategoryDto> = withContext(ioDispatcher) {
        delay(SIMULATED_LATENCY_MS)
        listOf(
            CategoryDto("1", "Novidades", 12),
            CategoryDto("2", "Populares", 8),
            CategoryDto("3", "Recomendados", 5),
            CategoryDto("4", "Favoritos", 3),
        )
    }

    private companion object {
        const val SIMULATED_LATENCY_MS = 500L
    }
}
