package br.com.ftrybe.domain.antifraud

import kotlinx.coroutines.flow.Flow

/** Decisão do usuário sobre a coleta dos sinais identificáveis (LGPD). */
enum class ConsentStatus { UNDECIDED, GRANTED, DENIED }

/** Consentimento do usuário para a coleta de [AntifraudSignals.deviceId], VPN e localização. */
interface AntifraudConsentRepository {
    /** Emite o estado atual e cada mudança posterior. */
    val status: Flow<ConsentStatus>

    suspend fun current(): ConsentStatus

    suspend fun setGranted(granted: Boolean)
}

/** Identificador aleatório do app neste aparelho, criado sob demanda e recriável. */
interface DeviceIdProvider {
    suspend fun get(): String

    /** Apaga o identificador atual (ex.: consentimento revogado); o próximo [get] cria outro. */
    suspend fun reset()
}

/** Estado da rede observado pelo sistema. */
fun interface NetworkSignalSource {
    /** `true`/`false` se há VPN ativa na rede atual; `null` se não for possível saber. */
    fun isVpnActive(): Boolean?
}

/** Localização aproximada; devolve `null` sem permissão do sistema ou sem posição disponível. */
fun interface LocationSource {
    suspend fun coarseLocation(): CoarseLocation?
}

/** Relógio injetável para tornar a coleta determinística em testes. */
fun interface TimeSource {
    fun nowMillis(): Long
}
