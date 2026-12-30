package br.com.ftrybe.core.common

import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout

/** Tempo máximo de uma carga da camada de dados (fonte local simulada ou API). */
const val DATA_LOAD_TIMEOUT_MS = 10_000L

/**
 * Emite o resultado de [block] com timeout e captura falhas em [Result].
 * Cancelamento estruturado é propagado; timeout e demais erros viram [Result.failure].
 */
fun <T> flowResult(timeoutMs: Long = DATA_LOAD_TIMEOUT_MS, block: suspend () -> T): Flow<Result<T>> = flow {
    emit(runCatchingCancellable { withTimeout(timeoutMs) { block() } })
}.catch { error ->
    when (error) {
        is TimeoutCancellationException -> emit(Result.failure(error))
        is CancellationException -> throw error
        else -> emit(Result.failure(error))
    }
}
