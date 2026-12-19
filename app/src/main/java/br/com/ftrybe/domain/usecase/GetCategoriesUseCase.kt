package br.com.ftrybe.domain.usecase

import br.com.ftrybe.domain.model.Category
import br.com.ftrybe.domain.repository.CategoryRepository

class GetCategoriesUseCase(
    private val repository: CategoryRepository,
) {
    suspend operator fun invoke(): Result<List<Category>> = repository.getCategories()
}
