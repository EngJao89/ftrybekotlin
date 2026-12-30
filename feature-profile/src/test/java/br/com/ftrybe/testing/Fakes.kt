package br.com.ftrybe.testing

import br.com.ftrybe.domain.model.UserProfile
import br.com.ftrybe.domain.repository.ProfileRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/** Dados sintéticos para testes unitários. Nunca use dados reais de usuários. */
object TestData {
    val profile = UserProfile(name = "Pessoa Teste", email = "pessoa@example.com", bio = "Bio de teste")

    fun failure(): Result<Nothing> = Result.failure(IllegalStateException("falha simulada"))
}

/** Fake de repositório: devolve [result] (alterável entre chamadas) e conta as invocações. */
class FakeProfileRepository(var result: Result<UserProfile> = Result.success(TestData.profile)) :
    ProfileRepository {
    var calls = 0
        private set

    override fun getProfile(): Flow<Result<UserProfile>> = flow {
        calls++
        emit(result)
    }
}
