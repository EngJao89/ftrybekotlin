package br.com.ftrybe.core.common

import app.cash.turbine.test
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FlowResultTest {

    @Test
    fun `emits success when the block completes`() = runTest {
        flowResult { "ok" }.test {
            assertEquals("ok", awaitItem().getOrThrow())
            awaitComplete()
        }
    }

    @Test
    fun `emits failure when the block throws`() = runTest {
        val error = IllegalStateException("falha")

        flowResult<String> { throw error }.test {
            val thrown = awaitItem().exceptionOrNull()
            assertTrue(thrown is IllegalStateException)
            assertEquals(error.message, thrown?.message)
            awaitComplete()
        }
    }

    @Test
    fun `emits failure when the block times out`() = runTest {
        flowResult(timeoutMs = 50L) {
            delay(1_000L)
            "tarde"
        }.test {
            val result = awaitItem()
            assertTrue(result.exceptionOrNull() is TimeoutCancellationException)
            awaitComplete()
        }
    }

    @Test
    fun `rethrows cancellation so the collector can stop`() = runTest {
        val job = launch {
            flowResult {
                delay(Long.MAX_VALUE)
                "nunca"
            }.collect { }
        }

        job.cancel()
        job.join()

        assertTrue(job.isCancelled)
    }

    @Test
    fun `runCatchingCancellable rethrows cancellation`() = runTest {
        var propagated = false
        try {
            runCatchingCancellable<Unit> { throw CancellationException("cancelado") }
        } catch (e: CancellationException) {
            propagated = true
        }
        assertTrue(propagated)
    }
}
