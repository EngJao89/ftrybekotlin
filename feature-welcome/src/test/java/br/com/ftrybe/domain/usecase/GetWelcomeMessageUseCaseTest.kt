package br.com.ftrybe.domain.usecase

import br.com.ftrybe.domain.repository.WelcomeRepository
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
import org.junit.Test

class GetWelcomeMessageUseCaseTest {

    private val repository = mockk<WelcomeRepository>()
    private val useCase = GetWelcomeMessageUseCase(repository)

    @Test
    fun `returns the welcome message from the repository`() = runTest {
        every { repository.getWelcomeMessage() } returns flowOf(Result.success(TestData.welcomeMessage))

        assertEquals(TestData.welcomeMessage, useCase().first().getOrThrow())
        verify(exactly = 1) { repository.getWelcomeMessage() }
    }

    @Test
    fun `propagates the repository failure unchanged`() = runTest {
        val error = IOException("offline")
        every { repository.getWelcomeMessage() } returns flowOf(Result.failure(error))

        assertSame(error, useCase().first().exceptionOrNull())
    }

    @Test
    fun `keeps blank fields as returned by the repository`() = runTest {
        val blank = TestData.welcomeMessage.copy(title = "", description = "")
        every { repository.getWelcomeMessage() } returns flowOf(Result.success(blank))

        assertEquals(blank, useCase().first().getOrThrow())
    }
}
