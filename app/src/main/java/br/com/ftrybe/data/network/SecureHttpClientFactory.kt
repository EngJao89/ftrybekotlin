package br.com.ftrybe.data.network

import okhttp3.ConnectionSpec
import okhttp3.OkHttpClient
import okhttp3.TlsVersion

/**
 * Único ponto autorizado a criar clientes HTTP do app (FTR-42).
 *
 * - Somente TLS 1.2 e 1.3: SSL, TLS 1.0 e 1.1 são recusados, assim como HTTP em texto claro
 *   (nenhum [ConnectionSpec.CLEARTEXT] na lista; a `network_security_config` bloqueia em nível de sistema).
 * - Conjunto de cifras `MODERN_TLS` (ECDHE + AEAD).
 * - Validação de certificado padrão da plataforma: não desative nem troque `TrustManager`/`HostnameVerifier`.
 */
object SecureHttpClientFactory {

    val tlsConnectionSpec: ConnectionSpec = ConnectionSpec.Builder(ConnectionSpec.MODERN_TLS)
        .tlsVersions(TlsVersion.TLS_1_3, TlsVersion.TLS_1_2)
        .build()

    fun create(configure: OkHttpClient.Builder.() -> Unit = {}): OkHttpClient =
        OkHttpClient.Builder()
            .connectionSpecs(listOf(tlsConnectionSpec))
            .followSslRedirects(false)
            .apply(configure)
            .build()
}
