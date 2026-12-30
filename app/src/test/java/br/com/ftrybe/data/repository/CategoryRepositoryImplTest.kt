package br.com.ftrybe.data.repository

import br.com.ftrybe.data.datasource.CategoryDataSource
import br.com.ftrybe.data.model.CategoryDto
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
class CategoryRepositoryImplTest {

    @Test
    fun `maps data source categories on success`() = runTest {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val repository = CategoryRepositoryImpl(
            dataSource = object : CategoryDataSource {
                override suspend fun fetchCategories() = listOf(
                    CategoryDto("c1", "Novidades", 3),
                    CategoryDto("c2", "Populares", 0),
                )
            },
            defaultDispatcher = dispatcher,
        )

        assertEquals(TestData.categories, repository.getCategories().first().getOrThrow())
    }

    @Test
    fun `emits failure when the data source throws`() = runTest {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val error = IllegalStateException("falha simulada")
        val repository = CategoryRepositoryImpl(
            dataSource = object : CategoryDataSource {
                override suspend fun fetchCategories(): List<CategoryDto> = throw error
            },
            defaultDispatcher = dispatcher,
        )

        val thrown = repository.getCategories().first().exceptionOrNull()
        assertTrue(thrown is IllegalStateException)
        assertEquals(error.message, thrown?.message)
    }

    @Test
    fun `emits failure when the load times out`() = runTest {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val repository = CategoryRepositoryImpl(
            dataSource = object : CategoryDataSource {
                override suspend fun fetchCategories(): List<CategoryDto> {
                    delay(1_000L)
                    return emptyList()
                }
            },
            defaultDispatcher = dispatcher,
            timeoutMs = 50L,
        )

        assertTrue(repository.getCategories().first().exceptionOrNull() is TimeoutCancellationException)
    }

    @Test
    fun `cancels the load with the collector`() = runTest {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val repository = CategoryRepositoryImpl(
            dataSource = object : CategoryDataSource {
                override suspend fun fetchCategories(): List<CategoryDto> {
                    delay(Long.MAX_VALUE)
                    return emptyList()
                }
            },
            defaultDispatcher = dispatcher,
        )

        val job = launch { repository.getCategories().first() }
        job.cancel()
        job.join()

        assertTrue(job.isCancelled)
    }
}
