package br.com.ftrybe.domain.repository

import br.com.ftrybe.domain.model.Category
import kotlinx.coroutines.flow.Flow

interface CategoryRepository {
    fun getCategories(): Flow<Result<List<Category>>>
}
