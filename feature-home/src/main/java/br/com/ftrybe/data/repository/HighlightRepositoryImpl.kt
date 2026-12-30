package br.com.ftrybe.data.repository

import br.com.ftrybe.core.common.DATA_LOAD_TIMEOUT_MS
import br.com.ftrybe.core.common.flowResult
import br.com.ftrybe.data.datasource.HighlightDataSource
import br.com.ftrybe.data.model.toDomain
import br.com.ftrybe.domain.model.Highlight
import br.com.ftrybe.domain.repository.HighlightRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class HighlightRepositoryImpl(
    private val dataSource: HighlightDataSource,
    private val defaultDispatcher: CoroutineDispatcher,
    private val timeoutMs: Long = DATA_LOAD_TIMEOUT_MS,
) : HighlightRepository {

    override fun getHighlights(): Flow<Result<List<Highlight>>> = flowResult(timeoutMs) {
        withContext(defaultDispatcher) {
            dataSource.fetchHighlights().map { it.toDomain() }
        }
    }
}
