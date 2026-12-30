package br.com.ftrybe.data.repository

import br.com.ftrybe.data.datasource.WelcomeDataSource
import br.com.ftrybe.data.model.WelcomeMessageDto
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
class WelcomeRepositoryImplTest {

    @Test
    fun `maps the data source message on success`() = runTest {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val repository = WelcomeRepositoryImpl(
            dataSource = object : WelcomeDataSource {
                override suspend fun fetchWelcomeMessage() = WelcomeMessageDto(
                    title = TestData.welcomeMessage.title,
                    description = TestData.welcomeMessage.description,
                )
            },
            defaultDispatcher = dispatcher,
        )

        assertEquals(TestData.welcomeMessage, repository.getWelcomeMessage().first().getOrThrow())
    }

    @Test
    fun `emits failure when the data source throws`() = runTest {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val error = IllegalStateException("falha simulada")
        val repository = WelcomeRepositoryImpl(
            dataSource = object : WelcomeDataSource {
                override suspend fun fetchWelcomeMessage(): WelcomeMessageDto = throw error
            },
            defaultDispatcher = dispatcher,
        )

        val thrown = repository.getWelcomeMessage().first().exceptionOrNull()
        assertTrue(thrown is IllegalStateException)
        assertEquals(error.message, thrown?.message)
    }

    @Test
    fun `emits failure when the load times out`() = runTest {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val repository = WelcomeRepositoryImpl(
            dataSource = object : WelcomeDataSource {
                override suspend fun fetchWelcomeMessage(): WelcomeMessageDto {
                    delay(1_000L)
                    return WelcomeMessageDto("a", "b")
                }
            },
            defaultDispatcher = dispatcher,
            timeoutMs = 50L,
        )

        assertTrue(repository.getWelcomeMessage().first().exceptionOrNull() is TimeoutCancellationException)
    }

    @Test
    fun `cancels the load with the collector`() = runTest {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val repository = WelcomeRepositoryImpl(
            dataSource = object : WelcomeDataSource {
                override suspend fun fetchWelcomeMessage(): WelcomeMessageDto {
                    delay(Long.MAX_VALUE)
                    return WelcomeMessageDto("a", "b")
                }
            },
            defaultDispatcher = dispatcher,
        )

        val job = launch { repository.getWelcomeMessage().first() }
        job.cancel()
        job.join()

        assertTrue(job.isCancelled)
    }
}
