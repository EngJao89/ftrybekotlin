package br.com.ftrybe.core.network.di

import android.content.Context
import br.com.ftrybe.core.common.di.IoDispatcher
import br.com.ftrybe.data.antifraud.AndroidLocationSource
import br.com.ftrybe.data.antifraud.AndroidNetworkSignalSource
import br.com.ftrybe.data.antifraud.AntifraudEnvelopeFactory
import br.com.ftrybe.data.antifraud.AntifraudInterceptor
import br.com.ftrybe.data.antifraud.EcdsaPayloadSigner
import br.com.ftrybe.data.antifraud.KeystoreSigningKeyProvider
import br.com.ftrybe.data.antifraud.PayloadSigner
import br.com.ftrybe.data.antifraud.SecureStorageAntifraudConsentRepository
import br.com.ftrybe.data.antifraud.SecureStorageDeviceIdProvider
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
import okhttp3.OkHttpClient
import org.koin.dsl.module

/** Rede (cliente HTTP seguro) e infraestrutura do antifraude (FTR-46). */
val coreNetworkModule = module {
    single<TimeSource> { TimeSource { System.currentTimeMillis() } }

    // Rede: única fábrica de cliente HTTP (somente TLS 1.2+; sem texto claro). O interceptor antifraude
    // (FTR-46) só age em requisições marcadas com `sensitiveAction(...)`; as demais passam intactas.
    single<OkHttpClient> { SecureHttpClientFactory.create { addInterceptor(get<AntifraudInterceptor>()) } }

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
}

/** Casos de uso do antifraude. */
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
}
