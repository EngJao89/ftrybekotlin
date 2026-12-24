package br.com.ftrybe.domain.usecase

import br.com.ftrybe.domain.repository.CategoryRepository
import br.com.ftrybe.testing.TestData
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import java.io.IOException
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
        coEvery { repository.getCategories() } returns Result.success(TestData.categories)

        assertEquals(TestData.categories, useCase().getOrThrow())
        coVerify(exactly = 1) { repository.getCategories() }
    }

    @Test
    fun `propagates the repository failure unchanged`() = runTest {
        val error = IOException("offline")
        coEvery { repository.getCategories() } returns Result.failure(error)

        assertSame(error, useCase().exceptionOrNull())
    }

    @Test
    fun `an empty list is a success`() = runTest {
        coEvery { repository.getCategories() } returns Result.success(emptyList())

        assertTrue(useCase().getOrThrow().isEmpty())
    }

    @Test
    fun `keeps categories without items`() = runTest {
        coEvery { repository.getCategories() } returns Result.success(TestData.categories)

        assertTrue(useCase().getOrThrow().any { it.itemCount == 0 })
    }
}
