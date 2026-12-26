package br.com.ftrybe.testing

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import br.com.ftrybe.core.common.di.coreCommonModule
import br.com.ftrybe.core.data.di.coreDataDomainModule
import br.com.ftrybe.core.network.di.coreNetworkDomainModule
import br.com.ftrybe.di.appModules
import br.com.ftrybe.di.featureModules
import br.com.ftrybe.domain.antifraud.AntifraudConsentRepository
import br.com.ftrybe.domain.antifraud.DeviceIdProvider
import br.com.ftrybe.domain.integrity.IntegrityDecisionStore
import br.com.ftrybe.domain.repository.CategoryRepository
import br.com.ftrybe.domain.repository.HighlightRepository
import br.com.ftrybe.domain.repository.ProfileRepository
import br.com.ftrybe.domain.security.DeviceIntegrityChecker
import org.junit.rules.TestWatcher
import org.junit.runner.Description
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module

/**
 * Equivalente Koin do "Hilt testing": substitui as dependências de dados por fakes determinísticos
 * (sem rede, Keystore ou DataStore) mantendo use cases e ViewModels reais.
 *
 * Reinicia o Koin antes de cada teste e restaura o grafo de produção ao final, evitando vazar estado
 * entre testes (`FTrybeApplication` já inicia o Koin no processo de instrumentação).
 */
class KoinTestRule(val environment: TestEnvironment = TestEnvironment()) : TestWatcher() {

    private val context: Context get() = ApplicationProvider.getApplicationContext()

    override fun starting(description: Description) {
        stopKoin()
        startKoin {
            androidContext(context)
            // Casos de uso e ViewModels reais; a infraestrutura vem dos fakes, declarados por último para
            // substituir os repositórios das features (o Koin aceita sobrescrita; vale a última definição).
            modules(
                coreCommonModule,
                coreDataDomainModule,
                coreNetworkDomainModule,
                *featureModules.toTypedArray(),
                module {
                    single<HighlightRepository> { environment.highlights }
                    single<CategoryRepository> { environment.categories }
                    single<ProfileRepository> { environment.profile }
                    single<DeviceIntegrityChecker> { environment.integrity }
                    single<AntifraudConsentRepository> { environment.consent }
                    single<DeviceIdProvider> { environment.deviceIds }
                    single<IntegrityDecisionStore> { environment.integrityDecisions }
                },
            )
        }
    }

    override fun finished(description: Description) {
        stopKoin()
        startKoin {
            androidContext(context)
            modules(appModules)
        }
    }
}
