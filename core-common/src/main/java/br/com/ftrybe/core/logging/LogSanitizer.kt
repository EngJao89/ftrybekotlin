package br.com.ftrybe.core.logging

/**
 * Remove dados pessoais e segredos de textos e atributos antes que saiam do aparelho (FTR-47).
 *
 * É a última barreira: o código do app não deve registrar esses dados, mas mensagens de exceção de
 * bibliotecas (URLs com token, e-mails em erros de parsing etc.) também passam por aqui.
 * Kotlin puro e sem estado, para ser testável sem Android.
 */
object LogSanitizer {

    const val REDACTED = "[redacted]"

    private data class Rule(val regex: Regex, val replacement: String)

    // A ordem importa: padrões mais específicos (JWT, Bearer, chave=valor) antes dos genéricos.
    private val rules = listOf(
        Rule(Regex("""eyJ[\w-]{5,}\.[\w-]{5,}\.[\w-]*"""), "[jwt]"),
        Rule(Regex("""(?i)\bbearer\s+[\w.~+/=-]+"""), "Bearer $REDACTED"),
        Rule(
            Regex(
                """(?i)\b(token|access[_-]?token|refresh[_-]?token|id[_-]?token|password|passwd|senha|secret|""" +
                    """client[_-]?secret|authorization|api[_-]?key|apikey|cookie|session[_-]?id)\b(\s*[=:]\s*)("[^"]*"|'[^']*'|[^\s,;&]+)""",
            ),
            "$1$2$REDACTED",
        ),
        Rule(Regex("""[\w.%+-]+@[\w-]+(\.[\w-]+)+"""), "[email]"),
        Rule(Regex("""\b\d{3}\.?\d{3}\.?\d{3}-?\d{2}\b"""), "[cpf]"),
        // Cartão (16 dígitos, agrupados ou não). Não usa 13+ dígitos genéricos para não mascarar timestamps.
        Rule(Regex("""\b\d{4}([ -])\d{4}\1\d{4}\1\d{4}\b|\b\d{16}\b"""), "[card]"),
    )

    private val sensitiveKey = Regex(
        """(?i)token|password|passwd|senha|secret|authorization|api[_-]?key|cookie|e-?mail|cpf|phone|""" +
            """telefone|birth|nascimento|full[_-]?name|nome[_-]?completo""",
    )

    /** Mascara dados pessoais e segredos em um texto livre. */
    fun sanitize(text: String): String =
        rules.fold(text) { acc, rule -> rule.regex.replace(acc, rule.replacement) }

    /** Mascara o valor inteiro quando o nome do atributo indica dado sensível; senão filtra o texto. */
    fun sanitizeAttribute(key: String, value: String): String =
        if (sensitiveKey.containsMatchIn(key)) REDACTED else sanitize(value)

    fun sanitizeAttributes(attributes: Map<String, String>): Map<String, String> =
        attributes.mapValues { (key, value) -> sanitizeAttribute(key, value) }
}
