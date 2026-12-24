package br.com.ftrybe.data.antifraud

import br.com.ftrybe.domain.antifraud.AntifraudSignals
import br.com.ftrybe.domain.antifraud.SensitiveAction
import java.security.SecureRandom
import java.util.Base64
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** Cabeçalhos HTTP do contrato com o motor antifraude do backend (ver seção "Antifraude" do README). */
object AntifraudHeaders {
    /** Payload JSON (UTF-8) dos sinais, em base64url sem padding. */
    const val SIGNALS = "X-FTrybe-Signals"

    /** Assinatura ECDSA (DER) dos bytes do payload, em base64url sem padding. */
    const val SIGNATURE = "X-FTrybe-Signature"

    /** Identificador da chave pública que verifica a assinatura. */
    const val KEY_ID = "X-FTrybe-Key-Id"
}

/** Vincula os sinais à requisição que os carrega, impedindo reaproveitá-los em outra chamada. */
data class RequestBinding(
    val method: String,
    val host: String,
    val path: String,
    /** SHA-256 (hex) do corpo, quando há corpo conhecido e de tamanho razoável. */
    val bodySha256: String?,
)

/** Sinais prontos para viajar nos cabeçalhos [AntifraudHeaders]. */
data class SignedSignals(val payload: String, val signature: String, val keyId: String)

/**
 * Monta e assina o payload enviado ao backend. O servidor deve: (1) localizar a chave por `keyId`,
 * (2) verificar a assinatura sobre os bytes decodificados de `payload`, (3) conferir `request` com a
 * requisição recebida, (4) rejeitar `ts` fora de uma tolerância curta e `nonce` já visto (anti-replay) e
 * (5) decidir. O app nunca age sobre os sinais por conta própria.
 */
class AntifraudEnvelopeFactory(
    private val signer: PayloadSigner,
    private val nonce: () -> String = { randomNonce() },
    private val json: Json = Json { encodeDefaults = true },
) {
    fun create(signals: AntifraudSignals, action: SensitiveAction, binding: RequestBinding): SignedSignals {
        val body = json.encodeToString(
            AntifraudPayloadDto.serializer(),
            signals.toPayload(action, binding, nonce()),
        ).toByteArray(Charsets.UTF_8)
        return SignedSignals(
            payload = base64Url.encodeToString(body),
            signature = base64Url.encodeToString(signer.sign(body)),
            keyId = signer.keyId,
        )
    }

    private fun AntifraudSignals.toPayload(action: SensitiveAction, binding: RequestBinding, nonce: String) =
        AntifraudPayloadDto(
            action = action.wireName,
            timestampMillis = collectedAtMillis,
            nonce = nonce,
            request = RequestDto(binding.method, binding.host, binding.path, binding.bodySha256),
            consent = consentGranted,
            device = DeviceDto(
                id = deviceId,
                rooted = rooted,
                integrityRisk = integrityRisk.name,
                integritySignals = integritySignals.map { it.name }.sorted(),
                vpn = vpnActive,
            ),
            location = location?.let { LocationDto(it.latitude, it.longitude) },
            behavior = BehaviorDto(
                actionsInWindow = velocity.actionsInWindow,
                windowSeconds = velocity.windowSeconds,
                millisSincePreviousAction = velocity.millisSincePreviousAction,
            ),
        )

}

private const val NONCE_BYTES = 16
private val base64Url: Base64.Encoder = Base64.getUrlEncoder().withoutPadding()
private val secureRandom = SecureRandom()

private fun randomNonce(): String =
    base64Url.encodeToString(ByteArray(NONCE_BYTES).also(secureRandom::nextBytes))

@Serializable
internal data class AntifraudPayloadDto(
    val version: Int = PAYLOAD_VERSION,
    val action: String,
    val timestampMillis: Long,
    val nonce: String,
    val request: RequestDto,
    val consent: Boolean,
    val device: DeviceDto,
    val location: LocationDto?,
    val behavior: BehaviorDto,
) {
    companion object {
        const val PAYLOAD_VERSION = 1
    }
}

@Serializable
internal data class RequestDto(val method: String, val host: String, val path: String, val bodySha256: String?)

@Serializable
internal data class DeviceDto(
    val id: String?,
    val rooted: Boolean,
    val integrityRisk: String,
    val integritySignals: List<String>,
    val vpn: Boolean?,
)

@Serializable
internal data class LocationDto(val latitude: Double, val longitude: Double)

@Serializable
internal data class BehaviorDto(
    val actionsInWindow: Int,
    val windowSeconds: Int,
    val millisSincePreviousAction: Long?,
)
