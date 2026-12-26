package br.com.ftrybe.di

import br.com.ftrybe.BuildConfig
import br.com.ftrybe.core.common.di.coreCommonModule
import br.com.ftrybe.core.data.di.coreDataDomainModule
import br.com.ftrybe.core.data.di.coreDataModule
import br.com.ftrybe.core.network.di.coreNetworkDomainModule
import br.com.ftrybe.core.network.di.coreNetworkModule
import br.com.ftrybe.data.integrity.PlayIntegrityConfig
import br.com.ftrybe.feature.antifraud.di.featureAntifraudModule
import br.com.ftrybe.feature.explore.di.featureExploreModule
import br.com.ftrybe.feature.home.di.featureHomeModule
import br.com.ftrybe.feature.profile.di.featureProfileModule
import br.com.ftrybe.feature.security.di.featureSecurityModule
import br.com.ftrybe.feature.welcome.di.featureWelcomeModule

/**
 * Raiz de composição (FTR-28): o `:app` é o único módulo que conhece todos os outros e liga os módulos
 * Koin de cada `core-*` e `feature-*`. Os módulos de domínio (use cases) ficam separados da infraestrutura
 * para que os testes de UI possam trocar apenas a infraestrutura por fakes.
 */
val coreModules = listOf(
    coreCommonModule,
    coreDataModule(expectedSigningSha256 = BuildConfig.EXPECTED_SIGNING_SHA256),
    coreDataDomainModule,
    coreNetworkModule(
        playIntegrity = PlayIntegrityConfig(
            cloudProjectNumber = BuildConfig.PLAY_INTEGRITY_CLOUD_PROJECT_NUMBER,
            nonceUrl = BuildConfig.PLAY_INTEGRITY_NONCE_URL,
        ),
    ),
    coreNetworkDomainModule,
)

val featureModules = listOf(
    featureWelcomeModule,
    featureHomeModule,
    featureExploreModule,
    featureProfileModule,
    featureSecurityModule,
    featureAntifraudModule,
)

val appModules = coreModules + featureModules
