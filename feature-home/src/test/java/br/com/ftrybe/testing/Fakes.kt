package br.com.ftrybe.testing

import br.com.ftrybe.domain.model.Highlight
import br.com.ftrybe.domain.repository.HighlightRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/** Dados sintéticos para testes unitários. Nunca use dados reais de usuários. */
object TestData {
    val highlights = listOf(
        Highlight(id = "h1", title = "Destaque 1", description = "Descrição 1"),
        Highlight(id = "h2", title = "Destaque 2", description = "Descrição 2"),
    )

    fun failure(): Result<Nothing> = Result.failure(IllegalStateException("falha simulada"))
}

/** Fake de repositório: devolve [result] (alterável entre chamadas) e conta as invocações. */
class FakeHighlightRepository(var result: Result<List<Highlight>> = Result.success(TestData.highlights)) :
    HighlightRepository {
    var calls = 0
        private set

    override fun getHighlights(): Flow<Result<List<Highlight>>> = flow {
        calls++
        emit(result)
    }
}
