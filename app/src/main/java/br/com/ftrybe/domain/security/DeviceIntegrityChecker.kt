package br.com.ftrybe.domain.security

/** Contrato da detecção de sinais de risco. A implementação (Android) vive em `data/security`. */
interface DeviceIntegrityChecker {
    suspend fun check(): DeviceIntegrityReport
}
