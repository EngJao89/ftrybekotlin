package br.com.ftrybe.testing

import br.com.ftrybe.domain.model.Category
import br.com.ftrybe.domain.model.Highlight
import br.com.ftrybe.domain.model.UserProfile
import br.com.ftrybe.domain.model.WelcomeMessage
import br.com.ftrybe.domain.repository.CategoryRepository
import br.com.ftrybe.domain.repository.HighlightRepository
import br.com.ftrybe.domain.repository.ProfileRepository
import br.com.ftrybe.domain.repository.WelcomeRepository
import br.com.ftrybe.domain.security.DeviceIntegrityChecker
import br.com.ftrybe.domain.security.DeviceIntegrityReport

/** Dados sintéticos para testes unitários. Nunca use dados reais de usuários. */
object TestData {
    val highlights = listOf(
        Highlight(id = "h1", title = "Destaque 1", description = "Descrição 1"),
        Highlight(id = "h2", title = "Destaque 2", description = "Descrição 2"),
    )
    val categories = listOf(
        Category(id = "c1", name = "Novidades", itemCount = 3),
        Category(id = "c2", name = "Populares", itemCount = 0),
    )
    val profile = UserProfile(name = "Pessoa Teste", email = "pessoa@example.com", bio = "Bio de teste")
    val welcomeMessage = WelcomeMessage(title = "Olá", description = "Bem-vindo")

    fun failure(): Result<Nothing> = Result.failure(IllegalStateException("falha simulada"))
}

/** Fakes de repositório: devolvem [result] (alterável entre chamadas) e contam as invocações. */
class FakeHighlightRepository(var result: Result<List<Highlight>> = Result.success(TestData.highlights)) :
    HighlightRepository {
    var calls = 0
        private set

    override suspend fun getHighlights(): Result<List<Highlight>> {
        calls++
        return result
    }
}

class FakeCategoryRepository(var result: Result<List<Category>> = Result.success(TestData.categories)) :
    CategoryRepository {
    var calls = 0
        private set

    override suspend fun getCategories(): Result<List<Category>> {
        calls++
        return result
    }
}

class FakeProfileRepository(var result: Result<UserProfile> = Result.success(TestData.profile)) :
    ProfileRepository {
    var calls = 0
        private set

    override suspend fun getProfile(): Result<UserProfile> {
        calls++
        return result
    }
}

class FakeWelcomeRepository(var result: Result<WelcomeMessage> = Result.success(TestData.welcomeMessage)) :
    WelcomeRepository {
    var calls = 0
        private set

    override suspend fun getWelcomeMessage(): Result<WelcomeMessage> {
        calls++
        return result
    }
}

/** Devolve [report] ou, se [error] estiver definido, lança-o (simula falha na detecção). Conta as chamadas. */
class FakeDeviceIntegrityChecker(
    var report: DeviceIntegrityReport = DeviceIntegrityReport.Clean,
    var error: Exception? = null,
) : DeviceIntegrityChecker {
    var calls = 0
        private set

    override suspend fun check(): DeviceIntegrityReport {
        calls++
        return error?.let { throw it } ?: report
    }
}
