package br.com.ftrybe.data.integrity

import br.com.ftrybe.core.logging.AppLogger
import br.com.ftrybe.domain.integrity.IntegrityEvidence
import br.com.ftrybe.domain.integrity.IntegrityTokenProvider
import br.com.ftrybe.domain.integrity.IntegrityUnavailableReason
import com.google.android.gms.tasks.Task
import com.google.android.play.core.integrity.IntegrityManager
import com.google.android.play.core.integrity.IntegrityServiceException
import com.google.android.play.core.integrity.IntegrityTokenRequest
import com.google.android.play.core.integrity.model.IntegrityErrorCode
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.suspendCancellableCoroutine

/**
 * Obtém o token da Play Integrity API (requisição clássica, com nonce do servidor) — FTR-44.
 *
 * O token é **opaco** para o app: não é decodificado, interpretado nem logado aqui. Quem valida o veredito
 * (app, aparelho e conta) é o backend, chamando a API `decodeIntegrityToken` do Google.
 */
class PlayIntegrityTokenProvider(
    private val integrityManager: () -> IntegrityManager,
    private val cloudProjectNumber: Long,
) : IntegrityTokenProvider {

    override val isConfigured: Boolean get() = cloudProjectNumber > 0

    override suspend fun requestToken(nonce: String): IntegrityEvidence = try {
        val request = IntegrityTokenRequest.builder()
            .setNonce(nonce)
            .setCloudProjectNumber(cloudProjectNumber)
            .build()
        IntegrityEvidence.Token(integrityManager().requestIntegrityToken(request).await().token())
    } catch (e: IntegrityServiceException) {
        val reason = reasonFor(e.errorCode)
        AppLogger.w(TAG, "Play Integrity indisponível: código ${e.errorCode} (${reason.wireName})")
        IntegrityEvidence.Unavailable(reason)
    }

    companion object {
        private const val TAG = "PlayIntegrity"

        /** Agrupa os códigos de erro da API nos motivos enviados ao servidor. */
        fun reasonFor(errorCode: Int): IntegrityUnavailableReason = when (errorCode) {
            IntegrityErrorCode.NETWORK_ERROR,
            IntegrityErrorCode.GOOGLE_SERVER_UNAVAILABLE,
            IntegrityErrorCode.CLIENT_TRANSIENT_ERROR,
            -> IntegrityUnavailableReason.NETWORK_ERROR

            IntegrityErrorCode.TOO_MANY_REQUESTS -> IntegrityUnavailableReason.TOO_MANY_REQUESTS

            IntegrityErrorCode.API_NOT_AVAILABLE,
            IntegrityErrorCode.PLAY_STORE_NOT_FOUND,
            IntegrityErrorCode.PLAY_STORE_ACCOUNT_NOT_FOUND,
            IntegrityErrorCode.PLAY_SERVICES_NOT_FOUND,
            IntegrityErrorCode.PLAY_STORE_VERSION_OUTDATED,
            IntegrityErrorCode.PLAY_SERVICES_VERSION_OUTDATED,
            IntegrityErrorCode.CANNOT_BIND_TO_SERVICE,
            -> IntegrityUnavailableReason.PLAY_SERVICES_UNAVAILABLE

            else -> IntegrityUnavailableReason.API_ERROR
        }
    }
}

/** Aguarda a [Task] do Play Services sem depender da main thread (o listener roda na thread que completa). */
internal suspend fun <T> Task<T>.await(): T = suspendCancellableCoroutine { continuation ->
    addOnCompleteListener({ it.run() }) { task ->
        val error = task.exception
        when {
            error != null -> continuation.resumeWithException(error)
            task.isCanceled -> continuation.cancel()
            else -> continuation.resume(task.result)
        }
    }
}
