package br.com.ftrybe.testing

import br.com.ftrybe.data.integrity.InMemoryIntegrityDecisionStore
import br.com.ftrybe.domain.antifraud.AntifraudConsentRepository
import br.com.ftrybe.domain.antifraud.ConsentStatus
import br.com.ftrybe.domain.antifraud.DeviceIdProvider
import br.com.ftrybe.domain.model.Category
import br.com.ftrybe.domain.model.Highlight
import br.com.ftrybe.domain.model.UserProfile
import br.com.ftrybe.domain.repository.CategoryRepository
import br.com.ftrybe.domain.repository.HighlightRepository
import br.com.ftrybe.domain.repository.ProfileRepository
import br.com.ftrybe.domain.security.DeviceIntegrityChecker
import br.com.ftrybe.domain.security.DeviceIntegrityReport
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf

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

class FakeHighlightRepository(var result: Result<List<Highlight>> = Result.success(TestData.highlights)) :
    HighlightRepository {
    override fun getHighlights() = flowOf(result)
}

class FakeCategoryRepository(var result: Result<List<Category>> = Result.success(TestData.categories)) :
    CategoryRepository {
    override fun getCategories() = flowOf(result)
}

class FakeProfileRepository(var result: Result<UserProfile> = Result.success(TestData.profile)) : ProfileRepository {
    override fun getProfile() = flowOf(result)
}

class FakeDeviceIntegrityChecker(var report: DeviceIntegrityReport = DeviceIntegrityReport.Clean) :
    DeviceIntegrityChecker {
    override suspend fun check() = report
}

class FakeAntifraudConsentRepository(initial: ConsentStatus = ConsentStatus.GRANTED) : AntifraudConsentRepository {
    private val state = MutableStateFlow(initial)
    override val status: Flow<ConsentStatus> = state
    override suspend fun current() = state.value
    override suspend fun setGranted(granted: Boolean) {
        state.value = if (granted) ConsentStatus.GRANTED else ConsentStatus.DENIED
    }
}

class FakeDeviceIdProvider : DeviceIdProvider {
    override suspend fun get() = "device-id-de-teste"
    override suspend fun reset() = Unit
}

/** Falha genérica usada para simular erro de carregamento. */
fun testFailure() = IllegalStateException("falha simulada em teste")

/** Conjunto de fakes injetado no Koin pelo [KoinTestRule]. */
class TestEnvironment(
    val highlights: FakeHighlightRepository = FakeHighlightRepository(),
    val categories: FakeCategoryRepository = FakeCategoryRepository(),
    val profile: FakeProfileRepository = FakeProfileRepository(),
    val integrity: FakeDeviceIntegrityChecker = FakeDeviceIntegrityChecker(),
    val consent: FakeAntifraudConsentRepository = FakeAntifraudConsentRepository(),
    val deviceIds: FakeDeviceIdProvider = FakeDeviceIdProvider(),
    /** Decisão de integridade "vinda do servidor" (FTR-44); os testes chamam `update(...)` para simular. */
    val integrityDecisions: InMemoryIntegrityDecisionStore = InMemoryIntegrityDecisionStore(),
)
