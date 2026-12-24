package br.com.ftrybe.domain.usecase

import br.com.ftrybe.domain.repository.HighlightRepository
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

class GetHighlightsUseCaseTest {

    private val repository = mockk<HighlightRepository>()
    private val useCase = GetHighlightsUseCase(repository)

    @Test
    fun `returns the highlights from the repository`() = runTest {
        coEvery { repository.getHighlights() } returns Result.success(TestData.highlights)

        assertEquals(TestData.highlights, useCase().getOrThrow())
        coVerify(exactly = 1) { repository.getHighlights() }
    }

    @Test
    fun `propagates the repository failure unchanged`() = runTest {
        val error = IOException("offline")
        coEvery { repository.getHighlights() } returns Result.failure(error)

        assertSame(error, useCase().exceptionOrNull())
    }

    @Test
    fun `an empty list is a success`() = runTest {
        coEvery { repository.getHighlights() } returns Result.success(emptyList())

        assertTrue(useCase().getOrThrow().isEmpty())
    }

    @Test
    fun `queries the repository on every invocation`() = runTest {
        coEvery { repository.getHighlights() } returns Result.success(TestData.highlights)

        useCase()
        useCase()

        coVerify(exactly = 2) { repository.getHighlights() }
    }
}
