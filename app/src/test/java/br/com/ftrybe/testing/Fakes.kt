package br.com.ftrybe.testing

import br.com.ftrybe.domain.antifraud.AntifraudConsentRepository
import br.com.ftrybe.domain.antifraud.CoarseLocation
import br.com.ftrybe.domain.antifraud.ConsentStatus
import br.com.ftrybe.domain.antifraud.DeviceIdProvider
import br.com.ftrybe.domain.antifraud.LocationSource
import br.com.ftrybe.domain.antifraud.NetworkSignalSource
import br.com.ftrybe.domain.antifraud.TimeSource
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
import br.com.ftrybe.domain.storage.SecureStorage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map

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

class FakeCategoryRepository(var result: Result<List<Category>> = Result.success(TestData.categories)) :
    CategoryRepository {
    var calls = 0
        private set

    override fun getCategories(): Flow<Result<List<Category>>> = flow {
        calls++
        emit(result)
    }
}

class FakeProfileRepository(var result: Result<UserProfile> = Result.success(TestData.profile)) :
    ProfileRepository {
    var calls = 0
        private set

    override fun getProfile(): Flow<Result<UserProfile>> = flow {
        calls++
        emit(result)
    }
}

class FakeWelcomeRepository(var result: Result<WelcomeMessage> = Result.success(TestData.welcomeMessage)) :
    WelcomeRepository {
    var calls = 0
        private set

    override fun getWelcomeMessage(): Flow<Result<WelcomeMessage>> = flow {
        calls++
        emit(result)
    }
}

/** Consentimento em memória; [error] simula falha de leitura/gravação. */
class FakeAntifraudConsentRepository(initial: ConsentStatus = ConsentStatus.UNDECIDED, var error: Exception? = null) :
    AntifraudConsentRepository {
    private val state = MutableStateFlow(initial)
    override val status: Flow<ConsentStatus> = state.map { error?.let { e -> throw e } ?: it }
    override suspend fun current(): ConsentStatus = error?.let { throw it } ?: state.value
    override suspend fun setGranted(granted: Boolean) {
        error?.let { throw it }
        state.value = if (granted) ConsentStatus.GRANTED else ConsentStatus.DENIED
    }
}

class FakeDeviceIdProvider(var id: String = "device-id-de-teste", var error: Exception? = null) : DeviceIdProvider {
    var resets = 0
        private set
    var calls = 0
        private set

    override suspend fun get(): String {
        calls++
        return error?.let { throw it } ?: id
    }

    override suspend fun reset() {
        resets++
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

/** [SecureStorage] em memória (a criptografia real é coberta por `DataStoreSecureStorageTest`). */
class InMemorySecureStorage : SecureStorage {
    val entries = mutableMapOf<String, String>()
    override suspend fun get(key: String) = entries[key]
    override suspend fun put(key: String, value: String) {
        entries[key] = value
    }
    override suspend fun remove(key: String) {
        entries.remove(key)
    }
    override suspend fun clear() = entries.clear()
}

class FakeNetworkSignalSource(var vpn: Boolean? = false, var error: Exception? = null) : NetworkSignalSource {
    var calls = 0
        private set

    override fun isVpnActive(): Boolean? {
        calls++
        return error?.let { throw it } ?: vpn
    }
}

class FakeLocationSource(var location: CoarseLocation? = null, var error: Exception? = null) : LocationSource {
    var calls = 0
        private set

    override suspend fun coarseLocation(): CoarseLocation? {
        calls++
        return error?.let { throw it } ?: location
    }
}

/** Relógio controlável. */
class FakeTimeSource(var now: Long = 1_700_000_000_000L) : TimeSource {
    override fun nowMillis() = now
}
