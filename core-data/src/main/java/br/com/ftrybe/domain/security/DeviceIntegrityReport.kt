package br.com.ftrybe.domain.security

/** Nível de risco agregado a partir dos sinais observados. */
enum class SecurityRisk {
    NONE,
    LOW,
    MEDIUM,
    HIGH,
}

/** Resultado da verificação de integridade: conjunto de sinais + risco derivado deles. */
data class DeviceIntegrityReport(val signals: Set<SecuritySignal>) {

    val score: Int = signals.sumOf { it.weight }

    val risk: SecurityRisk = when {
        score >= HIGH_THRESHOLD -> SecurityRisk.HIGH
        score >= MEDIUM_THRESHOLD -> SecurityRisk.MEDIUM
        score > 0 -> SecurityRisk.LOW
        else -> SecurityRisk.NONE
    }

    operator fun contains(signal: SecuritySignal): Boolean = signal in signals

    companion object {
        /** Limiares de risco. Um único sinal de peso baixo/médio nunca chega a [SecurityRisk.HIGH]. */
        const val MEDIUM_THRESHOLD = 2
        const val HIGH_THRESHOLD = 4

        val Clean = DeviceIntegrityReport(emptySet())
    }
}
