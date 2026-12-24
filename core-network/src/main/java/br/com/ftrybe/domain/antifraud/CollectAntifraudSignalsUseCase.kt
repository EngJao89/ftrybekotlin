package br.com.ftrybe.domain.antifraud

import br.com.ftrybe.domain.security.EvaluateDeviceIntegrityUseCase
import br.com.ftrybe.domain.security.SecuritySignal
import kotlin.coroutines.cancellation.CancellationException

/**
 * Reúne os sinais de dispositivo e comportamento de **uma** ação sensível (FTR-46) e a registra no
 * [ActionVelocityTracker].
 *
 * - **Nunca lança**: falha em qualquer fonte vira "sinal ausente" e não impede a requisição; o servidor
 *   trata a ausência de um sinal como parte da sua análise.
 * - **Minimização**: sem consentimento ([ConsentStatus.GRANTED]) as fontes identificáveis (id do aparelho,
 *   VPN e localização) nem chegam a ser consultadas.
 */
class CollectAntifraudSignalsUseCase(
    private val evaluateIntegrity: EvaluateDeviceIntegrityUseCase,
    private val consent: AntifraudConsentRepository,
    private val deviceIds: DeviceIdProvider,
    private val network: NetworkSignalSource,
    private val location: LocationSource,
    private val velocityTracker: ActionVelocityTracker,
    private val time: TimeSource,
) {
    suspend operator fun invoke(): AntifraudSignals {
        val now = time.nowMillis()
        val integrity = evaluateIntegrity()
        val granted = orNull { consent.current() } == ConsentStatus.GRANTED
        return AntifraudSignals(
            deviceId = if (granted) orNull { deviceIds.get() } else null,
            consentGranted = granted,
            integrityRisk = integrity.risk,
            integritySignals = integrity.signals,
            rooted = integrity.signals.any { it.category == SecuritySignal.Category.ROOT },
            vpnActive = if (granted) orNull { network.isVpnActive() } else null,
            location = if (granted) orNull { location.coarseLocation() } else null,
            velocity = velocityTracker.record(now),
            collectedAtMillis = now,
        )
    }

    private suspend fun <T> orNull(block: suspend () -> T?): T? =
        try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
}
