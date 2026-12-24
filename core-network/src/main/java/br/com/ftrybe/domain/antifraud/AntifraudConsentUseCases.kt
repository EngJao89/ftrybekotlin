package br.com.ftrybe.domain.antifraud

import kotlinx.coroutines.flow.Flow

/** Estado do consentimento (emite o atual e as mudanças). */
class ObserveAntifraudConsentUseCase(private val repository: AntifraudConsentRepository) {
    operator fun invoke(): Flow<ConsentStatus> = repository.status
}

/**
 * Registra a decisão do usuário. Ao **revogar**, o identificador do aparelho é apagado: sem consentimento
 * não deve restar nada que ligue acessos futuros aos anteriores.
 */
class SetAntifraudConsentUseCase(
    private val repository: AntifraudConsentRepository,
    private val deviceIds: DeviceIdProvider,
) {
    suspend operator fun invoke(granted: Boolean) {
        repository.setGranted(granted)
        if (!granted) deviceIds.reset()
    }
}
