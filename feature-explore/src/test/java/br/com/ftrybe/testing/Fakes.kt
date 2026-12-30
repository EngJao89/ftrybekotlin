package br.com.ftrybe.testing

import br.com.ftrybe.domain.model.Category
import br.com.ftrybe.domain.repository.CategoryRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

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

    override fun getCategories(): Flow<Result<List<Category>>> = flow {
        calls++
        emit(result)
    }
}
