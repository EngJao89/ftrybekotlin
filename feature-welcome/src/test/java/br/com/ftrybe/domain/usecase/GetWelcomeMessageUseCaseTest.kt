package br.com.ftrybe.domain.usecase

import br.com.ftrybe.domain.repository.WelcomeRepository
import br.com.ftrybe.testing.TestData
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import java.io.IOException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

class GetWelcomeMessageUseCaseTest {

    private val repository = mockk<WelcomeRepository>()
    private val useCase = GetWelcomeMessageUseCase(repository)

    @Test
    fun `returns the welcome message from the repository`() = runTest {
        coEvery { repository.getWelcomeMessage() } returns Result.success(TestData.welcomeMessage)

        assertEquals(TestData.welcomeMessage, useCase().getOrThrow())
        coVerify(exactly = 1) { repository.getWelcomeMessage() }
    }

    @Test
    fun `propagates the repository failure unchanged`() = runTest {
        val error = IOException("offline")
        coEvery { repository.getWelcomeMessage() } returns Result.failure(error)

        assertSame(error, useCase().exceptionOrNull())
    }

    @Test
    fun `keeps blank fields as returned by the repository`() = runTest {
        val blank = TestData.welcomeMessage.copy(title = "", description = "")
        coEvery { repository.getWelcomeMessage() } returns Result.success(blank)

        assertEquals(blank, useCase().getOrThrow())
    }
}
