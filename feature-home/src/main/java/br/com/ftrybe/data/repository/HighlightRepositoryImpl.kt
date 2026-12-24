package br.com.ftrybe.data.repository

import br.com.ftrybe.core.common.runCatchingCancellable
import br.com.ftrybe.data.datasource.HighlightDataSource
import br.com.ftrybe.data.model.toDomain
import br.com.ftrybe.domain.model.Highlight
import br.com.ftrybe.domain.repository.HighlightRepository

class HighlightRepositoryImpl(
    private val dataSource: HighlightDataSource,
) : HighlightRepository {

    override suspend fun getHighlights(): Result<List<Highlight>> = runCatchingCancellable {
        dataSource.fetchHighlights().map { it.toDomain() }
    }
}
