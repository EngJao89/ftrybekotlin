package br.com.ftrybe.di

import android.content.Context
import br.com.ftrybe.data.antifraud.AndroidLocationSource
import br.com.ftrybe.data.antifraud.AndroidNetworkSignalSource
import br.com.ftrybe.data.antifraud.AntifraudEnvelopeFactory
import br.com.ftrybe.data.antifraud.AntifraudInterceptor
import br.com.ftrybe.data.antifraud.EcdsaPayloadSigner
import br.com.ftrybe.data.antifraud.KeystoreSigningKeyProvider
import br.com.ftrybe.data.antifraud.PayloadSigner
import br.com.ftrybe.data.antifraud.SecureStorageAntifraudConsentRepository
import br.com.ftrybe.data.antifraud.SecureStorageDeviceIdProvider
import br.com.ftrybe.data.integrity.HttpIntegrityNonceSource
import br.com.ftrybe.data.integrity.InMemoryIntegrityDecisionStore
import br.com.ftrybe.data.integrity.PlayIntegrityConfig
import br.com.ftrybe.data.integrity.PlayIntegrityInterceptor
import br.com.ftrybe.data.integrity.PlayIntegrityTokenProvider
import br.com.ftrybe.data.network.PerformanceHttpInterceptor
import br.com.ftrybe.data.network.SecureHttpClientFactory
import br.com.ftrybe.domain.antifraud.ActionVelocityTracker
import br.com.ftrybe.domain.antifraud.AntifraudConsentRepository
import br.com.ftrybe.domain.antifraud.CollectAntifraudSignalsUseCase
import br.com.ftrybe.domain.antifraud.DeviceIdProvider
import br.com.ftrybe.domain.antifraud.LocationSource
import br.com.ftrybe.domain.antifraud.NetworkSignalSource
import br.com.ftrybe.domain.antifraud.ObserveAntifraudConsentUseCase
import br.com.ftrybe.domain.antifraud.SetAntifraudConsentUseCase
import br.com.ftrybe.domain.antifraud.TimeSource
import br.com.ftrybe.domain.integrity.IntegrityDecisionStore
import br.com.ftrybe.domain.integrity.IntegrityNonceSource
import br.com.ftrybe.domain.integrity.IntegrityTokenProvider
import br.com.ftrybe.domain.integrity.ObserveIntegrityDecisionUseCase
import br.com.ftrybe.domain.integrity.RequestIntegrityEvidenceUseCase
import com.google.android.play.core.integrity.IntegrityManagerFactory
import okhttp3.OkHttpClient
import org.koin.core.qualifier.named
import org.koin.dsl.module

/** Cliente sem interceptors usado só para buscar o nonce da Play Integrity (evita recursão no interceptor). */
private val IntegrityNonceClient = named("integrityNonceClient")

/**
 * Rede (cliente HTTP seguro), antifraude (FTR-46) e atestação Play Integrity (FTR-44).
 *
 * [playIntegrity] vem do `BuildConfig` do app (projeto do Google Cloud e endpoint do nonce).
 */
fun coreNetworkModule(playIntegrity: PlayIntegrityConfig) = module {
    single<TimeSource> { TimeSource { System.currentTimeMillis() } }

    // Rede: única fábrica de cliente HTTP (somente TLS 1.2+; sem texto claro). Os interceptors de atestação
    // (FTR-44) e antifraude (FTR-46) só agem em requisições marcadas com `sensitiveAction(...)`.
    single<OkHttpClient> {
        SecureHttpClientFactory.create {
            addInterceptor(PerformanceHttpInterceptor())
            addInterceptor(get<PlayIntegrityInterceptor>())
            addInterceptor(get<AntifraudInterceptor>())
        }
    }

    // Antifraude (FTR-46): sinais de dispositivo/comportamento assinados nas requisições sensíveis.
    single<AntifraudConsentRepository> { SecureStorageAntifraudConsentRepository(storage = get()) }
    single<DeviceIdProvider> { SecureStorageDeviceIdProvider(storage = get()) }
    single<NetworkSignalSource> { AndroidNetworkSignalSource(context = get<Context>()) }
    single<LocationSource> { AndroidLocationSource(context = get<Context>(), dispatcher = get(IoDispatcher)) }
    single<PayloadSigner> { EcdsaPayloadSigner(keyPairProvider = KeystoreSigningKeyProvider()) }
    single { AntifraudEnvelopeFactory(signer = get()) }
    single {
        val collect = get<CollectAntifraudSignalsUseCase>()
        AntifraudInterceptor(collectSignals = { collect() }, envelopes = get())
    }

    // Play Integrity (FTR-44): token com nonce do servidor; o veredito é validado só no backend.
    single<OkHttpClient>(IntegrityNonceClient) { SecureHttpClientFactory.create() }
    single<IntegrityNonceSource> {
        HttpIntegrityNonceSource(
            client = get(IntegrityNonceClient),
            endpoint = playIntegrity.nonceEndpoint.takeIf { playIntegrity.isEnabled },
            dispatcher = get(IoDispatcher),
        )
    }
    single<IntegrityTokenProvider> {
        val context = get<Context>()
        val manager by lazy { IntegrityManagerFactory.create(context) }
        PlayIntegrityTokenProvider(
            integrityManager = { manager },
            cloudProjectNumber = playIntegrity.cloudProjectNumber.takeIf { playIntegrity.isEnabled } ?: 0,
        )
    }
    single<IntegrityDecisionStore> { InMemoryIntegrityDecisionStore() }
    single {
        val requestEvidence = get<RequestIntegrityEvidenceUseCase>()
        PlayIntegrityInterceptor(requestEvidence = { requestEvidence(it) }, decisions = get())
    }
}

/** Casos de uso do antifraude e da atestação Play Integrity. */
val coreNetworkDomainModule = module {
    // O ritmo das ações vive na sessão do app, por isso o tracker é singleton.
    single { ActionVelocityTracker() }
    factory {
        CollectAntifraudSignalsUseCase(
            evaluateIntegrity = get(),
            consent = get(),
            deviceIds = get(),
            network = get(),
            location = get(),
            velocityTracker = get(),
            time = get(),
        )
    }
    factory { ObserveAntifraudConsentUseCase(repository = get()) }
    factory { SetAntifraudConsentUseCase(repository = get(), deviceIds = get()) }
    factory { RequestIntegrityEvidenceUseCase(nonces = get(), tokens = get()) }
    factory { ObserveIntegrityDecisionUseCase(store = get()) }
}
