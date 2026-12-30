package br.com.ftrybe.data.repository

import br.com.ftrybe.core.common.DATA_LOAD_TIMEOUT_MS
import br.com.ftrybe.core.common.flowResult
import br.com.ftrybe.data.datasource.WelcomeDataSource
import br.com.ftrybe.data.model.toDomain
import br.com.ftrybe.domain.model.WelcomeMessage
import br.com.ftrybe.domain.repository.WelcomeRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class WelcomeRepositoryImpl(
    private val dataSource: WelcomeDataSource,
    private val defaultDispatcher: CoroutineDispatcher,
    private val timeoutMs: Long = DATA_LOAD_TIMEOUT_MS,
) : WelcomeRepository {

    override fun getWelcomeMessage(): Flow<Result<WelcomeMessage>> = flowResult(timeoutMs) {
        withContext(defaultDispatcher) {
            dataSource.fetchWelcomeMessage().toDomain()
        }
    }
}
