package br.com.ftrybe.domain.usecase

import br.com.ftrybe.domain.model.Category
import br.com.ftrybe.domain.repository.CategoryRepository
import kotlinx.coroutines.flow.Flow

class GetCategoriesUseCase(private val repository: CategoryRepository) {
    operator fun invoke(): Flow<Result<List<Category>>> = repository.getCategories()
}
