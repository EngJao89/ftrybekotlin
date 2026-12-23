package br.com.ftrybe.domain.usecase

import br.com.ftrybe.domain.repository.ProfileRepository
import br.com.ftrybe.testing.TestData
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import java.io.IOException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

class GetProfileUseCaseTest {

    private val repository = mockk<ProfileRepository>()
    private val useCase = GetProfileUseCase(repository)

    @Test
    fun `returns the profile from the repository`() = runTest {
        coEvery { repository.getProfile() } returns Result.success(TestData.profile)

        assertEquals(TestData.profile, useCase().getOrThrow())
        coVerify(exactly = 1) { repository.getProfile() }
    }

    @Test
    fun `propagates the repository failure unchanged`() = runTest {
        val error = IOException("offline")
        coEvery { repository.getProfile() } returns Result.failure(error)

        assertSame(error, useCase().exceptionOrNull())
    }

    @Test
    fun `does not cache the profile between invocations`() = runTest {
        val updated = TestData.profile.copy(bio = "Bio atualizada")
        coEvery { repository.getProfile() } returnsMany listOf(
            Result.success(TestData.profile),
            Result.success(updated),
        )

        assertEquals(TestData.profile, useCase().getOrThrow())
        assertEquals(updated, useCase().getOrThrow())
        coVerify(exactly = 2) { repository.getProfile() }
    }
}
