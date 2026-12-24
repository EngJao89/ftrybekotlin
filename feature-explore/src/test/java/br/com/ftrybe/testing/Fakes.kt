package br.com.ftrybe.testing

import br.com.ftrybe.domain.model.Category
import br.com.ftrybe.domain.repository.CategoryRepository

/** Dados sintéticos para testes unitários. Nunca use dados reais de usuários. */
object TestData {
    val categories = listOf(
        Category(id = "c1", name = "Novidades", itemCount = 3),
        Category(id = "c2", name = "Populares", itemCount = 0),
    )

    fun failure(): Result<Nothing> = Result.failure(IllegalStateException("falha simulada"))
}

/** Fake de repositório: devolve [result] (alterável entre chamadas) e conta as invocações. */
class FakeCategoryRepository(var result: Result<List<Category>> = Result.success(TestData.categories)) :
    CategoryRepository {
    var calls = 0
        private set

    override suspend fun getCategories(): Result<List<Category>> {
        calls++
        return result
    }
}
