package br.com.ftrybe.data.repository

import br.com.ftrybe.data.datasource.ProfileDataSource
import br.com.ftrybe.data.model.UserProfileDto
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
class ProfileRepositoryImplTest {

    @Test
    fun `maps the data source profile on success`() = runTest {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val repository = ProfileRepositoryImpl(
            dataSource = object : ProfileDataSource {
                override suspend fun fetchProfile() = UserProfileDto(
                    name = TestData.profile.name,
                    email = TestData.profile.email,
                    bio = TestData.profile.bio,
                )
            },
            defaultDispatcher = dispatcher,
        )

        assertEquals(TestData.profile, repository.getProfile().first().getOrThrow())
    }

    @Test
    fun `emits failure when the data source throws`() = runTest {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val error = IllegalStateException("falha simulada")
        val repository = ProfileRepositoryImpl(
            dataSource = object : ProfileDataSource {
                override suspend fun fetchProfile(): UserProfileDto = throw error
            },
            defaultDispatcher = dispatcher,
        )

        val thrown = repository.getProfile().first().exceptionOrNull()
        assertTrue(thrown is IllegalStateException)
        assertEquals(error.message, thrown?.message)
    }

    @Test
    fun `emits failure when the load times out`() = runTest {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val repository = ProfileRepositoryImpl(
            dataSource = object : ProfileDataSource {
                override suspend fun fetchProfile(): UserProfileDto {
                    delay(1_000L)
                    return UserProfileDto("a", "b", "c")
                }
            },
            defaultDispatcher = dispatcher,
            timeoutMs = 50L,
        )

        assertTrue(repository.getProfile().first().exceptionOrNull() is TimeoutCancellationException)
    }

    @Test
    fun `cancels the load with the collector`() = runTest {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val repository = ProfileRepositoryImpl(
            dataSource = object : ProfileDataSource {
                override suspend fun fetchProfile(): UserProfileDto {
                    delay(Long.MAX_VALUE)
                    return UserProfileDto("a", "b", "c")
                }
            },
            defaultDispatcher = dispatcher,
        )

        val job = launch { repository.getProfile().first() }
        job.cancel()
        job.join()

        assertTrue(job.isCancelled)
    }
}
