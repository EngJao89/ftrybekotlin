package br.com.ftrybe.data.security

import br.com.ftrybe.domain.security.SecuritySignal

/**
 * Compara os certificados de assinatura do APK instalado com os esperados (SHA-256 em hex).
 *
 * Se nenhum certificado esperado foi configurado no build (`ftrybe.signing.sha256`) ou se não foi
 * possível ler o certificado atual, a verificação é ignorada (sem sinal).
 */
class SignatureDetector(
    expectedSha256: Set<String>,
    private val currentSha256: () -> Set<String>,
) : SignalDetector {

    private val expected = expectedSha256.map(::normalizeSha256).filter { it.isNotEmpty() }.toSet()

    override fun detect(): Set<SecuritySignal> {
        if (expected.isEmpty()) return emptySet()
        val current = currentSha256().map(::normalizeSha256).toSet()
        if (current.isEmpty()) return emptySet()
        return if (expected.containsAll(current)) emptySet() else setOf(SecuritySignal.SIGNATURE_MISMATCH)
    }

    companion object {
        /** Aceita hex com ou sem `:` e em qualquer caixa. */
        fun normalizeSha256(value: String): String =
            value.filterNot { it == ':' || it.isWhitespace() }.uppercase()

        /** Converte o valor de `BuildConfig.EXPECTED_SIGNING_SHA256` (separado por vírgula). */
        fun parseExpected(raw: String): Set<String> =
            raw.split(',').map(::normalizeSha256).filter { it.isNotEmpty() }.toSet()
    }
}
