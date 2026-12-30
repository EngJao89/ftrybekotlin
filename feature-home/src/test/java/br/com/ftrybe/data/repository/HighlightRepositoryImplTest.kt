package br.com.ftrybe.data.repository

import br.com.ftrybe.data.datasource.HighlightDataSource
import br.com.ftrybe.data.model.HighlightDto
import br.com.ftrybe.testing.TestData
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HighlightRepositoryImplTest {

    @Test
    fun `maps data source highlights on success`() = runTest {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val repository = HighlightRepositoryImpl(
            dataSource = object : HighlightDataSource {
                override suspend fun fetchHighlights() = listOf(
                    HighlightDto("h1", "Destaque 1", "Descrição 1"),
                    HighlightDto("h2", "Destaque 2", "Descrição 2"),
                )
            },
            defaultDispatcher = dispatcher,
        )

        assertEquals(TestData.highlights, repository.getHighlights().first().getOrThrow())
    }

    @Test
    fun `emits failure when the data source throws`() = runTest {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val error = IllegalStateException("falha simulada")
        val repository = HighlightRepositoryImpl(
            dataSource = object : HighlightDataSource {
                override suspend fun fetchHighlights(): List<HighlightDto> = throw error
            },
            defaultDispatcher = dispatcher,
        )

        val thrown = repository.getHighlights().first().exceptionOrNull()
        assertTrue(thrown is IllegalStateException)
        assertEquals(error.message, thrown?.message)
    }

    @Test
    fun `emits failure when the load times out`() = runTest {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val repository = HighlightRepositoryImpl(
            dataSource = object : HighlightDataSource {
                override suspend fun fetchHighlights(): List<HighlightDto> {
                    delay(1_000L)
                    return emptyList()
                }
            },
            defaultDispatcher = dispatcher,
            timeoutMs = 50L,
        )

        assertTrue(repository.getHighlights().first().exceptionOrNull() is TimeoutCancellationException)
    }

    @Test
    fun `cancels the load with the collector`() = runTest {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val repository = HighlightRepositoryImpl(
            dataSource = object : HighlightDataSource {
                override suspend fun fetchHighlights(): List<HighlightDto> {
                    delay(Long.MAX_VALUE)
                    return emptyList()
                }
            },
            defaultDispatcher = dispatcher,
        )

        val job = launch { repository.getHighlights().first() }
        job.cancel()
        job.join()

        assertTrue(job.isCancelled)
    }
}
