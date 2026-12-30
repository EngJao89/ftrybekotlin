package br.com.ftrybe.testing

import br.com.ftrybe.domain.model.WelcomeMessage
import br.com.ftrybe.domain.repository.WelcomeRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/** Dados sintéticos para testes unitários. Nunca use dados reais de usuários. */
object TestData {
    val welcomeMessage = WelcomeMessage(title = "Olá", description = "Bem-vindo")

    fun failure(): Result<Nothing> = Result.failure(IllegalStateException("falha simulada"))
}

/** Fake de repositório: devolve [result] (alterável entre chamadas) e conta as invocações. */
class FakeWelcomeRepository(var result: Result<WelcomeMessage> = Result.success(TestData.welcomeMessage)) :
    WelcomeRepository {
    var calls = 0
        private set

    override fun getWelcomeMessage(): Flow<Result<WelcomeMessage>> = flow {
        calls++
        emit(result)
    }
}
