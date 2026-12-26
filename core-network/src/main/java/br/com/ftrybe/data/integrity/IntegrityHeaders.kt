package br.com.ftrybe.data.integrity

/** Cabeçalhos HTTP da atestação Play Integrity nas requisições sensíveis (FTR-44). */
object IntegrityHeaders {
    /** Token opaco da Play Integrity API; só o backend o decodifica (API `decodeIntegrityToken` do Google). */
    const val TOKEN = "X-FTrybe-Integrity-Token"

    /** Motivo de não haver token (`IntegrityUnavailableReason.wireName`). */
    const val ERROR = "X-FTrybe-Integrity-Error"

    /** Resposta do servidor: decisão aplicada (`allow`, `alert`, `limit` ou `block`). */
    const val DECISION = "X-FTrybe-Integrity-Decision"

    /** Cabeçalhos que o cliente envia; qualquer valor vindo de fora é descartado antes de enviar. */
    val requestHeaders = listOf(TOKEN, ERROR, DECISION)
}
