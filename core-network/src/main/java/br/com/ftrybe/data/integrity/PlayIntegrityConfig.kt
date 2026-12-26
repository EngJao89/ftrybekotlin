package br.com.ftrybe.data.integrity

import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

/**
 * Configuração da Play Integrity API (FTR-44), injetada pelo `:app` a partir do `BuildConfig`.
 *
 * - [cloudProjectNumber]: número do projeto do Google Cloud vinculado ao app no Play Console.
 * - [nonceUrl]: endpoint HTTPS do backend que emite nonces de uso único.
 *
 * Sem os dois valores válidos a atestação fica desligada e as requisições sensíveis seguem com
 * `not_configured` no cabeçalho de erro: o servidor decide o que fazer (ver `docs/security/PLAY_INTEGRITY.md`).
 */
data class PlayIntegrityConfig(
    val cloudProjectNumber: Long,
    val nonceUrl: String,
) {
    /** Endpoint do nonce, somente se for uma URL HTTPS válida. */
    val nonceEndpoint: HttpUrl? get() = nonceUrl.trim().toHttpUrlOrNull()?.takeIf { it.isHttps }

    val isEnabled: Boolean get() = cloudProjectNumber > 0 && nonceEndpoint != null

    companion object {
        val DISABLED = PlayIntegrityConfig(cloudProjectNumber = 0, nonceUrl = "")
    }
}
