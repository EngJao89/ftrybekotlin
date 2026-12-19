package br.com.ftrybe.domain.repository

import br.com.ftrybe.domain.model.Category

interface CategoryRepository {
    suspend fun getCategories(): Result<List<Category>>
}
