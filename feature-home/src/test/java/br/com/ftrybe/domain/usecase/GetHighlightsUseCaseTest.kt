package br.com.ftrybe.domain.usecase

import br.com.ftrybe.domain.repository.HighlightRepository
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

class GetHighlightsUseCaseTest {

    private val repository = mockk<HighlightRepository>()
    private val useCase = GetHighlightsUseCase(repository)

    @Test
    fun `returns the highlights from the repository`() = runTest {
        every { repository.getHighlights() } returns flowOf(Result.success(TestData.highlights))

        assertEquals(TestData.highlights, useCase().first().getOrThrow())
        verify(exactly = 1) { repository.getHighlights() }
    }

    @Test
    fun `propagates the repository failure unchanged`() = runTest {
        val error = IOException("offline")
        every { repository.getHighlights() } returns flowOf(Result.failure(error))

        assertSame(error, useCase().first().exceptionOrNull())
    }

    @Test
    fun `an empty list is a success`() = runTest {
        every { repository.getHighlights() } returns flowOf(Result.success(emptyList()))

        assertTrue(useCase().first().getOrThrow().isEmpty())
    }

    @Test
    fun `queries the repository on every invocation`() = runTest {
        every { repository.getHighlights() } returns flowOf(Result.success(TestData.highlights))

        useCase().first()
        useCase().first()

        verify(exactly = 2) { repository.getHighlights() }
    }
}
