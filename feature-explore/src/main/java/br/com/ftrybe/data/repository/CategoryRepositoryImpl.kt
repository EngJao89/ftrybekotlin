package br.com.ftrybe.data.repository

import br.com.ftrybe.core.common.runCatchingCancellable
import br.com.ftrybe.data.datasource.CategoryDataSource
import br.com.ftrybe.data.model.toDomain
import br.com.ftrybe.domain.model.Category
import br.com.ftrybe.domain.repository.CategoryRepository

class CategoryRepositoryImpl(
    private val dataSource: CategoryDataSource,
) : CategoryRepository {

    override suspend fun getCategories(): Result<List<Category>> = runCatchingCancellable {
        dataSource.fetchCategories().map { it.toDomain() }
    }
}
