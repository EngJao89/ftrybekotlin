package br.com.ftrybe.core.performance

import java.net.URI

/**
 * Remove query, fragmento e userinfo das URLs enviadas ao tracing de rede, para não vazar tokens
 * ou dados pessoais. Só HTTPS é aceito.
 */
object NetworkUrlSanitizer {
    fun sanitize(raw: String): String? = runCatching {
        val uri = URI(raw)
        val scheme = uri.scheme ?: return null
        val host = uri.host ?: return null
        if (!scheme.equals("https", ignoreCase = true)) return null
        val path = uri.path?.ifEmpty { "/" } ?: "/"
        URI("https", null, host, uri.port, path, null, null).toString()
    }.getOrNull()
}
