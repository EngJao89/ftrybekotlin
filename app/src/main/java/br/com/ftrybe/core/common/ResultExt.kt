package br.com.ftrybe.core.common

import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.TimeoutCancellationException

/**
 * Como [runCatching], mas propaga [CancellationException] para não quebrar a cooperação das corrotinas.
 * [TimeoutCancellationException] vira [Result.failure] para o chamador tratar o estouro de tempo.
 */
suspend inline fun <T> runCatchingCancellable(crossinline block: suspend () -> T): Result<T> = try {
    Result.success(block())
} catch (e: TimeoutCancellationException) {
    Result.failure(e)
} catch (e: CancellationException) {
    throw e
} catch (e: Exception) {
    Result.failure(e)
}
