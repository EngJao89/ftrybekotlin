package br.com.ftrybe.data.repository

import br.com.ftrybe.core.common.DATA_LOAD_TIMEOUT_MS
import br.com.ftrybe.core.common.flowResult
import br.com.ftrybe.data.datasource.ProfileDataSource
import br.com.ftrybe.data.model.toDomain
import br.com.ftrybe.domain.model.UserProfile
import br.com.ftrybe.domain.repository.ProfileRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class ProfileRepositoryImpl(
    private val dataSource: ProfileDataSource,
    private val defaultDispatcher: CoroutineDispatcher,
    private val timeoutMs: Long = DATA_LOAD_TIMEOUT_MS,
) : ProfileRepository {

    override fun getProfile(): Flow<Result<UserProfile>> = flowResult(timeoutMs) {
        withContext(defaultDispatcher) {
            dataSource.fetchProfile().toDomain()
        }
    }
}
