package br.com.ftrybe.data.repository

import kotlin.coroutines.cancellation.CancellationException

/** Como [runCatching], mas propaga [CancellationException] para não quebrar a cooperação das corrotinas. */
internal inline fun <T> runCatchingCancellable(block: () -> T): Result<T> = try {
    Result.success(block())
} catch (e: CancellationException) {
    throw e
} catch (e: Exception) {
    Result.failure(e)
}
