package br.com.ftrybe.domain.security

import kotlin.coroutines.cancellation.CancellationException

class EvaluateDeviceIntegrityUseCase(
    private val checker: DeviceIntegrityChecker,
) {
    /** Nunca lança: falha na detecção é tratada como "sem sinais" para não bloquear o usuário. */
    suspend operator fun invoke(): DeviceIntegrityReport =
        try {
            checker.check()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            DeviceIntegrityReport.Clean
        }
}
