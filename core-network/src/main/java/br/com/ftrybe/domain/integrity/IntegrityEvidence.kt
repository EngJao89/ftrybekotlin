package br.com.ftrybe.domain.integrity

/**
 * O que o app envia ao servidor junto da requisição sensível: o token **opaco** da Play Integrity API ou o
 * motivo de não tê-lo obtido. O app nunca abre nem interpreta o token (FTR-44): quem o decodifica e valida é
 * o backend, com a API do Google.
 */
sealed interface IntegrityEvidence {
    data class Token(val value: String) : IntegrityEvidence {
        override fun toString() = "Token(***)"
    }

    data class Unavailable(val reason: IntegrityUnavailableReason) : IntegrityEvidence
}

/** Motivos de não haver token. O servidor aplica a política de falhas para cada um (ver `PLAY_INTEGRITY.md`). */
enum class IntegrityUnavailableReason(val wireName: String) {
    /** Projeto do Google Cloud ou endpoint do nonce não configurados neste build. */
    NOT_CONFIGURED("not_configured"),

    /** Não foi possível obter um nonce válido do servidor. */
    NONCE_UNAVAILABLE("nonce_unavailable"),

    /** Play Store/Play Services ausente, desatualizado ou indisponível no aparelho. */
    PLAY_SERVICES_UNAVAILABLE("play_services_unavailable"),

    /** Sem rede para a Play Integrity API. */
    NETWORK_ERROR("network_error"),

    /** Cota da Play Integrity API excedida para o app ou aparelho. */
    TOO_MANY_REQUESTS("too_many_requests"),

    /** Erro da API não recuperável no cliente (ex.: app não reconhecido, erro interno). */
    API_ERROR("api_error"),
}
