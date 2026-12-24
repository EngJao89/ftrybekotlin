package br.com.ftrybe.domain.antifraud

import br.com.ftrybe.domain.security.SecurityRisk
import br.com.ftrybe.domain.security.SecuritySignal
import kotlin.math.round

/**
 * Sinais de dispositivo e de comportamento coletados para apoiar a análise antifraude do **backend** (FTR-46).
 *
 * O app só observa e reporta: nenhum campo daqui decide bloquear o usuário. A decisão final é sempre do
 * servidor, que combina estes sinais com o que ele conhece da conta.
 *
 * Minimização (LGPD): os campos que identificam o aparelho ou a pessoa ([deviceId], [vpnActive] e
 * [location]) só são preenchidos com consentimento ([consentGranted]). Sem ele, seguem apenas o estado de
 * integridade (root/debug/emulador/assinatura) e o ritmo de ações, que não identificam ninguém.
 */
data class AntifraudSignals(
    /** Identificador aleatório do app neste aparelho (não é o ANDROID_ID); `null` sem consentimento. */
    val deviceId: String?,
    val consentGranted: Boolean,
    val integrityRisk: SecurityRisk,
    val integritySignals: Set<SecuritySignal>,
    /** `true` se algum sinal de root foi observado (já incluído em [integritySignals]; destacado por conveniência). */
    val rooted: Boolean,
    /** `null` quando não consentido ou desconhecido. */
    val vpnActive: Boolean?,
    /** Localização aproximada (arredondada); `null` sem consentimento, permissão ou posição disponível. */
    val location: CoarseLocation?,
    val velocity: ActionVelocity,
    val collectedAtMillis: Long,
)

/**
 * Localização aproximada: coordenadas arredondadas a uma casa decimal (~11 km). Boa o bastante para detectar
 * "viagens impossíveis" entre acessos, sem revelar onde a pessoa está.
 */
data class CoarseLocation(val latitude: Double, val longitude: Double) {
    companion object {
        private const val ROUNDING_FACTOR = 10.0

        fun approximate(latitude: Double, longitude: Double) = CoarseLocation(
            latitude = round(latitude * ROUNDING_FACTOR) / ROUNDING_FACTOR,
            longitude = round(longitude * ROUNDING_FACTOR) / ROUNDING_FACTOR,
        )
    }
}

/**
 * Velocidade das ações sensíveis do usuário: quantas ocorreram na janela recente (incluindo a atual) e há
 * quanto tempo foi a anterior. Ritmos inumanos (muitas tentativas em poucos segundos) indicam automação.
 */
data class ActionVelocity(
    val actionsInWindow: Int,
    val windowSeconds: Int,
    val millisSincePreviousAction: Long?,
)

/** Operações críticas em que o app anexa os sinais assinados à requisição (ver `AntifraudInterceptor`). */
enum class SensitiveAction(val wireName: String) {
    LOGIN("login"),
    SIGN_UP("sign_up"),
    PASSWORD_RESET("password_reset"),
    PROFILE_UPDATE("profile_update"),
    PAYMENT("payment"),
}
