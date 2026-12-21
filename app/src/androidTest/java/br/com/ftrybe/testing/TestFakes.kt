package br.com.ftrybe.testing

import br.com.ftrybe.domain.model.Category
import br.com.ftrybe.domain.model.Highlight
import br.com.ftrybe.domain.model.UserProfile
import br.com.ftrybe.domain.repository.CategoryRepository
import br.com.ftrybe.domain.repository.HighlightRepository
import br.com.ftrybe.domain.repository.ProfileRepository
import br.com.ftrybe.domain.security.DeviceIntegrityChecker
import br.com.ftrybe.domain.security.DeviceIntegrityReport

/** Dados determinísticos usados pelos testes de UI (nunca dados reais do usuário). */
object TestData {
    val highlights = listOf(
        Highlight("1", "Primeiro destaque", "Descrição do primeiro destaque."),
        Highlight("2", "Segundo destaque", "Descrição do segundo destaque."),
    )
    val categories = listOf(
        Category("1", "Novidades", 12),
        Category("2", "Populares", 1),
    )
    val profile = UserProfile(
        name = "Usuária de Teste",
        email = "teste@example.com",
        bio = "Bio usada apenas em testes.",
    )
}

class FakeHighlightRepository(
    var result: Result<List<Highlight>> = Result.success(TestData.highlights),
) : HighlightRepository {
    override suspend fun getHighlights() = result
}

class FakeCategoryRepository(
    var result: Result<List<Category>> = Result.success(TestData.categories),
) : CategoryRepository {
    override suspend fun getCategories() = result
}

class FakeProfileRepository(
    var result: Result<UserProfile> = Result.success(TestData.profile),
) : ProfileRepository {
    override suspend fun getProfile() = result
}

class FakeDeviceIntegrityChecker(
    var report: DeviceIntegrityReport = DeviceIntegrityReport.Clean,
) : DeviceIntegrityChecker {
    override suspend fun check() = report
}

/** Falha genérica usada para simular erro de carregamento. */
fun testFailure() = IllegalStateException("falha simulada em teste")

/** Conjunto de fakes injetado no Koin pelo [KoinTestRule]. */
class TestEnvironment(
    val highlights: FakeHighlightRepository = FakeHighlightRepository(),
    val categories: FakeCategoryRepository = FakeCategoryRepository(),
    val profile: FakeProfileRepository = FakeProfileRepository(),
    val integrity: FakeDeviceIntegrityChecker = FakeDeviceIntegrityChecker(),
)
