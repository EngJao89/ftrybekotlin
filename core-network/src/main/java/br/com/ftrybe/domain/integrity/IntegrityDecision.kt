package br.com.ftrybe.domain.integrity

/**
 * Decisão do **servidor** depois de validar o veredito da Play Integrity API (FTR-44).
 *
 * O app nunca calcula esta decisão: ela chega na resposta da requisição sensível (ver `IntegrityHeaders.DECISION`)
 * e só orienta a UI. A política que leva do veredito à decisão está em `docs/security/PLAY_INTEGRITY.md`.
 */
enum class IntegrityDecision(val wireName: String) {
    /** App e aparelho íntegros: segue normalmente. */
    ALLOW("allow"),

    /** Segue, mas o usuário é avisado e o servidor registra o evento (ex.: Play Services desatualizado). */
    ALERT("alert"),

    /** Operações sensíveis ficam restritas (limites menores, desafio extra) até o aparelho voltar a ser confiável. */
    LIMIT("limit"),

    /** O servidor recusou a operação (ex.: app adulterado, token reutilizado). */
    BLOCK("block"),
    ;

    /** `true` quando o usuário precisa ser informado. */
    val notifiesUser: Boolean get() = this != ALLOW

    /** `true` quando o servidor restringe ou recusa operações sensíveis. */
    val restrictsSensitiveActions: Boolean get() = this == LIMIT || this == BLOCK

    companion object {
        /** Converte o valor do cabeçalho; valores desconhecidos são ignorados (`null`). */
        fun fromWireName(value: String?): IntegrityDecision? =
            entries.firstOrNull { it.wireName == value?.trim()?.lowercase() }
    }
}
