package br.com.ftrybe.domain.usecase

import br.com.ftrybe.domain.repository.ProfileRepository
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

class GetProfileUseCaseTest {

    private val repository = mockk<ProfileRepository>()
    private val useCase = GetProfileUseCase(repository)

    @Test
    fun `returns the profile from the repository`() = runTest {
        every { repository.getProfile() } returns flowOf(Result.success(TestData.profile))

        assertEquals(TestData.profile, useCase().first().getOrThrow())
        verify(exactly = 1) { repository.getProfile() }
    }

    @Test
    fun `propagates the repository failure unchanged`() = runTest {
        val error = IOException("offline")
        every { repository.getProfile() } returns flowOf(Result.failure(error))

        assertSame(error, useCase().first().exceptionOrNull())
    }

    @Test
    fun `does not cache the profile between invocations`() = runTest {
        val updated = TestData.profile.copy(bio = "Bio atualizada")
        every { repository.getProfile() } returnsMany listOf(
            flowOf(Result.success(TestData.profile)),
            flowOf(Result.success(updated)),
        )

        assertEquals(TestData.profile, useCase().first().getOrThrow())
        assertEquals(updated, useCase().first().getOrThrow())
        verify(exactly = 2) { repository.getProfile() }
    }
}
