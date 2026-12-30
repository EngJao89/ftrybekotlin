package br.com.ftrybe.domain.usecase

import br.com.ftrybe.domain.repository.CategoryRepository
import br.com.ftrybe.testing.TestData
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import java.io.IOException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class GetCategoriesUseCaseTest {

    private val repository = mockk<CategoryRepository>()
    private val useCase = GetCategoriesUseCase(repository)

    @Test
    fun `returns the categories from the repository`() = runTest {
        every { repository.getCategories() } returns flowOf(Result.success(TestData.categories))

        assertEquals(TestData.categories, useCase().first().getOrThrow())
        verify(exactly = 1) { repository.getCategories() }
    }

    @Test
    fun `propagates the repository failure unchanged`() = runTest {
        val error = IOException("offline")
        every { repository.getCategories() } returns flowOf(Result.failure(error))

        assertSame(error, useCase().first().exceptionOrNull())
    }

    @Test
    fun `an empty list is a success`() = runTest {
        every { repository.getCategories() } returns flowOf(Result.success(emptyList()))

        assertTrue(useCase().first().getOrThrow().isEmpty())
    }

    @Test
    fun `keeps categories without items`() = runTest {
        every { repository.getCategories() } returns flowOf(Result.success(TestData.categories))

        assertTrue(useCase().first().getOrThrow().any { it.itemCount == 0 })
    }
}
