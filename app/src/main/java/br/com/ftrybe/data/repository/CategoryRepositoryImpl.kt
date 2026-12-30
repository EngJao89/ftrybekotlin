package br.com.ftrybe.data.repository

import br.com.ftrybe.core.common.DATA_LOAD_TIMEOUT_MS
import br.com.ftrybe.core.common.flowResult
import br.com.ftrybe.data.datasource.CategoryDataSource
import br.com.ftrybe.data.model.toDomain
import br.com.ftrybe.domain.model.Category
import br.com.ftrybe.domain.repository.CategoryRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class CategoryRepositoryImpl(
    private val dataSource: CategoryDataSource,
    private val defaultDispatcher: CoroutineDispatcher,
    private val timeoutMs: Long = DATA_LOAD_TIMEOUT_MS,
) : CategoryRepository {

    override fun getCategories(): Flow<Result<List<Category>>> = flowResult(timeoutMs) {
        withContext(defaultDispatcher) {
            dataSource.fetchCategories().map { it.toDomain() }
        }
    }
}
